package io.github.yrmuq.utaru.mobile.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random

object UtaruUrls {
    fun normalizeHttpsOrigin(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) throw UtaruException("UTM-001", "Enter a valid HTTPS server URL.")
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val uri = runCatching { URI(withScheme) }.getOrNull()
            ?: throw UtaruException("UTM-001", "Enter a valid HTTPS server URL.")
        if (uri.scheme?.lowercase() != "https" || uri.host.isNullOrBlank()) {
            throw UtaruException("UTM-001", "Utaru API requires HTTPS.")
        }
        val portPart = if (uri.port != -1 && uri.port != 443) ":${uri.port}" else ""
        return "https://${uri.host}$portPart"
    }

    fun toWssOrigin(httpsOrigin: String): String =
        normalizeHttpsOrigin(httpsOrigin).replaceFirst("https://", "wss://")

    fun encodeSegment(segment: String): String =
        URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")

    fun fileUrl(httpsOrigin: String, localPath: String): String? {
        val clean = localPath.trim().removePrefix("sandbox:").removePrefix("file://")
        if (clean.startsWith("/api/uploads/")) {
            val parts = clean.removePrefix("/api/uploads/").split('/').filter { it.isNotEmpty() }
            if (parts.size == 2) return uploadThumbnailUrl(httpsOrigin, parts[0], parts[1])
            return null
        }
        val allowed = clean.startsWith("/projects/") || clean.startsWith("/uploads/") || clean.startsWith("/shared/public/")
        if (!allowed) return null
        val encoded = clean.trimStart('/').split('/').filter { it.isNotEmpty() }.joinToString("/") { encodeSegment(it) }
        return "${normalizeHttpsOrigin(httpsOrigin)}/api/v1/files/$encoded"
    }

    fun assetUrl(httpsOrigin: String, root: String, path: String): String {
        val encoded = path.trimStart('/').split('/').filter { it.isNotEmpty() }.joinToString("/") { encodeSegment(it) }
        return "${normalizeHttpsOrigin(httpsOrigin)}/api/v1/assets/${encodeSegment(root)}/$encoded"
    }

    fun uploadThumbnailUrl(httpsOrigin: String, project: String, file: String): String =
        "${normalizeHttpsOrigin(httpsOrigin)}/api/v1/uploads/${encodeSegment(project)}/${encodeSegment(file)}"
}

class UtaruApi(
    private val client: OkHttpClient = defaultClient(),
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun buildRequest(
        baseUrl: String,
        path: String,
        token: String?,
        body: JSONObject? = null,
        idempotencyKey: String? = null,
    ): Request {
        val origin = UtaruUrls.normalizeHttpsOrigin(baseUrl)
        val url = "$origin/api/v1/${path.trimStart('/')}"
        val builder = Request.Builder().url(url)
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        if (body != null) {
            if (!idempotencyKey.isNullOrBlank()) builder.header("Idempotency-Key", idempotencyKey)
            val payload = if (body.has("files") && path in setOf("chat/prompt", "chat/edit-queued", "schedule", "schedule/update")) {
                AttachmentRequestBody(body, jsonMedia)
            } else body.toString().toRequestBody(jsonMedia)
            builder.post(payload)
        } else {
            builder.get()
        }
        return builder.build()
    }

    // The proxy service allows up to 140 seconds to finish an install or connection check.
    private val proxyClient by lazy { client.newBuilder().readTimeout(150, TimeUnit.SECONDS).build() }
    // Leave time for the server to return the result of its one-minute side question.
    private val sideQuestionClient by lazy { client.newBuilder().readTimeout(75, TimeUnit.SECONDS).build() }

    private fun executeRaw(request: Request, retryReads: Boolean): Pair<String, String?> {
        val transport = when (request.url.encodedPath) {
            "/api/v1/proxy" -> proxyClient
            "/api/v1/chat/btw" -> sideQuestionClient
            else -> client
        }
        var attempt = 0
        while (true) {
            val response = try {
                transport.newCall(request).execute()
            } catch (e: IOException) {
                throw UtaruException("UTM-004", e.message ?: "Network request failed.", cause = e)
            }
            response.use { res ->
                val raw = res.body.string()
                val reqId = res.header("X-Request-Id")
                val code = if (res.code == 503 && retryReads) runCatching { JSONObject(raw).optString("code") }.getOrNull() else null
                if (retryReads && attempt < 2 && retryRead(res.code, code)) {
                    val retrySec = res.header("Retry-After")?.toIntOrNull()?.coerceIn(1, 10) ?: (attempt + 1)
                    attempt++
                    val jitter = Random.nextLong(100L, 450L)
                    runCatching { Thread.sleep(retrySec * 1000L + jitter) }
                    return@use
                }
                if (!res.isSuccessful) {
                    throw parseError(res, raw, reqId)
                }
                return raw to reqId
            }
        }
    }

    private fun executeJson(request: Request, retryReads: Boolean = false): JSONObject {
        val (raw, reqId) = executeRaw(request, retryReads)
        return try {
            if (raw.isBlank()) JSONObject() else JSONObject(raw)
        } catch (e: Exception) {
            throw UtaruException("UTM-003", "Invalid JSON response from server.", requestId = reqId, cause = e)
        }
    }

    private fun executeJsonArray(request: Request, retryReads: Boolean = false): JSONArray {
        val (raw, reqId) = executeRaw(request, retryReads)
        return try {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) JSONArray() else JSONArray(trimmed)
        } catch (e: Exception) {
            throw UtaruException("UTM-003", "Invalid JSON array from server.", requestId = reqId, cause = e)
        }
    }

    private fun parseError(res: Response, raw: String, reqId: String?): UtaruException {
        val retry = res.header("Retry-After")?.toIntOrNull()
        val parsed = runCatching { JSONObject(raw) }.getOrNull()
        val code = parsed?.optString("code")?.takeIf { it.isNotBlank() } ?: if (res.code == 429) "UTM-020" else "HTTP-${res.code}"
        val message = parsed?.optString("message")?.takeIf { it.isNotBlank() } ?: "Request failed (${res.code})."
        val detail = parsed?.optString("detail")?.takeIf { it.isNotBlank() && it != "null" }
        val retrySec = parsed?.optInt("retryAfterSeconds")?.takeIf { it > 0 } ?: retry
        return UtaruException(code, message, res.code, detail, retrySec, reqId)
    }

    fun get(baseUrl: String, path: String, token: String?): JSONObject =
        executeJson(buildRequest(baseUrl, path, token), retryReads = true)

    fun getArray(baseUrl: String, path: String, token: String?): JSONArray =
        executeJsonArray(buildRequest(baseUrl, path, token), retryReads = true)

    fun post(baseUrl: String, path: String, token: String?, body: JSONObject = JSONObject(), idempotent: Boolean = false): JSONObject =
        executeJson(buildRequest(baseUrl, path, token, body, if (idempotent) UUID.randomUUID().toString() else null))

    fun postArray(baseUrl: String, path: String, token: String?, body: JSONObject = JSONObject()): JSONArray =
        executeJsonArray(buildRequest(baseUrl, path, token, body))

    fun downloadBytes(url: String, token: String?, baseUrl: String): Pair<ByteArray, String> {
        val origin = UtaruUrls.normalizeHttpsOrigin(baseUrl)
        val isOwnOrigin = url == origin || url.startsWith("$origin/")
        val builder = Request.Builder().url(url).get()
        if (isOwnOrigin && !token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (e: IOException) {
            throw UtaruException("UTM-012", e.message ?: "Download failed.", cause = e)
        }
        response.use { res ->
            if (!res.isSuccessful) throw parseError(res, runCatching { res.body.string() }.getOrDefault(""), res.header("X-Request-Id"))
            val bytes = res.body.bytes()
            val contentType = res.header("Content-Type") ?: "application/octet-stream"
            return bytes to contentType
        }
    }

    fun exportPackageZip(baseUrl: String, token: String, kind: String, id: String): ByteArray {
        val origin = UtaruUrls.normalizeHttpsOrigin(baseUrl)
        val url = "$origin/api/v1/packages/export?kind=${UtaruUrls.encodeSegment(kind)}&id=${UtaruUrls.encodeSegment(id)}"
        return downloadBytes(url, token, baseUrl).first
    }

    // Auth & device endpoints
    fun authStatus(baseUrl: String): AuthStatus =
        JsonParsers.parseAuthStatus(get(baseUrl, "auth/status", null))

    fun setup(baseUrl: String, username: String, password: String, deviceName: String, setupCode: String? = null, fcmToken: String? = null): DeviceGrant =
        JsonParsers.parseDeviceGrant(
            post(baseUrl, "auth/setup", null, JSONObject().apply {
                put("username", username)
                put("password", password)
                put("platform", "android")
                put("deviceName", deviceName)
                if (!setupCode.isNullOrBlank()) put("setupCode", setupCode)
                if (!fcmToken.isNullOrBlank()) put("fcmToken", fcmToken)
            }),
        )

    fun login(baseUrl: String, username: String, password: String, deviceName: String, code: String? = null, fcmToken: String? = null): DeviceGrant =
        JsonParsers.parseDeviceGrant(
            post(baseUrl, "auth/login", null, JSONObject().apply {
                put("username", username)
                put("password", password)
                put("platform", "android")
                put("deviceName", deviceName)
                if (!code.isNullOrBlank()) put("code", code)
                if (!fcmToken.isNullOrBlank()) put("fcmToken", fcmToken)
            }),
        )

    fun refreshToken(baseUrl: String, token: String): DeviceGrant =
        JsonParsers.parseDeviceGrant(post(baseUrl, "auth/refresh", token, JSONObject()))

    fun logout(baseUrl: String, token: String) {
        post(baseUrl, "auth/logout", token, JSONObject())
    }

    fun logoutAll(baseUrl: String, token: String) {
        post(baseUrl, "auth/logout-all", token, JSONObject().put("includeDevices", true))
    }

    fun info(baseUrl: String, token: String): ServerInfo =
        JsonParsers.parseServerInfo(get(baseUrl, "info", token))

    fun changes(baseUrl: String, token: String, since: String?): SyncChanges {
        val query = if (!since.isNullOrBlank()) "?since=${UtaruUrls.encodeSegment(since)}" else ""
        return JsonParsers.parseChanges(get(baseUrl, "changes$query", token))
    }

    fun state(baseUrl: String, token: String): StateSnapshot =
        JsonParsers.parseState(get(baseUrl, "state", token))

    fun appearanceRaw(baseUrl: String, token: String, refresh: Boolean = false): JSONObject =
        get(baseUrl, "appearance${if (refresh) "?refresh=1" else ""}", token)

    fun voiceConfig(baseUrl: String, token: String): VoiceConfig =
        JsonParsers.parseVoiceConfig(get(baseUrl, "voice/config", token))

    fun usage(baseUrl: String, token: String, profileId: String, refresh: Boolean = false): UsageSnapshot =
        JsonParsers.parseUsage(get(baseUrl, "usage/$profileId${if (refresh) "?refresh=1" else ""}", token))

    fun resetUsage(baseUrl: String, token: String, profileId: String, idempotencyKey: String): JSONObject =
        post(baseUrl, "usage/$profileId/reset", token, JSONObject().put("idempotencyKey", idempotencyKey))

    fun startSession(baseUrl: String, token: String, profile: String, project: String, chat: String? = null): SessionItem {
        val body = JSONObject().apply {
            put("mode", if (chat == null) "new" else "resume")
            put("profile", profile)
            put("project", project)
            put("view", "utaru")
            if (chat != null) {
                put("chat", chat)
                put("preview", true)
            }
        }
        return JsonParsers.parseSession(post(baseUrl, "sessions/start", token, body))
    }

    fun stopSession(baseUrl: String, token: String, sessionId: String) {
        post(baseUrl, "sessions/stop", token, JSONObject().put("id", sessionId))
    }

    fun chatSnapshot(baseUrl: String, token: String, sessionId: String): ChatPacket =
        JsonParsers.parseChatPacket(get(baseUrl, "chat/snapshot?id=${UtaruUrls.encodeSegment(sessionId)}", token))

    fun sendPrompt(
        baseUrl: String,
        token: String,
        sessionId: String,
        text: String,
        files: List<AttachmentDraft>,
        skills: List<String>,
        queue: Boolean = false,
        requestId: String = UUID.randomUUID().toString(),
        draftUpdatedAt: Long? = null,
        draftIsNew: Boolean = false,
    ) {
        val body = promptBody(sessionId, text, files, skills, queue, draftUpdatedAt, draftIsNew)
        executeJson(buildRequest(baseUrl, "chat/prompt", token, body, requestId))
    }

    fun chatAction(baseUrl: String, token: String, action: String, payload: JSONObject): JSONObject =
        post(baseUrl, "chat/$action", token, payload, idempotent = action in setOf("prompt", "edit", "fork", "command", "answer"))

    fun skills(baseUrl: String, token: String, project: String? = null): List<SkillItem> {
        val q = if (!project.isNullOrBlank()) "?project=${UtaruUrls.encodeSegment(project)}" else ""
        val arr = getArray(baseUrl, "skills$q", token)
        return List(arr.length()) { i ->
            val o = arr.optJSONObject(i) ?: return@List null
            SkillItem(o.optString("name"), o.optString("path"))
        }.filterNotNull()
    }

    fun getSchedule(baseUrl: String, token: String, profile: String, project: String, chat: String): ScheduleResponse {
        val q = "profile=${UtaruUrls.encodeSegment(profile)}&project=${UtaruUrls.encodeSegment(project)}&chat=${UtaruUrls.encodeSegment(chat)}"
        return JsonParsers.parseScheduleResponse(get(baseUrl, "schedule?$q", token))
    }

    fun getDraft(baseUrl: String, token: String, profile: String, project: String, chat: String?): SyncedDraft {
        val conv = chat?.takeIf { it.isNotBlank() } ?: "new"
        val q = "profile=${UtaruUrls.encodeSegment(profile)}&project=${UtaruUrls.encodeSegment(project)}&chat=${UtaruUrls.encodeSegment(conv)}"
        return JsonParsers.parseDraft(get(baseUrl, "chat/draft?$q", token), "$profile/$project/$conv")
    }

    fun saveDraft(
        baseUrl: String,
        token: String,
        profile: String,
        project: String,
        chat: String?,
        text: String,
        skills: List<String>,
        updatedAt: Long,
    ): SyncedDraft {
        val conv = chat?.takeIf { it.isNotBlank() } ?: "new"
        val body = JSONObject()
            .put("profile", profile)
            .put("project", project)
            .put("chat", conv)
            .put("text", text)
            .put("skills", JSONArray(skills))
            .put("updatedAt", updatedAt)
        return JsonParsers.parseDraft(post(baseUrl, "chat/draft", token, body), "$profile/$project/$conv")
    }

    fun getScheduleItem(baseUrl: String, token: String, profile: String, project: String, chat: String, itemId: String): JSONObject {
        val q = "profile=${UtaruUrls.encodeSegment(profile)}&project=${UtaruUrls.encodeSegment(project)}&chat=${UtaruUrls.encodeSegment(chat)}&id=${UtaruUrls.encodeSegment(itemId)}"
        return get(baseUrl, "schedule?$q", token)
    }

    fun createSchedule(baseUrl: String, token: String, payload: JSONObject): ScheduleResponse =
        JsonParsers.parseScheduleResponse(post(baseUrl, "schedule", token, payload, idempotent = true))

    fun updateSchedule(baseUrl: String, token: String, payload: JSONObject): ScheduleResponse =
        JsonParsers.parseScheduleResponse(post(baseUrl, "schedule/update", token, payload, idempotent = true))

    fun deleteSchedule(baseUrl: String, token: String, scope: ActiveChatScope, id: String): ScheduleResponse =
        JsonParsers.parseScheduleResponse(post(baseUrl, "schedule/delete", token, scope.scheduleBody().put("id", id)))

    fun notifications(baseUrl: String, token: String): AppNotificationSettings =
        JsonParsers.parseNotifications(get(baseUrl, "notifications", token))

    fun mobileStatus(baseUrl: String, token: String): Pair<JSONObject, AppNotificationSettings> {
        val o = get(baseUrl, "mobile/status", token)
        return o to JsonParsers.parseNotifications(o.optJSONObject("notifications") ?: JSONObject())
    }

    fun openEventsSocket(baseUrl: String, token: String, listener: WebSocketListener): WebSocket {
        val wsUrl = "${UtaruUrls.toWssOrigin(baseUrl)}/ws/v1/events"
        val request = Request.Builder().url(wsUrl).header("Authorization", "Bearer $token").build()
        return client.newWebSocket(request, listener)
    }

    fun openChatSocket(baseUrl: String, token: String, sessionId: String, listener: WebSocketListener): WebSocket {
        val wsUrl = "${UtaruUrls.toWssOrigin(baseUrl)}/ws/v1/chat/${UtaruUrls.encodeSegment(sessionId)}"
        val request = Request.Builder().url(wsUrl).header("Authorization", "Bearer $token").build()
        return client.newWebSocket(request, listener)
    }

    internal fun fetchLatestMobileRelease(): MobileReleaseCheck {
        val req = Request.Builder()
            .url("https://api.github.com/repos/yrmuq/utaru-mobile/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()
        return try {
            client.newCall(req).execute().use { res ->
                mobileReleaseCheck(res.code, if (res.isSuccessful) res.body.string() else "")
            }
        } catch (_: IOException) {
            MobileReleaseCheck.Unavailable
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}
