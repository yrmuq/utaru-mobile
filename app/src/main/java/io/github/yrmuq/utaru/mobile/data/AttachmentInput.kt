package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.utf8Size
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Base64

internal object AttachmentInput {
    const val REQUEST_LIMIT = 64L * 1024 * 1024
    private val imageTypes = setOf("image/png", "image/jpeg", "image/webp", "image/gif")
    private val audioTypes = setOf("audio/mpeg", "audio/mp3", "audio/wav", "audio/x-wav", "audio/ogg", "audio/mp4", "audio/x-m4a", "audio/webm", "audio/flac", "audio/aac")
    private val videoTypes = setOf("video/mp4", "video/webm", "video/quicktime")
    private val textExtensions = setOf("txt", "md", "json", "yml", "yaml", "xml", "csv", "log", "kt", "java", "js", "mjs", "ts", "py", "sh", "css", "html", "ini", "toml", "c", "h", "cpp", "rs", "go")
    private val fileExtensions = setOf("zip", "tar", "gz", "bz2", "7z", "xz", "rar", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf", "epub")

    fun kind(name: String, mime: String, settings: ChatSettings?): String? {
        if (name.isBlank() || name in setOf(".", "..") || name.length > 240 || name.utf8Size() > 255 ||
            name.any { it == '/' || it == '\\' || it.isISOControl() }) return null
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            mime in imageTypes && settings?.attachmentsImage != false -> "image"
            mime in audioTypes && settings?.attachmentsAudio != false -> "audio"
            mime in videoTypes && settings?.attachmentsVideo != false -> "video"
            ext == "pdf" && settings?.attachmentsPdf != false -> "pdf"
            (mime.startsWith("text/") || ext in textExtensions) && settings?.attachmentsText != false -> "text"
            ext in fileExtensions && settings?.attachmentsText != false -> "file"
            else -> null
        }
    }

    fun limit(kind: String): Int = when (kind) {
        "text" -> 200_000
        "image" -> 16_000_000
        else -> 32_000_000
    }

    // Read one byte past the permitted size even when a content provider omits SIZE.
    fun copyBounded(input: InputStream, output: OutputStream, limit: Int): Int? {
        val buffer = ByteArray(16 * 1024)
        var size = 0
        while (true) {
            val count = input.read(buffer, 0, minOf(buffer.size, limit - size + 1))
            if (count < 0) return size
            if (count == 0 || count > limit - size) return null
            output.write(buffer, 0, count)
            size += count
        }
    }

    fun read(context: Context, uri: Uri, settings: ChatSettings?, current: List<AttachmentDraft>): AttachmentDraft? = runCatching {
        if (current.size >= 8) return null
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.substringBefore(';')?.lowercase() ?: "application/octet-stream"
        var name = "file"
        var reportedSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) ?: name }
                c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { reportedSize = c.getLong(it) }
            }
        }
        val kind = kind(name, mime, settings) ?: return null
        val remaining = REQUEST_LIMIT - current.sumOf { it.dataBase64?.length?.toLong() ?: it.text.orEmpty().utf8Size() }
        val max = minOf(limit(kind).toLong(), if (kind == "text") remaining else remaining / 4 * 3).toInt()
        if (max < 0 || reportedSize > max) return null
        val buffer = ByteArrayOutputStream()
        val size = resolver.openInputStream(uri)?.use { input ->
            val dest = if (kind == "text") buffer else Base64.getEncoder().wrap(buffer)
            dest.use { copyBounded(input, it, max) }
        } ?: return null
        if (kind == "text") {
            AttachmentDraft(name, kind, mime, text = buffer.toString("UTF-8"), sizeBytes = size.toLong())
        } else {
            if (size == 0) return null
            AttachmentDraft(name, kind, if (kind == "pdf") "application/pdf" else mime,
                dataBase64 = buffer.toString("US-ASCII"), sizeBytes = size.toLong())
        }
    }.getOrNull()
}

// Keep large base64 strings separate from the rest of the JSON. This avoids
// holding a second full request string and its encoded byte array in memory.
internal class AttachmentRequestBody(body: JSONObject, private val mediaType: MediaType) : RequestBody() {
    private val parts = buildList {
        val header = JSONObject()
        for (key in body.keys()) if (key != "files") header.put(key, body.get(key))
        val fields = header.toString().dropLast(1)
        add(fields + (if (fields.length == 1) "" else ",") + "\"files\":[")
        val files = body.optJSONArray("files") ?: JSONArray()
        if (files.length() > 8 || body.optString("text").length > 200_000) throw tooLarge()
        for (i in 0 until files.length()) {
            if (i > 0) add(",")
            val file = files.getJSONObject(i)
            val data = file.opt("data") as? String
            if (data == null) {
                add(file.toString())
                continue
            }
            if (data.length > 44_000_000 || data.length % 4 != 0 ||
                data.any { it !in '0'..'9' && it !in 'A'..'Z' && it !in 'a'..'z' && it !in "+/=" }) throw tooLarge()
            val meta = JSONObject()
            for (key in file.keys()) if (key != "data") meta.put(key, file.get(key))
            add(meta.toString().dropLast(1) + (if (meta.length() == 0) "" else ",") + "\"data\":\"")
            add(data)
            add("\"}")
        }
        add("]}")
    }
    private val size = parts.sumOf { it.utf8Size() }
    init { if (size > AttachmentInput.REQUEST_LIMIT) throw tooLarge() }

    private fun tooLarge() = UtaruException("UTM-009", "Attachment or message exceeds the server limit.")
    override fun contentType(): MediaType = mediaType
    override fun contentLength(): Long = size
    override fun writeTo(sink: BufferedSink) { parts.forEach { sink.writeUtf8(it) } }
}
