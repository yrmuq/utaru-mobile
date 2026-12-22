package io.github.yrmuq.utaru.mobile.data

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
)

data class BotSummary(
    val id: String,
    val name: String,
    val alias: String = "",
    val avatar: Int = 0,
    val paused: Boolean = false,
    val approval: Boolean = false,
    val unread: Int = 0,
)

data class UsageWindow(
    val label: String,
    val remaining: Int,
    val resetAt: Long? = null,
)

data class UsageSnapshot(
    val windows: List<UsageWindow> = emptyList(),
    val unavailable: Boolean = false,
    val issue: String? = null,
    val detail: String? = null,
    val signedIn: Boolean? = null,
    val availableResets: Int? = null,
)

data class ReleaseItem(
    val provider: String,
    val current: String = "",
    val latest: String = "",
    val available: Boolean = false,
    val busy: Boolean = false,
    val updating: Boolean = false,
    val updatePercent: Int? = null,
)

data class StateSnapshot(
    val profiles: List<ProfileItem> = emptyList(),
    val projects: List<ProjectItem> = emptyList(),
    val projectLists: List<ProjectListItem> = emptyList(),
    val sessions: List<SessionItem> = emptyList(),
    val bots: List<BotSummary> = emptyList(),
    val releases: List<ReleaseItem> = emptyList(),
    val preferences: Map<String, Any?> = emptyMap(),
    val securityUnread: Int = 0,
    val raw: JSONObject = JSONObject(),
)

data class ChatFileRef(
    val name: String,
    val kind: String = "",
    val mime: String = "",
    val url: String = "",
    val range: String = "",
)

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

data class ApprovalQuestion(
    val id: String,
    val prompt: String,
    val options: List<String> = emptyList(),
)

data class ApprovalItem(
    val id: String,
    val title: String = "",
    val text: String = "",
    val tone: String = "",
    val options: List<ApprovalOption> = emptyList(),
    val questions: List<ApprovalQuestion> = emptyList(),
)

data class StepItem(
    val title: String,
    val status: String,
)

data class AgentItem(
    val id: String,
    val title: String,
    val role: String = "",
    val status: String = "idle",
)

data class SelectOption(
    val id: String,
    val label: String,
)

data class ChatSettings(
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
    val attachmentsImage: Boolean = true,
    val attachmentsText: Boolean = true,
    val attachmentsPdf: Boolean = true,
    val attachmentsAudio: Boolean = true,
    val attachmentsVideo: Boolean = true,
)

data class ChatPhase(
    val kind: String = "",
    val label: String = "",
    val startedAt: Long? = null,
)

data class ChatPacket(
    val full: Boolean,
    val items: List<ChatMessage>,
    val info: SessionItem? = null,
    val settings: ChatSettings? = null,
    val approvals: List<ApprovalItem> = emptyList(),
    val queued: List<QueueItem> = emptyList(),
    val queuePaused: Boolean = false,
    val scheduledPending: Int = 0,
    val scheduledMissed: Int = 0,
    val steps: List<StepItem> = emptyList(),
    val agents: List<AgentItem> = emptyList(),
    val phase: ChatPhase? = null,
    val taskElapsedMs: Long? = null,
    val turnId: String? = null,
)

data class AttachmentDraft(
    val name: String,
    val kind: String,
    val mime: String,
    val text: String? = null,
    val dataBase64: String? = null,
    val range: String? = null,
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
    val status: String,
    val mode: String? = null,
    val model: String? = null,
    val effort: String? = null,
    val labels: List<String> = emptyList(),
)

data class NotificationEvent(
    val event: String,
    val title: String,
    val body: String,
    val timestamp: Long,
    val profile: String = "",
    val project: String = "",
    val chat: String = "",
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
    val firebaseConfigured: Boolean = false,
    val firebaseProjectId: String = "",
    val firebaseAppId: String = "",
    val firebaseApiKey: String = "",
    val firebaseSenderId: String = "",
    val ntfyConfigured: Boolean = false,
    val ntfyUrl: String = "",
    val ntfyTopic: String = "",
    val ntfyAuthKind: String = "none",
    val ntfyToken: String = "",
    val ntfyUsername: String = "",
    val ntfyPassword: String = "",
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

    fun parseSession(o: JSONObject) = SessionItem(
        id = o.optString("id"),
        profile = o.optString("profile"),
        project = o.optStringOrNull("project"),
        chat = o.optStringOrNull("chat"),
        status = o.optString("status", "idle"),
        mode = o.optString("mode", "new"),
        view = o.optString("view", "utaru"),
        connecting = o.optBoolean("connecting"),
        writable = o.optBoolean("writable", true),
    )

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
                    ChatItem(
                        id = c.optString("id"),
                        profile = c.optString("profile"),
                        title = c.optString("title"),
                        updated = c.optLong("updated"),
                        archived = c.optBoolean("archived"),
                        unread = c.optBoolean("unread"),
                        subagent = c.optBoolean("subagent"),
                        parentChat = c.optStringOrNull("parentChat"),
                    )
                },
            )
        }
        val lists = o.optJSONArray("projectLists").toObjectList().map {
            ProjectListItem(it.optString("id"), it.optString("name"), it.optInt("position"))
        }
        val sessions = o.optJSONArray("sessions").toObjectList().map(::parseSession)
        val bots = o.optJSONArray("bots").toObjectList().map {
            BotSummary(
                id = it.optString("id"),
                name = it.optString("name"),
                alias = it.optString("alias"),
                avatar = it.optInt("avatar"),
                paused = it.optBoolean("paused") || it.optInt("paused") != 0,
                approval = it.optBoolean("approval"),
                unread = it.optInt("unread"),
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
                updatePercent = if (it.isNull("updatePercent")) null else it.optInt("updatePercent"),
            )
        }
        val prefsObj = o.optJSONObject("preferences")
        val prefs = LinkedHashMap<String, Any?>()
        if (prefsObj != null) {
            for (key in prefsObj.keys()) prefs[key] = prefsObj.opt(key)
        }
        return StateSnapshot(
            profiles = profiles,
            projects = projects,
            projectLists = lists,
            sessions = sessions,
            bots = bots,
            releases = releases,
            preferences = prefs,
            securityUnread = o.optInt("securityUnread"),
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
        issue = o.optStringOrNull("issue"),
        detail = o.optStringOrNull("detail"),
        signedIn = if (o.has("signedIn") && !o.isNull("signedIn")) o.optBoolean("signedIn") else null,
        availableResets = if (o.has("availableResets") && !o.isNull("availableResets")) o.optInt("availableResets") else null,
    )

    fun parseChatMessage(o: JSONObject): ChatMessage {
        val review = o.optJSONObject("autoReview")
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
            editTurn = o.optBoolean("editTurn"),
            autoReviewDecision = review?.optStringOrNull("decision"),
            autoReviewReason = review?.optStringOrNull("reason"),
            skills = o.optJSONArray("skills").toStringList(),
            files = o.optJSONArray("files").toObjectList().map {
                ChatFileRef(
                    name = it.optString("name"),
                    kind = it.optString("kind"),
                    mime = it.optString("mime"),
                    url = it.optString("url"),
                    range = it.optString("range"),
                )
            },
            raw = o,
        )
    }

    fun parseChatPacket(o: JSONObject): ChatPacket {
        val settingsObj = o.optJSONObject("settings")
        val settings = settingsObj?.let { s ->
            val att = s.optJSONObject("attachments")
            fun parseOptions(key: String): Pair<String, List<SelectOption>> {
                val field = s.optJSONObject(key) ?: return "" to emptyList()
                val cur = field.optString("current")
                val vals = field.optJSONArray("values").toObjectList().map {
                    SelectOption(it.optString("id", it.optString("value")), it.optString("label", it.optString("name", it.optString("id"))))
                }
                return cur to vals
            }
            val (modeCur, modeVals) = parseOptions("mode")
            val (modelCur, modelVals) = parseOptions("model")
            val (effortCur, effortVals) = parseOptions("effort")
            val (summaryCur, summaryVals) = parseOptions("summary")
            ChatSettings(
                modeCurrent = modeCur,
                modes = modeVals,
                modelCurrent = modelCur,
                models = modelVals,
                effortCurrent = effortCur,
                efforts = effortVals,
                summaryCurrent = summaryCur,
                summaries = summaryVals,
                commands = s.optJSONArray("commands").toStringList(),
                history = s.optBoolean("history"),
                canFork = s.optBoolean("canFork"),
                attachmentsImage = att?.optBoolean("image", true) ?: true,
                attachmentsText = att?.optBoolean("text", true) ?: true,
                attachmentsPdf = att?.optBoolean("pdf", true) ?: true,
                attachmentsAudio = att?.optBoolean("audio", true) ?: true,
                attachmentsVideo = att?.optBoolean("video", true) ?: true,
            )
        }
        val scheduled = o.optJSONObject("scheduled")
        val phaseObj = o.optJSONObject("phase")
        return ChatPacket(
            full = o.optBoolean("full"),
            items = o.optJSONArray("items").toObjectList().map(::parseChatMessage),
            info = o.optJSONObject("info")?.let(::parseSession),
            settings = settings,
            approvals = o.optJSONArray("approvals").toObjectList().map { a ->
                ApprovalItem(
                    id = a.optString("id"),
                    title = a.optString("title"),
                    text = a.optString("text"),
                    tone = a.optString("tone"),
                    options = a.optJSONArray("options").toObjectList().map {
                        ApprovalOption(it.optString("id"), it.optString("label", it.optString("name")), it.optString("kind"))
                    },
                    questions = a.optJSONArray("questions").toObjectList().map { q ->
                        ApprovalQuestion(
                            id = q.optString("id"),
                            prompt = q.optString("question", q.optString("prompt")),
                            options = q.optJSONArray("options").toStringList(),
                        )
                    },
                )
            },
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
            queuePaused = o.optBoolean("queuePaused"),
            scheduledPending = scheduled?.optInt("pending") ?: 0,
            scheduledMissed = scheduled?.optInt("missed") ?: 0,
            steps = o.optJSONArray("steps").toObjectList().map {
                StepItem(it.optString("title"), it.optString("status"))
            },
            agents = o.optJSONArray("agents").toObjectList().map {
                AgentItem(it.optString("id"), it.optString("title"), it.optString("role"), it.optString("status", "idle"))
            },
            phase = phaseObj?.let {
                ChatPhase(
                    kind = it.optString("kind"),
                    label = it.optString("label"),
                    startedAt = if (it.has("startedAt") && !it.isNull("startedAt")) it.optLong("startedAt") else null,
                )
            },
            taskElapsedMs = if (o.has("taskElapsedMs") && !o.isNull("taskElapsedMs")) o.optLong("taskElapsedMs") else null,
            turnId = o.optStringOrNull("turnId"),
        )
    }

    fun parseScheduleItems(o: JSONObject): List<ScheduleItem> =
        o.optJSONArray("items").toObjectList().map {
            ScheduleItem(
                id = it.optString("id"),
                text = it.optString("text"),
                runAt = it.optLong("runAt"),
                status = it.optString("status"),
                mode = it.optStringOrNull("mode"),
                model = it.optStringOrNull("model"),
                effort = it.optStringOrNull("effort"),
                labels = it.optJSONArray("labels").toStringList(),
            )
        }

    fun parseNotifications(o: JSONObject): AppNotificationSettings {
        val fb = o.optJSONObject("firebase")
        val fbc = fb?.optJSONObject("client")
        val ntfy = o.optJSONObject("ntfy")
        return AppNotificationSettings(
            enabled = o.optBoolean("enabled"),
            channel = o.optString("channel", "direct"),
            detailLevel = o.optString("detailLevel", "short"),
            language = o.optString("language", "en"),
            onlyWhenAway = o.optBoolean("onlyWhenAway"),
            weeklyReset = o.optBoolean("weeklyReset"),
            fiveHourReset = o.optBoolean("fiveHourReset"),
            weeklyMinimum = o.optInt("weeklyMinimum"),
            firebaseConfigured = fb?.optBoolean("configured") ?: false,
            firebaseProjectId = fbc?.optString("projectId").orEmpty(),
            firebaseAppId = fbc?.optString("appId").orEmpty(),
            firebaseApiKey = fbc?.optString("apiKey").orEmpty(),
            firebaseSenderId = fbc?.optString("messagingSenderId").orEmpty(),
            ntfyConfigured = ntfy?.optBoolean("configured") ?: false,
            ntfyUrl = ntfy?.optString("url").orEmpty(),
            ntfyTopic = ntfy?.optString("topic").orEmpty(),
            ntfyAuthKind = ntfy?.optString("authKind", "none").orEmpty(),
            ntfyToken = ntfy?.optString("token").orEmpty(),
            ntfyUsername = ntfy?.optString("username").orEmpty(),
            ntfyPassword = ntfy?.optString("password").orEmpty(),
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
