package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

data class ActiveChatScope(
    val profileId: String,
    val projectName: String,
    val chatId: String?,
    val sessionId: String? = null,
)

data class AppUiState(
    val servers: List<ServerProfile> = emptyList(),
    val activeServer: ServerProfile? = null,
    val authenticated: Boolean = false,
    val unlocked: Boolean = true,
    val setupRequired: Boolean = false,
    val setupCodeRequired: Boolean = false,
    val serverInfo: ServerInfo? = null,
    val state: StateSnapshot = StateSnapshot(),
    val usages: Map<String, UsageSnapshot> = emptyMap(),
    val activeChat: ActiveChatScope? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatInfo: SessionItem? = null,
    val chatSettings: ChatSettings? = null,
    val chatApprovals: List<ApprovalItem> = emptyList(),
    val chatQueued: List<QueueItem> = emptyList(),
    val chatQueuePaused: Boolean = false,
    val chatScheduledPending: Int = 0,
    val chatScheduledMissed: Int = 0,
    val chatSteps: List<StepItem> = emptyList(),
    val chatAgents: List<AgentItem> = emptyList(),
    val chatPhase: ChatPhase? = null,
    val chatElapsedMs: Long? = null,
    val chatTurnId: String? = null,
    val chatConnection: String = "idle",
    val eventsConnected: Boolean = false,
    val offlineMode: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val sharedDraftText: String? = null,
    val sharedDraftFiles: List<AttachmentDraft> = emptyList(),
    val language: String = "auto",
    val theme: String = "auto",
    val density: String = "full",
    val biometricLock: Boolean = false,
    val showAllChats: Boolean = false,
)

class UtaruRepository(
    private val context: Context,
    val store: ServerStore,
    val db: UtaruDatabase,
    val api: UtaruApi = UtaruApi(),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _ui = MutableStateFlow(
        AppUiState(
            servers = store.listServers(),
            activeServer = store.activeServer(),
            unlocked = !store.biometricLock,
            language = store.language,
            theme = store.theme,
            density = store.chatDensity,
            biometricLock = store.biometricLock,
            showAllChats = store.showAllChats,
        ),
    )
    val ui: StateFlow<AppUiState> = _ui.asStateFlow()

    @Volatile var i18n: I18n = I18n.load(context, store.language)
        private set

    private var eventsSocket: WebSocket? = null
    private var chatSocket: WebSocket? = null
    private var eventsReconnectJob: Job? = null
    private var chatReconnectJob: Job? = null
    private val refreshingToken = AtomicBoolean(false)
    private var pendingEvents = mutableListOf<String>()
    private var bufferingEvents = false
    private var chatViewing = true
    private var liveMessages = LinkedHashMap<String, ChatMessage>()

    fun bootstrap() {
        val server = store.activeServer() ?: return
        val token = store.loadToken(server.id)
        _ui.update { it.copy(servers = store.listServers(), activeServer = server, authenticated = !token.isNullOrBlank()) }
        scope.launch {
            db.dao().loadSnapshot(server.id)?.let { cached ->
                runCatching { JsonParsers.parseState(JSONObject(cached.json)) }.getOrNull()?.let { snap ->
                    _ui.update { it.copy(state = snap, offlineMode = true) }
                }
            }
            if (!token.isNullOrBlank()) {
                connectEvents()
                refreshAll()
            } else {
                checkAuthStatus(server.baseUrl)
            }
        }
    }

    fun currentToken(): String? {
        val server = _ui.value.activeServer ?: return null
        return store.loadToken(server.id)
    }

    fun currentBaseUrl(): String? = _ui.value.activeServer?.baseUrl

    fun setUnlocked(unlocked: Boolean) {
        _ui.update { it.copy(unlocked = unlocked) }
    }

    fun clearMessages() {
        _ui.update { it.copy(error = null, notice = null) }
    }

    fun setNotice(msg: String) {
        _ui.update { it.copy(notice = msg) }
    }

    fun setError(msg: String) {
        _ui.update { it.copy(error = msg) }
    }

    fun consumeSharedDraft() {
        _ui.update { it.copy(sharedDraftText = null, sharedDraftFiles = emptyList()) }
    }

    fun receiveSharedInput(text: String?, files: List<AttachmentDraft>) {
        _ui.update { it.copy(sharedDraftText = text, sharedDraftFiles = files) }
    }

    fun updateLanguage(pref: String) {
        store.language = pref
        i18n = I18n.load(context, pref)
        _ui.update { it.copy(language = pref) }
    }

    fun updateTheme(pref: String) {
        store.theme = pref
        _ui.update { it.copy(theme = pref) }
    }

    fun updateDensity(pref: String) {
        store.chatDensity = pref
        _ui.update { it.copy(density = pref) }
    }

    fun updateBiometricLock(enabled: Boolean) {
        store.biometricLock = enabled
        _ui.update { it.copy(biometricLock = enabled, unlocked = true) }
    }

    fun updateShowAllChats(enabled: Boolean) {
        store.showAllChats = enabled
        _ui.update { it.copy(showAllChats = enabled) }
        if (_ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok ->
                    api.post(base, "preferences", tok, JSONObject().put("showAllChats", enabled))
                }
                refreshState()
            }
        }
    }

    suspend fun checkAuthStatus(rawUrl: String): AuthStatus? = withContext(Dispatchers.IO) {
        _ui.update { it.copy(busy = true, error = null) }
        try {
            val origin = UtaruUrls.normalizeHttpsOrigin(rawUrl)
            val status = api.authStatus(origin)
            _ui.update {
                it.copy(
                    setupRequired = status.setupRequired,
                    setupCodeRequired = status.setupCodeRequired,
                    busy = false,
                )
            }
            status
        } catch (e: CancellationException) {
            _ui.update { it.copy(busy = false) }
            throw e
        } catch (e: Exception) {
            _ui.update { it.copy(busy = false, error = formatError(e)) }
            null
        }
    }

    suspend fun signInOrSetup(
        rawUrl: String,
        label: String,
        username: String,
        password: String,
        deviceName: String,
        setupMode: Boolean,
        setupCode: String? = null,
        totpCode: String? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        _ui.update { it.copy(busy = true, error = null) }
        try {
            val origin = UtaruUrls.normalizeHttpsOrigin(rawUrl)
            val fcmToken = NotificationHelper.cachedFcmToken(context)
            val grant = if (setupMode) {
                api.setup(origin, username, password, deviceName, setupCode, fcmToken)
            } else {
                api.login(origin, username, password, deviceName, totpCode, fcmToken)
            }
            val existing = store.listServers().firstOrNull { it.baseUrl == origin }
            val serverId = existing?.id ?: store.newServerId()
            val profile = ServerProfile(
                id = serverId,
                label = label.ifBlank { origin.removePrefix("https://") },
                baseUrl = origin,
                username = grant.username,
                deviceId = grant.deviceId,
                deviceName = grant.deviceName,
                expiresAt = grant.expiresAt,
                lastCursor = "",
            )
            store.upsertServer(profile)
            store.setActiveServer(serverId)
            store.saveToken(serverId, grant.token)
            _ui.update {
                it.copy(
                    servers = store.listServers(),
                    activeServer = profile,
                    authenticated = true,
                    unlocked = true,
                    setupRequired = false,
                    busy = false,
                    error = null,
                )
            }
            connectEvents()
            this@UtaruRepository.scope.launch {
                refreshAll()
                NotificationHelper.initFirebaseIfConfigured(context, this@UtaruRepository)
            }
            true
        } catch (e: CancellationException) {
            _ui.update { it.copy(busy = false) }
            throw e
        } catch (e: UtaruException) {
            _ui.update { it.copy(busy = false, error = if (e.code == "UTR-552") "UTR-552: ${e.message}" else formatError(e)) }
            false
        } catch (e: Exception) {
            _ui.update { it.copy(busy = false, error = formatError(e)) }
            false
        }
    }

    fun selectServer(serverId: String) {
        val target = store.listServers().firstOrNull { it.id == serverId } ?: return
        disconnectSockets()
        store.setActiveServer(serverId)
        val hasToken = !store.loadToken(serverId).isNullOrBlank()
        liveMessages.clear()
        _ui.update {
            it.copy(
                activeServer = target,
                authenticated = hasToken,
                state = StateSnapshot(),
                usages = emptyMap(),
                activeChat = null,
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                error = null,
            )
        }
        if (hasToken) {
            connectEvents()
            scope.launch { refreshAll() }
        }
    }

    fun removeServer(serverId: String) {
        if (_ui.value.activeServer?.id == serverId) disconnectSockets()
        scope.launch {
            db.clearServer(serverId)
            store.removeServer(serverId)
            val next = store.activeServer()
            _ui.update {
                it.copy(
                    servers = store.listServers(),
                    activeServer = next,
                    authenticated = next != null && !store.loadToken(next.id).isNullOrBlank(),
                    state = StateSnapshot(),
                    activeChat = null,
                    chatMessages = emptyList(),
                )
            }
            if (next != null && _ui.value.authenticated) {
                connectEvents()
                refreshAll()
            }
        }
    }

    fun logout(remoteRevoke: Boolean = true) {
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id)
        disconnectSockets()
        scope.launch {
            if (remoteRevoke && !token.isNullOrBlank()) {
                runCatching { api.logout(server.baseUrl, token) }
            }
            wipeServerCredentials(server.id)
        }
    }

    private suspend fun wipeServerCredentials(serverId: String) {
        disconnectSockets()
        store.clearToken(serverId)
        db.clearServer(serverId)
        store.updateCursor(serverId, "")
        liveMessages.clear()
        _ui.update {
            it.copy(
                authenticated = false,
                servers = store.listServers(),
                activeServer = store.activeServer(),
                state = StateSnapshot(),
                usages = emptyMap(),
                activeChat = null,
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                chatApprovals = emptyList(),
                chatQueued = emptyList(),
                eventsConnected = false,
            )
        }
    }

    suspend fun rotateToken(): Boolean = withContext(Dispatchers.IO) {
        if (!refreshingToken.compareAndSet(false, true)) return@withContext false
        try {
            val server = _ui.value.activeServer ?: return@withContext false
            val token = store.loadToken(server.id) ?: return@withContext false
            val grant = api.refreshToken(server.baseUrl, token)
            store.saveToken(server.id, grant.token)
            val updated = server.copy(expiresAt = grant.expiresAt, username = grant.username)
            store.upsertServer(updated)
            _ui.update { it.copy(activeServer = updated, servers = store.listServers(), notice = i18n(2054)) }
            true
        } catch (e: UtaruException) {
            if (e.status == 401 && e.code == "UTR-006") {
                _ui.value.activeServer?.let { wipeServerCredentials(it.id) }
            }
            _ui.update { it.copy(error = formatError(e)) }
            false
        } finally {
            refreshingToken.set(false)
        }
    }

    suspend fun <T> runAuthed(block: (baseUrl: String, token: String) -> T): T? = withContext(Dispatchers.IO) {
        val server = _ui.value.activeServer ?: return@withContext null
        val token = store.loadToken(server.id) ?: return@withContext null
        try {
            block(server.baseUrl, token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: UtaruException) {
            if (e.status == 401 && e.code == "UTR-006") {
                wipeServerCredentials(server.id)
                _ui.update { it.copy(error = "UTM-005 · ${e.message}") }
            } else {
                _ui.update { it.copy(error = formatError(e)) }
            }
            null
        } catch (e: Exception) {
            _ui.update { it.copy(error = formatError(e)) }
            null
        }
    }

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        val server = _ui.value.activeServer ?: return@withContext
        val info = runAuthed { base, tok -> api.info(base, tok) }
        if (info != null) _ui.update { it.copy(serverInfo = info, offlineMode = false) }
        val snap = refreshState()
        if (snap != null) {
            snap.profiles.forEach { profile ->
                launch { refreshUsage(profile.id, force = false) }
            }
            runCatching { NotificationHelper.initFirebaseIfConfigured(context, this@UtaruRepository) }
        }
        // Automatically rotate token when fewer than 30 days remain.
        val exp = _ui.value.activeServer?.expiresAt ?: 0L
        if (exp > 0L && exp - System.currentTimeMillis() < 30L * 24 * 60 * 60 * 1000) {
            launch { rotateToken() }
        }
    }

    suspend fun refreshState(): StateSnapshot? = withContext(Dispatchers.IO) {
        val server = _ui.value.activeServer ?: return@withContext null
        val snap = runAuthed { base, tok -> api.state(base, tok) } ?: return@withContext null
        _ui.update { it.copy(state = snap, offlineMode = false) }
        db.dao().saveSnapshot(CachedSnapshotEntity(server.id, snap.raw.toString(), System.currentTimeMillis()))
        snap
    }

    suspend fun refreshUsage(profileId: String, force: Boolean = true) = withContext(Dispatchers.IO) {
        val u = runAuthed { base, tok -> api.usage(base, tok, profileId, force) } ?: return@withContext
        _ui.update { it.copy(usages = it.usages + (profileId to u)) }
    }

    fun openChat(profileId: String, projectName: String, chatId: String?) {
        chatReconnectJob?.cancel()
        chatSocket?.close(1000, "Switching chat")
        chatSocket = null
        liveMessages.clear()
        val scopeKey = "$profileId/$projectName/${chatId ?: "new"}"
        _ui.update {
            it.copy(
                activeChat = ActiveChatScope(profileId, projectName, chatId),
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                chatApprovals = emptyList(),
                chatQueued = emptyList(),
                chatSteps = emptyList(),
                chatAgents = emptyList(),
                chatPhase = null,
                chatElapsedMs = null,
                chatConnection = "connecting",
            )
        }
        scope.launch {
            val server = _ui.value.activeServer ?: return@launch
            if (chatId != null) {
                val cached = db.dao().loadMessages(server.id, profileId, projectName, chatId)
                if (cached.isNotEmpty()) {
                    val items = cached.map {
                        ChatMessage(it.messageId, it.role, it.text, sentAt = it.sentAt, durationMs = it.durationMs)
                    }
                    items.forEach { liveMessages[it.id] = it }
                    _ui.update { it.copy(chatMessages = items) }
                }
            }
            val session = runAuthed { base, tok -> api.startSession(base, tok, profileId, projectName, chatId) }
                ?: run {
                    _ui.update { it.copy(chatConnection = "offline") }
                    return@launch
                }
            val activeScope = ActiveChatScope(profileId, projectName, session.chat ?: chatId, session.id)
            _ui.update { it.copy(activeChat = activeScope, chatInfo = session) }
            connectChatSocket(session.id)
            refreshState()
        }
        // Touch draft key lookup lazily from UI
        @Suppress("UNUSED_VARIABLE")
        val ignored = scopeKey
    }

    fun closeChat() {
        chatReconnectJob?.cancel()
        chatSocket?.close(1000, "Closed")
        chatSocket = null
        liveMessages.clear()
        _ui.update {
            it.copy(
                activeChat = null,
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                chatApprovals = emptyList(),
                chatQueued = emptyList(),
                chatSteps = emptyList(),
                chatAgents = emptyList(),
                chatPhase = null,
                chatConnection = "idle",
            )
        }
    }

    fun setChatViewing(viewing: Boolean) {
        chatViewing = viewing
        chatSocket?.send(JSONObject().put("viewing", viewing).toString())
    }

    fun syncChat() {
        chatSocket?.send(JSONObject().put("sync", true).toString())
    }

    suspend fun loadDraft(profileId: String, projectName: String, chatId: String?): String = withContext(Dispatchers.IO) {
        val serverId = _ui.value.activeServer?.id ?: return@withContext ""
        db.dao().loadDraft(serverId, "$profileId/$projectName/${chatId ?: "new"}").orEmpty()
    }

    fun saveDraft(profileId: String, projectName: String, chatId: String?, text: String) {
        val serverId = _ui.value.activeServer?.id ?: return
        val key = "$profileId/$projectName/${chatId ?: "new"}"
        scope.launch {
            if (text.isEmpty()) db.dao().deleteDraft(serverId, key)
            else db.dao().saveDraft(DraftEntity(serverId, key, text, System.currentTimeMillis()))
        }
    }

    suspend fun sendPrompt(text: String, files: List<AttachmentDraft>, skills: List<String>, queue: Boolean = false): Boolean {
        val sessionId = _ui.value.activeChat?.sessionId ?: return false
        val ok = runAuthed { base, tok ->
            api.sendPrompt(base, tok, sessionId, text, files, skills, queue)
            true
        } ?: false
        if (ok) _ui.value.activeChat?.let { saveDraft(it.profileId, it.projectName, it.chatId, "") }
        return ok
    }

    suspend fun chatCommand(action: String, extra: JSONObject = JSONObject()): JSONObject? {
        val sessionId = _ui.value.activeChat?.sessionId ?: return null
        val payload = JSONObject(extra.toString()).put("id", sessionId)
        return runAuthed { base, tok -> api.chatAction(base, tok, action, payload) }
    }

    suspend fun stopActiveSession() {
        val sessionId = _ui.value.activeChat?.sessionId ?: return
        runAuthed { base, tok -> api.stopSession(base, tok, sessionId) }
        closeChat()
        refreshState()
    }

    suspend fun downloadFileToCache(url: String, fileName: String): File? = withContext(Dispatchers.IO) {
        val server = _ui.value.activeServer ?: return@withContext null
        val token = store.loadToken(server.id)
        try {
            val (bytes, _) = api.downloadBytes(url, token, server.baseUrl)
            val dir = File(context.cacheDir, "downloads").apply { mkdirs() }
            val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file" }
            val file = File(dir, safe)
            file.writeBytes(bytes)
            file
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _ui.update { it.copy(error = formatError(e)) }
            null
        }
    }

    private fun connectEvents() {
        eventsReconnectJob?.cancel()
        eventsSocket?.close(1000, "Reconnect")
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id) ?: return
        bufferingEvents = true
        pendingEvents.clear()
        eventsSocket = api.openEventsSocket(
            server.baseUrl,
            token,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _ui.update { it.copy(eventsConnected = true, offlineMode = false) }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleEventsPacket(server.id, text)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    _ui.update { it.copy(eventsConnected = false) }
                    if (code == 4001) {
                        scope.launch { wipeServerCredentials(server.id) }
                    } else {
                        scheduleEventsReconnect()
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _ui.update { it.copy(eventsConnected = false) }
                    if (response?.code == 401) {
                        scope.launch { wipeServerCredentials(server.id) }
                    } else {
                        scheduleEventsReconnect()
                    }
                }
            },
        )
    }

    private fun handleEventsPacket(serverId: String, raw: String) {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (o.optString("type")) {
            "ready" -> {
                val cursor = o.optString("cursor")
                val saved = _ui.value.activeServer?.lastCursor.orEmpty()
                scope.launch {
                    if (saved.isNotEmpty()) {
                        val delta = runAuthed { base, tok -> api.changes(base, tok, saved) }
                        if (delta == null || delta.reset || delta.domains.isNotEmpty()) {
                            refreshState()
                            if (delta?.domains?.contains("usage") == true) {
                                _ui.value.state.profiles.forEach { launch { refreshUsage(it.id, false) } }
                            }
                        }
                    } else {
                        refreshState()
                    }
                    store.updateCursor(serverId, cursor)
                    _ui.update { it.copy(activeServer = store.activeServer()) }
                    val replay = synchronized(pendingEvents) {
                        bufferingEvents = false
                        pendingEvents.toList().also { pendingEvents.clear() }
                    }
                    if (replay.isNotEmpty()) applyDomainChanges(replay)
                }
            }
            "changed" -> {
                val domains = o.optJSONArray("domains")?.let { arr -> List(arr.length()) { arr.optString(it) } }.orEmpty()
                val cursor = o.optString("cursor")
                if (bufferingEvents) {
                    synchronized(pendingEvents) { pendingEvents.addAll(domains) }
                } else {
                    scope.launch {
                        applyDomainChanges(domains)
                        if (cursor.isNotEmpty()) {
                            store.updateCursor(serverId, cursor)
                            _ui.update { it.copy(activeServer = store.activeServer()) }
                        }
                    }
                }
            }
            "notification" -> {
                val title = o.optString("title")
                val body = o.optString("body")
                if (title.isNotBlank() || body.isNotBlank()) {
                    NotificationHelper.showAlert(
                        context,
                        title.ifBlank { "Utaru" },
                        body,
                        o.optString("project"),
                        o.optString("chat"),
                        o.optString("profile"),
                    )
                }
            }
        }
    }

    private suspend fun applyDomainChanges(domains: List<String>) {
        val set = domains.toSet()
        if (set.any { it in setOf("state", "projects", "project-lists", "profiles", "chats", "bots", "preferences", "security", "policy", "auth") }) {
            refreshState()
        }
        if ("usage" in set) {
            _ui.value.state.profiles.forEach { refreshUsage(it.id, false) }
        }
    }

    private fun scheduleEventsReconnect() {
        eventsReconnectJob?.cancel()
        eventsReconnectJob = scope.launch {
            delay(4_000)
            if (_ui.value.authenticated) connectEvents()
        }
    }

    private fun connectChatSocket(sessionId: String) {
        chatReconnectJob?.cancel()
        chatSocket?.close(1000, "Reconnect")
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id) ?: return
        chatSocket = api.openChatSocket(
            server.baseUrl,
            token,
            sessionId,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _ui.update { it.copy(chatConnection = "open") }
                    webSocket.send(JSONObject().put("viewing", chatViewing).toString())
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                    when (o.optString("type")) {
                        "web-chat" -> applyChatPacket(JsonParsers.parseChatPacket(o))
                        "web-chat-closed" -> {
                            _ui.update { it.copy(chatConnection = "closed") }
                            scope.launch { refreshState() }
                        }
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (code == 4001) {
                        scope.launch { wipeServerCredentials(server.id) }
                    } else if (_ui.value.activeChat?.sessionId == sessionId && code != 1000) {
                        _ui.update { it.copy(chatConnection = "reconnecting") }
                        scheduleChatReconnect(sessionId)
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (_ui.value.activeChat?.sessionId == sessionId) {
                        _ui.update { it.copy(chatConnection = "reconnecting") }
                        scheduleChatReconnect(sessionId)
                    }
                }
            },
        )
    }

    private fun applyChatPacket(packet: ChatPacket) {
        if (packet.full) {
            liveMessages.clear()
            packet.items.forEach { liveMessages[it.id] = it }
        } else {
            packet.items.forEach { liveMessages[it.id] = it }
        }
        val list = liveMessages.values.toList()
        _ui.update { state ->
            state.copy(
                chatMessages = list,
                chatInfo = packet.info ?: state.chatInfo,
                chatSettings = packet.settings ?: state.chatSettings,
                chatApprovals = if (packet.full || packet.approvals.isNotEmpty() || packet.info != null) packet.approvals else state.chatApprovals,
                chatQueued = if (packet.full || packet.queued.isNotEmpty() || packet.info != null) packet.queued else state.chatQueued,
                chatQueuePaused = packet.queuePaused,
                chatScheduledPending = packet.scheduledPending,
                chatScheduledMissed = packet.scheduledMissed,
                chatSteps = if (packet.full || packet.steps.isNotEmpty() || packet.info != null) packet.steps else state.chatSteps,
                chatAgents = if (packet.full || packet.agents.isNotEmpty() || packet.info != null) packet.agents else state.chatAgents,
                chatPhase = packet.phase,
                chatElapsedMs = packet.taskElapsedMs ?: state.chatElapsedMs,
                chatTurnId = packet.turnId ?: state.chatTurnId,
            )
        }
        val server = _ui.value.activeServer
        val active = _ui.value.activeChat
        val chatId = packet.info?.chat ?: active?.chatId
        if (server != null && active != null && chatId != null && packet.info?.connecting != true && list.isNotEmpty()) {
            scope.launch {
                val entities = list.mapIndexed { idx, m ->
                    CachedMessageEntity(server.id, active.profileId, active.projectName, chatId, m.id, idx, m.role, m.text, m.sentAt, m.durationMs)
                }
                db.dao().clearChatMessages(server.id, active.profileId, active.projectName, chatId)
                db.dao().saveMessages(entities)
            }
        }
    }

    private fun scheduleChatReconnect(sessionId: String) {
        chatReconnectJob?.cancel()
        chatReconnectJob = scope.launch {
            delay(3_000)
            if (_ui.value.activeChat?.sessionId == sessionId && _ui.value.authenticated) {
                connectChatSocket(sessionId)
            }
        }
    }

    private fun disconnectSockets() {
        eventsReconnectJob?.cancel()
        chatReconnectJob?.cancel()
        eventsSocket?.close(1000, "Disconnect")
        chatSocket?.close(1000, "Disconnect")
        eventsSocket = null
        chatSocket = null
    }

    private fun formatError(e: Exception): String = when (e) {
        is UtaruException -> {
            val req = e.requestId?.let { " [$it]" }.orEmpty()
            "${e.code} · ${e.message}$req"
        }
        is IOException -> "UTM-004 · ${e.message ?: "Network request failed"}"
        is JSONException -> "UTM-003 · ${e.message ?: "Invalid server response"}"
        else -> "UTM-099 · ${e.javaClass.simpleName}: ${e.message ?: "Unexpected error"}"
    }
}
