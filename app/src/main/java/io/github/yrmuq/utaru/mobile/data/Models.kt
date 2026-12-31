package io.github.yrmuq.utaru.mobile.data

import io.github.yrmuq.utaru.mobile.ui.IniThemeEngine
import io.github.yrmuq.utaru.mobile.ui.UtaruThemeSpec
import org.json.JSONArray
import org.json.JSONObject

class UtaruException(
    val code: String,
    override val message: String,
    val status: Int = 0,
    val detail: String? = null,
    val retryAfterSeconds: Int? = null,
    val requestId: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)

data class ServerProfile(
    val id: String,
    val label: String,
    val baseUrl: String,
    val username: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val expiresAt: Long = 0L,
    val lastCursor: String = "",
)

data class ServerInfo(
    val apiVersion: Int,
    val version: String,
    val timezone: String,
    val serverTime: Long,
    val eventsPath: String,
    val chatPath: String,
    val contractPath: String,
)

data class AuthStatus(
    val authenticated: Boolean,
    val setupRequired: Boolean,
    val setupCodeRequired: Boolean = false,
    val username: String = "",
    val totpEnabled: Boolean = false,
    val recoveryRemaining: Int = 0,
)

data class DeviceGrant(
    val username: String,
    val deviceId: String,
    val deviceName: String,
    val platform: String,
    val token: String,
    val expiresAt: Long,
)

data class SyncChanges(
    val cursor: String,
    val reset: Boolean,
    val domains: List<String>,
)

data class ProfileItem(
    val id: String,
    val label: String,
    val provider: String,
    val avatar: String? = null,
    val accent: String? = null,
    val signedIn: Boolean = false,
    val deleting: Boolean = false,
)

data class ChatItem(
    val id: String,
    val profile: String,
    val title: String,
    val updated: Long = 0L,
    val archived: Boolean = false,
    val unread: Boolean = false,
    val subagent: Boolean = false,
    val parentChat: String? = null,
    val agentRole: String? = null,
    val nickname: String? = null,
)

data class ProjectItem(
    val name: String,
    val profile: String? = null,
    val list: String? = null,
    val note: String = "",
    val chats: List<ChatItem> = emptyList(),
)

data class ProjectListItem(
    val id: String,
    val name: String,
    val position: Int = 0,
    val emoji: String? = null,
)

data class SessionItem(
    val id: String,
    val profile: String,
    val project: String? = null,
    val chat: String? = null,
    val status: String = "idle",
    val mode: String = "new",
    val view: String = "utaru",
    val connecting: Boolean = false,
    val writable: Boolean = true,
    val subagent: Boolean = false,
    val soundEventSeq: Long = 0L,
    val soundEventKind: String? = null,
)

data class BotSummary(
    val id: String,
    val title: String,
    val alias: String = "",
    val avatar: String = "🤖",
    val paused: Boolean = false,
    val approval: Boolean = false,
    val unread: Int = 0,
    val activity: String = "idle",
    val tabs: List<String> = emptyList(),
) {
    val name: String get() = title
}

fun normalizeBotAvatar(raw: Any?): String {
    val str = when (raw) {
        null, JSONObject.NULL, is Number -> ""
        is String -> raw.trim()
        else -> raw.toString().trim()
    }
    return if (str.isEmpty() || str == "null" || str.all(Char::isDigit)) "🤖" else str
}

data class UsageWindow(
    val label: String,
    val remaining: Int,
    val resetAt: Long? = null,
)

data class UsageSnapshot(
    val windows: List<UsageWindow> = emptyList(),
    val unavailable: Boolean = false,
    val stale: Boolean = false,
    val issue: String? = null,
    val detail: String? = null,
    val signedIn: Boolean? = null,
    val availableResets: Int? = null,
    val retryAt: Long? = null,
    val manualOnly: Boolean = false,
    val spend: JSONObject? = null,
    val lastSuccessAt: Long? = null,
)

internal fun UsageSnapshot.retryOnResume(now: Long): Boolean =
    unavailable && manualOnly && retryAt != null && now >= retryAt

data class ReleaseItem(
    val provider: String,
    val current: String = "",
    val latest: String = "",
    val available: Boolean = false,
    val busy: Boolean = false,
    val updating: Boolean = false,
    val updatePercent: Int? = null,
    val error: String? = null,
)

data class AppReleaseInfo(
    val current: String = "",
    val latest: String = "",
    val available: Boolean = false,
    val url: String = "",
    val checkFailed: Boolean = false,
)

data class RemoteStatusItem(
    val project: String,
    val status: String, // enabled, starting, stopping, failed, disabled
    val url: String = "",
    val error: String = "",
)

data class StateSnapshot(
    val profiles: List<ProfileItem> = emptyList(),
    val projects: List<ProjectItem> = emptyList(),
    val projectLists: List<ProjectListItem> = emptyList(),
    val sessions: List<SessionItem> = emptyList(),
    val bots: List<BotSummary> = emptyList(),
    val releases: List<ReleaseItem> = emptyList(),
    val appRelease: AppReleaseInfo? = null,
    val remotesKnown: Boolean = false,
    val remotes: Map<String, RemoteStatusItem> = emptyMap(),
    val avatars: List<String> = emptyList(),
    val preferences: Map<String, Any?> = emptyMap(),
    val securityUnread: Int = 0,
    val recoveryCount: Int = 0,
    val raw: JSONObject = JSONObject(),
)

data class AppearanceSnapshot(
    val fonts: List<String> = emptyList(),
    val builtInThemes: List<UtaruThemeSpec> = emptyList(),
    val themes: List<UtaruThemeSpec> = emptyList(),
    val soundsDone: List<String> = emptyList(),
    val soundsAttention: List<String> = emptyList(),
    val soundsError: List<String> = emptyList(),
)

data class VoiceConfig(
    val engine: String = "browser",
    val url: String = "",
    val model: String = "",
    val language: String = "",
    val hasApiKey: Boolean = false,
)

data class ChatFileRef(
    val name: String,
    val kind: String = "",
    val mime: String = "",
    val url: String = "",
    val data: String = "",
    val range: String = "",
    val size: Long? = null,
) {
    fun isImageFile(): Boolean {
        if (kind.equals("image", ignoreCase = true) || mime.startsWith("image/", ignoreCase = true)) return true
        val probe = name.ifBlank { url }.substringBefore('?').lowercase()
        return probe.endsWith(".png") || probe.endsWith(".jpg") || probe.endsWith(".jpeg") ||
            probe.endsWith(".webp") || probe.endsWith(".gif") || probe.endsWith(".bmp") ||
            probe.endsWith(".heic") || probe.endsWith(".heif") || probe.endsWith(".avif")
    }
}

data class ChatMessage(
    val id: String,
    val role: String,
    val kind: String = "",
    val title: String = "",
    val text: String = "",
    val status: String = "",
    val warning: Boolean = false,
    val final: Boolean = false,
    val sentAt: Long? = null,
    val durationMs: Long? = null,
    val turnId: String? = null,
    val turnOutcome: String? = null,
    val acpMessageId: String? = null,
    val editTurn: Boolean = false,
    val forkTurn: String? = null,
    val autoReviewDecision: String? = null,
    val autoReviewReason: String? = null,
    val skills: List<String> = emptyList(),
    val files: List<ChatFileRef> = emptyList(),
    val raw: JSONObject = JSONObject(),
)

data class QueueItem(
    val id: String,
    val text: String,
    val editable: Boolean = false,
    val locked: Boolean = false,
    val interrupt: Boolean = false,
    val files: List<String> = emptyList(),
)

data class ApprovalOption(
    val id: String,
    val label: String,
    val kind: String = "",
)

data class ApprovalQuestionOption(
    val label: String,
    val description: String = "",
    val value: String = label,
)

data class ApprovalQuestion(
    val id: String,
    val title: String = "",
    val text: String = "",
    val secret: Boolean = false,
    val multi: Boolean = false,
    val required: Boolean = true,
    val allowOther: Boolean = true,
    val options: List<ApprovalQuestionOption> = emptyList(),
)

data class ApprovalItem(
    val id: String,
    val title: String = "",
    val text: String = "",
    val tone: String = "",
    val cancellable: Boolean = false,
    val options: List<ApprovalOption> = emptyList(),
    val questions: List<ApprovalQuestion> = emptyList(),
)

data class StepItem(
    val title: String,
    val status: String,
)

data class SelectOption(
    val id: String,
    val label: String,
    val efforts: List<String> = emptyList(),
)

data class ChatSettings(
    val provider: String = "",
    val modeCurrent: String = "",
    val modes: List<SelectOption> = emptyList(),
    val modelCurrent: String = "",
    val models: List<SelectOption> = emptyList(),
    val effortCurrent: String = "",
    val efforts: List<SelectOption> = emptyList(),
    val summaryCurrent: String = "",
    val summaries: List<SelectOption> = emptyList(),
    val commands: List<String> = emptyList(),
    val history: Boolean = false,
    val canFork: Boolean = false,
    val thinking: Boolean? = null,
    val attachmentsImage: Boolean = true,
    val attachmentsText: Boolean = true,
    val attachmentsPdf: Boolean = true,
    val attachmentsAudio: Boolean = true,
    val attachmentsVideo: Boolean = true,
)

data class ChatPhase(
    val kind: String = "",
    val title: String = "",
    val label: String = "",
    val startedAt: Long? = null,
)

data class ChatPacket(
    val full: Boolean,
    val items: List<ChatMessage>,
    val info: SessionItem? = null,
    val settings: ChatSettings? = null,
    val hasApprovals: Boolean = false,
    val approvals: List<ApprovalItem> = emptyList(),
    val hasQueued: Boolean = false,
    val queued: List<QueueItem> = emptyList(),
    val hasQueuePaused: Boolean = false,
    val queuePaused: Boolean = false,
    val hasScheduled: Boolean = false,
    val scheduledPending: Int = 0,
    val scheduledMissed: Int = 0,
    val hasSteps: Boolean = false,
    val steps: List<StepItem> = emptyList(),
    val hasPhase: Boolean = false,
    val phase: ChatPhase? = null,
    val hasTaskElapsedMs: Boolean = false,
    val taskElapsedMs: Long? = null,
    val hasTurnId: Boolean = false,
    val turnId: String? = null,
)

data class AttachmentDraft(
    val name: String,
    val kind: String,
    val mime: String,
    val text: String? = null,
    val dataBase64: String? = null,
    val range: String? = null,
    val sizeBytes: Long? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        if (kind.isNotEmpty()) put("kind", kind)
        if (mime.isNotEmpty()) put("mime", mime)
        if (text != null) put("text", text)
        if (dataBase64 != null) put("data", dataBase64)
        if (!range.isNullOrEmpty()) put("range", range)
    }
}

data class SkillItem(
    val name: String,
    val path: String,
)

data class ScheduleItem(
    val id: String,
    val text: String,
    val runAt: Long,
    val wallHour: Int? = null,
    val wallMinute: Int? = null,
    val status: String,
    val kind: String = "time",
    val mode: String? = null,
    val model: String? = null,
    val effort: String? = null,
    val labels: List<String> = emptyList(),
)

data class SyncedDraft(
    val scopeKey: String = "",
    val text: String = "",
    val skills: List<String> = emptyList(),
    val updatedAt: Long = 0L,
)

data class ScheduleResponse(
    val timezone: String = "UTC",
    val serverNow: Long = 0L,
    val serverWallHour: Int? = null,
    val serverWallMinute: Int? = null,
    val items: List<ScheduleItem> = emptyList(),
)

data class AppNotificationSettings(
    val enabled: Boolean = false,
    val channel: String = "direct",
    val detailLevel: String = "short",
    val language: String = "en",
    val onlyWhenAway: Boolean = false,
    val weeklyReset: Boolean = false,
    val fiveHourReset: Boolean = false,
    val weeklyMinimum: Int = 0,
    val proxy: Map<String, Boolean> = emptyMap(),
    val firebaseConfigured: Boolean = false,
    val firebaseHasServiceAccount: Boolean = false,
    val firebaseServiceAccountEmail: String = "",
    val firebaseProjectId: String = "",
    val firebaseAppId: String = "",
    val firebaseDevAppId: String = "",
    val firebaseApiKey: String = "",
    val firebaseSenderId: String = "",
    val ntfyConfigured: Boolean = false,
    val ntfyUrl: String = "",
    val ntfyTopic: String = "",
    val ntfyAuthKind: String = "none",
    val ntfyHasToken: Boolean = false,
    val ntfyUsername: String = "",
    val ntfyHasPassword: Boolean = false,
)

object JsonParsers {
    fun parseServerInfo(o: JSONObject) = ServerInfo(
        apiVersion = o.optInt("apiVersion", 1),
        version = o.optString("version"),
        timezone = o.optString("timezone", "UTC"),
        serverTime = o.optLong("serverTime"),
        eventsPath = o.optString("events", "/ws/v1/events"),
        chatPath = o.optString("chat", "/ws/v1/chat/{id}"),
        contractPath = o.optString("contract", "/api/v1/openapi.json"),
    )

    fun parseAuthStatus(o: JSONObject) = AuthStatus(
        authenticated = o.optBoolean("authenticated"),
        setupRequired = o.optBoolean("setupRequired"),
        setupCodeRequired = o.optBoolean("setupCodeRequired"),
        username = o.optString("username"),
        totpEnabled = o.optBoolean("totpEnabled"),
        recoveryRemaining = o.optInt("recoveryRemaining"),
    )

    fun parseDeviceGrant(o: JSONObject): DeviceGrant {
        val d = o.getJSONObject("device")
        return DeviceGrant(
            username = o.optString("username"),
            deviceId = d.getString("id"),
            deviceName = d.optString("name"),
            platform = d.optString("platform", "android"),
            token = d.getString("token"),
            expiresAt = d.optLong("expiresAt"),
        )
    }

    fun parseChanges(o: JSONObject) = SyncChanges(
        cursor = o.optString("cursor"),
        reset = o.optBoolean("reset"),
        domains = o.optJSONArray("domains").toStringList(),
    )

    fun parseSession(o: JSONObject): SessionItem {
        val se = o.optJSONObject("soundEvent")
        return SessionItem(
            id = o.optString("id"),
            profile = o.optString("profile"),
            project = o.optStringOrNull("project"),
            chat = o.optStringOrNull("chat"),
            status = o.optString("status", "idle"),
            mode = o.optString("mode", "new"),
            view = o.optString("view", "utaru"),
            connecting = o.optBoolean("connecting"),
            writable = o.optBoolean("writable", true),
            subagent = o.optBoolean("subagent") ||
                o.optInt("subagent", 0) != 0 ||
                !o.optStringOrNull("parentChat").isNullOrBlank() ||
                !o.optStringOrNull("parent_chat").isNullOrBlank(),
            soundEventSeq = se?.optLong("seq", 0L) ?: 0L,
            soundEventKind = se?.optStringOrNull("kind"),
        )
    }

    fun parseState(o: JSONObject): StateSnapshot {
        val profiles = o.optJSONArray("profiles").toObjectList().map {
            ProfileItem(
                id = it.optString("id"),
                label = it.optString("label"),
                provider = it.optString("provider"),
                avatar = it.optStringOrNull("avatar"),
                accent = it.optStringOrNull("accent"),
                signedIn = it.optBoolean("signedIn"),
                deleting = it.optBoolean("deleting") || it.optInt("deleting") != 0,
            )
        }
        val projects = o.optJSONArray("projects").toObjectList().map { p ->
            ProjectItem(
                name = p.optString("name"),
                profile = p.optStringOrNull("profile"),
                list = p.optStringOrNull("list"),
                note = p.optString("note"),
                chats = p.optJSONArray("chats").toObjectList().map { c ->
                    val parent = c.optStringOrNull("parentChat")
                        ?: c.optStringOrNull("parent_chat")
                        ?: c.optStringOrNull("parentConversationId")
                    val role = c.optStringOrNull("agentRole") ?: c.optStringOrNull("agent_role")
                    val nick = c.optStringOrNull("nickname") ?: c.optStringOrNull("agent_nickname")
                    val isSubagent = c.optBoolean("subagent") ||
                        c.optInt("subagent", 0) != 0 ||
                        !parent.isNullOrBlank() ||
                        !role.isNullOrBlank() ||
                        !nick.isNullOrBlank() ||
                        c.optString("source").equals("subagent", ignoreCase = true)
                    ChatItem(
                        id = c.optString("id"),
                        profile = c.optString("profile"),
                        title = c.optStringOrNull("title").orEmpty(),
                        updated = c.optLong("updated"),
                        archived = c.optBoolean("archived"),
                        unread = c.optBoolean("unread"),
                        subagent = isSubagent,
                        parentChat = parent,
                        agentRole = role,
                        nickname = nick,
                    )
                },
            )
        }
        val lists = o.optJSONArray("projectLists").toObjectList().map {
            ProjectListItem(
                id = it.optString("id"),
                name = it.optString("name"),
                position = it.optInt("position"),
                emoji = it.optString("emoji").trim().takeIf { s -> s.isNotEmpty() && s != "null" },
            )
        }
        val sessions = o.optJSONArray("sessions").toObjectList().map(::parseSession)
        val bots = o.optJSONArray("bots").toObjectList().map {
            BotSummary(
                id = it.optString("id"),
                title = it.optString("title").ifBlank { it.optString("name") },
                alias = it.optString("alias"),
                avatar = normalizeBotAvatar(it.opt("avatar")),
                paused = it.optBoolean("paused") || it.optInt("paused") != 0,
                approval = it.optBoolean("approval"),
                unread = it.optInt("unread"),
                activity = it.optString("activity", "idle"),
                tabs = it.optJSONArray("tabs").toStringList(),
            )
        }
        val releases = o.optJSONArray("releases").toObjectList().map {
            ReleaseItem(
                provider = it.optString("provider"),
                current = it.optString("current"),
                latest = it.optString("latest"),
                available = it.optBoolean("available"),
                busy = it.optBoolean("busy"),
                updating = it.optBoolean("updating"),
                updatePercent = if (it.isNull("updatePercent") || !it.has("updatePercent")) null else it.optInt("updatePercent"),
                error = it.optStringOrNull("error"),
            )
        }
        val appRel = o.optJSONObject("appRelease")?.let {
            val update = it.optJSONObject("update")
            AppReleaseInfo(
                current = it.optString("current"),
                latest = update?.optStringOrNull("version") ?: it.optString("latest"),
                available = update != null || it.optBoolean("available") || it.optBoolean("update"),
                url = update?.optStringOrNull("url") ?: it.optString("url"),
                checkFailed = it.optBoolean("checkFailed"),
            )
        }
        val remotesMap = LinkedHashMap<String, RemoteStatusItem>()
        fun addRemote(proj: String, r: JSONObject) {
            if (proj.isBlank()) return
            remotesMap[proj] = RemoteStatusItem(
                project = proj,
                status = r.optStringOrNull("status") ?: when (r.opt("enabled")) {
                    true -> "enabled"
                    false -> "disabled"
                    else -> "unknown"
                },
                url = r.optString("url"),
                error = r.optString("error"),
            )
        }
        val remote = o.optJSONArray("remote")
        val remObj = o.optJSONObject("remotes")
        if (remote != null) {
            remote.toObjectList().forEach { addRemote(it.optString("project"), it) }
        } else if (remObj != null) {
            for (proj in remObj.keys()) addRemote(proj, remObj.optJSONObject(proj) ?: continue)
        }
        val prefsObj = o.optJSONObject("preferences")
        val prefs = LinkedHashMap<String, Any?>()
        if (prefsObj != null) {
            for (key in prefsObj.keys()) prefs[key] = prefsObj.opt(key)
        }
        val secObj = o.optJSONObject("security")
        val securityUnread = secObj?.optInt("unread", o.optInt("securityUnread")) ?: o.optInt("securityUnread")
        val recObj = o.optJSONObject("recovery")
        val recoveryCount = recObj?.optJSONArray("issues")?.length() ?: recObj?.optInt("count", 0) ?: 0
        return StateSnapshot(
            profiles = profiles,
            projects = projects,
            projectLists = lists,
            sessions = sessions,
            bots = bots,
            releases = releases,
            appRelease = appRel,
            remotesKnown = remote != null || remObj != null,
            remotes = remotesMap,
            avatars = o.optJSONArray("avatars").toStringList(),
            preferences = prefs,
            securityUnread = securityUnread,
            recoveryCount = recoveryCount,
            raw = o,
        )
    }

    fun parseUsage(o: JSONObject) = UsageSnapshot(
        windows = o.optJSONArray("windows").toObjectList().map {
            UsageWindow(
                label = it.optString("label"),
                remaining = it.optInt("remaining"),
                resetAt = if (it.isNull("resetAt") || !it.has("resetAt")) null else it.optLong("resetAt"),
            )
        },
        unavailable = o.optBoolean("unavailable"),
        stale = o.optBoolean("stale") || (o.optBoolean("unavailable") && (o.optJSONArray("windows")?.length() ?: 0) > 0),
        lastSuccessAt = o.optLong(if (o.optBoolean("unavailable")) "lastSuccessAt" else "at").takeIf { it > 0 },
        issue = o.optStringOrNull("issue"),
        detail = o.optStringOrNull("detail"),
        signedIn = if (o.has("signedIn") && !o.isNull("signedIn")) o.optBoolean("signedIn") else null,
        availableResets = if (o.has("availableResets") && !o.isNull("availableResets")) o.optInt("availableResets") else null,
        retryAt = if (o.has("retryAt") && !o.isNull("retryAt")) o.optLong("retryAt") else null,
        manualOnly = o.optBoolean("manualOnly"),
        spend = o.optJSONObject("spend"),
    )

    fun parseAppearance(o: JSONObject, baseUrl: String? = null): AppearanceSnapshot {
        val soundsObj = o.optJSONObject("sounds")
        return AppearanceSnapshot(
            fonts = o.optJSONArray("fonts").toStringList(),
            builtInThemes = o.optJSONArray("builtInThemes").toObjectList().map { IniThemeEngine.parseThemeJson(it, baseUrl) },
            themes = o.optJSONArray("themes").toObjectList().map { IniThemeEngine.parseThemeJson(it, baseUrl) },
            soundsDone = soundsObj?.optJSONArray("done").toStringList(),
            soundsAttention = soundsObj?.optJSONArray("attention").toStringList(),
            soundsError = soundsObj?.optJSONArray("error").toStringList(),
        )
    }

    fun parseVoiceConfig(o: JSONObject) = VoiceConfig(
        engine = o.optString("engine", "browser"),
        url = o.optString("url"),
        model = o.optString("model"),
        language = o.optString("language"),
        hasApiKey = o.optBoolean("hasApiKey"),
    )

    fun parseChatMessage(o: JSONObject): ChatMessage {
        val review = o.optJSONObject("autoReview")
        val filesArr = o.optJSONArray("files")
        val parsedFiles = if (filesArr != null) {
            List(filesArr.length()) { idx ->
                val rawEl = filesArr.opt(idx)
                when (rawEl) {
                    is JSONObject -> ChatFileRef(
                        name = rawEl.optString("name"),
                        kind = rawEl.optString("kind").ifBlank { rawEl.optString("type") },
                        mime = rawEl.optString("mime"),
                        url = rawEl.optString("url").ifBlank { rawEl.optString("path") },
                        data = rawEl.optString("data"),
                        range = rawEl.optString("range"),
                        size = if (rawEl.has("size") && !rawEl.isNull("size")) rawEl.optLong("size") else null,
                    )
                    is String -> ChatFileRef(
                        name = rawEl.substringAfterLast('/'),
                        url = if (rawEl.startsWith("/") || rawEl.startsWith("https://")) rawEl else "",
                    )
                    else -> null
                }
            }.filterNotNull()
        } else emptyList()

        return ChatMessage(
            id = o.optString("id"),
            role = o.optString("role"),
            kind = o.optString("kind"),
            title = o.optString("title"),
            text = o.optString("text"),
            status = o.optString("status"),
            warning = o.optBoolean("warning"),
            final = o.optBoolean("final"),
            sentAt = if (o.has("sentAt") && !o.isNull("sentAt")) o.optLong("sentAt") else null,
            durationMs = if (o.has("durationMs") && !o.isNull("durationMs")) o.optLong("durationMs") else null,
            turnId = o.optStringOrNull("turnId"),
            turnOutcome = o.optStringOrNull("turnOutcome"),
            acpMessageId = o.optStringOrNull("acpMessageId"),
            editTurn = o.hasMarker("editTurn"),
            forkTurn = o.optStringOrNull("forkTurn"),
            autoReviewDecision = review?.optStringOrNull("decision"),
            autoReviewReason = review?.optStringOrNull("reason"),
            skills = o.optJSONArray("skills").toStringList(),
            files = parsedFiles,
            raw = o,
        )
    }

    // Protocol markers are cursors/IDs on the server, booleans in older caches.
    private fun JSONObject.hasMarker(key: String): Boolean = when (val value = opt(key)) {
        is String -> value.isNotBlank() && value != "false" && value != "null"
        else -> value == true
    }

    fun skillPaths(o: JSONObject): List<String> {
        val array = o.optJSONArray("skills") ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            when (val skill = array.opt(index)) {
                is JSONObject -> skill.optStringOrNull("path")
                is String -> skill.takeIf { it.isNotBlank() }
                else -> null
            }
        }
    }

    fun parseChatSettings(s: JSONObject): ChatSettings {
        val att = s.optJSONObject("attachments")
        fun parseOptions(key: String): Pair<String, List<SelectOption>> {
            val field = s.optJSONObject(key) ?: return "" to emptyList()
            val cur = field.optString("current")
            val vals = field.optJSONArray("values").toObjectList().map {
                SelectOption(
                    id = it.optString("id", it.optString("value")),
                    label = it.optString("label", it.optString("name", it.optString("id"))),
                    efforts = it.optJSONArray("efforts").toStringList(),
                )
            }
            return cur to vals
        }
        val (modeCur, modeVals) = parseOptions("mode")
        val (modelCur, modelVals) = parseOptions("model")
        val (effortCur, effortVals) = parseOptions("effort")
        val (summaryCur, summaryVals) = parseOptions("summary")
        return ChatSettings(
            provider = s.optString("provider"),
            modeCurrent = modeCur,
            modes = modeVals,
            modelCurrent = modelCur,
            models = modelVals,
            effortCurrent = effortCur,
            efforts = effortVals,
            summaryCurrent = summaryCur,
            summaries = summaryVals,
            commands = s.optJSONArray("commands").toStringList(),
            history = s.hasMarker("history"),
            canFork = s.optBoolean("canFork"),
            thinking = if (s.has("thinking") && !s.isNull("thinking")) s.optBoolean("thinking") else null,
            attachmentsImage = att?.optBoolean("image", true) ?: true,
            attachmentsText = att?.optBoolean("text", true) ?: true,
            attachmentsPdf = att?.optBoolean("pdf", true) ?: true,
            attachmentsAudio = att?.optBoolean("audio", true) ?: true,
            attachmentsVideo = att?.optBoolean("video", true) ?: true,
        )
    }

    fun serializeChatSettings(cs: ChatSettings): JSONObject {
        fun encodeOptions(current: String, values: List<SelectOption>): JSONObject =
            JSONObject()
                .put("current", current)
                .put(
                    "values",
                    JSONArray().apply {
                        values.forEach { opt ->
                            put(
                                JSONObject()
                                    .put("id", opt.id)
                                    .put("label", opt.label)
                                    .apply {
                                        if (opt.efforts.isNotEmpty()) put("efforts", JSONArray(opt.efforts))
                                    },
                            )
                        }
                    },
                )
        return JSONObject()
            .put("provider", cs.provider)
            .put("mode", encodeOptions(cs.modeCurrent, cs.modes))
            .put("model", encodeOptions(cs.modelCurrent, cs.models))
            .put("effort", encodeOptions(cs.effortCurrent, cs.efforts))
            .put("summary", encodeOptions(cs.summaryCurrent, cs.summaries))
            .put("commands", JSONArray(cs.commands))
            .put("history", cs.history)
            .put("canFork", cs.canFork)
            .apply { cs.thinking?.let { put("thinking", it) } }
            .put(
                "attachments",
                JSONObject()
                    .put("image", cs.attachmentsImage)
                    .put("text", cs.attachmentsText)
                    .put("pdf", cs.attachmentsPdf)
                    .put("audio", cs.attachmentsAudio)
                    .put("video", cs.attachmentsVideo),
            )
    }

    fun mergeChatSettings(cached: ChatSettings?, incoming: ChatSettings?): ChatSettings? {
        if (incoming == null) return cached
        if (cached == null) return incoming
        val keepModes = incoming.modes.isEmpty() && cached.modes.isNotEmpty()
        val keepModels = incoming.models.isEmpty() && cached.models.isNotEmpty()
        val keepSummaries = incoming.summaries.isEmpty() && cached.summaries.isNotEmpty()
        return incoming.copy(
            provider = incoming.provider.ifBlank { cached.provider },
            modeCurrent = if (keepModes) cached.modeCurrent else incoming.modeCurrent,
            modes = if (keepModes) cached.modes else incoming.modes,
            modelCurrent = if (keepModels) cached.modelCurrent else incoming.modelCurrent,
            models = if (keepModels) cached.models else incoming.models,
            effortCurrent = if (keepModels) cached.effortCurrent else incoming.effortCurrent,
            efforts = if (keepModels) cached.efforts else incoming.efforts,
            summaryCurrent = if (keepSummaries) cached.summaryCurrent else incoming.summaryCurrent,
            summaries = if (keepSummaries) cached.summaries else incoming.summaries,
            commands = if (incoming.commands.isEmpty() && cached.commands.isNotEmpty()) cached.commands else incoming.commands,
        )
    }

    fun parseChatPacket(o: JSONObject): ChatPacket {
        val settingsObj = o.optJSONObject("settings")
        val settings = settingsObj?.let(::parseChatSettings)
        val hasScheduled = o.has("scheduled") && !o.isNull("scheduled")
        val scheduled = if (hasScheduled) o.optJSONObject("scheduled") else null
        val hasPhase = o.has("phase")
        val phaseObj = if (hasPhase && !o.isNull("phase")) o.optJSONObject("phase") else null

        val approvals = o.optJSONArray("approvals").toObjectList().map { a ->
            ApprovalItem(
                id = a.optString("id"),
                title = a.optString("title"),
                text = a.optString("text"),
                tone = a.optString("tone"),
                cancellable = a.optBoolean("cancellable", false),
                options = a.optJSONArray("options").toObjectList().map {
                    ApprovalOption(it.optString("id"), it.optString("label", it.optString("name")), it.optString("kind"))
                },
                questions = a.optJSONArray("questions").toObjectList().map { q ->
                    val optsArr = q.optJSONArray("options")
                    val parsedOpts = if (optsArr != null) {
                        List(optsArr.length()) { idx ->
                            val rawEl = optsArr.opt(idx)
                            when (rawEl) {
                                is JSONObject -> {
                                    val lbl = rawEl.optString("label", rawEl.optString("value"))
                                    ApprovalQuestionOption(
                                        label = lbl,
                                        description = rawEl.optString("description"),
                                        value = rawEl.optString("value").ifBlank { lbl },
                                    )
                                }
                                is String -> ApprovalQuestionOption(label = rawEl, value = rawEl)
                                else -> null
                            }
                        }.filterNotNull()
                    } else emptyList()
                    ApprovalQuestion(
                        id = q.optString("id"),
                        title = q.optString("title", q.optString("header")),
                        text = q.optString("text", q.optString("question", q.optString("prompt"))),
                        secret = q.optBoolean("secret"),
                        multi = q.optBoolean("multi", false),
                        required = q.optBoolean("required", true),
                        allowOther = q.optBoolean("allowOther", true),
                        options = parsedOpts,
                    )
                },
            )
        }

        return ChatPacket(
            full = o.optBoolean("full"),
            items = o.optJSONArray("items").toObjectList().map(::parseChatMessage),
            info = o.optJSONObject("info")?.let(::parseSession),
            settings = settings,
            hasApprovals = o.has("approvals"),
            approvals = approvals,
            hasQueued = o.has("queued"),
            queued = o.optJSONArray("queued").toObjectList().map { q ->
                QueueItem(
                    id = q.optString("id"),
                    text = q.optString("text"),
                    editable = q.optBoolean("editable"),
                    locked = q.optBoolean("locked"),
                    interrupt = q.optBoolean("interrupt"),
                    files = q.optJSONArray("files").toStringList(),
                )
            },
            hasQueuePaused = o.has("queuePaused"),
            queuePaused = o.optBoolean("queuePaused"),
            hasScheduled = hasScheduled,
            scheduledPending = scheduled?.optInt("pending") ?: 0,
            scheduledMissed = scheduled?.optInt("missed") ?: 0,
            hasSteps = o.has("steps"),
            steps = o.optJSONArray("steps").toObjectList().map {
                StepItem(it.optString("title"), it.optString("status"))
            },
            hasPhase = hasPhase,
            phase = phaseObj?.let {
                ChatPhase(
                    kind = it.optString("kind"),
                    title = it.optString("title"),
                    label = it.optString("label"),
                    startedAt = if (it.has("startedAt") && !it.isNull("startedAt")) it.optLong("startedAt") else null,
                )
            },
            hasTaskElapsedMs = o.has("taskElapsedMs"),
            taskElapsedMs = if (o.has("taskElapsedMs") && !o.isNull("taskElapsedMs")) o.optLong("taskElapsedMs") else null,
            hasTurnId = o.has("turnId"),
            turnId = o.optStringOrNull("turnId"),
        )
    }

    fun parseDraft(o: JSONObject, scopeKey: String = "") = SyncedDraft(
        scopeKey = scopeKey,
        text = o.optString("text"),
        skills = o.optJSONArray("skills").toStringList(),
        updatedAt = o.optLong("updatedAt", 0L),
    )

    fun parseScheduleResponse(o: JSONObject): ScheduleResponse {
        val wall = o.optJSONObject("serverWall")
        return ScheduleResponse(
            timezone = o.optString("timezone", "UTC"),
            serverNow = o.optLong("serverNow"),
            serverWallHour = if (wall != null && wall.has("hour")) wall.optInt("hour") else null,
            serverWallMinute = if (wall != null && wall.has("minute")) wall.optInt("minute") else null,
            items = o.optJSONArray("items").toObjectList().map {
                ScheduleItem(
                    id = it.optString("id"),
                    text = it.optString("text"),
                    runAt = it.optLong("runAt"),
                    wallHour = it.optJSONObject("wall")?.optInt("hour", -1)?.takeIf { hour -> hour in 0..23 },
                    wallMinute = it.optJSONObject("wall")?.optInt("minute", -1)?.takeIf { minute -> minute in 0..59 },
                    status = it.optString("status"),
                    kind = it.optString("kind", "time"),
                    mode = it.optStringOrNull("mode"),
                    model = it.optStringOrNull("model"),
                    effort = it.optStringOrNull("effort"),
                    labels = it.optJSONArray("labels").toStringList(),
                )
            },
        )
    }

    fun parseScheduleItems(o: JSONObject): List<ScheduleItem> = parseScheduleResponse(o).items

    fun parseNotifications(o: JSONObject): AppNotificationSettings {
        val fb = o.optJSONObject("firebase")
        val fbc = fb?.optJSONObject("client")
        val ntfy = o.optJSONObject("ntfy")
        val proxyObj = o.optJSONObject("proxy")
        val proxyMap = LinkedHashMap<String, Boolean>()
        if (proxyObj != null) {
            for (k in proxyObj.keys()) proxyMap[k] = proxyObj.optBoolean(k)
        }
        return AppNotificationSettings(
            enabled = o.optBoolean("enabled"),
            channel = o.optString("channel", "direct"),
            detailLevel = o.optString("detailLevel", "short"),
            language = o.optString("language", "en"),
            onlyWhenAway = o.optBoolean("onlyWhenAway"),
            weeklyReset = o.optBoolean("weeklyReset"),
            fiveHourReset = o.optBoolean("fiveHourReset"),
            weeklyMinimum = o.optInt("weeklyMinimum"),
            proxy = proxyMap,
            firebaseConfigured = fb?.optBoolean("configured") ?: false,
            firebaseHasServiceAccount = fb?.optBoolean("hasServiceAccount") ?: false,
            firebaseServiceAccountEmail = fb?.optString("serviceAccountEmail").orEmpty(),
            firebaseProjectId = fbc?.optString("projectId").orEmpty(),
            firebaseAppId = fbc?.optString("appId").orEmpty(),
            firebaseDevAppId = fbc?.optString("devAppId")?.ifBlank { fbc.optString("dev_app_id") }.orEmpty(),
            firebaseApiKey = fbc?.optString("apiKey").orEmpty(),
            firebaseSenderId = fbc?.optString("messagingSenderId").orEmpty(),
            ntfyConfigured = ntfy?.optBoolean("configured") ?: false,
            ntfyUrl = ntfy?.optString("url").orEmpty(),
            ntfyTopic = ntfy?.optString("topic").orEmpty(),
            ntfyAuthKind = ntfy?.optString("authKind", "none").orEmpty(),
            ntfyHasToken = ntfy?.optBoolean("hasToken") ?: false,
            ntfyUsername = ntfy?.optString("username").orEmpty(),
            ntfyHasPassword = ntfy?.optBoolean("hasPassword") ?: false,
        )
    }

    fun JSONObject.optStringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key)

    fun JSONArray?.toObjectList(): List<JSONObject> {
        if (this == null) return emptyList()
        return List(length()) { i -> optJSONObject(i) }.filterNotNull()
    }

    fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { i -> optString(i) }.filter { it.isNotEmpty() }
    }
}
