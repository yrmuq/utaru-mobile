package io.github.yrmuq.utaru.mobile

import androidx.compose.foundation.layout.statusBarsPadding
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.AttachmentDraft
import io.github.yrmuq.utaru.mobile.data.AttachmentInput
import io.github.yrmuq.utaru.mobile.data.NotificationTarget
import io.github.yrmuq.utaru.mobile.data.NotificationHelper
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.ui.AccountLoginDialog
import io.github.yrmuq.utaru.mobile.ui.AuthScreen
import io.github.yrmuq.utaru.mobile.ui.BiometricLockScreen
import io.github.yrmuq.utaru.mobile.ui.BotChatWorkspace
import io.github.yrmuq.utaru.mobile.ui.BotSettingsDialog
import io.github.yrmuq.utaru.mobile.ui.ChatRecoveryDialog
import io.github.yrmuq.utaru.mobile.ui.ChatScreen
import io.github.yrmuq.utaru.mobile.ui.GitHubProjectsView
import io.github.yrmuq.utaru.mobile.ui.rememberGitHubProjectsController
import io.github.yrmuq.utaru.mobile.ui.LocalUtaruColors
import io.github.yrmuq.utaru.mobile.ui.ProjectDiffDialog
import io.github.yrmuq.utaru.mobile.ui.SecurityJournalDialog
import io.github.yrmuq.utaru.mobile.ui.SettingsScreen
import io.github.yrmuq.utaru.mobile.ui.SidebarContent
import io.github.yrmuq.utaru.mobile.ui.SidebarCreateAction
import io.github.yrmuq.utaru.mobile.ui.SidebarMode
import io.github.yrmuq.utaru.mobile.ui.SplitChatPane
import io.github.yrmuq.utaru.mobile.ui.ThemeEditorDialog
import io.github.yrmuq.utaru.mobile.ui.UtaruConfirmDialog
import io.github.yrmuq.utaru.mobile.ui.UtaruTheme
import io.github.yrmuq.utaru.mobile.ui.UtaruTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : FragmentActivity() {
    private val notifPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: UtaruRepository
    private var appResumed by mutableStateOf(false)
    private var pendingRoute by mutableStateOf<NotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repo = (application as UtaruApplication).repository

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (savedInstanceState == null) handleIncomingIntent(intent)

        setContent {
            val state by repo.ui.collectAsState()
            UtaruTheme(
                themePreference = state.theme,
                customThemes = state.appearance.themes,
                builtInThemes = state.appearance.builtInThemes,
                syncDeviceTheme = state.syncDeviceTheme,
                lightThemePreference = state.themeLight,
                darkThemePreference = state.themeDark,
                materialYou = state.materialYou,
                chatFont = state.chatFont,
                chatFontSizeSp = state.chatFontSize,
                devMetrics = state.devMetrics,
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = LocalUtaruColors.current.background) {
                    when {
                        state.authenticated && state.biometricLock && !state.unlocked -> {
                            LaunchedEffect(Unit) {
                                repo.setChatViewing(false)
                                repo.setSplitChatViewing(false)
                            }
                            BiometricLockScreen(repo = repo, onUnlockRequest = ::promptBiometric)
                        }
                        !state.authenticated || state.addingServer -> {
                            LaunchedEffect(Unit) {
                                repo.setChatViewing(false)
                                repo.setSplitChatViewing(false)
                            }
                            BackHandler(enabled = state.authenticated && state.addingServer) {
                                repo.cancelAddServerMode()
                            }
                            AuthScreen(state = state, repo = repo)
                        }
                        else -> key(state.serverEpoch) {
                            UtaruWorkspaceShell(
                                state = state,
                                repo = repo,
                                appResumed = appResumed,
                                pendingRoute = pendingRoute,
                                onRouteConsumed = { pendingRoute = null },
                                onSyncBgService = ::syncBackgroundService,
                            )
                        }
                    }
                }
            }
        }

        if (repo.ui.value.authenticated && repo.ui.value.biometricLock && !repo.ui.value.unlocked) {
            promptBiometric()
        }
        syncBackgroundService()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        appResumed = true
        repo.onAppResume()
        syncBackgroundService()
    }

    override fun onPause() {
        super.onPause()
        appResumed = false
        repo.onAppPause()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            repo.onAppStop()
        }
    }

    override fun onDestroy() {
        ioScope.cancel()
        super.onDestroy()
    }

    private fun syncBackgroundService() {
        NotificationHelper.syncBackgroundService(this, repo.ui.value.authenticated, repo.store)
    }

    private fun promptBiometric() {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            repo.setUnlocked(true)
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    repo.setUnlocked(true)
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(repo.i18n(2007))
            .setSubtitle(repo.i18n(2008))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        val link = intent.data?.takeIf {
            intent.action == Intent.ACTION_VIEW && it.scheme == "utaru" && it.host == "chat" && it.isHierarchical
        }
        if (link != null || intent.action == "io.github.yrmuq.utaru.mobile.OPEN_ALERT") {
            fun field(key: String) = (if (link != null) link.getQueryParameter(key) else intent.getStringExtra(key))
                .orEmpty().takeUnless { it == "null" }.orEmpty()
            val source = if (link != null) repo.ui.value.activeServer?.id.orEmpty() else field("serverId")
            val route = NotificationTarget(source, field("profile"), field("project"), field("chat"), field("botId"), field("taskId"))
            if (route.chat.isBlank() && route.botId.isBlank() && link == null) return
            if (source.isNotBlank() && source != repo.ui.value.activeServer?.id && repo.ui.value.servers.any { it.id == source }) {
                repo.selectServer(source)
            }
            pendingRoute = route
            return
        }
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                receiveShare(text, listOfNotNull(uri))
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                receiveShare(intent.getStringExtra(Intent.EXTRA_TEXT), uris.orEmpty())
            }
        }
    }

    private fun receiveShare(text: String?, uris: List<Uri>) {
        val epoch = repo.ui.value.serverEpoch
        ioScope.launch {
            val files = mutableListOf<AttachmentDraft>()
            for (uri in uris.take(8)) {
                AttachmentInput.read(this@MainActivity, uri, null, files)?.let { files.add(it) }
            }
            if (repo.ui.value.serverEpoch != epoch) return@launch
            if (files.size != uris.size) repo.setError("UTM-009 · ${repo.i18n(1335)}")
            if (!text.isNullOrBlank() || files.isNotEmpty()) repo.receiveSharedInput(text, files)
        }
    }
}

private enum class WorkspaceView { CHAT, BOT, GITHUB }

/**
 * Authentic Utaru shell matching web's #app layout:
 * - Persistent #topbar (sidebar toggle + brand + #usage-strip)
 * - Phone (<840dp): Workspace + slide-over #sidebar drawer with dimmed #sidebar-backdrop
 * - Tablet/Wide (>=840dp): Collapsible resizable #sidebar + Workspace + draggable Split Chat pane
 */
@Composable
private fun UtaruWorkspaceShell(
    state: AppUiState,
    repo: UtaruRepository,
    appResumed: Boolean,
    pendingRoute: NotificationTarget?,
    onRouteConsumed: () -> Unit,
    onSyncBgService: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var sidebarMode by remember { mutableStateOf(SidebarMode.CHATS) }
    var showArchived by remember { mutableStateOf(false) }
    var pendingCreateAction by remember { mutableStateOf<SidebarCreateAction?>(null) }
    var workspaceView by remember { mutableStateOf(WorkspaceView.CHAT) }
    var initialTaskId by remember { mutableStateOf<String?>(null) }
    var botRouteVersion by remember { mutableIntStateOf(0) }
    var selectedBotId by remember { mutableStateOf<String?>(null) }
    var selectedGithubRepo by remember { mutableStateOf<String?>(null) }
    var githubOpenedFromAll by remember { mutableStateOf(false) }
    val githubController = rememberGitHubProjectsController(repo)

    // Full-screen Settings & Modals
    var settingsOpen by remember { mutableStateOf(false) }
    var settingsActiveTab by remember { mutableStateOf<String?>(null) }
    var showThemeEditor by remember { mutableStateOf(false) }
    var showSecurityJournal by remember { mutableStateOf(false) }
    var showRecovery by remember { mutableStateOf(false) }
    var showRecoveryPrompt by remember { mutableStateOf(false) }
    var recoveryPromptedServer by remember { mutableStateOf<String?>(null) }
    var showCreateBot by remember { mutableStateOf(false) }
    var loginProfile by remember { mutableStateOf<ProfileItem?>(null) }
    var diffProjectName by remember { mutableStateOf<String?>(null) }

    fun openSettings(tab: String?) {
        settingsActiveTab = if (tab.isNullOrBlank() || tab == "list") null else tab
        settingsOpen = true
    }

    // Persisted pane sizes (resizable on wide screens per UI guidelines §7.5)
    var sidebarWidthDp by remember { mutableIntStateOf(repo.store.sidebarWidthDp) }
    var splitRatio by remember { mutableFloatStateOf(repo.store.splitRatio) }

    LaunchedEffect(state.activeServer?.id, state.state.recoveryCount) {
        val serverKey = state.activeServer?.id.orEmpty()
        if (state.state.recoveryCount <= 0) {
            recoveryPromptedServer = null
            showRecoveryPrompt = false
        } else if (recoveryPromptedServer != serverKey) {
            recoveryPromptedServer = serverKey
            if (!showRecovery && !settingsOpen) {
                showRecoveryPrompt = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerWidth = maxWidth
        val wide = containerWidth >= 840.dp
        val maxWidthPx = with(density) { containerWidth.toPx() }
        // On phone, sidebar is the primary full-screen home view; on wide, shown alongside workspace
        var sidebarOpen by remember(wide) { mutableStateOf(true) }

        if (showCreateBot) {
            BotSettingsDialog(
                botId = null,
                initial = remember { JSONObject() },
                state = state,
                repo = repo,
                onDismiss = { showCreateBot = false },
                onSaved = { newId ->
                    showCreateBot = false
                    scope.launch { repo.refreshState() }
                    if (!newId.isNullOrBlank()) {
                        initialTaskId = null
                        selectedBotId = newId
                        workspaceView = WorkspaceView.BOT
                        sidebarMode = SidebarMode.CHATS
                        if (!wide) sidebarOpen = false
                    }
                },
            )
        }

        // Open existing targets only, after authentication, unlock and a fresh server snapshot.
        LaunchedEffect(pendingRoute, appResumed) {
            val route = pendingRoute ?: return@LaunchedEffect
            if (!appResumed) return@LaunchedEffect
            val knownServer = route.serverId.isNotBlank() && route.serverId == state.activeServer?.id
            val snapshot = if (knownServer) repo.refreshState() else null
            if (snapshot == null || !route.existsIn(snapshot)) {
                sidebarOpen = true
                settingsOpen = false
                repo.setError(repo.i18n(2304))
            } else {
                settingsOpen = false
                sidebarMode = SidebarMode.CHATS
                if (!wide) sidebarOpen = false
                if (route.botId.isNotEmpty()) {
                    initialTaskId = route.taskId
                    selectedBotId = route.botId
                    botRouteVersion++
                    workspaceView = WorkspaceView.BOT
                } else {
                    workspaceView = WorkspaceView.CHAT
                    repo.openChat(route.profile, route.project, route.chat, fromNotification = true)
                }
            }
            onRouteConsumed()
        }

        // React to notification deep-links and Theme Demo requests
        LaunchedEffect(state.pendingOpenChatSignal) {
            if (state.pendingOpenChatSignal > 0) {
                if (state.activeChat != null) {
                    workspaceView = WorkspaceView.CHAT
                    sidebarMode = SidebarMode.CHATS
                    settingsOpen = false
                    if (!wide) sidebarOpen = false
                }
                repo.consumeOpenChatSignal()
            }
        }

        // Never leave a phone stranded on the empty chat screen with no open chat
        LaunchedEffect(wide, workspaceView, state.activeChat, sidebarOpen) {
            if (!wide && workspaceView == WorkspaceView.CHAT && state.activeChat == null && !sidebarOpen) {
                sidebarOpen = true
            }
        }

        val reloadEmptyChats: () -> Unit = {
            repo.reloadChats()
            if (!wide) {
                workspaceView = WorkspaceView.CHAT
                sidebarMode = SidebarMode.CHATS
                sidebarOpen = true
            }
        }

        // Auto-clear transient notices
        LaunchedEffect(state.notice) {
            if (!state.notice.isNullOrBlank()) {
                delay(3500)
                repo.clearMessages()
            }
        }

        // Step-by-step Back navigation on phone:
        // 1) In GitHub/non-Chats sidebar mode -> return to Chats mode
        BackHandler(enabled = !wide && sidebarOpen && sidebarMode != SidebarMode.CHATS) {
            sidebarMode = SidebarMode.CHATS
            if (workspaceView == WorkspaceView.GITHUB) workspaceView = WorkspaceView.CHAT
        }
        // 2) Inside chat/bot/GitHub workspace -> step back cleanly
        BackHandler(enabled = !wide && !sidebarOpen) {
            if (workspaceView == WorkspaceView.GITHUB && selectedGithubRepo != null && githubOpenedFromAll) {
                selectedGithubRepo = null
                githubOpenedFromAll = false
            } else {
                sidebarOpen = true
            }
        }

        val inOpenChat = workspaceView == WorkspaceView.CHAT &&
            state.activeChat != null &&
            (wide || !sidebarOpen)
        val isViewingMainChat = appResumed &&
            !settingsOpen &&
            inOpenChat &&
            state.activeChat?.isDemo != true
        val isViewingSplitChat = appResumed &&
            !settingsOpen &&
            wide &&
            workspaceView == WorkspaceView.CHAT &&
            state.split.scope != null

        LaunchedEffect(isViewingMainChat, state.activeChat?.sessionId, state.chatConnection) {
            repo.setChatViewing(isViewingMainChat)
        }
        LaunchedEffect(isViewingSplitChat, state.split.scope?.sessionId, state.split.connection) {
            repo.setSplitChatViewing(isViewingSplitChat)
        }

        // On phone, disconnect chat socket immediately when returning to home/bots/projects
        // and clear live chat state after the 260ms slide transition completes (no flash).
        val shouldClosePhoneChat = !wide && state.pendingOpenChatSignal == 0 && state.activeChat != null && !state.activeChat.isDemo && (sidebarOpen || workspaceView != WorkspaceView.CHAT)
        LaunchedEffect(shouldClosePhoneChat) {
            if (shouldClosePhoneChat) {
                repo.detachChatSocket()
                delay(280)
                if (repo.ui.value.activeChat?.editorKey == state.activeChat?.editorKey) repo.closeChat()
            }
        }
        val activeChatScope = if (inOpenChat) state.activeChat else null
        val focusedQuotaProfileId = activeChatScope?.takeIf { !it.isDemo }?.profileId
        val activeChatProfile = activeChatScope?.let { ac ->
            state.state.profiles.firstOrNull { it.id == ac.profileId }
        }
        val activeChatReadOnly = activeChatScope?.let { ac ->
            val proj = state.state.projects.firstOrNull { it.name == ac.projectName }
            proj?.profile != null && proj.profile != ac.profileId
        } == true

        Column(modifier = Modifier.fillMaxSize()) {
            if (!wide && !sidebarOpen && workspaceView == WorkspaceView.BOT) {
                Box(Modifier.fillMaxWidth().background(p.header).statusBarsPadding())
            } else UtaruTopBar(
                state = state,
                repo = repo,
                sidebarMode = sidebarMode,
                wideLayout = wide,
                showArchived = showArchived,
                onModeChange = { nextMode ->
                    sidebarMode = nextMode
                    if (nextMode == SidebarMode.PROJECTS) {
                        workspaceView = WorkspaceView.GITHUB
                        if (!wide) sidebarOpen = true
                    } else {
                        if (workspaceView == WorkspaceView.GITHUB) workspaceView = WorkspaceView.CHAT
                        if (!wide) sidebarOpen = true
                    }
                },
                onSetArchived = { showArchived = it },
                onAddAccount = { if (!wide) sidebarOpen = true; pendingCreateAction = SidebarCreateAction.ACCOUNT },
                onAddProject = { if (!wide) sidebarOpen = true; pendingCreateAction = SidebarCreateAction.PROJECT },
                onAddList = { if (!wide) sidebarOpen = true; pendingCreateAction = SidebarCreateAction.LIST },
                onOpenSecurityJournal = { showSecurityJournal = true },
                onOpenSettings = { tab -> openSettings(tab) },
                focusedProfileId = focusedQuotaProfileId,
                activeChatProfile = activeChatProfile,
                activeProjectName = activeChatScope?.projectName,
                activeChatReadOnly = activeChatReadOnly,
                onOpenChatHome = {
                    if (!wide) {
                        sidebarOpen = true
                    } else {
                        workspaceView = WorkspaceView.CHAT
                        repo.closeChat()
                    }
                },
                githubIncludeArchived = githubController.includeArchived,
                githubIncludeShared = githubController.includeShared,
                onSetGithubArchived = { enabled ->
                    githubController.setIncludeArchived(enabled, selectedGithubRepo) {
                        selectedGithubRepo = null
                        githubOpenedFromAll = false
                    }
                },
                onSetGithubShared = { enabled ->
                    githubController.setIncludeShared(enabled, selectedGithubRepo) {
                        selectedGithubRepo = null
                        githubOpenedFromAll = false
                    }
                },
                onRefreshGithub = {
                    githubController.refreshCurrent(selectedGithubRepo) {
                        selectedGithubRepo = null
                        githubOpenedFromAll = false
                    }
                },
                inOpenGithub = workspaceView == WorkspaceView.GITHUB && !sidebarOpen,
                activeGithubTitle = selectedGithubRepo?.let { githubController.displayRepoName(it) } ?: repo.i18n(1179),
                activeGithubRepoFull = selectedGithubRepo,
                githubOverviewAllStatuses = githubController.overviewAllStatuses,
                onToggleGithubOverviewStatuses = { githubController.toggleOverviewStatuses() },
                onGithubBack = {
                    if (selectedGithubRepo != null && githubOpenedFromAll) {
                        selectedGithubRepo = null
                        githubOpenedFromAll = false
                    } else {
                        sidebarOpen = true
                    }
                },
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val sidebarNode: @Composable (Modifier) -> Unit = { mod ->
                    SidebarContent(
                        state = state,
                        repo = repo,
                        mode = sidebarMode,
                        wideLayout = wide,
                        showArchived = showArchived,
                        pendingCreateAction = pendingCreateAction,
                        onConsumeCreateAction = { pendingCreateAction = null },
                        selectedBotId = if (workspaceView == WorkspaceView.BOT) selectedBotId else null,
                        selectedGithubRepo = selectedGithubRepo,
                        githubController = githubController,
                        onOpenChat = { profId, projName, chatId ->
                            sidebarMode = SidebarMode.CHATS
                            workspaceView = WorkspaceView.CHAT
                            repo.openChat(profId, projName, chatId)
                            if (!wide) sidebarOpen = false
                        },
                        onOpenSplitChat = { profId, projName, chatId ->
                            sidebarMode = SidebarMode.CHATS
                            workspaceView = WorkspaceView.CHAT
                            repo.openSplitChat(profId, projName, chatId)
                        },
                        onRestartChat = { profId, projName, chatId ->
                            sidebarMode = SidebarMode.CHATS
                            workspaceView = WorkspaceView.CHAT
                            if (!wide) sidebarOpen = false
                            scope.launch { repo.restartChat(profId, projName, chatId) }
                        },
                        onOpenBot = { bid ->
                            initialTaskId = null
                            selectedBotId = bid
                            workspaceView = WorkspaceView.BOT
                            if (!wide) sidebarOpen = false
                        },
                        onCreateBot = { showCreateBot = true },
                        onSelectGithubRepo = { r ->
                            selectedGithubRepo = r
                            githubOpenedFromAll = false
                            workspaceView = WorkspaceView.GITHUB
                            if (!wide) sidebarOpen = false
                        },
                        onOpenSettings = { tab -> openSettings(tab) },
                        onOpenAccountLogin = { loginProfile = it },
                        onOpenRecovery = { showRecovery = true },
                        modifier = mod,
                    )
                }

                val mainWorkspaceNode: @Composable (Modifier) -> Unit = { mod ->
                    when (workspaceView) {
                        WorkspaceView.BOT -> {
                            val bid = selectedBotId
                            if (bid != null) {
                                key(bid, botRouteVersion) {
                                    BotChatWorkspace(
                                        botId = bid,
                                        state = state,
                                        repo = repo,
                                        onClose = {
                                            workspaceView = WorkspaceView.CHAT
                                            selectedBotId = null
                                            if (!wide) sidebarOpen = true
                                        },
                                        modifier = mod,
                                        initialTaskId = initialTaskId,
                                    )
                                }
                            } else {
                                ChatScreen(
                                    state = state,
                                    repo = repo,
                                    onOpenDiff = { diffProjectName = it },
                                    onReloadEmpty = reloadEmptyChats,
                                    modifier = mod,
                                )
                            }
                        }
                        WorkspaceView.GITHUB -> {
                            GitHubProjectsView(
                                repo = repo,
                                controller = githubController,
                                selectedRepo = selectedGithubRepo,
                                wideLayout = wide,
                                onSelectRepo = { r ->
                                    if (selectedGithubRepo == null && r != null) githubOpenedFromAll = true
                                    else if (r == null) githubOpenedFromAll = false
                                    selectedGithubRepo = r
                                },
                                onOpenVault = { openSettings("vault") },
                                modifier = mod,
                            )
                        }
                        WorkspaceView.CHAT -> {
                            if (wide && state.split.scope != null) {
                                Row(modifier = mod.fillMaxSize()) {
                                    ChatScreen(
                                        state = state,
                                        repo = repo,
                                        onOpenDiff = { diffProjectName = it },
                                        onReloadEmpty = reloadEmptyChats,
                                        modifier = Modifier.weight(1f - splitRatio).fillMaxHeight(),
                                    )
                                    // Draggable split divider (persisted!)
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .fillMaxHeight()
                                            .background(p.border)
                                            .pointerInput(maxWidthPx) {
                                                detectHorizontalDragGestures(
                                                    onHorizontalDrag = { _, dragAmount ->
                                                        val delta = -dragAmount / maxWidthPx.coerceAtLeast(1f)
                                                        splitRatio = (splitRatio + delta).coerceIn(0.28f, 0.70f)
                                                    },
                                                    onDragEnd = { repo.store.splitRatio = splitRatio },
                                                )
                                            },
                                    )
                                    SplitChatPane(
                                        split = state.split,
                                        repo = repo,
                                        onPromote = { repo.promoteSplitChat() },
                                        onClose = { repo.closeSplitChat() },
                                        modifier = Modifier.weight(splitRatio).fillMaxHeight(),
                                    )
                                }
                            } else {
                                ChatScreen(
                                    state = state,
                                    repo = repo,
                                    onOpenDiff = { diffProjectName = it },
                                    onReloadEmpty = reloadEmptyChats,
                                    modifier = mod,
                                )
                            }
                        }
                    }
                }

                if (wide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (sidebarOpen) {
                            sidebarNode(Modifier.width(sidebarWidthDp.dp))
                            // Draggable sidebar resizer (persisted!)
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .fillMaxHeight()
                                    .background(p.border)
                                    .pointerInput(Unit) {
                                        detectHorizontalDragGestures(
                                            onHorizontalDrag = { _, dragAmount ->
                                                val deltaDp = with(density) { dragAmount.toDp().value }
                                                sidebarWidthDp = (sidebarWidthDp + deltaDp.toInt()).coerceIn(220, 480)
                                            },
                                            onDragEnd = { repo.store.sidebarWidthDp = sidebarWidthDp },
                                        )
                                    },
                            )
                        }
                        mainWorkspaceNode(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    // Phone: Sidebar is the primary full-screen home view with horizontal slide transitions
                    AnimatedContent(
                        targetState = sidebarOpen,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            if (!targetState) {
                                // Opening chat/bot/GitHub: slide right-to-left
                                (slideInHorizontally(tween(260)) { it } + fadeIn(tween(180)))
                                    .togetherWith(slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(180)))
                            } else {
                                // Closing chat/bot/GitHub back to sidebar: slide left-to-right
                                (slideInHorizontally(tween(260)) { -it / 4 } + fadeIn(tween(180)))
                                    .togetherWith(slideOutHorizontally(tween(260)) { it } + fadeOut(tween(180)))
                            }
                        },
                        label = "phoneWorkspaceSlide",
                    ) { showingSidebar ->
                        if (showingSidebar) {
                            sidebarNode(Modifier.fillMaxSize())
                        } else {
                            mainWorkspaceNode(Modifier.fillMaxSize())
                        }
                    }
                }

                // Bottom-right status toast (#status)
                if (!state.notice.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(p.status)
                            .clickable { repo.clearMessages() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(state.notice.orEmpty(), color = p.statusInk.fg)
                    }
                }
            }
        }

        // Full-screen Settings overlay with right-to-left / left-to-right slide
        androidx.compose.animation.AnimatedVisibility(
            visible = settingsOpen,
            enter = slideInHorizontally(tween(260)) { it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(180)),
        ) {
            SettingsScreen(
                selectedTab = settingsActiveTab,
                onSelectTab = { settingsActiveTab = it },
                state = state,
                repo = repo,
                onSyncBgService = onSyncBgService,
                onOpenThemeEditor = { showThemeEditor = true },
                onOpenSecurityJournal = { showSecurityJournal = true },
                onOpenRecovery = { showRecovery = true },
                onDismiss = { settingsOpen = false; settingsActiveTab = null },
            )
        }

        if (showSecurityJournal) {
            SecurityJournalDialog(
                repo = repo,
                onJumpToChat = { profId, projName, chatId ->
                    workspaceView = WorkspaceView.CHAT
                    repo.openChat(profId, projName, chatId)
                    if (!wide) sidebarOpen = false
                },
                onJumpToBot = { bid ->
                    initialTaskId = null
                    selectedBotId = bid
                    workspaceView = WorkspaceView.BOT
                    if (!wide) sidebarOpen = false
                },
                onDismiss = { showSecurityJournal = false },
            )
        }
    }

    // --- Unified Workspace Modals ---

    if (showThemeEditor) {
        ThemeEditorDialog(state = state, repo = repo, onDismiss = { showThemeEditor = false })
    }

    if (showRecoveryPrompt) {
        UtaruConfirmDialog(
            title = repo.i18n(702),
            message = repo.i18n(2066, "count" to state.state.recoveryCount),
            confirmLabel = repo.i18n(701),
            cancelLabel = repo.i18n(27),
            danger = false,
            onConfirm = {
                showRecoveryPrompt = false
                showRecovery = true
            },
            onDismiss = { showRecoveryPrompt = false },
        )
    }

    if (showRecovery) {
        ChatRecoveryDialog(repo = repo, onDismiss = { showRecovery = false })
    }

    loginProfile?.let { prof ->
        AccountLoginDialog(
            profile = prof,
            repo = repo,
            onDismiss = { loginProfile = null },
            onComplete = { loginProfile = null },
        )
    }

    diffProjectName?.let { proj ->
        ProjectDiffDialog(projectName = proj, repo = repo, onDismiss = { diffProjectName = null })
    }
}
