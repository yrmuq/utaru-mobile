package io.github.yrmuq.utaru.mobile.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.yrmuq.utaru.mobile.data.AppNotificationSettings
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.AuthStatus
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Unified 7-tab Settings modal matching web #settings-dialog:
 * Main | Proxy | Skills | Plugins | Vault | Security | Notifications.
 */
@Composable
fun SettingsDialog(
    initialTab: String,
    state: AppUiState,
    repo: UtaruRepository,
    onSyncBgService: () -> Unit,
    onOpenThemeEditor: () -> Unit,
    onOpenSecurityJournal: () -> Unit,
    onOpenRecovery: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    var tab by remember(initialTab) { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.96f).heightIn(max = 680.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(t(295), style = MaterialTheme.typography.titleMedium, color = winInk.fg)
                    UtaruIconBtn(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp))
                    }
                }
                // 7 tabs bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    listOf(
                        "main" to t(573),
                        "proxy" to t(1000),
                        "skills" to t(744),
                        "plugins" to t(960),
                        "vault" to t(574),
                        "security" to t(615),
                        "notifications" to t(616),
                    ).forEach { (id, label) ->
                        UtaruActionButton(
                            onClick = { tab = id },
                            selected = tab == id,
                            padding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                        ) { Text(label, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                UtaruDivider()

                // Tab body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (tab) {
                        "main" -> SettingsMainTab(
                            state = state,
                            repo = repo,
                            onSyncBgService = onSyncBgService,
                            onOpenThemeEditor = { onDismiss(); onOpenThemeEditor() },
                            onOpenDemo = { repo.openThemeDemo(); onDismiss() },
                            onOpenRecovery = { onDismiss(); onOpenRecovery() },
                            onAddServer = { onDismiss(); repo.enterAddServerMode() },
                        )
                        "proxy" -> SettingsProxyTab(repo = repo)
                        "skills" -> SettingsPackagesTab(kind = "skills", repo = repo)
                        "plugins" -> SettingsPackagesTab(kind = "plugins", repo = repo)
                        "vault" -> SettingsVaultTab(repo = repo)
                        "security" -> SettingsSecurityTab(
                            state = state,
                            repo = repo,
                            onOpenSecurityJournal = { onDismiss(); onOpenSecurityJournal() },
                        )
                        "notifications" -> SettingsNotificationsTab(repo = repo)
                    }
                }
            }
        }
    }
}

// ==================== MAIN TAB ====================

@Composable
private fun SettingsMainTab(
    state: AppUiState,
    repo: UtaruRepository,
    onSyncBgService: () -> Unit,
    onOpenThemeEditor: () -> Unit,
    onOpenDemo: () -> Unit,
    onOpenRecovery: () -> Unit,
    onAddServer: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var voiceEngine by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.engine) }
    var voiceUrl by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.url) }
    var voiceModel by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.model) }
    var voiceLang by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.language) }
    var voiceKey by remember { mutableStateOf("") }
    var bgNotif by remember { mutableStateOf(repo.store.bgNotifications) }
    var permProjects by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

    LaunchedEffect(Unit) {
        repo.refreshAppearance(refresh = false)
        repo.refreshVoiceConfig()
        permProjects = repo.runAuthed { b, tok -> repo.api.get(b, "projects/permissions", tok) }?.optJSONArray("projects").toObjectList()
    }

    // Language
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(t(7), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("auto" to t(4), "en" to t(392), "ru" to t(393)).forEach { (code, label) ->
                UtaruActionButton(onClick = { repo.updateLanguage(code) }, selected = state.language == code) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // Utaru Chat Theme (Built-in + Clickable Custom Server INI Themes + Editor + Demo!)
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t(304), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                UtaruActionButton(onClick = onOpenDemo, padding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)) { Text(t(432), style = MaterialTheme.typography.labelSmall) }
                UtaruActionButton(onClick = onOpenThemeEditor, padding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)) { Text(t(435), style = MaterialTheme.typography.labelSmall) }
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("dark" to t(5), "light" to t(6), "silver" to t(305), "auto" to t(4)).forEach { (id, label) ->
                UtaruActionButton(onClick = { repo.updateTheme(id) }, selected = state.theme == id) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        val customThemes = state.appearance.themes
        if (customThemes.isNotEmpty()) {
            val valid = customThemes.filter { !it.legacy }
            val legacy = customThemes.filter { it.legacy }
            if (valid.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    valid.forEach { th ->
                        UtaruActionButton(onClick = { repo.updateTheme(th.id) }, selected = state.theme == th.id) {
                            Text(th.name, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (legacy.isNotEmpty()) {
                Text(t(567), style = MaterialTheme.typography.labelSmall, color = p.error)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    legacy.forEach { th ->
                        UtaruActionButton(enabled = false, onClick = {}) {
                            Text("! ${th.name}", style = MaterialTheme.typography.labelSmall, color = p.error)
                        }
                    }
                }
            }
        }
    }

    // Chat Font & Size & Density & Bot Layout
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(t(55), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val fonts = (listOf("JetBrains Mono", "Fira Code", "System") + state.appearance.fonts).distinct()
            fonts.forEach { f ->
                UtaruActionButton(onClick = { repo.updateChatFont(f) }, selected = state.chatFont.equals(f, ignoreCase = true)) {
                    Text(f, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${t(56)}: ${state.chatFontSize}px", style = MaterialTheme.typography.bodySmall, color = winInk.fg)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UtaruActionButton(onClick = { repo.updateChatFontSize(state.chatFontSize - 1) }) { Text("−", style = MaterialTheme.typography.bodySmall) }
                UtaruActionButton(onClick = { repo.updateChatFontSize(state.chatFontSize + 1) }) { Text("+", style = MaterialTheme.typography.bodySmall) }
            }
        }

        UtaruDivider()
        Text(t(369), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("compact" to t(371), "full" to t(370), "minimal" to t(372)).forEach { (id, label) ->
                UtaruActionButton(onClick = { repo.updateDensity(id) }, selected = state.density == id) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text(t(800), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("horizontal" to t(803), "vertical" to t(802)).forEach { (id, label) ->
                UtaruActionButton(onClick = { repo.updateBotLayout(id) }, selected = state.botLayout == id) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // Voice engine config
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(t(1258), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UtaruActionButton(onClick = { voiceEngine = "browser" }, selected = voiceEngine == "browser") { Text(t(1259), style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(onClick = { voiceEngine = "custom" }, selected = voiceEngine == "custom") { Text(t(1260), style = MaterialTheme.typography.labelSmall) }
        }
        if (voiceEngine == "custom") {
            UtaruInputField(value = voiceUrl, onValueChange = { voiceUrl = it }, placeholder = t(1261))
            UtaruInputField(value = voiceModel, onValueChange = { voiceModel = it }, placeholder = t(1262))
            UtaruInputField(value = voiceLang, onValueChange = { voiceLang = it }, placeholder = t(1263))
            UtaruInputField(
                value = voiceKey,
                onValueChange = { voiceKey = it },
                placeholder = if (state.voiceConfig.hasApiKey) t(1281) else t(1264),
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        UtaruActionButton(accent = true, onClick = {
            val body = JSONObject().put("engine", voiceEngine)
            if (voiceEngine == "custom") {
                body.put("url", voiceUrl.trim()).put("model", voiceModel.trim()).put("language", voiceLang.trim())
                if (voiceKey.isNotBlank()) body.put("apiKey", voiceKey.trim())
            }
            scope.launch {
                val saved = repo.runAuthed { b, tok -> repo.api.post(b, "voice/config", tok, body) }
                if (saved != null) {
                    voiceKey = ""
                    repo.refreshVoiceConfig()
                    repo.setNotice(t(1371))
                }
            }
        }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
    }

    // Mobile device & Multi-Server settings
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(t(2012), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        state.servers.forEach { srv ->
            val cur = srv.id == state.activeServer?.id
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (cur) p.selected else p.buttons).clickable { repo.selectServer(srv.id) }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(srv.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (cur) p.selectedInk.fg else p.buttonsInk.fg)
                    Text(srv.baseUrl, style = MaterialTheme.typography.labelSmall, color = if (cur) p.selectedInk.muted else p.buttonsInk.muted)
                }
                if (state.servers.size > 1) {
                    UtaruIconBtn(onClick = { repo.removeServer(srv.id) }, size = 24.dp) {
                        Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UtaruActionButton(accent = true, onClick = onAddServer) { Text(t(2013), style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(onClick = { scope.launch { repo.rotateToken() } }) { Text(t(2015), style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(onClick = onOpenRecovery) { Text(t(701), style = MaterialTheme.typography.labelSmall) }
        }
        SwitchLine(t(2005), state.biometricLock) { repo.updateBiometricLock(it) }
        SwitchLine(t(2022), bgNotif) {
            bgNotif = it
            repo.store.bgNotifications = it
            onSyncBgService()
        }
    }

    if (permProjects.isNotEmpty()) {
        UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
            Text(t(1266), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
            permProjects.forEach { pp ->
                val proj = pp.optString("project")
                val cnt = pp.optInt("count")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$proj ($cnt)", style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    UtaruActionButton(danger = true, onClick = {
                        scope.launch {
                            val r = repo.runAuthed { b, tok -> repo.api.post(b, "projects/permissions/reset", tok, JSONObject().put("project", proj)) }
                            permProjects = r?.optJSONArray("projects").toObjectList()
                        }
                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)) { Text(t(1268), style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

// ==================== SECURITY TAB ====================

@Composable
private fun SettingsSecurityTab(
    state: AppUiState,
    repo: UtaruRepository,
    onOpenSecurityJournal: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var authStatus by remember { mutableStateOf<AuthStatus?>(null) }
    var sessions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var devices by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

    var curPass by remember { mutableStateOf("") }
    var newUser by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    var totpQrSvg by remember { mutableStateOf<String?>(null) }
    var totpSecret by remember { mutableStateOf<String?>(null) }
    var totpCode by remember { mutableStateOf("") }
    var recoveryCodes by remember { mutableStateOf<List<String>>(emptyList()) }

    // Project protection policy (security/settings)
    var retention by remember { mutableStateOf("30") }
    var autoStop by remember { mutableStateOf(false) }
    var attempts by remember { mutableStateOf("5") }
    var minutes by remember { mutableStateOf("10") }
    var secNotify by remember { mutableStateOf(true) }

    fun reload() {
        scope.launch {
            val st = repo.runAuthed { b, tok -> JsonParsers.parseAuthStatus(repo.api.get(b, "auth/status", tok)) }
            if (st != null) {
                authStatus = st
                if (newUser.isEmpty()) newUser = st.username
            }
            val sd = repo.runAuthed { b, tok -> repo.api.get(b, "auth/sessions", tok) }
            sessions = sd?.optJSONArray("sessions").toObjectList()
            devices = sd?.optJSONArray("devices").toObjectList()

            val pol = repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, JSONObject()) }
            if (pol != null) {
                retention = pol.optInt("retention", 30).toString()
                autoStop = pol.optBoolean("stop")
                attempts = pol.optInt("attempts", 5).toString()
                minutes = pol.optInt("minutes", 10).toString()
                secNotify = pol.optBoolean("notify", true)
            }
        }
    }
    LaunchedEffect(Unit) { reload() }

    // Credentials
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(t(627), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        UtaruInputField(value = newUser, onValueChange = { newUser = it }, placeholder = t(581))
        UtaruInputField(
            value = curPass,
            onValueChange = { curPass = it },
            placeholder = t(625),
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                UtaruIconBtn(onClick = { showPass = !showPass }, size = 22.dp) {
                    Icon(if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, tint = p.inputInk.muted, modifier = Modifier.size(14.dp))
                }
            },
        )
        UtaruInputField(value = newPass, onValueChange = { newPass = it }, placeholder = t(626), visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UtaruActionButton(enabled = curPass.isNotBlank(), accent = true, onClick = {
                val body = JSONObject().put("currentPassword", curPass)
                if (newUser.isNotBlank()) body.put("username", newUser.trim())
                if (newPass.isNotBlank()) body.put("newPassword", newPass)
                scope.launch {
                    val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/password", tok, body) }
                    if (r != null) { curPass = ""; newPass = ""; repo.setNotice(t(1371)); reload() }
                }
            }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            UtaruActionButton(danger = true, onClick = { repo.logout(remoteRevoke = true) }) { Text(t(617), style = MaterialTheme.typography.bodySmall) }
            UtaruActionButton(danger = true, onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.logoutAll(b, tok) }; repo.logout(remoteRevoke = false) } }) {
                Text(t(618), style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    // 2FA TOTP
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        val enabled = authStatus?.totpEnabled == true
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t(628), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
            Text(if (enabled) t(629) else t(630), style = MaterialTheme.typography.labelSmall, color = if (enabled) p.success else winInk.muted)
        }
        if (enabled) {
            Text(t(638, "count" to (authStatus?.recoveryRemaining ?: 0)), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            UtaruInputField(value = totpCode, onValueChange = { totpCode = it }, placeholder = t(634))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UtaruActionButton(enabled = curPass.isNotBlank() && totpCode.isNotBlank(), danger = true, onClick = {
                    scope.launch {
                        val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/disable", tok, JSONObject().put("currentPassword", curPass).put("code", totpCode.trim())) }
                        if (r != null) { totpCode = ""; reload() }
                    }
                }) { Text(t(632), style = MaterialTheme.typography.labelSmall) }
                UtaruActionButton(enabled = curPass.isNotBlank(), onClick = {
                    scope.launch {
                        val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/recovery", tok, JSONObject().put("currentPassword", curPass)) }
                        recoveryCodes = r?.optJSONArray("recoveryCodes").toStringList()
                        reload()
                    }
                }) { Text(t(637), style = MaterialTheme.typography.labelSmall) }
            }
        } else {
            if (totpQrSvg == null) {
                UtaruActionButton(enabled = curPass.isNotBlank(), accent = true, onClick = {
                    scope.launch {
                        val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/begin", tok, JSONObject().put("currentPassword", curPass)) }
                        if (r != null) { totpQrSvg = r.optString("qrSvg"); totpSecret = r.optString("secret") }
                    }
                }) { Text(t(631), style = MaterialTheme.typography.labelSmall) }
            } else {
                Text(t(633), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    QrCodeView(qrSvg = totpQrSvg.orEmpty(), size = 170.dp)
                }
                if (!totpSecret.isNullOrBlank()) {
                    Text(totpSecret.orEmpty(), style = UtaruMonoStyle, color = winInk.fg)
                }
                UtaruInputField(value = totpCode, onValueChange = { totpCode = it }, placeholder = t(634))
                UtaruActionButton(enabled = totpCode.isNotBlank(), accent = true, onClick = {
                    scope.launch {
                        val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/enable", tok, JSONObject().put("code", totpCode.trim())) }
                        if (r != null) {
                            recoveryCodes = r.optJSONArray("recoveryCodes").toStringList()
                            totpQrSvg = null; totpSecret = null; totpCode = ""
                            reload()
                        }
                    }
                }) { Text(t(635), style = MaterialTheme.typography.labelSmall) }
            }
        }
        if (recoveryCodes.isNotEmpty()) {
            Text(t(636), style = MaterialTheme.typography.labelSmall, color = p.warning)
            Text(recoveryCodes.joinToString("\n"), style = UtaruMonoStyle, color = winInk.fg, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.code).padding(8.dp))
        }
    }

    // Project Protection Policy + Security Journal shortcut
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t(1123), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
            UtaruActionButton(onClick = onOpenSecurityJournal, padding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)) { Text(t(1113), style = MaterialTheme.typography.labelSmall) }
        }
        Text(t(1124), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
        UtaruInputField(value = retention, onValueChange = { retention = it.filter(Char::isDigit) })
        SwitchLine(t(1125), autoStop) { autoStop = it }
        if (autoStop) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(t(1126), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = attempts, onValueChange = { attempts = it.filter(Char::isDigit) })
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(t(1127), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = minutes, onValueChange = { minutes = it.filter(Char::isDigit) })
                }
            }
        }
        SwitchLine(t(1128), secNotify) { secNotify = it }
        UtaruActionButton(accent = true, onClick = {
            val body = JSONObject()
                .put("retention", retention.toIntOrNull() ?: 30)
                .put("stop", autoStop)
                .put("attempts", attempts.toIntOrNull() ?: 5)
                .put("minutes", minutes.toIntOrNull() ?: 10)
                .put("notify", secNotify)
            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, body) }; repo.setNotice(t(1371)) }
        }) { Text(t(14), style = MaterialTheme.typography.labelSmall) }
    }

    // Sessions & Devices
    UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(t(639), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        sessions.forEach { s ->
            val sid = s.optString("id")
            val isCur = s.optBoolean("current")
            val seen = s.optLong("lastSeenAt").takeIf { it > 0L }?.let { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(it)) }.orEmpty()
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.optString("ip", sid), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    Text(listOfNotNull(if (isCur) t(641) else null, seen.takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
                if (!isCur) {
                    UtaruActionButton(danger = true, onClick = {
                        scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "auth/sessions/revoke", tok, JSONObject().put("id", sid)) }; reload() }
                    }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(642), style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
        UtaruDivider()
        Text(t(640), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        if (devices.isEmpty()) Text(t(643), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
        devices.forEach { d ->
            val did = d.optString("id")
            val isCur = did == state.activeServer?.deviceId
            val hasFcm = d.optBoolean("hasFcm") || !d.optString("fcmToken").isNullOrBlank()
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(d.optString("name", did), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    Text(listOfNotNull(d.optString("platform"), if (isCur) t(641) else null, if (hasFcm) "FCM" else null).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
                UtaruActionButton(danger = true, onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "auth/devices/revoke", tok, JSONObject().put("id", did)) }; reload() }
                }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(642), style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

// ==================== NOTIFICATIONS TAB ====================

@Composable
private fun SettingsNotificationsTab(repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var current by remember { mutableStateOf(AppNotificationSettings()) }
    var enabled by remember { mutableStateOf(false) }
    var onlyAway by remember { mutableStateOf(false) }
    var channel by remember { mutableStateOf("direct") }
    var detail by remember { mutableStateOf("short") }
    var lang by remember { mutableStateOf("en") }
    var weeklyReset by remember { mutableStateOf(false) }
    var fiveReset by remember { mutableStateOf(false) }
    var weeklyMin by remember { mutableStateOf("0") }
    val proxyAlerts = remember { mutableStateMapOf<String, Boolean>() }

    // Firebase fields
    var fbSaJson by remember { mutableStateOf("") }
    var fbGsJson by remember { mutableStateOf("") }
    var fbProj by remember { mutableStateOf("") }
    var fbApp by remember { mutableStateOf("") }
    var fbKey by remember { mutableStateOf("") }
    var fbSender by remember { mutableStateOf("") }

    // ntfy fields (never pre-filled with redacted secrets; blank = keep existing!)
    var ntfyUrl by remember { mutableStateOf("") }
    var ntfyTopic by remember { mutableStateOf("") }
    var ntfyAuth by remember { mutableStateOf("none") }
    var ntfyToken by remember { mutableStateOf("") }
    var ntfyUser by remember { mutableStateOf("") }
    var ntfyPass by remember { mutableStateOf("") }

    fun applyLoaded(n: AppNotificationSettings) {
        current = n
        enabled = n.enabled; onlyAway = n.onlyWhenAway; channel = n.channel; detail = n.detailLevel; lang = n.language
        weeklyReset = n.weeklyReset; fiveReset = n.fiveHourReset; weeklyMin = n.weeklyMinimum.toString()
        proxyAlerts.clear(); proxyAlerts.putAll(n.proxy)
        fbProj = n.firebaseProjectId; fbApp = n.firebaseAppId; fbKey = n.firebaseApiKey; fbSender = n.firebaseSenderId
        ntfyUrl = n.ntfyUrl; ntfyTopic = n.ntfyTopic; ntfyAuth = n.ntfyAuthKind; ntfyUser = n.ntfyUsername
        ntfyToken = ""; ntfyPass = ""; fbSaJson = ""; fbGsJson = ""
    }

    LaunchedEffect(Unit) {
        repo.runAuthed { b, tok -> repo.api.notifications(b, tok) }?.let(::applyLoaded)
    }

    val saPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            fbSaJson = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty() }
        }
    }
    val gsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            fbGsJson = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty() }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
            SwitchLine(t(644), enabled) { enabled = it }
            SwitchLine(t(645), onlyAway) { onlyAway = it }
            Text(t(646), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("direct" to t(647), "firebase" to t(648), "ntfy" to t(649)).forEach { (id, label) ->
                    UtaruActionButton(onClick = { channel = id }, selected = channel == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                }
            }
            Text(t(670), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                UtaruActionButton(onClick = { detail = "short" }, selected = detail == "short") { Text(t(671), style = MaterialTheme.typography.labelSmall) }
                UtaruActionButton(onClick = { detail = "full" }, selected = detail == "full") { Text(t(672), style = MaterialTheme.typography.labelSmall) }
            }
            Text(t(673), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                UtaruActionButton(onClick = { lang = "en" }, selected = lang == "en") { Text(t(392), style = MaterialTheme.typography.labelSmall) }
                UtaruActionButton(onClick = { lang = "ru" }, selected = lang == "ru") { Text(t(393), style = MaterialTheme.typography.labelSmall) }
            }
        }

        // Quota resets & Proxy alerts
        UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
            Text(t(753), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
            SwitchLine(t(754), weeklyReset) { weeklyReset = it }
            SwitchLine(t(755), fiveReset) { fiveReset = it }
            Text(t(756), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            UtaruInputField(value = weeklyMin, onValueChange = { weeklyMin = it.filter(Char::isDigit) })
            UtaruDivider()
            Text(t(1000), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
            listOf("lost", "restored", "switched", "subscription", "update").forEach { key ->
                SwitchLine("Proxy · $key", proxyAlerts[key] == true) { proxyAlerts[key] = it }
            }
        }

        if (channel == "firebase") {
            UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
                Text(t(648), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                if (current.firebaseServiceAccountEmail.isNotBlank()) {
                    Text(current.firebaseServiceAccountEmail, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.success)
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UtaruActionButton(onClick = { saPicker.launch(arrayOf("application/json", "*/*")) }) { Text(t(674), style = MaterialTheme.typography.labelSmall) }
                    UtaruActionButton(onClick = { gsPicker.launch(arrayOf("application/json", "*/*")) }) { Text(t(675), style = MaterialTheme.typography.labelSmall) }
                    if (current.firebaseHasServiceAccount) {
                        UtaruActionButton(danger = true, onClick = {
                            scope.launch {
                                val r = repo.runAuthed { b, tok -> repo.api.post(b, "notifications", tok, JSONObject().put("firebase", JSONObject().put("clearServiceAccount", true))) }
                                if (r != null) applyLoaded(JsonParsers.parseNotifications(r))
                            }
                        }) { Text(t(680), style = MaterialTheme.typography.labelSmall) }
                    }
                }
                UtaruInputField(value = fbProj, onValueChange = { fbProj = it }, placeholder = t(676))
                UtaruInputField(value = fbApp, onValueChange = { fbApp = it }, placeholder = t(677))
                UtaruInputField(value = fbKey, onValueChange = { fbKey = it }, placeholder = t(678))
                UtaruInputField(value = fbSender, onValueChange = { fbSender = it }, placeholder = t(679))
            }
        }

        if (channel == "ntfy") {
            UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
                Text(t(649), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                UtaruInputField(value = ntfyUrl, onValueChange = { ntfyUrl = it }, placeholder = "https://ntfy.sh")
                UtaruInputField(value = ntfyTopic, onValueChange = { ntfyTopic = it }, placeholder = "Topic")
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("none", "token", "basic").forEach { a ->
                        UtaruActionButton(onClick = { ntfyAuth = a }, selected = ntfyAuth == a) { Text(a, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                if (ntfyAuth == "token") {
                    UtaruInputField(value = ntfyToken, onValueChange = { ntfyToken = it }, placeholder = if (current.ntfyHasToken) t(601) else "Token", visualTransformation = PasswordVisualTransformation())
                }
                if (ntfyAuth == "basic") {
                    UtaruInputField(value = ntfyUser, onValueChange = { ntfyUser = it }, placeholder = t(581))
                    UtaruInputField(value = ntfyPass, onValueChange = { ntfyPass = it }, placeholder = if (current.ntfyHasPassword) t(601) else t(583), visualTransformation = PasswordVisualTransformation())
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UtaruActionButton(accent = true, onClick = {
                val proxyObj = JSONObject()
                proxyAlerts.forEach { (k, v) -> proxyObj.put(k, v) }
                val body = JSONObject()
                    .put("enabled", enabled)
                    .put("onlyWhenAway", onlyAway)
                    .put("channel", channel)
                    .put("detailLevel", detail)
                    .put("language", lang)
                    .put("weeklyReset", weeklyReset)
                    .put("fiveHourReset", fiveReset)
                    .put("weeklyMinimum", (weeklyMin.toIntOrNull() ?: 0).coerceIn(0, 100))
                    .put("proxy", proxyObj)
                if (channel == "firebase") {
                    val fb = JSONObject().put(
                        "client",
                        JSONObject().put("projectId", fbProj.trim()).put("appId", fbApp.trim()).put("apiKey", fbKey.trim()).put("messagingSenderId", fbSender.trim()),
                    )
                    if (fbSaJson.isNotBlank()) fb.put("serviceAccountJson", fbSaJson)
                    if (fbGsJson.isNotBlank()) fb.put("googleServicesJson", fbGsJson)
                    body.put("firebase", fb)
                }
                if (channel == "ntfy") {
                    val nf = JSONObject().put("url", ntfyUrl.trim()).put("topic", ntfyTopic.trim()).put("authKind", ntfyAuth)
                    // Only send token/password when user typed a new value — never overwrite saved secrets with ""!
                    if (ntfyToken.isNotBlank()) nf.put("token", ntfyToken.trim())
                    if (ntfyUser.isNotBlank()) nf.put("username", ntfyUser.trim())
                    if (ntfyPass.isNotBlank()) nf.put("password", ntfyPass)
                    body.put("ntfy", nf)
                }
                scope.launch {
                    val r = repo.runAuthed { b, tok -> repo.api.post(b, "notifications", tok, body) }
                    if (r != null) {
                        applyLoaded(JsonParsers.parseNotifications(r))
                        repo.setNotice(t(1371))
                    }
                }
            }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }

            UtaruActionButton(onClick = {
                scope.launch {
                    val r = repo.runAuthed { b, tok -> repo.api.post(b, "notifications/test", tok, JSONObject().put("language", lang)) }
                    if (r != null) repo.setNotice(t(353))
                }
            }) { Text(t(2037), style = MaterialTheme.typography.bodySmall) }
        }
    }
}
