package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import io.github.yrmuq.utaru.mobile.ui.DevMetrics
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
    val isDemo: Boolean = false,
)

data class SplitChatState(
    val scope: ActiveChatScope? = null,
    val messages: List<ChatMessage> = emptyList(),
    val info: SessionItem? = null,
    val settings: ChatSettings? = null,
    val approvals: List<ApprovalItem> = emptyList(),
    val steps: List<StepItem> = emptyList(),
    val phase: ChatPhase? = null,
    val connection: String = "idle",
)

data class AppUiState(
    val servers: List<ServerProfile> = emptyList(),
    val activeServer: ServerProfile? = null,
    val authenticated: Boolean = false,
    val addingServer: Boolean = false,
    val unlocked: Boolean = true,
    val setupRequired: Boolean = false,
    val setupCodeRequired: Boolean = false,
    val serverInfo: ServerInfo? = null,
    val state: StateSnapshot = StateSnapshot(),
    val appearance: AppearanceSnapshot = AppearanceSnapshot(),
    val voiceConfig: VoiceConfig = VoiceConfig(),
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
    val chatPhase: ChatPhase? = null,
    val chatElapsedMs: Long? = null,
    val chatTurnId: String? = null,
    val chatConnection: String = "idle",
    val split: SplitChatState = SplitChatState(),
    val eventsConnected: Boolean = false,
    val offlineMode: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val sharedDraftText: String? = null,
    val sharedDraftFiles: List<AttachmentDraft> = emptyList(),
    val language: String = "auto",
    val theme: String = "dark",
    val syncDeviceTheme: Boolean = false,
    val materialYou: Boolean = false,
    val chatFont: String = "JetBrains Mono",
    val chatFontSize: Int = 15,
    val density: String = "compact",
    val botLayout: String = "horizontal",
    val biometricLock: Boolean = false,
    val showAllChats: Boolean = false,
    val devMetrics: DevMetrics = DevMetrics.Defaults,
    val devModeUnlocked: Boolean = false,
    val showAccountSideAccent: Boolean = true,
    val pendingOpenChatSignal: Int = 0,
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
            theme = if (store.syncDeviceTheme || store.theme.equals("auto", ignoreCase = true)) "auto" else store.theme,
            syncDeviceTheme = store.syncDeviceTheme || store.theme.equals("auto", ignoreCase = true),
            materialYou = store.materialYou,
            chatFont = store.chatFont,
            chatFontSize = store.chatFontSize,
            density = store.chatDensity,
            botLayout = store.botLayout,
            biometricLock = store.biometricLock,
            showAllChats = store.showAllChats,
            devMetrics = DevMetrics.fromStorageJson(store.devMetricsJson),
            devModeUnlocked = store.devModeUnlocked,
            showAccountSideAccent = store.showAccountSideAccent,
            appearance = store.cachedAppearanceJson?.let { raw ->
                runCatching { JsonParsers.parseAppearance(JSONObject(raw), store.activeServer()?.baseUrl) }.getOrNull()
            } ?: AppearanceSnapshot(),
        ),
    )
    val ui: StateFlow<AppUiState> = _ui.asStateFlow()

    @Volatile var i18n: I18n = I18n.load(context, store.language)
        private set

    private var eventsSocket: WebSocket? = null
    private var chatSocket: WebSocket? = null
    private var splitSocket: WebSocket? = null
    private var eventsReconnectJob: Job? = null
    private var chatReconnectJob: Job? = null
    private var splitReconnectJob: Job? = null
    private var openChatJob: Job? = null
    private var openSplitJob: Job? = null
    private var demoTimerJob: Job? = null
    private val refreshingToken = AtomicBoolean(false)
    private val eventsLock = Any()
    private val messagesLock = Any()
    private val splitMessagesLock = Any()
    private val pendingEvents = mutableListOf<String>()
    private var bufferingEvents = false
    private var chatViewing = false
    private var splitChatViewing = false
    private val liveMessages = LinkedHashMap<String, ChatMessage>()
    private val splitLiveMessages = LinkedHashMap<String, ChatMessage>()
    private data class CachedRunningChat(
        val taskStartWallMs: Long,
        val phase: ChatPhase? = null,
    )

    private val draftCursorsLock = Any()
    private val draftCursors = mutableMapOf<String, Pair<Int, Int>>()
    private val chatCacheLock = Any()
    private val chatSettingsCache = mutableMapOf<String, ChatSettings>()
    private val runningChatCache = mutableMapOf<String, CachedRunningChat>()
    private val chatMessagesCache = object : LinkedHashMap<String, List<ChatMessage>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<ChatMessage>>?): Boolean = size > 25
    }

    private fun isRunningSessionStatus(status: String?): Boolean =
        status == "working" || status == "waiting" || status == "busy"

    private fun chatCacheKey(serverId: String, profileId: String, projectName: String, chatId: String?): String =
        "$serverId|$profileId/$projectName/${chatId ?: "new"}"

    private fun profileSettingsCacheKey(serverId: String, profileId: String): String =
        "$serverId|profile:$profileId"

    private fun rememberChatSettings(
        serverId: String,
        profileId: String,
        projectName: String,
        chatId: String?,
        settings: ChatSettings,
    ) {
        if (settings.models.isEmpty() && settings.modes.isEmpty()) return
        val chatKey = chatCacheKey(serverId, profileId, projectName, chatId)
        val profileKey = profileSettingsCacheKey(serverId, profileId)
        synchronized(chatCacheLock) {
            if (chatId != null) chatSettingsCache[chatKey] = settings
            chatSettingsCache[profileKey] = settings
        }
        val serialized = JsonParsers.serializeChatSettings(settings).toString()
        val now = System.currentTimeMillis()
        scope.launch {
            if (chatId != null) {
                db.dao().saveDraft(DraftEntity(serverId, "__settings__|$chatKey", serialized, now))
            }
            db.dao().saveDraft(DraftEntity(serverId, "__settings__|$profileKey", serialized, now))
        }
    }

    private suspend fun loadPersistedChatSettings(
        serverId: String,
        profileId: String,
        projectName: String,
        chatId: String?,
    ): ChatSettings? {
        val chatKey = chatCacheKey(serverId, profileId, projectName, chatId)
        val profileKey = profileSettingsCacheKey(serverId, profileId)
        val raw = (if (chatId != null) db.dao().loadDraft(serverId, "__settings__|$chatKey") else null)
            ?: db.dao().loadDraft(serverId, "__settings__|$profileKey")
            ?: return null
        val parsed = runCatching { JsonParsers.parseChatSettings(JSONObject(raw)) }.getOrNull() ?: return null
        synchronized(chatCacheLock) {
            if (chatId != null) chatSettingsCache.putIfAbsent(chatKey, parsed)
            chatSettingsCache.putIfAbsent(profileKey, parsed)
        }
        return parsed
    }

    companion object {
        @Volatile
        var appEventsActive: Boolean = false
            internal set
    }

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

    fun enterAddServerMode() {
        _ui.update { it.copy(addingServer = true, error = null) }
    }

    fun cancelAddServerMode() {
        _ui.update { it.copy(addingServer = false, error = null) }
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

    fun updateTheme(pref: String, syncServer: Boolean = true) {
        val isAuto = pref.equals("auto", ignoreCase = true)
        store.theme = if (isAuto) "auto" else pref
        store.syncDeviceTheme = isAuto
        _ui.update { it.copy(theme = store.theme, syncDeviceTheme = isAuto) }
        if (!isAuto && syncServer && _ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("chatTheme", pref)) }
            }
        }
    }

    fun updateSyncDeviceTheme(enabled: Boolean) {
        store.syncDeviceTheme = enabled
        if (enabled) {
            store.theme = "auto"
            _ui.update { it.copy(syncDeviceTheme = true, theme = "auto") }
        } else {
            val fallback = if (store.theme.equals("auto", ignoreCase = true)) "dark" else store.theme
            store.theme = fallback
            _ui.update { it.copy(syncDeviceTheme = false, theme = fallback) }
        }
    }

    fun updateMaterialYou(enabled: Boolean) {
        store.materialYou = enabled
        _ui.update { it.copy(materialYou = enabled) }
    }

    fun updateChatFont(font: String) {
        store.chatFont = font
        _ui.update { it.copy(chatFont = font) }
    }

    fun updateChatFontSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(10, 26)
        store.chatFontSize = clamped
        val nextMetrics = _ui.value.devMetrics.withValue("chatBodyText", clamped)
        store.devMetricsJson = nextMetrics.toStorageJson()
        _ui.update { it.copy(chatFontSize = clamped, devMetrics = nextMetrics) }
    }

    fun updateDevMetric(key: String, value: Int) {
        val next = _ui.value.devMetrics.withValue(key, value)
        store.devMetricsJson = next.toStorageJson()
        if (key == "chatBodyText") {
            store.chatFontSize = next.chatBodyText
            _ui.update { it.copy(devMetrics = next, chatFontSize = next.chatBodyText) }
        } else {
            _ui.update { it.copy(devMetrics = next) }
        }
    }

    fun resetDevMetrics() {
        store.devMetricsJson = null
        store.chatFontSize = DevMetrics.Defaults.chatBodyText
        store.showAccountSideAccent = true
        _ui.update {
            it.copy(
                devMetrics = DevMetrics.Defaults,
                chatFontSize = DevMetrics.Defaults.chatBodyText,
                showAccountSideAccent = true,
            )
        }
    }

    fun setShowAccountSideAccent(enabled: Boolean) {
        store.showAccountSideAccent = enabled
        _ui.update { it.copy(showAccountSideAccent = enabled) }
    }

    fun setDevModeUnlocked(unlocked: Boolean) {
        store.devModeUnlocked = unlocked
        _ui.update { it.copy(devModeUnlocked = unlocked) }
    }

    fun updateDensity(pref: String, syncServer: Boolean = true) {
        store.chatDensity = pref
        _ui.update { it.copy(density = pref) }
        if (syncServer && _ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("chatDensity", pref)) }
            }
        }
    }

    fun updateBotLayout(layout: String) {
        store.botLayout = layout
        _ui.update { it.copy(botLayout = layout) }
        if (_ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("botLayout", layout)) }
            }
        }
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

    fun onAppResume() {
        if (!_ui.value.authenticated) return
        scope.launch {
            if (!_ui.value.eventsConnected) connectEvents()
            refreshState()
            _ui.value.state.profiles.forEach { launch { refreshUsage(it.id, force = false) } }
            val active = _ui.value.activeChat
            if (chatViewing && active != null && !active.isDemo && active.sessionId != null) {
                syncChat()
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
                    addingServer = false,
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
        synchronized(messagesLock) { liveMessages.clear() }
        synchronized(splitMessagesLock) { splitLiveMessages.clear() }
        synchronized(draftCursorsLock) { draftCursors.clear() }
        synchronized(chatCacheLock) {
            chatSettingsCache.clear()
            chatMessagesCache.clear()
            runningChatCache.clear()
        }
        _ui.update {
            it.copy(
                activeServer = target,
                authenticated = hasToken,
                addingServer = false,
                state = StateSnapshot(),
                usages = emptyMap(),
                activeChat = null,
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                split = SplitChatState(),
                error = null,
            )
        }
        if (hasToken) {
            connectEvents()
            scope.launch {
                refreshAll()
                NotificationHelper.initFirebaseIfConfigured(context, this@UtaruRepository)
            }
        }
    }

    fun removeServer(serverId: String) {
        if (_ui.value.activeServer?.id == serverId) disconnectSockets()
        scope.launch {
            db.clearServer(serverId)
            store.removeServer(serverId)
            val next = store.activeServer()
            val nextAuthed = next != null && !store.loadToken(next.id).isNullOrBlank()
            _ui.update {
                it.copy(
                    servers = store.listServers(),
                    activeServer = next,
                    authenticated = nextAuthed,
                    addingServer = false,
                    state = StateSnapshot(),
                    activeChat = null,
                    chatMessages = emptyList(),
                    split = SplitChatState(),
                )
            }
            if (next != null && nextAuthed) {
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
        synchronized(messagesLock) { liveMessages.clear() }
        synchronized(splitMessagesLock) { splitLiveMessages.clear() }
        synchronized(draftCursorsLock) { draftCursors.clear() }
        synchronized(chatCacheLock) {
            chatSettingsCache.clear()
            chatMessagesCache.clear()
            runningChatCache.clear()
        }
        _ui.update {
            it.copy(
                authenticated = false,
                addingServer = false,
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
                split = SplitChatState(),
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
        val info = runAuthed { base, tok -> api.info(base, tok) }
        if (info != null) _ui.update { it.copy(serverInfo = info, offlineMode = false) }
        val snap = refreshState()
        launch { refreshAppearance(refresh = false) }
        launch { refreshVoiceConfig() }
        if (snap != null) {
            snap.profiles.forEach { profile ->
                launch { refreshUsage(profile.id, force = false) }
            }
            runCatching { NotificationHelper.initFirebaseIfConfigured(context, this@UtaruRepository) }
        }
        val exp = _ui.value.activeServer?.expiresAt ?: 0L
        if (exp > 0L && exp - System.currentTimeMillis() < 30L * 24 * 60 * 60 * 1000) {
            launch { rotateToken() }
        }
    }

    suspend fun refreshAppearance(refresh: Boolean = false) = withContext(Dispatchers.IO) {
        val baseUrl = currentBaseUrl()
        val raw = runAuthed { base, tok -> api.appearanceRaw(base, tok, refresh) } ?: return@withContext
        store.cachedAppearanceJson = raw.toString()
        val parsed = JsonParsers.parseAppearance(raw, baseUrl)
        _ui.update { it.copy(appearance = parsed) }
    }

    suspend fun refreshVoiceConfig() = withContext(Dispatchers.IO) {
        val cfg = runAuthed { base, tok -> api.voiceConfig(base, tok) } ?: return@withContext
        _ui.update { it.copy(voiceConfig = cfg) }
    }

    suspend fun refreshState(): StateSnapshot? = withContext(Dispatchers.IO) {
        val server = _ui.value.activeServer ?: return@withContext null
        val snap = runAuthed { base, tok -> api.state(base, tok) } ?: return@withContext null
        val serverShowAll = snap.preferences["showAllChats"] as? Boolean
        val serverDensity = (snap.preferences["chatDensity"] as? String)?.takeIf { it in setOf("full", "compact", "minimal") }
        val serverTheme = (snap.preferences["chatTheme"] as? String)?.takeIf { it.isNotBlank() }
        val serverBotLayout = (snap.preferences["botLayout"] as? String)?.takeIf { it in setOf("horizontal", "vertical") }

        val followDeviceTheme = store.syncDeviceTheme || store.theme.equals("auto", ignoreCase = true)
        if (serverShowAll != null) store.showAllChats = serverShowAll
        if (serverDensity != null) store.chatDensity = serverDensity
        if (!followDeviceTheme && serverTheme != null && !serverTheme.equals("auto", ignoreCase = true)) {
            store.theme = serverTheme
        }
        if (serverBotLayout != null) store.botLayout = serverBotLayout

        val activeBusyKeys = snap.sessions
            .filter { isRunningSessionStatus(it.status) && !it.project.isNullOrBlank() && !it.chat.isNullOrBlank() }
            .map { chatCacheKey(server.id, it.profile, it.project!!, it.chat) }
            .toSet()
        synchronized(chatCacheLock) {
            val serverPrefix = "${server.id}|"
            val iter = runningChatCache.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                if (entry.key.startsWith(serverPrefix) && entry.key !in activeBusyKeys) {
                    iter.remove()
                }
            }
        }

        _ui.update {
            it.copy(
                state = snap,
                offlineMode = false,
                showAllChats = serverShowAll ?: it.showAllChats,
                density = serverDensity ?: it.density,
                theme = if (followDeviceTheme) "auto" else (serverTheme ?: it.theme),
                syncDeviceTheme = followDeviceTheme,
                botLayout = serverBotLayout ?: it.botLayout,
            )
        }
        db.dao().saveSnapshot(CachedSnapshotEntity(server.id, snap.raw.toString(), System.currentTimeMillis()))
        snap
    }

    suspend fun refreshUsage(profileId: String, force: Boolean = true) = withContext(Dispatchers.IO) {
        val u = runAuthed { base, tok -> api.usage(base, tok, profileId, force) } ?: return@withContext
        _ui.update { it.copy(usages = it.usages + (profileId to u)) }
    }

    fun openChat(profileId: String, projectName: String, chatId: String?, fromNotification: Boolean = false) {
        openChatJob?.cancel()
        demoTimerJob?.cancel()
        chatReconnectJob?.cancel()
        chatSocket?.close(1000, "Switching chat")
        chatSocket = null
        val serverId = _ui.value.activeServer?.id
        val liveBusySession = if (chatId != null) {
            _ui.value.state.sessions.firstOrNull {
                it.profile == profileId && it.project == projectName && it.chat == chatId && isRunningSessionStatus(it.status)
            }
        } else null
        val initialRunning = if (serverId != null && chatId != null) {
            val chatKey = chatCacheKey(serverId, profileId, projectName, chatId)
            synchronized(chatCacheLock) {
                if (liveBusySession != null) {
                    runningChatCache[chatKey]
                } else {
                    runningChatCache.remove(chatKey)
                    null
                }
            }
        } else null
        val initialElapsedMs = if (liveBusySession != null && initialRunning != null) {
            (System.currentTimeMillis() - initialRunning.taskStartWallMs).coerceAtLeast(0L)
        } else null
        val initialSettings = if (serverId != null) {
            val chatKey = chatCacheKey(serverId, profileId, projectName, chatId)
            val profileKey = profileSettingsCacheKey(serverId, profileId)
            synchronized(chatCacheLock) {
                (if (chatId != null) chatSettingsCache[chatKey] else null) ?: chatSettingsCache[profileKey]
            }
        } else null
        val initialMessages = if (serverId != null && chatId != null) {
            val chatKey = chatCacheKey(serverId, profileId, projectName, chatId)
            synchronized(chatCacheLock) { chatMessagesCache[chatKey].orEmpty() }
        } else emptyList()
        synchronized(messagesLock) {
            liveMessages.clear()
            initialMessages.forEach { liveMessages[it.id] = it }
        }
        _ui.update {
            it.copy(
                activeChat = ActiveChatScope(profileId, projectName, chatId),
                chatMessages = initialMessages,
                chatInfo = liveBusySession,
                chatSettings = initialSettings,
                chatApprovals = emptyList(),
                chatQueued = emptyList(),
                chatQueuePaused = false,
                chatScheduledPending = 0,
                chatScheduledMissed = 0,
                chatSteps = emptyList(),
                chatPhase = if (liveBusySession != null) initialRunning?.phase else null,
                chatElapsedMs = initialElapsedMs,
                chatTurnId = null,
                chatConnection = "connecting",
                pendingOpenChatSignal = if (fromNotification) it.pendingOpenChatSignal + 1 else it.pendingOpenChatSignal,
            )
        }
        openChatJob = scope.launch {
            val server = _ui.value.activeServer ?: return@launch
            if (initialSettings == null) {
                val persistedSettings = loadPersistedChatSettings(server.id, profileId, projectName, chatId)
                if (persistedSettings != null) {
                    _ui.update { st ->
                        if (st.chatSettings == null) st.copy(chatSettings = persistedSettings) else st
                    }
                }
            }
            if (chatId != null && initialMessages.isEmpty()) {
                val cached = db.dao().loadMessages(server.id, profileId, projectName, chatId)
                if (cached.isNotEmpty()) {
                    val items = cached.map {
                        ChatMessage(
                            id = it.messageId,
                            role = it.role,
                            text = it.text,
                            final = it.durationMs != null && it.durationMs > 0L,
                            sentAt = it.sentAt,
                            durationMs = it.durationMs,
                        )
                    }
                    synchronized(messagesLock) {
                        if (liveMessages.isEmpty()) items.forEach { liveMessages[it.id] = it }
                    }
                    _ui.update { st -> if (st.chatMessages.isEmpty()) st.copy(chatMessages = items) else st }
                }
            }
            val session = runAuthed { base, tok -> api.startSession(base, tok, profileId, projectName, chatId) }
                ?: run {
                    _ui.update { it.copy(chatConnection = "offline") }
                    return@launch
                }
            val activeScope = ActiveChatScope(profileId, projectName, session.chat ?: chatId, session.id)
            val sessionBusy = isRunningSessionStatus(session.status)
            if (!sessionBusy && activeScope.chatId != null) {
                synchronized(chatCacheLock) {
                    runningChatCache.remove(chatCacheKey(server.id, profileId, projectName, activeScope.chatId))
                }
            }
            _ui.update {
                it.copy(
                    activeChat = activeScope,
                    chatInfo = session,
                    chatElapsedMs = if (sessionBusy) it.chatElapsedMs else null,
                    chatPhase = if (sessionBusy) it.chatPhase else null,
                )
            }
            connectChatSocket(session.id)
            refreshState()
        }
    }

    fun openSplitChat(profileId: String, projectName: String, chatId: String?) {
        openSplitJob?.cancel()
        splitReconnectJob?.cancel()
        splitSocket?.close(1000, "Switch split")
        splitSocket = null
        synchronized(splitMessagesLock) { splitLiveMessages.clear() }
        _ui.update {
            it.copy(
                split = SplitChatState(
                    scope = ActiveChatScope(profileId, projectName, chatId),
                    connection = "connecting",
                ),
            )
        }
        openSplitJob = scope.launch {
            val session = runAuthed { base, tok -> api.startSession(base, tok, profileId, projectName, chatId) }
                ?: run {
                    _ui.update { it.copy(split = it.split.copy(connection = "offline")) }
                    return@launch
                }
            val sScope = ActiveChatScope(profileId, projectName, session.chat ?: chatId, session.id)
            _ui.update { it.copy(split = it.split.copy(scope = sScope, info = session)) }
            connectSplitSocket(session.id)
        }
    }

    fun closeSplitChat() {
        openSplitJob?.cancel()
        splitReconnectJob?.cancel()
        splitSocket?.close(1000, "Close split")
        splitSocket = null
        synchronized(splitMessagesLock) { splitLiveMessages.clear() }
        _ui.update { it.copy(split = SplitChatState()) }
    }

    fun promoteSplitChat() {
        val sp = _ui.value.split.scope ?: return
        closeSplitChat()
        openChat(sp.profileId, sp.projectName, sp.chatId)
    }

    fun openThemeDemo() {
        openChatJob?.cancel()
        demoTimerJob?.cancel()
        chatReconnectJob?.cancel()
        chatSocket?.close(1000, "Demo")
        chatSocket = null
        val t = i18n
        val started = System.currentTimeMillis() - 13 * 60_000L
        fun txt(id: Int) = t(id).replace("\\n", "\n")
        val demoItems = listOf(
            ChatMessage(id = "demo-0", role = "user", text = txt(440), sentAt = started, files = listOf(ChatFileRef("notes.txt", "text"))),
            ChatMessage(id = "demo-1", role = "agent", text = txt(441)),
            ChatMessage(id = "demo-2", role = "thought", text = txt(442)),
            ChatMessage(id = "demo-3", role = "tool", title = txt(463), text = txt(443), status = "failed"),
            ChatMessage(id = "demo-4", role = "agent", text = txt(444)),
            ChatMessage(id = "demo-5", role = "user", text = txt(445), sentAt = started + 120_000L),
            ChatMessage(id = "demo-6", role = "agent", text = txt(449)),
            ChatMessage(id = "demo-7", role = "tool", title = txt(464), text = txt(451), status = "completed"),
            ChatMessage(id = "demo-8", role = "tool", title = txt(467), text = txt(468), status = "completed", warning = true),
            ChatMessage(id = "demo-9", role = "plan", text = txt(462)),
            ChatMessage(id = "demo-10", role = "native", title = "/status"),
            ChatMessage(id = "demo-11", role = "error", text = txt(469)),
            ChatMessage(id = "demo-12", role = "user", text = txt(458), sentAt = started + 420_000L),
            ChatMessage(id = "demo-13", role = "agent", text = txt(461), final = true, durationMs = 91_000L),
        )
        val demoApprovals = listOf(
            ApprovalItem(
                id = "demo-approval",
                title = t(570),
                text = t(571),
                options = listOf(
                    ApprovalOption("allow", t(396), "allow_once"),
                    ApprovalOption("always", t(397), "allow_always"),
                    ApprovalOption("deny", t(398), "reject_once"),
                ),
            ),
            ApprovalItem(
                id = "demo-vault-approval",
                tone = "vault",
                title = "SSH · prod",
                text = "uptime",
                options = listOf(
                    ApprovalOption("allow", t(396), "allow_once"),
                    ApprovalOption("always", t(397), "allow_always"),
                    ApprovalOption("deny", t(398), "reject_once"),
                ),
            ),
        )
        val demoSettings = ChatSettings(
            provider = "antigravity",
            modeCurrent = "auto-review",
            modes = listOf("ask", "auto-review", "accept-edits", "plan", "never").map { SelectOption(it, it) },
            modelCurrent = "demo",
            models = listOf(SelectOption("demo", t(433))),
            effortCurrent = "medium",
            efforts = listOf("low", "medium", "high").map { SelectOption(it, it) },
            commands = listOf("compact", "status"),
            history = true,
        )
        synchronized(messagesLock) {
            liveMessages.clear()
            demoItems.forEach { liveMessages[it.id] = it }
        }
        _ui.update {
            it.copy(
                activeChat = ActiveChatScope("theme-demo", t(432), "theme-demo", "theme-demo", isDemo = true),
                chatMessages = demoItems,
                chatInfo = SessionItem("theme-demo", "theme-demo", t(432), "theme-demo", status = "idle"),
                chatSettings = demoSettings,
                chatApprovals = demoApprovals,
                chatQueued = emptyList(),
                chatSteps = emptyList(),
                chatPhase = null,
                chatConnection = "open",
                pendingOpenChatSignal = it.pendingOpenChatSignal + 1,
            )
        }
    }

    fun detachChatSocket() {
        openChatJob?.cancel()
        chatReconnectJob?.cancel()
        chatViewing = false
        chatSocket?.send(JSONObject().put("viewing", false).toString())
        chatSocket?.close(1000, "Detached")
        chatSocket = null
        _ui.update { it.copy(chatConnection = "idle") }
    }

    fun closeChat() {
        openChatJob?.cancel()
        demoTimerJob?.cancel()
        chatReconnectJob?.cancel()
        chatViewing = false
        chatSocket?.send(JSONObject().put("viewing", false).toString())
        chatSocket?.close(1000, "Closed")
        chatSocket = null
        synchronized(messagesLock) { liveMessages.clear() }
        _ui.update {
            it.copy(
                activeChat = null,
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                chatApprovals = emptyList(),
                chatQueued = emptyList(),
                chatSteps = emptyList(),
                chatPhase = null,
                chatConnection = "idle",
            )
        }
    }

    fun setChatViewing(viewing: Boolean) {
        val changed = chatViewing != viewing
        chatViewing = viewing
        chatSocket?.send(JSONObject().put("viewing", viewing).toString())
        if (changed && viewing) {
            chatSocket?.send(JSONObject().put("sync", true).toString())
        }
    }

    fun setSplitChatViewing(viewing: Boolean) {
        splitChatViewing = viewing
        splitSocket?.send(JSONObject().put("viewing", viewing).toString())
    }

    fun syncChat() {
        chatSocket?.send(JSONObject().put("sync", true).toString())
    }

    suspend fun loadDraft(profileId: String, projectName: String, chatId: String?): String = withContext(Dispatchers.IO) {
        val serverId = _ui.value.activeServer?.id ?: return@withContext ""
        db.dao().loadDraft(serverId, "$profileId/$projectName/${chatId ?: "new"}").orEmpty()
    }

    fun loadDraftCursor(profileId: String, projectName: String, chatId: String?): Pair<Int, Int>? {
        val serverId = _ui.value.activeServer?.id ?: return null
        val fullKey = "$serverId|$profileId/$projectName/${chatId ?: "new"}"
        return synchronized(draftCursorsLock) { draftCursors[fullKey] }
    }

    fun saveDraftCursor(profileId: String, projectName: String, chatId: String?, start: Int, end: Int) {
        val serverId = _ui.value.activeServer?.id ?: return
        val fullKey = "$serverId|$profileId/$projectName/${chatId ?: "new"}"
        synchronized(draftCursorsLock) { draftCursors[fullKey] = start to end }
    }

    fun clearDraftCursor(profileId: String, projectName: String, chatId: String?) {
        val serverId = _ui.value.activeServer?.id ?: return
        val fullKey = "$serverId|$profileId/$projectName/${chatId ?: "new"}"
        synchronized(draftCursorsLock) { draftCursors.remove(fullKey) }
    }

    fun saveDraft(profileId: String, projectName: String, chatId: String?, text: String) {
        val serverId = _ui.value.activeServer?.id ?: return
        val key = "$profileId/$projectName/${chatId ?: "new"}"
        if (text.isEmpty()) clearDraftCursor(profileId, projectName, chatId)
        scope.launch {
            if (text.isEmpty()) db.dao().deleteDraft(serverId, key)
            else db.dao().saveDraft(DraftEntity(serverId, key, text, System.currentTimeMillis()))
        }
    }

    suspend fun sendPrompt(text: String, files: List<AttachmentDraft>, skills: List<String>, queue: Boolean = false): Boolean {
        val active = _ui.value.activeChat ?: return false
        if (active.isDemo) {
            val id = "demo-user-${System.currentTimeMillis()}"
            val msg = ChatMessage(id = id, role = "user", text = text, sentAt = System.currentTimeMillis())
            synchronized(messagesLock) { liveMessages[id] = msg }
            _ui.update {
                it.copy(
                    chatMessages = synchronized(messagesLock) { liveMessages.values.toList() },
                    chatInfo = it.chatInfo?.copy(status = "working"),
                    chatPhase = ChatPhase(kind = "thinking"),
                )
            }
            demoTimerJob?.cancel()
            demoTimerJob = scope.launch {
                delay(1200)
                val reply = ChatMessage(id = "$id-r", role = "agent", text = i18n(434), final = true, durationMs = 1200L)
                synchronized(messagesLock) { liveMessages[reply.id] = reply }
                _ui.update {
                    it.copy(
                        chatMessages = synchronized(messagesLock) { liveMessages.values.toList() },
                        chatInfo = it.chatInfo?.copy(status = "idle"),
                        chatPhase = null,
                    )
                }
            }
            return true
        }
        val sessionId = active.sessionId ?: return false
        val ok = runAuthed { base, tok ->
            api.sendPrompt(base, tok, sessionId, text, files, skills, queue)
            true
        } ?: false
        if (ok) saveDraft(active.profileId, active.projectName, active.chatId, "")
        return ok
    }

    suspend fun sendSplitPrompt(text: String): Boolean {
        val sid = _ui.value.split.scope?.sessionId ?: return false
        return runAuthed { base, tok ->
            api.sendPrompt(base, tok, sid, text, emptyList(), emptyList(), false)
            true
        } ?: false
    }

    suspend fun chatCommand(action: String, extra: JSONObject = JSONObject()): JSONObject? {
        val active = _ui.value.activeChat ?: return null
        if (active.isDemo) {
            if (action == "answer") _ui.update { it.copy(chatApprovals = emptyList()) }
            if (action == "cancel") {
                demoTimerJob?.cancel()
                _ui.update { it.copy(chatInfo = it.chatInfo?.copy(status = "idle"), chatPhase = null) }
            }
            if (action == "settings") {
                val kind = extra.optString("kind")
                val value = extra.optString("value")
                _ui.update { st ->
                    val cs = st.chatSettings ?: return@update st
                    val next = when (kind) {
                        "mode" -> cs.copy(modeCurrent = value)
                        "effort" -> cs.copy(effortCurrent = value)
                        "model" -> cs.copy(modelCurrent = value)
                        else -> cs
                    }
                    st.copy(chatSettings = next)
                }
            }
            return JSONObject().put("ok", true)
        }
        if (action == "settings") {
            val kind = extra.optString("kind")
            val value = extra.optString("value")
            var updatedSettings: ChatSettings? = null
            _ui.update { st ->
                val cs = st.chatSettings ?: return@update st
                val next = when (kind) {
                    "mode" -> cs.copy(modeCurrent = value)
                    "effort" -> cs.copy(effortCurrent = value)
                    "model" -> cs.copy(modelCurrent = value)
                    "summary" -> cs.copy(summaryCurrent = value)
                    else -> cs
                }
                updatedSettings = next
                st.copy(chatSettings = next)
            }
            val serverId = _ui.value.activeServer?.id
            val nextSettings = updatedSettings
            if (serverId != null && nextSettings != null) {
                rememberChatSettings(serverId, active.profileId, active.projectName, active.chatId, nextSettings)
            }
        }
        val sessionId = active.sessionId ?: return null
        val payload = JSONObject(extra.toString()).put("id", sessionId)
        val res = runAuthed { base, tok -> api.chatAction(base, tok, action, payload) }
        if ((action == "fork" || action == "edit") && res != null && res.optBoolean("forked")) {
            val newChat = res.optString("chat").takeIf { it.isNotBlank() }
            if (newChat != null) {
                openChat(active.profileId, active.projectName, newChat)
            }
        }
        return res
    }

    suspend fun splitChatCommand(action: String, extra: JSONObject = JSONObject()): JSONObject? {
        val sid = _ui.value.split.scope?.sessionId ?: return null
        val payload = JSONObject(extra.toString()).put("id", sid)
        return runAuthed { base, tok -> api.chatAction(base, tok, action, payload) }
    }

    suspend fun stopActiveSession() {
        val active = _ui.value.activeChat ?: return
        if (active.isDemo) {
            closeChat()
            return
        }
        val sessionId = active.sessionId ?: return
        runAuthed { base, tok -> api.stopSession(base, tok, sessionId) }
        closeChat()
        refreshState()
    }

    suspend fun restartChat(profileId: String, projectName: String, chatId: String) {
        val st = _ui.value
        val activeSid = st.activeChat
            ?.takeIf { it.profileId == profileId && it.projectName == projectName && it.chatId == chatId }
            ?.sessionId
        val matchingSessions = st.state.sessions
            .filter { it.profile == profileId && it.project == projectName && it.chat == chatId }
            .map { it.id }
        val toStop = (listOfNotNull(activeSid) + matchingSessions).distinct()
        for (sid in toStop) {
            runAuthed { base, tok -> api.stopSession(base, tok, sid) }
        }
        if (activeSid != null) closeChat()
        refreshState()
        openChat(profileId, projectName, chatId)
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
        synchronized(eventsLock) {
            bufferingEvents = true
            pendingEvents.clear()
        }
        eventsSocket = api.openEventsSocket(
            server.baseUrl,
            token,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    appEventsActive = true
                    _ui.update { it.copy(eventsConnected = true, offlineMode = false) }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleEventsPacket(server.id, text)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    appEventsActive = false
                    _ui.update { it.copy(eventsConnected = false) }
                    if (code == 4001) {
                        scope.launch { wipeServerCredentials(server.id) }
                    } else {
                        scheduleEventsReconnect()
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    appEventsActive = false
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
                    var ok = true
                    if (saved.isNotEmpty()) {
                        val delta = runAuthed { base, tok -> api.changes(base, tok, saved) }
                        if (delta == null) {
                            ok = false
                        } else if (delta.reset) {
                            // Server restarted: reload everything and re-open active session cleanly
                            ok = refreshState() != null
                            _ui.value.activeChat?.takeIf { !it.isDemo }?.let { ac ->
                                openChat(ac.profileId, ac.projectName, ac.chatId)
                            }
                        } else if (delta.domains.isNotEmpty()) {
                            applyDomainChanges(delta.domains)
                        }
                    } else {
                        ok = refreshState() != null
                    }
                    if (ok && cursor.isNotEmpty()) {
                        store.updateCursor(serverId, cursor)
                        _ui.update { it.copy(activeServer = store.activeServer()) }
                    }
                    val replay = synchronized(eventsLock) {
                        bufferingEvents = false
                        pendingEvents.toList().also { pendingEvents.clear() }
                    }
                    if (replay.isNotEmpty()) applyDomainChanges(replay)
                }
            }
            "changed" -> {
                val domains = o.optJSONArray("domains")?.let { arr -> List(arr.length()) { arr.optString(it) } }.orEmpty()
                val cursor = o.optString("cursor")
                val buffered = synchronized(eventsLock) {
                    if (bufferingEvents) {
                        pendingEvents.addAll(domains)
                        true
                    } else false
                }
                if (!buffered) {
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
        val stateDomains = setOf(
            "state", "projects", "project-lists", "profiles", "chats", "bots",
            "preferences", "security", "policy", "auth", "cli", "recovery", "sessions", "schedule",
        )
        if (set.any { it in stateDomains }) {
            refreshState()
        }
        if ("usage" in set) {
            _ui.value.state.profiles.forEach { refreshUsage(it.id, false) }
        }
        if ("appearance" in set) {
            refreshAppearance(refresh = false)
        }
        if ("voice" in set) {
            refreshVoiceConfig()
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
                            val err = o.optString("error").takeIf { it.isNotBlank() && it != "null" }
                            _ui.update { it.copy(chatConnection = "closed", error = err ?: it.error) }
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

    private fun connectSplitSocket(sessionId: String) {
        splitReconnectJob?.cancel()
        splitSocket?.close(1000, "Reconnect split")
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id) ?: return
        splitSocket = api.openChatSocket(
            server.baseUrl,
            token,
            sessionId,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _ui.update { it.copy(split = it.split.copy(connection = "open")) }
                    webSocket.send(JSONObject().put("viewing", splitChatViewing).toString())
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                    when (o.optString("type")) {
                        "web-chat" -> applySplitPacket(JsonParsers.parseChatPacket(o))
                        "web-chat-closed" -> _ui.update { it.copy(split = it.split.copy(connection = "closed")) }
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (_ui.value.split.scope?.sessionId == sessionId) {
                        _ui.update { it.copy(split = it.split.copy(connection = "reconnecting")) }
                        splitReconnectJob = scope.launch {
                            delay(3_000)
                            if (_ui.value.split.scope?.sessionId == sessionId) connectSplitSocket(sessionId)
                        }
                    }
                }
            },
        )
    }

    private fun applyChatPacket(packet: ChatPacket) {
        val list = synchronized(messagesLock) {
            if (packet.full && (packet.items.isNotEmpty() || packet.info?.connecting != true || liveMessages.isEmpty())) {
                liveMessages.clear()
            }
            packet.items.forEach { item ->
                val prev = liveMessages[item.id]
                liveMessages[item.id] = if (prev != null && !packet.full) {
                    item.copy(
                        sentAt = item.sentAt ?: prev.sentAt,
                        durationMs = item.durationMs ?: prev.durationMs,
                        turnId = item.turnId ?: prev.turnId,
                        files = if (item.files.isNotEmpty()) item.files else prev.files,
                        skills = if (item.skills.isNotEmpty()) item.skills else prev.skills,
                    )
                } else item
            }
            liveMessages.values.toList()
        }
        var latestMergedSettings: ChatSettings? = null
        _ui.update { state ->
            val resolvedChatId = packet.info?.chat?.takeIf { it.isNotBlank() }
            val updatedActive = if (resolvedChatId != null && state.activeChat != null && !state.activeChat.isDemo && state.activeChat.chatId != resolvedChatId) {
                state.activeChat.copy(chatId = resolvedChatId)
            } else {
                state.activeChat
            }
            val mergedSettings = JsonParsers.mergeChatSettings(state.chatSettings, packet.settings)
            latestMergedSettings = mergedSettings
            state.copy(
                activeChat = updatedActive,
                chatMessages = list,
                chatInfo = packet.info ?: state.chatInfo,
                chatSettings = mergedSettings,
                chatApprovals = if (packet.full || packet.hasApprovals) packet.approvals else state.chatApprovals,
                chatQueued = if (packet.full || packet.hasQueued) packet.queued else state.chatQueued,
                chatQueuePaused = if (packet.full || packet.hasQueuePaused) packet.queuePaused else state.chatQueuePaused,
                chatScheduledPending = if (packet.full || packet.hasScheduled) packet.scheduledPending else state.chatScheduledPending,
                chatScheduledMissed = if (packet.full || packet.hasScheduled) packet.scheduledMissed else state.chatScheduledMissed,
                chatSteps = if (packet.full || packet.hasSteps) packet.steps else state.chatSteps,
                chatPhase = if (packet.full || packet.hasPhase) packet.phase else state.chatPhase,
                chatElapsedMs = if (packet.full || packet.hasTaskElapsedMs) packet.taskElapsedMs else state.chatElapsedMs,
                chatTurnId = if (packet.full || packet.hasTurnId) packet.turnId else state.chatTurnId,
            )
        }
        val server = _ui.value.activeServer
        val active = _ui.value.activeChat
        val chatId = packet.info?.chat ?: active?.chatId
        val settingsToCache = latestMergedSettings
        if (server != null && active != null && !active.isDemo && chatId != null) {
            val runKey = chatCacheKey(server.id, active.profileId, active.projectName, chatId)
            val curInfo = _ui.value.chatInfo
            if (isRunningSessionStatus(curInfo?.status)) {
                val elapsedNow = _ui.value.chatElapsedMs
                val startWall = if (elapsedNow != null) {
                    System.currentTimeMillis() - elapsedNow
                } else {
                    synchronized(chatCacheLock) { runningChatCache[runKey]?.taskStartWallMs } ?: System.currentTimeMillis()
                }
                synchronized(chatCacheLock) {
                    runningChatCache[runKey] = CachedRunningChat(startWall, _ui.value.chatPhase)
                }
            } else if (curInfo != null && curInfo.connecting != true) {
                synchronized(chatCacheLock) { runningChatCache.remove(runKey) }
            }
        }
        if (server != null && active != null && !active.isDemo && settingsToCache != null &&
            (settingsToCache.models.isNotEmpty() || settingsToCache.modes.isNotEmpty())
        ) {
            rememberChatSettings(server.id, active.profileId, active.projectName, chatId, settingsToCache)
        }
        if (server != null && active != null && !active.isDemo && chatId != null && packet.info?.connecting != true && list.isNotEmpty()) {
            val chatKey = chatCacheKey(server.id, active.profileId, active.projectName, chatId)
            synchronized(chatCacheLock) { chatMessagesCache[chatKey] = list }
            scope.launch {
                val entities = list.mapIndexed { idx, m ->
                    CachedMessageEntity(server.id, active.profileId, active.projectName, chatId, m.id, idx, m.role, m.text, m.sentAt, m.durationMs)
                }
                db.dao().clearChatMessages(server.id, active.profileId, active.projectName, chatId)
                db.dao().saveMessages(entities)
            }
        }
    }

    private fun applySplitPacket(packet: ChatPacket) {
        val list = synchronized(splitMessagesLock) {
            if (packet.full) splitLiveMessages.clear()
            packet.items.forEach { splitLiveMessages[it.id] = it }
            splitLiveMessages.values.toList()
        }
        _ui.update { st ->
            val sp = st.split
            st.copy(
                split = sp.copy(
                    messages = list,
                    info = packet.info ?: sp.info,
                    settings = packet.settings ?: sp.settings,
                    approvals = if (packet.full || packet.hasApprovals) packet.approvals else sp.approvals,
                    steps = if (packet.full || packet.hasSteps) packet.steps else sp.steps,
                    phase = if (packet.full || packet.hasPhase) packet.phase else sp.phase,
                ),
            )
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
        appEventsActive = false
        eventsReconnectJob?.cancel()
        chatReconnectJob?.cancel()
        splitReconnectJob?.cancel()
        openChatJob?.cancel()
        openSplitJob?.cancel()
        demoTimerJob?.cancel()
        eventsSocket?.close(1000, "Disconnect")
        chatSocket?.close(1000, "Disconnect")
        splitSocket?.close(1000, "Disconnect")
        eventsSocket = null
        chatSocket = null
        splitSocket = null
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
