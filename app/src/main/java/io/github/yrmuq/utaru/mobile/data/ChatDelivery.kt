package io.github.yrmuq.utaru.mobile.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

internal enum class DraftSync { ACCEPT, UPLOAD, KEEP }

internal fun decideDraftSync(beforeRead: SyncedDraft, current: SyncedDraft, remote: SyncedDraft): DraftSync = when {
    // The local editor changed while GET was in flight. Its own upload is pending.
    current != beforeRead -> DraftSync.KEEP
    remote.updatedAt > current.updatedAt -> DraftSync.ACCEPT
    current.updatedAt > remote.updatedAt -> DraftSync.UPLOAD
    else -> DraftSync.KEEP
}

internal fun SyncedDraft.edited(value: String, selected: List<String>, now: Long) =
    // The server reserves version + 1 for the acknowledgement of a sent draft.
    copy(text = value, skills = selected.toList(), updatedAt = maxOf(now, updatedAt + 2))

internal fun SyncedDraft.acknowledge(sentAt: Long, sentText: String, sentSkills: List<String>): SyncedDraft? {
    if (updatedAt != sentAt || text != sentText || skills != sentSkills) return null
    return SyncedDraft(scopeKey, updatedAt = sentAt + 1)
}

internal fun promptBody(
    sessionId: String,
    text: String,
    files: List<AttachmentDraft>,
    skills: List<String>,
    queue: Boolean,
    draftUpdatedAt: Long?,
    draftIsNew: Boolean,
) = JSONObject().apply {
    put("id", sessionId)
    put("text", text)
    if (queue) put("queue", true)
    if (draftUpdatedAt != null) {
        put("draftUpdatedAt", draftUpdatedAt)
        if (draftIsNew) put("draftChat", "new")
    }
    if (files.isNotEmpty()) put("files", JSONArray().apply { files.forEach { put(it.toJson()) } })
    if (skills.isNotEmpty()) put("skills", JSONArray(skills))
}

// Retain the request ID across an ambiguous failure, including when a session
// has to be reattached. Keep only a fingerprint, never the attachment data.
internal fun promptFingerprint(text: String, files: List<AttachmentDraft>, skills: List<String>, queue: Boolean, version: Long?): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    fun include(value: String?) {
        digest.update("${value?.length}:".toByteArray())
        if (value != null) {
            for (offset in value.indices step 8192) {
                digest.update(value.substring(offset, minOf(offset + 8192, value.length)).toByteArray())
            }
        }
    }
    include(version?.toString())
    include(queue.toString())
    include(text)
    include(JSONArray(skills).toString())
    files.forEach {
        include(it.name)
        include(it.mime)
        include(it.kind)
        include(it.text)
        include(it.dataBase64)
        include(it.range)
    }
    return java.util.Base64.getEncoder().encodeToString(digest.digest())
}

internal class PromptAttempts {
    private val pending = mutableMapOf<String, Pair<String, String>>()

    @Synchronized
    fun begin(key: String, fingerprint: String): String {
        pending[key]?.takeIf { it.first == fingerprint }?.let { return it.second }
        val id = UUID.randomUUID().toString()
        pending[key] = fingerprint to id
        return id
    }

    @Synchronized
    fun finish(key: String, requestId: String) {
        if (pending[key]?.second == requestId) pending.remove(key)
    }
}

internal fun ActiveChatScope.scheduleBody() = JSONObject()
    .put("profile", profileId).put("project", projectName).put("chat", requireNotNull(chatId))

internal fun scheduleZone(timezone: String): ZoneId =
    runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneOffset.UTC)

internal fun ScheduleItem.wallClock(timezone: String): Pair<Int, Int> {
    val time = Instant.ofEpochMilli(runAt).atZone(scheduleZone(timezone))
    return (wallHour ?: time.hour) to (wallMinute ?: time.minute)
}

internal fun JSONObject.applyScheduleEdit(
    item: ScheduleItem?,
    timezone: String,
    attachments: List<AttachmentDraft>,
    skills: List<String>,
): JSONObject = apply {
    put("files", JSONArray().apply { attachments.forEach { put(it.toJson()) } })
    put("skills", JSONArray(skills))
    if (item != null) {
        put("id", item.id)
        if (optString("kind") == "time" && item.wallClock(timezone) == (optInt("hour") to optInt("minute"))) {
            put("originalRunAt", item.runAt)
        }
    }
}

internal data class NotificationTarget(
    val serverId: String,
    val profile: String,
    val project: String,
    val chat: String,
    val botId: String = "",
    val taskId: String = "",
) {
    fun existsIn(snapshot: StateSnapshot): Boolean {
        if (botId.isNotBlank() || taskId.isNotBlank()) {
            return taskId.isNotBlank() && snapshot.bots.any { it.id == botId && taskId in it.tabs }
        }
        if (profile.isBlank() || project.isBlank() || chat.isBlank() || chat == "new") return false
        if (snapshot.profiles.none { it.id == profile }) return false
        return snapshot.projects.any { p -> p.name == project && p.chats.any { it.profile == profile && it.id == chat } } ||
            snapshot.sessions.any { it.profile == profile && it.project == project && it.chat == chat }
    }
}
