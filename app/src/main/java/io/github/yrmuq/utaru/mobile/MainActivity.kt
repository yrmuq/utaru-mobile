package io.github.yrmuq.utaru.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import io.github.yrmuq.utaru.mobile.data.AttachmentDraft
import io.github.yrmuq.utaru.mobile.data.UtaruBackgroundService
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.ui.AccountsScreen
import io.github.yrmuq.utaru.mobile.ui.AuthScreen
import io.github.yrmuq.utaru.mobile.ui.BiometricLockScreen
import io.github.yrmuq.utaru.mobile.ui.BotsScreen
import io.github.yrmuq.utaru.mobile.ui.ChatScreen
import io.github.yrmuq.utaru.mobile.ui.ExtensionsScreen
import io.github.yrmuq.utaru.mobile.ui.GitHubScreen
import io.github.yrmuq.utaru.mobile.ui.IntegrationsScreen
import io.github.yrmuq.utaru.mobile.ui.LocalUtaruColors
import io.github.yrmuq.utaru.mobile.ui.NavSection
import io.github.yrmuq.utaru.mobile.ui.ProxyScreen
import io.github.yrmuq.utaru.mobile.ui.SecurityScreen
import io.github.yrmuq.utaru.mobile.ui.SettingsScreen
import io.github.yrmuq.utaru.mobile.ui.SidebarContent
import io.github.yrmuq.utaru.mobile.ui.UtaruTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val notifPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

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
            UtaruTheme(state.theme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when {
                        state.authenticated && state.biometricLock && !state.unlocked -> {
                            BiometricLockScreen(repo = repo, onUnlockRequest = ::promptBiometric)
                        }
                        !state.authenticated -> {
                            AuthScreen(state = state, repo = repo)
                        }
                        else -> {
                            UtaruMainShell(state = state, repo = repo)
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
        repo.setChatViewing(true)
        syncBackgroundService()
    }

    override fun onPause() {
        super.onPause()
        repo.setChatViewing(false)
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
            .setTitle(repo.i18n(75))
            .setSubtitle(repo.i18n(76))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        // Notification deep link
        val project = intent.getStringExtra("project")
        val chat = intent.getStringExtra("chat")
        val profile = intent.getStringExtra("profile")
        if (!project.isNullOrBlank() && !profile.isNullOrBlank()) {
            repo.openChat(profile, project, chat?.takeIf { it.isNotBlank() })
            return
        }
        // Android Share sheet (SEND / SEND_MULTIPLE)
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                val files = listOfNotNull(uri?.let(::readSharedUri))
                if (!text.isNullOrBlank() || files.isNotEmpty()) repo.receiveSharedInput(text, files)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                val files = uris.orEmpty().take(8).mapNotNull(::readSharedUri)
                if (files.isNotEmpty()) repo.receiveSharedInput(null, files)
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

@Composable
private fun UtaruMainShell(
    state: io.github.yrmuq.utaru.mobile.data.AppUiState,
    repo: UtaruRepository,
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var section by remember { mutableStateOf(NavSection.CHAT) }
    val extra = LocalUtaruColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val content: @Composable (Boolean, () -> Unit) -> Unit = { showMenu, onOpen ->
            when (section) {
                NavSection.CHAT -> ChatScreen(state, repo, showMenu, onOpen)
                NavSection.BOTS -> BotsScreen(state, repo, showMenu, onOpen)
                NavSection.GITHUB -> GitHubScreen(state, repo, showMenu, onOpen)
                NavSection.INTEGRATIONS -> IntegrationsScreen(state, repo, showMenu, onOpen)
                NavSection.EXTENSIONS -> ExtensionsScreen(state, repo, showMenu, onOpen)
                NavSection.SECURITY -> SecurityScreen(state, repo, showMenu, onOpen)
                NavSection.PROXY -> ProxyScreen(state, repo, showMenu, onOpen)
                NavSection.ACCOUNTS -> AccountsScreen(state, repo, showMenu, onOpen)
                NavSection.SETTINGS -> SettingsScreen(state, repo, showMenu, onOpen)
            }
        }

        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarContent(
                    state = state,
                    repo = repo,
                    selectedSection = section,
                    onSelectSection = { section = it },
                    onOpenChat = { profile, project, chat ->
                        section = NavSection.CHAT
                        repo.openChat(profile, project, chat)
                    },
                    modifier = Modifier.width(320.dp),
                )
                VerticalDivider(color = extra.border)
                content(false) {}
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(320.dp)) {
                        SidebarContent(
                            state = state,
                            repo = repo,
                            selectedSection = section,
                            onSelectSection = {
                                section = it
                                scope.launch { drawerState.close() }
                            },
                            onOpenChat = { profile, project, chat ->
                                section = NavSection.CHAT
                                repo.openChat(profile, project, chat)
                                scope.launch { drawerState.close() }
                            },
                        )
                    }
                },
            ) {
                content(true) { scope.launch { drawerState.open() } }
            }
        }
    }
}
