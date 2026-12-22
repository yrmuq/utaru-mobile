package io.github.yrmuq.utaru.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Color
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
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.UtaruBackgroundService
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.ui.AccountLoginDialog
import io.github.yrmuq.utaru.mobile.ui.AccountStorageDialog
import io.github.yrmuq.utaru.mobile.ui.AuthScreen
import io.github.yrmuq.utaru.mobile.ui.BiometricLockScreen
import io.github.yrmuq.utaru.mobile.ui.BotChatWorkspace
import io.github.yrmuq.utaru.mobile.ui.BotSettingsDialog
import io.github.yrmuq.utaru.mobile.ui.ChatRecoveryDialog
import io.github.yrmuq.utaru.mobile.ui.ChatScreen
import io.github.yrmuq.utaru.mobile.ui.GitHubProjectsView
import io.github.yrmuq.utaru.mobile.ui.LocalUtaruColors
import io.github.yrmuq.utaru.mobile.ui.OrchestratorDialog
import io.github.yrmuq.utaru.mobile.ui.ProjectDiffDialog
import io.github.yrmuq.utaru.mobile.ui.SecurityJournalDialog
import io.github.yrmuq.utaru.mobile.ui.SettingsDialog
import io.github.yrmuq.utaru.mobile.ui.SidebarContent
import io.github.yrmuq.utaru.mobile.ui.SidebarMode
import io.github.yrmuq.utaru.mobile.ui.SplitChatPane
import io.github.yrmuq.utaru.mobile.ui.ThemeEditorDialog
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repo = (application as UtaruApplication).repository

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleIncomingIntent(intent)

        setContent {
            val state by repo.ui.collectAsState()
            UtaruTheme(
                themePreference = state.theme,
                customThemes = state.appearance.themes,
                builtInThemes = state.appearance.builtInThemes,
                chatFont = state.chatFont,
                chatFontSizeSp = state.chatFontSize,
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = LocalUtaruColors.current.background) {
                    when {
                        state.authenticated && state.biometricLock && !state.unlocked -> {
                            BiometricLockScreen(repo = repo, onUnlockRequest = ::promptBiometric)
                        }
                        !state.authenticated || state.addingServer -> {
                            AuthScreen(state = state, repo = repo)
                        }
                        else -> {
                            UtaruWorkspaceShell(
                                state = state,
                                repo = repo,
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
        repo.onAppResume()
        syncBackgroundService()
    }

    override fun onPause() {
        super.onPause()
        repo.setChatViewing(false)
    }

    override fun onDestroy() {
        ioScope.cancel()
        super.onDestroy()
    }

    private fun syncBackgroundService() {
        val intent = Intent(this, UtaruBackgroundService::class.java)
        if (repo.ui.value.authenticated && repo.store.bgNotifications) {
            runCatching { ContextCompat.startForegroundService(this, intent) }
        } else {
            runCatching { stopService(intent) }
        }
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
        val project = intent.getStringExtra("project")
        val chat = intent.getStringExtra("chat")
        val profile = intent.getStringExtra("profile")
        if (!project.isNullOrBlank() && !profile.isNullOrBlank()) {
            repo.openChat(profile, project, chat?.takeIf { it.isNotBlank() }, fromNotification = true)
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
                ioScope.launch {
                    val files = listOfNotNull(uri?.let(::readSharedUri))
                    if (!text.isNullOrBlank() || files.isNotEmpty()) repo.receiveSharedInput(text, files)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                ioScope.launch {
                    val files = uris.orEmpty().take(8).mapNotNull(::readSharedUri)
                    if (files.isNotEmpty()) repo.receiveSharedInput(null, files)
                }
            }
        }
    }

    private fun readSharedUri(uri: Uri): AttachmentDraft? = runCatching {
        val mime = contentResolver.getType(uri) ?: "application/octet-stream"
        var name = "shared"
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.size > 16 * 1024 * 1024) return null
        val kind = when {
            mime.startsWith("image/") -> "image"
            mime == "application/pdf" -> "pdf"
            mime.startsWith("audio/") -> "audio"
            mime.startsWith("video/") -> "video"
            mime.startsWith("text/") -> "text"
            else -> "file"
        }
        if (kind == "text" && bytes.size <= 180_000) {
            AttachmentDraft(name, kind, mime, text = String(bytes, Charsets.UTF_8))
        } else {
            AttachmentDraft(name, kind, mime, dataBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP))
        }
    }.getOrNull()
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
    onSyncBgService: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var sidebarMode by remember { mutableStateOf(SidebarMode.CHATS) }
    var workspaceView by remember { mutableStateOf(WorkspaceView.CHAT) }
    var selectedBotId by remember { mutableStateOf<String?>(null) }
    var selectedGithubRepo by remember { mutableStateOf<String?>(null) }
    var devUnlocked by remember { mutableStateOf(false) }

    // Modals
    var settingsTab by remember { mutableStateOf<String?>(null) }
    var showThemeEditor by remember { mutableStateOf(false) }
    var showSecurityJournal by remember { mutableStateOf(false) }
    var showRecovery by remember { mutableStateOf(false) }
    var showCreateBot by remember { mutableStateOf(false) }
    var loginProfile by remember { mutableStateOf<ProfileItem?>(null) }
    var storageProfile by remember { mutableStateOf<ProfileItem?>(null) }
    var orchestratorProfileId by remember { mutableStateOf<String?>(null) }
    var diffProjectName by remember { mutableStateOf<String?>(null) }

    // Persisted pane sizes (resizable on wide screens per UI guidelines §7.5)
    var sidebarWidthDp by remember { mutableIntStateOf(repo.store.sidebarWidthDp) }
    var splitRatio by remember { mutableFloatStateOf(repo.store.splitRatio) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerWidth = maxWidth
        val wide = containerWidth >= 840.dp
        val maxWidthPx = with(density) { containerWidth.toPx() }
        // On phone start with drawer open when no active chat; on wide start open
        var sidebarOpen by remember(wide) { mutableStateOf(wide || state.activeChat == null) }

        // React to notification deep-links
        LaunchedEffect(state.pendingOpenChatSignal) {
            if (state.pendingOpenChatSignal > 0) {
                workspaceView = WorkspaceView.CHAT
                sidebarMode = SidebarMode.CHATS
                if (!wide) sidebarOpen = false
            }
        }

        // Auto-clear transient notices
        LaunchedEffect(state.notice) {
            if (!state.notice.isNullOrBlank()) {
                delay(3500)
                repo.clearMessages()
            }
        }

        BackHandler(enabled = !wide && sidebarOpen && state.activeChat != null) {
            sidebarOpen = false
        }

        Column(modifier = Modifier.fillMaxSize()) {
            UtaruTopBar(
                state = state,
                repo = repo,
                sidebarOpen = sidebarOpen,
                onToggleSidebar = { sidebarOpen = !sidebarOpen },
                onBrandDevTap = { devUnlocked = !devUnlocked },
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val sidebarNode: @Composable (Modifier) -> Unit = { mod ->
                    SidebarContent(
                        state = state,
                        repo = repo,
                        mode = sidebarMode,
                        wideLayout = wide,
                        devUnlocked = devUnlocked,
                        selectedBotId = if (workspaceView == WorkspaceView.BOT) selectedBotId else null,
                        selectedGithubRepo = selectedGithubRepo,
                        onModeChange = { nextMode ->
                            sidebarMode = nextMode
                            if (nextMode == SidebarMode.PROJECTS) {
                                workspaceView = WorkspaceView.GITHUB
                            } else if (workspaceView == WorkspaceView.GITHUB) {
                                workspaceView = WorkspaceView.CHAT
                            }
                        },
                        onOpenChat = { profId, projName, chatId ->
                            workspaceView = WorkspaceView.CHAT
                            repo.openChat(profId, projName, chatId)
                            if (!wide) sidebarOpen = false
                        },
                        onOpenSplitChat = { profId, projName, chatId ->
                            workspaceView = WorkspaceView.CHAT
                            repo.openSplitChat(profId, projName, chatId)
                        },
                        onOpenBot = { bid ->
                            selectedBotId = bid
                            workspaceView = WorkspaceView.BOT
                            if (!wide) sidebarOpen = false
                        },
                        onCreateBot = { showCreateBot = true },
                        onSelectGithubRepo = { r ->
                            selectedGithubRepo = r
                            workspaceView = WorkspaceView.GITHUB
                            if (!wide) sidebarOpen = false
                        },
                        onOpenSettings = { tab -> settingsTab = tab },
                        onOpenAccountLogin = { loginProfile = it },
                        onOpenAccountStorage = { storageProfile = it },
                        onOpenOrchestrator = { orchestratorProfileId = it.id },
                        onOpenRecovery = { showRecovery = true },
                        onOpenDiff = { diffProjectName = it },
                        modifier = mod,
                    )
                }

                val mainWorkspaceNode: @Composable (Modifier) -> Unit = { mod ->
                    when (workspaceView) {
                        WorkspaceView.BOT -> {
                            val bid = selectedBotId
                            if (bid != null) {
                                BotChatWorkspace(
                                    botId = bid,
                                    state = state,
                                    repo = repo,
                                    onClose = { workspaceView = WorkspaceView.CHAT; selectedBotId = null },
                                    modifier = mod,
                                )
                            } else {
                                ChatScreen(
                                    state = state,
                                    repo = repo,
                                    wideLayout = wide,
                                    onOpenSecurityJournal = { showSecurityJournal = true },
                                    onOpenDiff = { diffProjectName = it },
                                    onOpenOrchestrator = { orchestratorProfileId = it },
                                    onOpenSplitChat = { pr, pj, ch -> repo.openSplitChat(pr, pj, ch) },
                                    modifier = mod,
                                )
                            }
                        }
                        WorkspaceView.GITHUB -> {
                            GitHubProjectsView(
                                repo = repo,
                                selectedRepo = selectedGithubRepo,
                                onSelectRepo = { selectedGithubRepo = it },
                                onOpenVault = { settingsTab = "vault" },
                                modifier = mod,
                            )
                        }
                        WorkspaceView.CHAT -> {
                            if (wide && state.split.scope != null) {
                                Row(modifier = mod.fillMaxSize()) {
                                    ChatScreen(
                                        state = state,
                                        repo = repo,
                                        wideLayout = true,
                                        onOpenSecurityJournal = { showSecurityJournal = true },
                                        onOpenDiff = { diffProjectName = it },
                                        onOpenOrchestrator = { orchestratorProfileId = it },
                                        onOpenSplitChat = { pr, pj, ch -> repo.openSplitChat(pr, pj, ch) },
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
                                    wideLayout = wide,
                                    onOpenSecurityJournal = { showSecurityJournal = true },
                                    onOpenDiff = { diffProjectName = it },
                                    onOpenOrchestrator = { orchestratorProfileId = it },
                                    onOpenSplitChat = { pr, pj, ch -> repo.openSplitChat(pr, pj, ch) },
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
                    // Phone: Main workspace underneath + slide-over #sidebar drawer with #sidebar-backdrop!
                    mainWorkspaceNode(Modifier.fillMaxSize())

                    androidx.compose.animation.AnimatedVisibility(visible = sidebarOpen, enter = fadeIn(), exit = fadeOut()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x78090A0D))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { sidebarOpen = false },
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = sidebarOpen,
                        enter = slideInHorizontally { -it },
                        exit = slideOutHorizontally { -it },
                    ) {
                        val drawerWidth = (containerWidth * 0.86f).coerceIn(260.dp, 360.dp)
                        Row(
                            modifier = Modifier
                                .width(drawerWidth)
                                .fillMaxHeight()
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        if (dragAmount < -24f) sidebarOpen = false
                                    }
                                },
                        ) {
                            sidebarNode(Modifier.weight(1f))
                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(p.border))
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
    }

    // --- Unified Workspace Modals ---

    settingsTab?.let { tab ->
        SettingsDialog(
            initialTab = tab,
            state = state,
            repo = repo,
            onSyncBgService = onSyncBgService,
            onOpenThemeEditor = { showThemeEditor = true },
            onOpenSecurityJournal = { showSecurityJournal = true },
            onOpenRecovery = { showRecovery = true },
            onDismiss = { settingsTab = null },
        )
    }

    if (showThemeEditor) {
        ThemeEditorDialog(state = state, repo = repo, onDismiss = { showThemeEditor = false })
    }

    if (showSecurityJournal) {
        SecurityJournalDialog(
            repo = repo,
            onJumpToChat = { profId, projName, chatId ->
                workspaceView = WorkspaceView.CHAT
                repo.openChat(profId, projName, chatId)
            },
            onJumpToBot = { bid ->
                selectedBotId = bid
                workspaceView = WorkspaceView.BOT
            },
            onDismiss = { showSecurityJournal = false },
        )
    }

    if (showRecovery) {
        ChatRecoveryDialog(repo = repo, onDismiss = { showRecovery = false })
    }

    if (showCreateBot) {
        BotSettingsDialog(
            botId = null,
            initial = JSONObject(),
            state = state,
            repo = repo,
            onDismiss = { showCreateBot = false },
            onSaved = { newId ->
                showCreateBot = false
                scope.launch { repo.refreshState() }
                if (!newId.isNullOrBlank()) {
                    selectedBotId = newId
                    workspaceView = WorkspaceView.BOT
                }
            },
        )
    }

    loginProfile?.let { prof ->
        AccountLoginDialog(
            profile = prof,
            repo = repo,
            onDismiss = { loginProfile = null },
            onComplete = { loginProfile = null },
        )
    }

    storageProfile?.let { prof ->
        AccountStorageDialog(profile = prof, repo = repo, onDismiss = { storageProfile = null })
    }

    orchestratorProfileId?.let { pid ->
        OrchestratorDialog(profileId = pid, repo = repo, onDismiss = { orchestratorProfileId = null })
    }

    diffProjectName?.let { proj ->
        ProjectDiffDialog(projectName = proj, repo = repo, onDismiss = { diffProjectName = null })
    }
}
