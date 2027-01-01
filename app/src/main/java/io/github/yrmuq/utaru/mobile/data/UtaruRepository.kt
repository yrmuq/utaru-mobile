package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import io.github.yrmuq.utaru.mobile.ui.DevMetrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Response
import okhttp3.WebSocket
import org.json.JSONException
import org.json.JSONArray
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
    // Preserve the editor and its original draft key when sessions/start assigns a chat ID.
    val draftChatId: String? = chatId,
    val editorKey: String = java.util.UUID.randomUUID().toString(),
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
    val serverEpoch: Long = 0,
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
    val syncedDraft: SyncedDraft? = null,
    val language: String = "auto",
    val theme: String = "dark",
    val syncDeviceTheme: Boolean = false,
    val themeLight: String = "light",
    val themeDark: String = "dark",
    val materialYou: Boolean = false,
    val subagentDays: Int = 2,
    val buildDays: Int = 0,
    val soundNotificationsEnabled: Boolean = true,
    val soundWorkDone: String = "notifications/done/chime.wav",
    val soundWorkDoneVolume: Int = 70,
    val soundNeedsInput: String = "notifications/attention/bell.wav",
    val soundNeedsInputVolume: Int = 70,
    val soundTaskError: String = "notifications/error/error.wav",
    val soundTaskErrorVolume: Int = 70,
    val chatFont: String = "System",
    val chatFontSize: Int = 15,
    val density: String = "compact",
    val botLayout: String = "horizontal",
    val biometricLock: Boolean = false,
    val showAllChats: Boolean = false,
    val devMetrics: DevMetrics = DevMetrics.Defaults,
    val devModeUnlocked: Boolean = false,
    val showAccountProvider: Boolean = false,
    val showAccountSideAccent: Boolean = true,
    val notificationChannel: String = "direct",
    val notificationsEnabled: Boolean = true,
    val pendingOpenChatSignal: Int = 0,
)

class UtaruRepository(
    private val context: Context,
    val store: ServerStore,
    val db: UtaruDatabase,
    val api: UtaruApi = UtaruApi(),
) {
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateMutex = Mutex()
    private val _ui = MutableStateFlow(
        AppUiState(
            servers = store.listServers(),
            activeServer = store.activeServer(),
            unlocked = !store.biometricLock,
            language = store.language,
            theme = if (store.syncDeviceTheme || store.theme.equals("auto", ignoreCase = true)) "auto" else store.theme,
            syncDeviceTheme = store.syncDeviceTheme || store.theme.equals("auto", ignoreCase = true),
            themeLight = store.themeLight,
            themeDark = store.themeDark,
            materialYou = store.materialYou,
            subagentDays = store.subagentDays,
            soundNotificationsEnabled = store.soundNotificationsEnabled,
            soundWorkDone = store.soundWorkDone,
            soundWorkDoneVolume = store.soundWorkDoneVolume,
            soundNeedsInput = store.soundNeedsInput,
            soundNeedsInputVolume = store.soundNeedsInputVolume,
            soundTaskError = store.soundTaskError,
            soundTaskErrorVolume = store.soundTaskErrorVolume,
            chatFont = store.chatFont,
            chatFontSize = store.chatFontSize,
            density = store.chatDensity,
            botLayout = store.botLayout,
            biometricLock = store.biometricLock,
            showAllChats = store.showAllChats,
            devMetrics = DevMetrics.fromStorageJson(store.devMetricsJson),
            devModeUnlocked = store.devModeUnlocked,
            showAccountProvider = store.showAccountProvider,
            showAccountSideAccent = store.showAccountSideAccent,
            notificationChannel = store.activeServer()?.let { store.notificationChannel(it.id) } ?: "direct",
            notificationsEnabled = store.activeServer()?.let { store.notificationsEnabled(it.id) } ?: true,
            appearance = store.cachedAppearanceJson?.let { raw ->
                runCatching { JsonParsers.parseAppearance(JSONObject(raw), store.activeServer()?.baseUrl) }.getOrNull()
            } ?: AppearanceSnapshot(),
        ),
    )
    val ui: StateFlow<AppUiState> = _ui.asStateFlow()

    @Volatile var i18n: I18n = I18n.load(context, store.language)
        private set

    @Volatile private var eventsSocket: WebSocket? = null
    private var chatSocket: WebSocket? = null
    @Volatile private var splitSocket: WebSocket? = null
    private var eventsReconnectJob: Job? = null
    private var chatReconnectJob: Job? = null
    private var chatHeartbeatJob: Job? = null
    private var chatPongTimeoutJob: Job? = null
    private var chatSyncTimeoutJob: Job? = null
    private var chatDbSaveJob: Job? = null
    @Volatile private var chatSocketGen: Long = 0L
    @Volatile private var chatLastMessageAtMs: Long = 0L
    @Volatile private var chatLastPacketAtMs: Long = 0L
    @Volatile private var appInForeground: Boolean = false
    @Volatile private var initialRefreshDone: Boolean = false
    @Volatile private var appPausedAtMs: Long = 0L
    @Volatile private var chatReconnectSessionId: String? = null
    @Volatile private var stoppingChatId: String? = null
    private val activeReattach = Mutex()
    private val splitReattach = Mutex()
    private var splitReconnectJob: Job? = null
    private var openChatJob: Job? = null
    private var openSplitJob: Job? = null
    private var demoTimerJob: Job? = null
    private val refreshingToken = AtomicBoolean(false)
    private var eventsProcessor: Job? = null
    private val messagesLock = Any()
    private val splitMessagesLock = Any()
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
    private val drafts = mutableMapOf<String, SyncedDraft>()
    private val draftDbMutex = Mutex()
    private val pendingDraftJobs = mutableMapOf<String, Job>()
    private val attempts = PromptAttempts()
    private val soundLock = Any()
    private var activeSoundPlayer: MediaPlayer? = null
    private var soundsPrimed = false
    private val seenSoundEvents = mutableMapOf<String, Long>()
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
        val authed = !token.isNullOrBlank()
        _ui.update {
            it.copy(
                servers = store.listServers(),
                activeServer = server,
                authenticated = authed,
                notificationChannel = store.notificationChannel(server.id),
                notificationsEnabled = store.notificationsEnabled(server.id),
            )
        }
        scope.launch {
            db.dao().loadSnapshot(server.id)?.let { cached ->
                runCatching { JsonParsers.parseState(JSONObject(cached.json)) }.getOrNull()?.let { snap ->
                    _ui.update {
                        if (it.activeServer?.id == server.id && it.state.profiles.isEmpty() && it.serverEpoch == 0L)
                            it.copy(state = snap, offlineMode = true) else it
                    }
                }
            }
            if (authed && appInForeground && !initialRefreshDone) {
                connectEvents()
                initialRefreshDone = true
                refreshAll()
            } else if (!authed && appInForeground && !initialRefreshDone) {
                initialRefreshDone = true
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

    fun updateThemeLight(pref: String, syncServer: Boolean = true) {
        store.themeLight = pref
        _ui.update { it.copy(themeLight = pref) }
        if (syncServer && _ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("chatThemeLight", pref)) }
            }
        }
    }

    fun updateThemeDark(pref: String, syncServer: Boolean = true) {
        store.themeDark = pref
        _ui.update { it.copy(themeDark = pref) }
        if (syncServer && _ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("chatThemeDark", pref)) }
            }
        }
    }

    fun updateBuildDays(days: Int) {
        if (days !in setOf(0, 1, 2, 3, 7, 14, 30) || !_ui.value.authenticated) return
        val server = _ui.value.activeServer?.id ?: return
        scope.launch {
            runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("buildDays", days)) } ?: return@launch
            _ui.update { if (it.activeServer?.id == server) it.copy(buildDays = days) else it }
        }
    }

    fun updateSubagentDays(days: Int, syncServer: Boolean = true) {
        val valid = if (days in setOf(0, 1, 2, 3, 7, 14, 30)) days else 2
        store.subagentDays = valid
        _ui.update { it.copy(subagentDays = valid) }
        if (syncServer && _ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, JSONObject().put("subagentDays", valid)) }
            }
        }
    }

    fun updateSoundNotificationsEnabled(enabled: Boolean) {
        store.soundNotificationsEnabled = enabled
        _ui.update { it.copy(soundNotificationsEnabled = enabled) }
    }

    fun updateSoundSetting(kind: String, sound: String? = null, volume: Int? = null, preview: Boolean = false) {
        val patch = JSONObject()
        when (kind) {
            "done" -> {
                if (sound != null) { store.soundWorkDone = sound; patch.put("soundWorkDone", sound) }
                if (volume != null) { val v = volume.coerceIn(0, 100); store.soundWorkDoneVolume = v; patch.put("soundWorkDoneVolume", v) }
            }
            "waiting" -> {
                if (sound != null) { store.soundNeedsInput = sound; patch.put("soundNeedsInput", sound) }
                if (volume != null) { val v = volume.coerceIn(0, 100); store.soundNeedsInputVolume = v; patch.put("soundNeedsInputVolume", v) }
            }
            "error" -> {
                if (sound != null) { store.soundTaskError = sound; patch.put("soundTaskError", sound) }
                if (volume != null) { val v = volume.coerceIn(0, 100); store.soundTaskErrorVolume = v; patch.put("soundTaskErrorVolume", v) }
            }
        }
        _ui.update {
            it.copy(
                soundWorkDone = store.soundWorkDone,
                soundWorkDoneVolume = store.soundWorkDoneVolume,
                soundNeedsInput = store.soundNeedsInput,
                soundNeedsInputVolume = store.soundNeedsInputVolume,
                soundTaskError = store.soundTaskError,
                soundTaskErrorVolume = store.soundTaskErrorVolume,
            )
        }
        if (patch.length() > 0 && _ui.value.authenticated) {
            scope.launch {
                runAuthed { base, tok -> api.post(base, "preferences", tok, patch) }
            }
        }
        if (preview) {
            val (file, vol) = when (kind) {
                "done" -> store.soundWorkDone to store.soundWorkDoneVolume
                "waiting" -> store.soundNeedsInput to store.soundNeedsInputVolume
                else -> store.soundTaskError to store.soundTaskErrorVolume
            }
            playSound(file, vol)
        }
    }

    fun playSound(file: String, volumePercent: Int) {
        if (file.isBlank() || file == "none" || volumePercent <= 0) return
        val base = currentBaseUrl() ?: return
        val tok = currentToken() ?: return
        scope.launch {
            runCatching {
                val safeName = file.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val dir = File(context.cacheDir, "sounds").apply { mkdirs() }
                val cached = File(dir, safeName)
                if (!cached.exists() || cached.length() == 0L) {
                    val url = UtaruUrls.assetUrl(base, "sounds", file)
                    val (bytes, _) = api.downloadBytes(url, tok, base)
                    cached.writeBytes(bytes)
                }
                val vol = (volumePercent / 100f).coerceIn(0f, 1f)
                synchronized(soundLock) {
                    runCatching { activeSoundPlayer?.stop() }
                    runCatching { activeSoundPlayer?.release() }
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build(),
                        )
                        setDataSource(cached.absolutePath)
                        setVolume(vol, vol)
                        setOnCompletionListener { mp ->
                            synchronized(soundLock) {
                                if (activeSoundPlayer === mp) activeSoundPlayer = null
                            }
                            runCatching { mp.release() }
                        }
                        setOnErrorListener { mp, _, _ ->
                            synchronized(soundLock) {
                                if (activeSoundPlayer === mp) activeSoundPlayer = null
                            }
                            runCatching { mp.release() }
                            true
                        }
                        prepare()
                        start()
                    }
                    activeSoundPlayer = player
                }
            }
        }
    }

    private fun observeSessionSounds(sessions: List<SessionItem>) {
        if (!soundsPrimed) {
            soundsPrimed = true
            synchronized(soundLock) {
                sessions.forEach { s ->
                    if (s.id.isNotBlank() && s.soundEventSeq > 0L) seenSoundEvents[s.id] = s.soundEventSeq
                }
            }
            return
        }
        val toPlay = mutableListOf<String>()
        synchronized(soundLock) {
            sessions.forEach { s ->
                val seq = s.soundEventSeq
                val kind = s.soundEventKind
                if (s.id.isNotBlank() && seq > 0L && !kind.isNullOrBlank()) {
                    val prev = seenSoundEvents[s.id] ?: 0L
                    if (seq > prev) {
                        seenSoundEvents[s.id] = seq
                        toPlay.add(kind)
                    }
                }
            }
        }
        if (!store.soundNotificationsEnabled || toPlay.isEmpty()) return
        val kind = toPlay.last()
        val (file, vol) = when (kind) {
            "done" -> store.soundWorkDone to store.soundWorkDoneVolume
            "waiting" -> store.soundNeedsInput to store.soundNeedsInputVolume
            "error" -> store.soundTaskError to store.soundTaskErrorVolume
            else -> return
        }
        playSound(file, vol)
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

    fun setShowAccountProvider(enabled: Boolean) {
        store.showAccountProvider = enabled
        _ui.update { it.copy(showAccountProvider = enabled) }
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

    fun consumeOpenChatSignal() {
        _ui.update { if (it.pendingOpenChatSignal != 0) it.copy(pendingOpenChatSignal = 0) else it }
    }

    fun reloadChats() {
        if (!_ui.value.authenticated) return
        scope.launch {
            if (!_ui.value.eventsConnected) connectEvents()
            refreshState()
            _ui.value.state.profiles.forEach { launch { refreshUsage(it.id, force = false) } }
        }
    }

    fun applyNotificationSettings(settings: AppNotificationSettings) {
        val serverId = _ui.value.activeServer?.id ?: store.activeServerId()
        val channel = settings.channel.ifBlank { "direct" }
        if (serverId != null) {
            store.setNotificationChannel(serverId, channel)
            store.setNotificationsEnabled(serverId, settings.enabled)
        }
        _ui.update { it.copy(notificationChannel = channel, notificationsEnabled = settings.enabled) }
        NotificationHelper.syncBackgroundService(context, _ui.value.authenticated, store)
    }

    suspend fun refreshNotificationSettings(): Boolean = NotificationHelper.initFirebaseIfConfigured(context, this)

    fun onAppPause() {
        appInForeground = false
        appPausedAtMs = System.currentTimeMillis()
        flushPendingDraft()
        clearChatWatchdogs()
        setChatViewing(false)
        setSplitChatViewing(false)
    }

    @Synchronized
    fun onAppStop() {
        appInForeground = false
        appPausedAtMs = System.currentTimeMillis()
        flushPendingDraft()
        eventsReconnectJob?.cancel()
        eventsReconnectJob = null
        appEventsActive = false
        eventsProcessor?.cancel()
        val ev = eventsSocket
        eventsSocket = null
        ev?.close(1000, "Background")
        _ui.update { it.copy(eventsConnected = false) }
        closeChatSocketQuietly("Background")
        splitReconnectJob?.cancel()
        splitReconnectJob = null
        val sp = splitSocket
        splitSocket = null
        sp?.close(1000, "Background")
    }

    fun onAppResume() {
        appInForeground = true
        val awayMs = if (appPausedAtMs > 0L) System.currentTimeMillis() - appPausedAtMs else 0L
        if (!_ui.value.authenticated) {
            val server = _ui.value.activeServer
            if (server != null && !initialRefreshDone) {
                initialRefreshDone = true
                scope.launch { checkAuthStatus(server.baseUrl) }
            }
            return
        }
        scope.launch {
            if (!_ui.value.eventsConnected || eventsSocket == null) connectEvents()
            val active = _ui.value.activeChat
            if (active != null && !active.isDemo) {
                launch { syncDraftFromServer(active.profileId, active.projectName, active.draftChatId) }
            }
            if (active != null && !active.isDemo && active.sessionId != null) {
                val ws = chatSocket
                if (ws == null || _ui.value.chatConnection != "open" || awayMs >= 15_000L) {
                    forceReconnectChat(active.sessionId)
                } else {
                    startChatHeartbeat(active.sessionId, ws, chatSocketGen)
                    syncChat()
                }
            }
            val splitSid = _ui.value.split.scope?.sessionId
            if (splitSid != null && splitSocket == null) {
                connectSplitSocket(splitSid)
            }
            if (!initialRefreshDone) {
                initialRefreshDone = true
                refreshAll()
            } else {
                launch { refreshState() }
                launch { refreshNotificationSettings() }
                _ui.value.state.profiles.forEach { profile ->
                    val previous = _ui.value.usages[profile.id]
                    launch { refreshUsage(profile.id, force = previous?.retryOnResume(System.currentTimeMillis()) == true) }
                }
            }
        }
    }

    suspend fun checkAuthStatus(rawUrl: String): AuthStatus? = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        _ui.update { it.copy(busy = true, error = null) }
        try {
            val origin = UtaruUrls.normalizeHttpsOrigin(rawUrl)
            val status = api.authStatus(origin)
            currentCoroutineContext().ensureActive()
            if (_ui.value.serverEpoch != epoch) return@withContext null
            _ui.update {
                if (it.serverEpoch != epoch) it else it.copy(
                    setupRequired = status.setupRequired,
                    setupCodeRequired = status.setupCodeRequired,
                    busy = false,
                )
            }
            status
        } catch (e: CancellationException) {
            _ui.update { if (it.serverEpoch != epoch) it else it.copy(busy = false) }
            throw e
        } catch (e: Exception) {
            _ui.update { if (it.serverEpoch != epoch) it else it.copy(busy = false, error = formatError(e)) }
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
        val epoch = _ui.value.serverEpoch
        _ui.update { it.copy(busy = true, error = null) }
        try {
            val origin = UtaruUrls.normalizeHttpsOrigin(rawUrl)
            // Register push only after loading this server's Firebase settings.
            val grant = if (setupMode) {
                api.setup(origin, username, password, deviceName, setupCode)
            } else {
                api.login(origin, username, password, deviceName, totpCode)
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
            currentCoroutineContext().ensureActive()
            synchronized(this@UtaruRepository) {
                if (_ui.value.serverEpoch != epoch) return@withContext false
                store.upsertServer(profile)
                store.saveToken(serverId, grant.token)
                activateServer(profile, signedIn = true)
            }
            true
        } catch (e: CancellationException) {
            _ui.update { if (it.serverEpoch != epoch) it else it.copy(busy = false) }
            throw e
        } catch (e: UtaruException) {
            _ui.update { if (it.serverEpoch != epoch) it else it.copy(busy = false, error = if (e.code == "UTR-552") "UTR-552: ${e.message}" else formatError(e)) }
            false
        } catch (e: Exception) {
            _ui.update { if (it.serverEpoch != epoch) it else it.copy(busy = false, error = formatError(e)) }
            false
        }
    }

    @Synchronized
    fun selectServer(serverId: String) {
        val target = store.listServers().firstOrNull { it.id == serverId } ?: return
        activateServer(target)
    }

    @Synchronized
    private fun activateServer(target: ServerProfile?, signedIn: Boolean = false) {
        disconnectSockets()
        scope.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val serverId = target?.id
        store.setActiveServer(serverId)
        val hasToken = serverId != null && !store.loadToken(serverId).isNullOrBlank()
        initialRefreshDone = hasToken
        synchronized(messagesLock) { liveMessages.clear() }
        synchronized(splitMessagesLock) { splitLiveMessages.clear() }
        synchronized(draftCursorsLock) {
            pendingDraftJobs.values.forEach { it.cancel() }
            pendingDraftJobs.clear()
        }
        synchronized(chatCacheLock) {
            chatSettingsCache.clear()
            chatMessagesCache.clear()
            runningChatCache.clear()
        }
        synchronized(soundLock) {
            soundsPrimed = false
            seenSoundEvents.clear()
        }
        _ui.update {
            it.copy(
                serverEpoch = it.serverEpoch + 1,
                servers = store.listServers(),
                activeServer = target,
                authenticated = hasToken,
                unlocked = signedIn || it.unlocked,
                addingServer = false,
                busy = false,
                setupRequired = false,
                setupCodeRequired = false,
                state = StateSnapshot(),
                appearance = AppearanceSnapshot(),
                serverInfo = null,
                voiceConfig = VoiceConfig(),
                usages = emptyMap(),
                activeChat = null,
                chatMessages = emptyList(),
                chatInfo = null,
                chatSettings = null,
                chatApprovals = emptyList(),
                chatQueued = emptyList(),
                chatSteps = emptyList(),
                chatQueuePaused = false,
                chatScheduledPending = 0,
                chatScheduledMissed = 0,
                chatElapsedMs = null,
                chatPhase = null,
                chatTurnId = null,
                chatConnection = "idle",
                split = SplitChatState(),
                syncedDraft = null,
                sharedDraftText = if (it.authenticated) null else it.sharedDraftText,
                sharedDraftFiles = if (it.authenticated) emptyList() else it.sharedDraftFiles,
                pendingOpenChatSignal = 0,
                eventsConnected = false,
                offlineMode = false,
                notificationChannel = serverId?.let(store::notificationChannel) ?: "direct",
                notificationsEnabled = serverId?.let(store::notificationsEnabled) ?: true,
                error = null,
                notice = null,
            )
        }
        NotificationHelper.syncBackgroundService(context, hasToken, store)
        if (hasToken) {
            connectEvents()
            scope.launch { refreshAll() }
        }
    }

    @Synchronized
    fun removeServer(serverId: String) {
        store.removeServer(serverId)
        clearLocalData(serverId)
        if (_ui.value.activeServer?.id == serverId) activateServer(store.activeServer())
        else _ui.update { it.copy(servers = store.listServers()) }
    }

    fun logout(remoteRevoke: Boolean = true) {
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id)
        wipeServerCredentials(server.id)
        if (remoteRevoke && !token.isNullOrBlank()) {
            persistenceScope.launch { runCatching { api.logout(server.baseUrl, token) } }
        }
    }

    private fun clearLocalData(serverId: String) {
        synchronized(draftCursorsLock) {
            listOf(draftCursors, drafts).forEach { map ->
                map.keys.removeAll { it.startsWith("$serverId|") }
            }
        }
        persistenceScope.launch { draftDbMutex.withLock { db.clearServer(serverId) } }
    }

    @Synchronized
    private fun wipeServerCredentials(serverId: String, expectedToken: String? = null) {
        if (_ui.value.activeServer?.id != serverId) return
        if (expectedToken != null && store.loadToken(serverId) != expectedToken) return
        store.clearToken(serverId)
        store.updateCursor(serverId, "")
        clearLocalData(serverId)
        activateServer(store.activeServer())
    }

    suspend fun rotateToken(): Boolean = withContext(Dispatchers.IO) {
        val state = _ui.value
        val server = state.activeServer ?: return@withContext false
        val token = store.loadToken(server.id) ?: return@withContext false
        if (!refreshingToken.compareAndSet(false, true)) return@withContext false
        try {
            val grant = api.refreshToken(server.baseUrl, token)
            synchronized(this@UtaruRepository) {
                if (store.loadToken(server.id) != token) return@withContext false
                val persisted = store.listServers().find { it.id == server.id } ?: return@withContext false
                store.saveToken(server.id, grant.token)
                val updated = persisted.copy(expiresAt = grant.expiresAt, username = grant.username)
                store.upsertServer(updated)
                _ui.update {
                    if (it.serverEpoch == state.serverEpoch) it.copy(activeServer = updated, servers = store.listServers(), notice = i18n(2054))
                    else it.copy(servers = store.listServers())
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            synchronized(this@UtaruRepository) {
                if (_ui.value.serverEpoch != state.serverEpoch || store.loadToken(server.id) != token) return@withContext false
                if (e is UtaruException && e.status == 401 && e.code == "UTR-006") wipeServerCredentials(server.id)
                setError(formatError(e))
            }
            false
        } finally {
            refreshingToken.set(false)
        }
    }

    suspend fun <T> runAuthed(
        onError: ((String) -> Unit)? = null,
        block: (baseUrl: String, token: String) -> T,
    ): T? {
        val state = _ui.value
        val server = state.activeServer ?: return null
        return withContext(Dispatchers.IO) {
            val token = store.loadToken(server.id) ?: return@withContext null
            if (state.serverEpoch != _ui.value.serverEpoch) throw CancellationException("Server changed")
            try {
                val result = block(server.baseUrl, token)
                currentCoroutineContext().ensureActive()
                if (state.serverEpoch != _ui.value.serverEpoch) throw CancellationException("Server changed")
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                synchronized(this@UtaruRepository) {
                    if (state.serverEpoch != _ui.value.serverEpoch) throw CancellationException("Server changed")
                    val expired = e is UtaruException && e.status == 401 && e.code == "UTR-006"
                    if (expired && store.loadToken(server.id) == token) wipeServerCredentials(server.id)
                    val error = if (expired) "UTM-005 · ${e.message}" else formatError(e)
                    if (onError == null || expired) setError(error)
                    onError?.invoke(error)
                }
                null
            }
        }
    }

    // The dialog scope ends as soon as the user dismisses it.
    suspend fun accountLoginStatus(profile: String, onError: (String) -> Unit): JSONObject? =
        runAuthed(onError) { base, token ->
            try {
                api.get(base, "profiles/$profile/login", token)
            } catch (error: UtaruException) {
                if (error.code != "UTR-078") throw error
                JSONObject().put("stage", "cancelled")
            }
        }

    suspend fun stopAccountLogin(profile: String, attempt: String, onError: (String) -> Unit): Boolean {
        val body = JSONObject().put("profile", profile).put("attempt", attempt)
        return runAuthed(onError) { base, token ->
            try {
                api.post(base, "profiles/login/cancel", token, body)
                true
            } catch (error: UtaruException) {
                if (error.code != "UTR-078") throw error
                true
            }
        } == true
    }

    fun cancelAccountLogin(profile: String, attempt: String, epoch: Long) {
        scope.launch {
            if (_ui.value.serverEpoch == epoch) stopAccountLogin(profile, attempt) { }
        }
    }

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        val info = runAuthed { base, tok -> api.info(base, tok) }
        if (info != null) _ui.update { if (it.serverEpoch == epoch) it.copy(serverInfo = info, offlineMode = false) else it }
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

    suspend fun refreshAppearance(refresh: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        val baseUrl = currentBaseUrl()
        val raw = runAuthed { base, tok -> api.appearanceRaw(base, tok, refresh) } ?: return@withContext false
        val parsed = JsonParsers.parseAppearance(raw, baseUrl)
        synchronized(this@UtaruRepository) {
            if (_ui.value.serverEpoch != epoch) return@withContext false
            store.cachedAppearanceJson = raw.toString()
            _ui.update { it.copy(appearance = parsed) }
        }
        true
    }

    suspend fun refreshVoiceConfig(): Boolean = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        val cfg = runAuthed { base, tok -> api.voiceConfig(base, tok) } ?: return@withContext false
        _ui.update { if (it.serverEpoch == epoch) it.copy(voiceConfig = cfg) else it }
        _ui.value.serverEpoch == epoch
    }

    suspend fun refreshState(): StateSnapshot? = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        stateMutex.withLock {
            if (_ui.value.serverEpoch != epoch) return@withContext null
            loadCurrentState()
        }
    }

    private suspend fun loadCurrentState(): StateSnapshot? = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        val server = _ui.value.activeServer ?: return@withContext null
        val snap = runAuthed { base, tok -> api.state(base, tok) } ?: return@withContext null
        val serverShowAll = snap.preferences["showAllChats"] as? Boolean
        val serverDensity = (snap.preferences["chatDensity"] as? String)?.takeIf { it in setOf("full", "compact", "minimal") }
        val serverTheme = (snap.preferences["chatTheme"] as? String)?.takeIf { it.isNotBlank() }
        val serverThemeLight = (snap.preferences["chatThemeLight"] as? String)?.takeIf { it.isNotBlank() }
        val serverThemeDark = (snap.preferences["chatThemeDark"] as? String)?.takeIf { it.isNotBlank() }
        val serverBotLayout = (snap.preferences["botLayout"] as? String)?.takeIf { it in setOf("horizontal", "vertical") }
        val serverSubagentDays = (snap.preferences["subagentDays"] as? Number)?.toInt()?.takeIf { it in setOf(0, 1, 2, 3, 7, 14, 30) }
        val serverSoundDone = (snap.preferences["soundWorkDone"] as? String)?.takeIf { it.isNotBlank() }
        val serverSoundDoneVol = (snap.preferences["soundWorkDoneVolume"] as? Number)?.toInt()?.coerceIn(0, 100)
        val serverSoundWait = (snap.preferences["soundNeedsInput"] as? String)?.takeIf { it.isNotBlank() }
        val serverSoundWaitVol = (snap.preferences["soundNeedsInputVolume"] as? Number)?.toInt()?.coerceIn(0, 100)
        val serverSoundErr = (snap.preferences["soundTaskError"] as? String)?.takeIf { it.isNotBlank() }
        val serverSoundErrVol = (snap.preferences["soundTaskErrorVolume"] as? Number)?.toInt()?.coerceIn(0, 100)

        val followDeviceTheme = store.syncDeviceTheme || store.theme.equals("auto", ignoreCase = true)
        synchronized(this@UtaruRepository) {
            if (_ui.value.serverEpoch != epoch) return@withContext null
            if (serverShowAll != null) store.showAllChats = serverShowAll
            if (serverDensity != null) store.chatDensity = serverDensity
            if (!followDeviceTheme && serverTheme != null && !serverTheme.equals("auto", ignoreCase = true)) {
                store.theme = serverTheme
            }
            if (serverThemeLight != null) store.themeLight = serverThemeLight
            if (serverThemeDark != null) store.themeDark = serverThemeDark
            if (serverBotLayout != null) store.botLayout = serverBotLayout
            if (serverSubagentDays != null) store.subagentDays = serverSubagentDays
            if (serverSoundDone != null) store.soundWorkDone = serverSoundDone
            if (serverSoundDoneVol != null) store.soundWorkDoneVolume = serverSoundDoneVol
            if (serverSoundWait != null) store.soundNeedsInput = serverSoundWait
            if (serverSoundWaitVol != null) store.soundNeedsInputVolume = serverSoundWaitVol
            if (serverSoundErr != null) store.soundTaskError = serverSoundErr
            if (serverSoundErrVol != null) store.soundTaskErrorVolume = serverSoundErrVol

            observeSessionSounds(snap.sessions)
            val previousProfiles = _ui.value.state.profiles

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
                    themeLight = serverThemeLight ?: it.themeLight,
                    themeDark = serverThemeDark ?: it.themeDark,
                    botLayout = serverBotLayout ?: it.botLayout,
                    subagentDays = serverSubagentDays ?: it.subagentDays,
                    buildDays = (snap.preferences["buildDays"] as? Number)?.toInt()
                        ?.takeIf { days -> days in setOf(0, 1, 2, 3, 7, 14, 30) } ?: 0,
                    soundWorkDone = serverSoundDone ?: it.soundWorkDone,
                    soundWorkDoneVolume = serverSoundDoneVol ?: it.soundWorkDoneVolume,
                    soundNeedsInput = serverSoundWait ?: it.soundNeedsInput,
                    soundNeedsInputVolume = serverSoundWaitVol ?: it.soundNeedsInputVolume,
                    soundTaskError = serverSoundErr ?: it.soundTaskError,
                    soundTaskErrorVolume = serverSoundErrVol ?: it.soundTaskErrorVolume,
                )
            }

            for (profile in snap.profiles) {
                if (profile.signedIn && previousProfiles.any { it.id == profile.id && !it.signedIn }) {
                    launch { refreshUsage(profile.id, force = false) }
                }
            }
        }
        db.dao().saveSnapshot(CachedSnapshotEntity(server.id, snap.raw.toString(), System.currentTimeMillis()))
        if (_ui.value.serverEpoch != epoch) return@withContext null
        val curActive = _ui.value.activeChat
        val curInfo = _ui.value.chatInfo
        if (curActive != null && !curActive.isDemo && curActive.sessionId != null && isRunningSessionStatus(curInfo?.status)) {
            val serverSess = snap.sessions.firstOrNull { it.id == curActive.sessionId }
            if (serverSess == null || !isRunningSessionStatus(serverSess.status)) {
                launch { syncChatOrSnapshot(curActive.sessionId) }
            }
        }
        snap
    }
    suspend fun refreshDueUsage(profileId: String, epoch: Long, expected: UsageSnapshot) {
        val state = _ui.value
        if (!appInForeground || !state.authenticated || state.serverEpoch != epoch || state.usages[profileId] !== expected) return
        refreshUsage(profileId, force = false)
    }
    suspend fun refreshUsage(profileId: String, force: Boolean = true): UsageSnapshot? = withContext(Dispatchers.IO) {
        val state = _ui.value
        val profile = state.state.profiles.find { it.id == profileId } ?: return@withContext null
        if (!force && profile.provider != "antigravity" && !profile.signedIn) return@withContext null
        val u = runAuthed { base, tok -> api.usage(base, tok, profileId, force) } ?: return@withContext null
        _ui.update {
            if (it.serverEpoch != state.serverEpoch || (!force && it.usages[profileId] !== state.usages[profileId])) it
            else it.copy(usages = it.usages + (profileId to u))
        }
        u.takeIf { _ui.value.serverEpoch == state.serverEpoch }
    }

    fun openChat(profileId: String, projectName: String, chatId: String?, fromNotification: Boolean = false) {
        flushPendingDraft()
        openChatJob?.cancel()
        demoTimerJob?.cancel()
        closeChatSocketQuietly("Switching chat")
        val serverId = _ui.value.activeServer?.id
        val opening = ActiveChatScope(profileId, projectName, chatId)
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
                activeChat = opening,
                syncedDraft = null,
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
        scope.launch { syncDraftFromServer(profileId, projectName, chatId) }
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
            if (_ui.value.activeChat?.editorKey != opening.editorKey) return@launch
            val activeScope = opening.copy(chatId = session.chat ?: chatId, sessionId = session.id)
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
        val opening = ActiveChatScope(profileId, projectName, chatId)
        _ui.update {
            it.copy(
                split = SplitChatState(
                    scope = opening,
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
            if (_ui.value.split.scope?.editorKey != opening.editorKey) return@launch
            val sScope = opening.copy(chatId = session.chat ?: chatId, sessionId = session.id)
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
        closeChatSocketQuietly("Demo")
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
        flushPendingDraft()
        openChatJob?.cancel()
        chatViewing = false
        chatSocket?.send(JSONObject().put("viewing", false).toString())
        closeChatSocketQuietly("Detached")
        _ui.update { it.copy(chatConnection = "idle") }
    }

    fun closeChat() {
        flushPendingDraft()
        openChatJob?.cancel()
        demoTimerJob?.cancel()
        chatViewing = false
        chatSocket?.send(JSONObject().put("viewing", false).toString())
        closeChatSocketQuietly("Closed")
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
        val ws = chatSocket
        val sentViewing = ws?.send(JSONObject().put("viewing", viewing).toString()) == true
        if (changed && viewing && appInForeground && chatReconnectJob?.isActive != true) {
            if (sentViewing) syncChat()
            else _ui.value.activeChat?.takeIf { !it.isDemo }?.sessionId?.let { forceReconnectChat(it) }
        }
    }

    fun setSplitChatViewing(viewing: Boolean) {
        splitChatViewing = viewing
        splitSocket?.send(JSONObject().put("viewing", viewing).toString())
    }

    fun syncChat() {
        val active = _ui.value.activeChat?.takeIf { !it.isDemo } ?: return
        val sessionId = active.sessionId ?: return
        val ws = chatSocket
        val gen = chatSocketGen
        val sent = ws?.send(JSONObject().put("sync", true).toString()) == true
        if (!sent) {
            forceReconnectChat(sessionId)
            return
        }
        armChatSyncTimeout(sessionId, gen)
    }

    private fun draftSkillsStorageKey(key: String) = "__skills__|$key"

    private fun parseSkillsJson(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun peekDraft(profileId: String, projectName: String, chatId: String?): String? {
        val serverId = _ui.value.activeServer?.id ?: return null
        val fullKey = "$serverId|$profileId/$projectName/${chatId ?: "new"}"
        return synchronized(draftCursorsLock) { drafts[fullKey]?.text }
    }

    fun peekDraftSkills(profileId: String, projectName: String, chatId: String?): List<String>? {
        val serverId = _ui.value.activeServer?.id ?: return null
        val fullKey = "$serverId|$profileId/$projectName/${chatId ?: "new"}"
        return synchronized(draftCursorsLock) { drafts[fullKey]?.skills }
    }

    suspend fun loadDraftBundle(profileId: String, projectName: String, chatId: String?): SyncedDraft = withContext(Dispatchers.IO) {
        val serverId = _ui.value.activeServer?.id ?: return@withContext SyncedDraft()
        val key = "$profileId/$projectName/${chatId ?: "new"}"
        val fullKey = "$serverId|$key"
        synchronized(draftCursorsLock) {
            drafts[fullKey]?.let { return@withContext it }
        }
        draftDbMutex.withLock {
            val text = db.dao().loadDraftEntity(serverId, key)
            val skills = db.dao().loadDraftEntity(serverId, draftSkillsStorageKey(key))
            val saved = SyncedDraft(key, text?.text.orEmpty(), parseSkillsJson(skills?.text), maxOf(text?.updatedAt ?: 0L, skills?.updatedAt ?: 0L))
            synchronized(draftCursorsLock) { drafts.getOrPut(fullKey) { saved } }
        }
    }

    fun isCurrentDraft(draft: SyncedDraft): Boolean = synchronized(draftCursorsLock) {
        drafts["${_ui.value.activeServer?.id}|${draft.scopeKey}"] == draft
    }

    suspend fun loadDraft(profileId: String, projectName: String, chatId: String?): String =
        loadDraftBundle(profileId, projectName, chatId).text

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

    fun saveDraft(
        profileId: String,
        projectName: String,
        chatId: String?,
        text: String,
        skills: List<String>? = null,
    ) {
        val serverId = _ui.value.activeServer?.id ?: return
        val key = "$profileId/$projectName/${chatId ?: "new"}"
        val fullKey = "$serverId|$key"
        synchronized(draftCursorsLock) {
            val previous = drafts[fullKey] ?: SyncedDraft(key)
            val next = previous.edited(text, skills ?: previous.skills, System.currentTimeMillis())
            cacheDraft(serverId, next)
            scheduleDraftUpload(serverId, next)
        }
    }

    private fun cacheDraft(serverId: String, draft: SyncedDraft) {
        val fullKey = "$serverId|${draft.scopeKey}"
        pendingDraftJobs.remove(fullKey)?.cancel()
        drafts[fullKey] = draft
        if (draft.text.isEmpty()) draftCursors.remove(fullKey)
        persistenceScope.launch {
            draftDbMutex.withLock {
                if (synchronized(draftCursorsLock) { drafts[fullKey] } != draft) return@withLock
                db.dao().saveDraftPair(
                    DraftEntity(serverId, draft.scopeKey, draft.text, draft.updatedAt),
                    DraftEntity(serverId, draftSkillsStorageKey(draft.scopeKey), JSONArray(draft.skills).toString(), draft.updatedAt),
                )
            }
        }
    }

    private fun scheduleDraftUpload(serverId: String, draft: SyncedDraft, delayMs: Long = 800L) {
        val fullKey = "$serverId|${draft.scopeKey}"
        pendingDraftJobs.remove(fullKey)?.cancel()
        pendingDraftJobs[fullKey] = scope.launch {
            delay(delayMs)
            // Even an empty draft is a pending write. Back off while offline and
            // abandon the retry immediately when a newer edit replaces it.
            var waitMs = 2_000L
            for (attempt in 0..5) {
                currentCoroutineContext().ensureActive()
                if (uploadDraftToServer(serverId, draft) || !appInForeground || attempt == 5) break
                delay(waitMs)
                waitMs = (waitMs * 2).coerceAtMost(60_000L)
            }
            synchronized(draftCursorsLock) {
                if (pendingDraftJobs[fullKey] === coroutineContext[Job]) pendingDraftJobs.remove(fullKey)
            }
        }
    }

    fun flushPendingDraft() {
        val serverId = _ui.value.activeServer?.id ?: return
        synchronized(draftCursorsLock) {
            for (key in pendingDraftJobs.keys.toList()) {
                drafts[key]?.let { scheduleDraftUpload(serverId, it, delayMs = 0) }
            }
        }
    }

    private fun uploadDraftToServer(serverId: String, draft: SyncedDraft): Boolean {
        val server = _ui.value.activeServer?.takeIf { it.id == serverId } ?: return false
        if (!isCurrentDraft(draft)) return true
        val token = store.loadToken(serverId) ?: return false
        val (profile, project, chat) = draft.scopeKey.split('/', limit = 3)
        return runCatching {
            api.saveDraft(server.baseUrl, token, profile, project, chat, draft.text, draft.skills, draft.updatedAt)
        }.isSuccess
    }

    suspend fun syncDraftFromServer(profileId: String, projectName: String, chatId: String?): Boolean = withContext(Dispatchers.IO) {
        val epoch = _ui.value.serverEpoch
        val server = _ui.value.activeServer ?: return@withContext false
        val token = store.loadToken(server.id) ?: return@withContext false
        val local = loadDraftBundle(profileId, projectName, chatId)
        val remote = runCatching {
            api.getDraft(server.baseUrl, token, profileId, projectName, chatId)
        }.getOrNull() ?: return@withContext false
        currentCoroutineContext().ensureActive()
        val fullKey = "${server.id}|${local.scopeKey}"
        val upload = synchronized(draftCursorsLock) {
            if (_ui.value.serverEpoch != epoch) return@withContext false
            val current = drafts[fullKey] ?: return@withContext false
            when (decideDraftSync(local, current, remote)) {
                DraftSync.ACCEPT -> {
                    cacheDraft(server.id, remote)
                    _ui.update { if (it.serverEpoch == epoch) it.copy(syncedDraft = remote) else it }
                    null
                }
                DraftSync.UPLOAD -> current
                DraftSync.KEEP -> null
            }
        }
        upload == null || uploadDraftToServer(server.id, upload)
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
        val state = _ui.value
        val serverId = state.activeServer?.id ?: return false
        val sessionId = active.sessionId ?: return false
        val key = "${active.profileId}/${active.projectName}/${active.draftChatId ?: "new"}"
        val current = synchronized(draftCursorsLock) { drafts["$serverId|$key"] }
        val version = current?.takeIf { it.text == text && it.skills == skills }?.updatedAt ?: 0L
        val ok = deliver(active, text, files, skills, queue, version)
        if (ok && state.serverEpoch == _ui.value.serverEpoch) {
            synchronized(draftCursorsLock) {
                val draft = drafts["$serverId|$key"]
                val cleared = draft?.acknowledge(version, text, skills)
                if (cleared != null && version > 0) cacheDraft(serverId, cleared)
                if (draft == null || cleared != null || (draft.text.isEmpty() && draft.skills.isEmpty())) {
                    _ui.update {
                        val now = it.activeChat
                        if (now?.editorKey == active.editorKey && now.chatId != null) {
                            it.copy(activeChat = now.copy(draftChatId = now.chatId))
                        } else it
                    }
                }
            }
            if (_ui.value.activeChat?.sessionId == sessionId) {
                if (chatSocket == null || _ui.value.chatConnection != "open") forceReconnectChat(sessionId)
                else armChatSyncTimeout(sessionId, chatSocketGen, delayMs = 2_500L)
            }
        }
        return ok
    }

    private suspend fun deliver(
        active: ActiveChatScope,
        text: String,
        files: List<AttachmentDraft>,
        skills: List<String>,
        queue: Boolean,
        version: Long?,
        split: Boolean = false,
    ): Boolean {
        val sid = active.sessionId ?: return false
        val serverId = _ui.value.activeServer?.id ?: return false
        val scopeKey = "$serverId|$split|${active.profileId}/${active.projectName}/${active.draftChatId ?: "new"}"
        var ambiguous = false
        var missing = false
        val ok = runAuthed { base, tok ->
            val fingerprint = promptFingerprint(text, files, skills, queue, version)
            val id = attempts.begin(scopeKey, fingerprint)
            try {
                api.sendPrompt(base, tok, sid, text, files, skills, queue, id, version, active.draftChatId == null)
                attempts.finish(scopeKey, id)
                true
            } catch (e: Exception) {
                missing = e is UtaruException && e.code == "UTR-034"
                ambiguous = isAmbiguousSend(e)
                if (!ambiguous) attempts.finish(scopeKey, id)
                throw e
            }
        } == true
        if (!ok && (ambiguous || missing)) {
            // A dropped HTTP response does not imply the server rejected the
            // prompt. Reconcile the history and queue without another POST.
            val same = if (split) _ui.value.split.scope?.editorKey else _ui.value.activeChat?.editorKey
            if (same == active.editorKey) {
                val snapshot = if (!missing) recoverySnapshot(sid) { missing = true } else null
                if (split && _ui.value.split.scope?.sessionId == sid) {
                    if (snapshot != null) applySplitPacket(snapshot) else if (missing && active.chatId != null) reattachSplitChat(active)
                } else if (!split && _ui.value.activeChat?.sessionId == sid) {
                    if (snapshot != null) applyChatPacket(snapshot) else if (missing && active.chatId != null) reattachActiveChat(active)
                }
                if (ambiguous) setError(i18n(2300))
            }
        }
        return ok
    }

    suspend fun sendSplitPrompt(text: String): Boolean {
        val active = _ui.value.split.scope ?: return false
        return deliver(active, text, emptyList(), emptyList(), false, null, split = true)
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
        val payload = JSONObject().apply { for (key in extra.keys()) put(key, extra.get(key)) }.put("id", sessionId)
        val res = runAuthed { base, tok -> api.chatAction(base, tok, action, payload) }
        if (res != null && (action == "fork" || (action == "edit" && res.optBoolean("forked")))) {
            if (_ui.value.activeChat?.editorKey != active.editorKey) return res
            val chat = if (res.isNull("chat")) null else res.optString("chat").takeIf { it.isNotBlank() }
            val profile = res.optString("profile", active.profileId)
            val project = res.optString("project", active.projectName)
            val text = if (res.isNull("text")) "" else res.optString("text")
            openChat(profile, project, chat)
            if (text.isNotBlank()) {
                val opening = _ui.value.activeChat
                openChatJob?.join()
                val target = _ui.value.activeChat
                if (target != null && target.editorKey == opening?.editorKey) {
                    if (target.sessionId == null || !deliver(target, text, emptyList(), emptyList(), false, null)) {
                        receiveSharedInput(text, emptyList())
                        return null
                    }
                }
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
        stoppingChatId = sessionId
        try {
            runAuthed { base, tok -> api.stopSession(base, tok, sessionId) } ?: return
            if (_ui.value.activeChat?.editorKey == active.editorKey) closeChat()
        } finally {
            if (stoppingChatId == sessionId) stoppingChatId = null
        }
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
        if (activeSid != null) closeChatSocketQuietly("Restarting chat")
        for (sid in toStop) {
            if (_ui.value.serverEpoch != st.serverEpoch) return
            val stopped = runAuthed { base, tok -> api.stopSession(base, tok, sid) }
            if (stopped == null) {
                if (activeSid != null && _ui.value.activeChat?.editorKey == st.activeChat.editorKey) forceReconnectChat(activeSid)
                return
            }
        }
        refreshState()
        if (_ui.value.serverEpoch == st.serverEpoch && _ui.value.activeChat?.editorKey == st.activeChat?.editorKey) {
            openChat(profileId, projectName, chatId)
        }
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

    // A reverse proxy can return its own 401. Only a confirmed revocation should remove local data.
    private fun verifySocketAuth(serverId: String, token: String) {
        scope.launch {
            if (_ui.value.activeServer?.id == serverId && store.loadToken(serverId) == token) {
                runAuthed { base, tok -> api.info(base, tok) }
            }
        }
    }

    @Synchronized
    private fun connectEvents() {
        if (!appInForeground) return
        eventsReconnectJob?.cancel()
        eventsSocket?.close(1000, "Reconnect")
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id) ?: return
        eventsProcessor?.cancel()
        val packets = Channel<JSONObject>(capacity = 256)
        eventsSocket = api.openEventsSocket(
            server.baseUrl,
            token,
            object : UtaruSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (eventsSocket !== webSocket) return
                    appEventsActive = true
                    _ui.update { it.copy(eventsConnected = true, offlineMode = false) }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (eventsSocket !== webSocket) return
                    val packet = runCatching { JSONObject(text) }.getOrNull()
                    if (packet == null || packets.trySend(packet).isFailure) eventsOutOfSync(webSocket)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (eventsSocket !== webSocket) return
                    packets.close()
                    eventsSocket = null
                    appEventsActive = false
                    _ui.update { it.copy(eventsConnected = false) }
                    if (code == 4001) {
                        scope.launch { wipeServerCredentials(server.id, token) }
                    } else {
                        scheduleEventsReconnect()
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (eventsSocket !== webSocket) return
                    packets.close()
                    eventsSocket = null
                    appEventsActive = false
                    _ui.update { it.copy(eventsConnected = false) }
                    if (response?.code == 401) verifySocketAuth(server.id, token)
                    scheduleEventsReconnect(socketRetryMs(response?.header("Retry-After"), 4_000L))
                }
            },
        )
        val socket = eventsSocket ?: return
        eventsProcessor = scope.launch {
            for (packet in packets) {
                if (eventsSocket !== socket) break
                val ok = try {
                    handleEventsPacket(server.id, socket, packet)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
                if (!ok) {
                    eventsOutOfSync(socket)
                    break
                }
            }
        }
    }

    @Synchronized
    private fun eventsOutOfSync(socket: WebSocket) {
        if (eventsSocket !== socket) return
        eventsSocket = null
        appEventsActive = false
        socket.cancel()
        _ui.update { it.copy(eventsConnected = false) }
        scheduleEventsReconnect()
    }

    private suspend fun handleEventsPacket(serverId: String, socket: WebSocket, o: JSONObject): Boolean {
        when (o.optString("type")) {
            "ready" -> {
                val saved = _ui.value.activeServer?.lastCursor.orEmpty()
                val afterStartup = _ui.value.error?.startsWith("UTR-690") == true
                if (saved.isEmpty()) {
                    if (!applyDomainChanges(listOf("state", "drafts"))) return false
                } else {
                    val delta = runAuthed { base, tok -> api.changes(base, tok, saved) } ?: return false
                    if (delta.reset) {
                        if (!applyDomainChanges(listOf("state", "usage", "appearance", "voice", "notifications", "drafts"))) return false
                        val active = _ui.value.activeChat
                        if (active != null && !active.isDemo && !reattachActiveChat(active)) return false
                        val split = _ui.value.split.scope
                        if (split != null && !reattachSplitChat(split)) return false
                    } else if (!applyDomainChanges(delta.domains + "drafts")) return false
                }
                if (afterStartup && eventsSocket === socket) {
                    _ui.update { if (it.error?.startsWith("UTR-690") == true) it.copy(error = null) else it }
                    refreshAll()
                }
            }
            "changed" -> {
                val domains = o.optJSONArray("domains")?.let { arr -> List(arr.length()) { arr.optString(it) } } ?: return false
                if (!applyDomainChanges(domains)) return false
            }
            "notification" -> {
                val channel = _ui.value.activeServer?.let { store.notificationChannel(it.id) } ?: _ui.value.notificationChannel
                if (!NotificationHelper.shouldShowDirectSocketAlert(channel) || !store.notificationsEnabled(serverId)) return true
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
                        serverId,
                        o.optString("botId"),
                        o.optString("taskId"),
                    )
                }
                return true
            }
            else -> return true
        }
        val cursor = o.optString("cursor")
        synchronized(this) {
            if (socket !== eventsSocket || serverId != _ui.value.activeServer?.id) return false
            if (cursor.isNotEmpty()) {
                store.updateCursor(serverId, cursor)
                _ui.update { it.copy(activeServer = it.activeServer?.copy(lastCursor = cursor)) }
            }
        }
        return true
    }

    private suspend fun applyDomainChanges(domains: List<String>): Boolean {
        val set = domains.toSet()
        val stateDomains = setOf(
            "state", "projects", "project-lists", "profiles", "chats", "bots",
            "preferences", "security", "policy", "auth", "cli", "recovery", "sessions", "schedule", "proxy",
        )
        var ok = true
        if (set.any { it in stateDomains } && refreshState() == null) ok = false
        if ("usage" in set) {
            for (profile in _ui.value.state.profiles) {
                if (profile.provider != "antigravity" && !profile.signedIn) continue
                if (refreshUsage(profile.id, false) == null) ok = false
            }
        }
        if ("appearance" in set && !refreshAppearance()) ok = false
        if ("voice" in set && !refreshVoiceConfig()) ok = false
        if ("notifications" in set && !refreshNotificationSettings()) ok = false
        if ("drafts" in set) {
            val active = _ui.value.activeChat
            if (active != null && !active.isDemo && !syncDraftFromServer(active.profileId, active.projectName, active.draftChatId)) ok = false
        }
        return ok
    }

    private fun scheduleEventsReconnect(delayMs: Long = 4_000L) {
        if (!appInForeground) return
        eventsReconnectJob?.cancel()
        eventsReconnectJob = scope.launch {
            delay(delayMs)
            if (appInForeground && _ui.value.authenticated) connectEvents()
        }
    }

    private fun clearChatWatchdogs() {
        chatHeartbeatJob?.cancel()
        chatHeartbeatJob = null
        chatPongTimeoutJob?.cancel()
        chatPongTimeoutJob = null
        chatSyncTimeoutJob?.cancel()
        chatSyncTimeoutJob = null
    }

    private fun closeChatSocketOnly(reason: String) {
        chatSocketGen++
        clearChatWatchdogs()
        val old = chatSocket
        chatSocket = null
        old?.close(1000, reason)
    }

    private fun closeChatSocketQuietly(reason: String) {
        chatReconnectJob?.cancel()
        chatReconnectJob = null
        chatReconnectSessionId = null
        closeChatSocketOnly(reason)
    }

    private fun armChatSyncTimeout(sessionId: String, gen: Long, delayMs: Long = 5_000L) {
        chatSyncTimeoutJob?.cancel()
        chatSyncTimeoutJob = scope.launch {
            delay(delayMs)
            if (appInForeground && chatSocketGen == gen && _ui.value.activeChat?.sessionId == sessionId) {
                forceReconnectChat(sessionId)
            }
        }
    }

    private fun startChatHeartbeat(sessionId: String, ws: WebSocket, gen: Long) {
        chatHeartbeatJob?.cancel()
        if (!appInForeground) return
        chatHeartbeatJob = scope.launch {
            while (appInForeground && chatSocketGen == gen && _ui.value.activeChat?.sessionId == sessionId && _ui.value.authenticated) {
                val busy = isRunningSessionStatus(_ui.value.chatInfo?.status)
                delay(if (busy) 8_000L else 18_000L)
                if (!appInForeground || chatSocketGen != gen || _ui.value.activeChat?.sessionId != sessionId) break
                val now = System.currentTimeMillis()
                // While busy, if no web-chat update arrived for 10s, request a full sync to catch any dropped frame
                if (busy && now - chatLastPacketAtMs >= 10_000L) {
                    val sentSync = ws.send(JSONObject().put("sync", true).toString())
                    if (!sentSync) {
                        forceReconnectChat(sessionId)
                        break
                    }
                    armChatSyncTimeout(sessionId, gen)
                    continue
                }
                if (now - chatLastMessageAtMs < 7_000L) continue
                val sentPing = ws.send(JSONObject().put("ping", true).toString())
                if (!sentPing) {
                    forceReconnectChat(sessionId)
                    break
                }
                chatPongTimeoutJob?.cancel()
                chatPongTimeoutJob = scope.launch {
                    delay(6_000)
                    if (appInForeground && chatSocketGen == gen && _ui.value.activeChat?.sessionId == sessionId) {
                        forceReconnectChat(sessionId)
                    }
                }
            }
        }
    }

    // A missing session is expected after a restart. A timeout does not mean the session was lost.
    private suspend fun recoverySnapshot(sessionId: String, onMissing: () -> Unit): ChatPacket? =
        runAuthed { base, token ->
            try {
                api.chatSnapshot(base, token, sessionId)
            } catch (e: UtaruException) {
                if (e.code != "UTR-034") throw e
                onMissing()
                null
            }
        }

    private suspend fun syncChatOrSnapshot(sessionId: String) {
        val active = _ui.value.activeChat?.takeIf { !it.isDemo && it.sessionId == sessionId } ?: return
        var missing = false
        val snap = recoverySnapshot(sessionId) { missing = true }
        if (!active.matches(_ui.value.activeChat)) return
        if (snap != null) applyChatPacket(snap)
        else if (missing) reattachActiveChat(active)
    }

    private suspend fun reattachSplitChat(split: ActiveChatScope): Boolean = splitReattach.withLock {
        if (split.sessionId == null || !split.matches(_ui.value.split.scope)) return@withLock true
        val session = runAuthed { base, tok ->
            api.startSession(base, tok, split.profileId, split.projectName, split.chatId)
        } ?: return@withLock false
        _ui.update { state ->
            val current = state.split.scope
            if (current == null || !split.matches(current)) state else {
                val updated = current.copy(chatId = session.chat ?: current.chatId, sessionId = session.id)
                state.copy(split = state.split.copy(scope = updated, info = session))
            }
        }
        connectSplitSocket(session.id)
        true
    }

    private suspend fun reattachActiveChat(active: ActiveChatScope, fromReconnect: Boolean = false): Boolean = activeReattach.withLock {
        if (active.sessionId == null || !active.matches(_ui.value.activeChat)) return@withLock true
        val session = runAuthed { base, tok ->
            api.startSession(base, tok, active.profileId, active.projectName, active.chatId)
        } ?: return@withLock false
        _ui.update { state ->
            val current = state.activeChat
            if (current == null || !active.matches(current)) state else {
                val updated = current.copy(chatId = session.chat ?: current.chatId, sessionId = session.id)
                state.copy(activeChat = updated, chatInfo = session)
            }
        }
        connectChatSocket(session.id, fromReconnect = fromReconnect)
        true
    }

    private fun forceReconnectChat(sessionId: String) {
        val active = _ui.value.activeChat?.takeIf { !it.isDemo && it.sessionId == sessionId } ?: return
        if (!_ui.value.authenticated) return
        if (chatReconnectJob?.isActive == true && chatReconnectSessionId == sessionId) return
        chatReconnectJob?.cancel()
        chatReconnectSessionId = sessionId
        closeChatSocketOnly("Force reconnect")
        _ui.update { it.copy(chatConnection = "reconnecting") }
        var needsRetry = false
        val job = scope.launch {
            var missing = false
            val snap = recoverySnapshot(sessionId) { missing = true }
            if (!active.matches(_ui.value.activeChat)) return@launch
            if (!missing) {
                if (snap != null) applyChatPacket(snap)
                connectChatSocket(sessionId, fromReconnect = true)
            } else {
                val ok = reattachActiveChat(active, fromReconnect = true)
                if (!ok && appInForeground && _ui.value.activeChat?.sessionId == sessionId && _ui.value.authenticated) {
                    needsRetry = true
                }
            }
        }
        chatReconnectJob = job
        job.invokeOnCompletion {
            if (chatReconnectJob === job) {
                chatReconnectJob = null
                chatReconnectSessionId = null
            }
            if (needsRetry && appInForeground && _ui.value.activeChat?.sessionId == sessionId && _ui.value.authenticated) {
                scheduleChatReconnect(sessionId, missingSession = true)
            }
        }
    }

    @Synchronized
    private fun connectChatSocket(sessionId: String, fromReconnect: Boolean = false) {
        if (!appInForeground || _ui.value.activeChat?.sessionId != sessionId) return
        if (fromReconnect) closeChatSocketOnly("Reconnect") else closeChatSocketQuietly("Reconnect")
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id) ?: return
        val gen = ++chatSocketGen
        val now = System.currentTimeMillis()
        chatLastMessageAtMs = now
        chatLastPacketAtMs = now
        val listener = object : UtaruSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (chatSocketGen != gen) return
                val openedAt = System.currentTimeMillis()
                chatLastMessageAtMs = openedAt
                chatLastPacketAtMs = openedAt
                _ui.update { it.copy(chatConnection = "open") }
                webSocket.send(JSONObject().put("viewing", chatViewing).toString())
                startChatHeartbeat(sessionId, webSocket, gen)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (chatSocketGen != gen) return
                chatLastMessageAtMs = System.currentTimeMillis()
                chatPongTimeoutJob?.cancel()
                val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                when (o.optString("type")) {
                    "pong" -> Unit
                    "web-chat" -> {
                        chatLastPacketAtMs = System.currentTimeMillis()
                        chatSyncTimeoutJob?.cancel()
                        runCatching { applyChatPacket(JsonParsers.parseChatPacket(o)) }
                    }
                    "web-chat-closed" -> {
                        clearChatWatchdogs()
                        val err = o.optString("error").takeIf { it.isNotBlank() && it != "null" }
                        val reason = if (stoppingChatId == sessionId) null else err ?: i18n(2454)
                        _ui.update { it.endChat(sessionId, splitPane = false, reason = reason) }
                        scope.launch { refreshState() }
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (chatSocketGen != gen) return
                chatSocket = null
                clearChatWatchdogs()
                if (code == 4001) {
                    scope.launch { wipeServerCredentials(server.id, token) }
                } else if (_ui.value.activeChat?.sessionId == sessionId) {
                    _ui.update { it.copy(chatConnection = "reconnecting") }
                    scheduleChatReconnect(sessionId)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (chatSocketGen != gen) return
                chatSocket = null
                clearChatWatchdogs()
                if (response?.code == 401) verifySocketAuth(server.id, token)
                if (_ui.value.activeChat?.sessionId == sessionId) {
                    _ui.update { it.copy(chatConnection = "reconnecting") }
                    scheduleChatReconnect(sessionId, missingSession = response?.code == 404,
                        initialDelay = socketRetryMs(response?.header("Retry-After"), 1_400L))
                }
            }
        }
        chatSocket = api.openChatSocket(server.baseUrl, token, sessionId, listener)
    }

    @Synchronized
    private fun connectSplitSocket(sessionId: String) {
        if (!appInForeground || _ui.value.split.scope?.sessionId != sessionId) return
        splitReconnectJob?.cancel()
        splitSocket?.close(1000, "Reconnect split")
        val server = _ui.value.activeServer ?: return
        val token = store.loadToken(server.id) ?: return
        splitSocket = api.openChatSocket(
            server.baseUrl,
            token,
            sessionId,
            object : UtaruSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (splitSocket !== webSocket) return
                    _ui.update { it.copy(split = it.split.copy(connection = "open")) }
                    webSocket.send(JSONObject().put("viewing", splitChatViewing).toString())
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (splitSocket !== webSocket) return
                    val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                    when (o.optString("type")) {
                        "web-chat" -> runCatching { applySplitPacket(JsonParsers.parseChatPacket(o)) }
                        "web-chat-closed" -> {
                            val err = o.optString("error").takeIf { it.isNotBlank() && it != "null" }
                            _ui.update { it.endChat(sessionId, splitPane = true, reason = err ?: i18n(2454)) }
                        }
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (splitSocket !== webSocket) return
                    splitSocket = null
                    if (code == 4001) scope.launch { wipeServerCredentials(server.id, token) }
                    else scheduleSplitReconnect(sessionId, false)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (splitSocket !== webSocket) return
                    splitSocket = null
                    if (response?.code == 401) verifySocketAuth(server.id, token)
                    scheduleSplitReconnect(sessionId, response?.code == 404, socketRetryMs(response?.header("Retry-After"), 3_000L))
                }
            },
        )
    }

    private fun scheduleSplitReconnect(sessionId: String, missing: Boolean, delayMs: Long = 3_000L) {
        val split = _ui.value.split.scope?.takeIf { it.sessionId == sessionId } ?: return
        if (!appInForeground) return
        _ui.update { if (!split.matches(it.split.scope)) it else it.copy(split = it.split.copy(connection = "reconnecting")) }
        splitReconnectJob?.cancel()
        splitReconnectJob = scope.launch {
            while (appInForeground && _ui.value.authenticated) {
                delay(delayMs)
                if (!appInForeground || !split.matches(_ui.value.split.scope)) break
                if (missing) {
                    if (reattachSplitChat(split)) break
                } else {
                    connectSplitSocket(sessionId)
                    break
                }
            }
        }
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
                        forkTurn = item.forkTurn ?: prev.forkTurn,
                        editTurn = if (item.raw.has("editTurn")) item.editTurn else prev.editTurn,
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
            val immediate = packet.full || !isRunningSessionStatus(packet.info?.status ?: _ui.value.chatInfo?.status)
            chatDbSaveJob?.cancel()
            chatDbSaveJob = scope.launch {
                if (!immediate) delay(650)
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

    private fun scheduleChatReconnect(sessionId: String, missingSession: Boolean = false, initialDelay: Long = 1_400L) {
        if (!appInForeground) return
        chatReconnectJob?.cancel()
        chatReconnectSessionId = sessionId
        val job = scope.launch {
            var attempt = 0
            while (appInForeground && _ui.value.authenticated) {
                val backoffMs = when (attempt++) {
                    0 -> initialDelay
                    1 -> 2_500L
                    else -> 5_000L
                }
                delay(backoffMs)
                val active = _ui.value.activeChat
                if (active == null || active.isDemo || active.sessionId != sessionId || !appInForeground || !_ui.value.authenticated) break
                if (missingSession) {
                    if (reattachActiveChat(active, fromReconnect = true)) break
                } else {
                    connectChatSocket(sessionId, fromReconnect = true)
                    break
                }
            }
        }
        chatReconnectJob = job
        job.invokeOnCompletion {
            if (chatReconnectJob === job) {
                chatReconnectJob = null
                chatReconnectSessionId = null
            }
        }
    }

    @Synchronized
    private fun disconnectSockets() {
        chatSocketGen++
        appEventsActive = false
        eventsProcessor?.cancel()
        eventsReconnectJob?.cancel()
        chatReconnectJob?.cancel()
        clearChatWatchdogs()
        chatDbSaveJob?.cancel()
        splitReconnectJob?.cancel()
        openChatJob?.cancel()
        openSplitJob?.cancel()
        demoTimerJob?.cancel()
        val ev = eventsSocket; eventsSocket = null; ev?.close(1000, "Disconnect")
        val ch = chatSocket; chatSocket = null; ch?.close(1000, "Disconnect")
        val sp = splitSocket; splitSocket = null; sp?.close(1000, "Disconnect")
    }

    private fun formatError(e: Exception): String = when (e) {
        is UtaruException -> {
            val req = e.requestId?.let { " [$it]" }.orEmpty()
            val message = when (e.code) {
                "UTM-009", "UTR-245" -> i18n(1335)
                "UTR-685" -> i18n(2301)
                "UTR-686" -> i18n(2302)
                "UTR-688" -> i18n(2303)
                else -> serverErrorLabel(e.code)?.let { i18n(it) } ?: e.message
            }
            "${e.code} · $message$req"
        }
        is IOException -> "UTM-004 · ${e.message ?: "Network request failed"}"
        is JSONException -> "UTM-003 · ${e.message ?: "Invalid server response"}"
        else -> "UTM-099 · ${e.javaClass.simpleName}: ${e.message ?: "Unexpected error"}"
    }
}
