package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.AppNotificationSettings
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.AuthStatus
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminScaffold(
    title: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val extra = LocalUtaruColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            navigationIcon = {
                if (showBackButton) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) }
                }
            },
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            actions = {
                if (onAdd != null) {
                    IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, contentDescription = null) }
                }
                if (onRefresh != null) {
                    IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, contentDescription = null) }
                }
            },
        )
        HorizontalDivider(color = extra.border.copy(alpha = 0.6f))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

@Composable
internal fun SectionCard(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val extra = LocalUtaruColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.8f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                    }
                }
                if (trailing != null) trailing()
            }
            content()
        }
    }
}

@Composable
internal fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    danger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalUtaruColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                colors = if (danger) ButtonDefaults.buttonColors(containerColor = extra.danger) else ButtonDefaults.buttonColors(),
                onClick = { onDismiss(); onConfirm() },
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(cancelText) } },
    )
}

@Composable
fun IntegrationsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var data by remember { mutableStateOf<JSONObject?>(null) }

    // GitHub device login dialog
    var ghLoginDialog by remember { mutableStateOf<JSONObject?>(null) }

    // MCP dialog (add / edit, remote / local)
    var showMcpDialog by remember { mutableStateOf(false) }
    var mcpOriginal by remember { mutableStateOf<String?>(null) }
    var mcpName by remember { mutableStateOf("") }
    var mcpKind by remember { mutableStateOf("remote") }
    var mcpUrl by remember { mutableStateOf("") }
    var mcpBearer by remember { mutableStateOf("") }
    var mcpClientId by remember { mutableStateOf("") }
    var mcpClientSecret by remember { mutableStateOf("") }
    var mcpCommand by remember { mutableStateOf("") }
    var mcpArgs by remember { mutableStateOf("") }
    var mcpEnv by remember { mutableStateOf("") }

    // OAuth callback dialog
    var showOauthDialog by remember { mutableStateOf(false) }
    var oauthUrl by remember { mutableStateOf<String?>(null) }
    var oauthState by remember { mutableStateOf("") }
    var oauthCode by remember { mutableStateOf("") }

    // SSH dialog (add / edit, full fields)
    var showSshDialog by remember { mutableStateOf(false) }
    var sshOriginal by remember { mutableStateOf<String?>(null) }
    var sshName by remember { mutableStateOf("") }
    var sshHost by remember { mutableStateOf("") }
    var sshPort by remember { mutableStateOf("22") }
    var sshUser by remember { mutableStateOf("") }
    var sshAuthType by remember { mutableStateOf("password") }
    var sshSecret by remember { mutableStateOf("") }
    var sshPassphrase by remember { mutableStateOf("") }
    var sshDesc by remember { mutableStateOf("") }

    // Secret dialog (add / edit)
    var showSecretDialog by remember { mutableStateOf(false) }
    var secOriginal by remember { mutableStateOf<String?>(null) }
    var secName by remember { mutableStateOf("") }
    var secValue by remember { mutableStateOf("") }
    var secDesc by remember { mutableStateOf("") }

    var deleteTarget by remember { mutableStateOf<Triple<String, String, suspend () -> Unit>?>(null) }

    fun reload() {
        scope.launch {
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
            data = res
            val gh = res?.optJSONObject("github")
            if (ghLoginDialog != null && gh?.optBoolean("connected") == true) {
                ghLoginDialog = null
            }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold(t(574), showBackButton, onBack, onRefresh = ::reload) {
        val gh = data?.optJSONObject("github")
        val ghConnected = gh?.optBoolean("connected") == true
        val ghCode = gh?.optString("userCode").orEmpty().ifBlank { gh?.optString("code").orEmpty() }
        SectionCard(
            title = t(575),
            subtitle = if (ghConnected) "GitHub · ${gh.optString("login")}" else "GitHub · ${t(1006)}",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!ghConnected) {
                    Button(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/login", tok) }
                            if (res != null) ghLoginDialog = res
                            reload()
                        }
                    }) { Text(t(37)) }
                }
                if (ghCode.isNotBlank() && !ghConnected) {
                    OutlinedButton(onClick = { ghLoginDialog = gh }) { Text(t(226)) }
                    OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/cancel", tok) }; ghLoginDialog = null; reload() } }) { Text(t(12)) }
                }
                if (ghConnected) {
                    OutlinedButton(onClick = {
                        deleteTarget = Triple(t(223), "GitHub") {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/logout", tok) }
                            reload()
                        }
                    }) { Text(t(223), color = extra.danger) }
                }
            }
        }

        SectionCard(
            title = "MCP",
            trailing = {
                Row {
                    TextButton(onClick = { oauthUrl = null; oauthState = ""; oauthCode = ""; showOauthDialog = true }) { Text("OAuth") }
                    IconButton(onClick = {
                        mcpOriginal = null; mcpName = ""; mcpKind = "remote"; mcpUrl = ""; mcpBearer = ""
                        mcpClientId = ""; mcpClientSecret = ""; mcpCommand = ""; mcpArgs = ""; mcpEnv = ""
                        showMcpDialog = true
                    }) { Icon(Icons.Rounded.Add, t(240)) }
                }
            },
        ) {
            val list = data?.optJSONArray("mcp").toObjectList()
            if (list.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            list.forEach { m ->
                val name = m.optString("name")
                val authLink = m.optString("authorizationUrl").takeIf { it.startsWith("https://") }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(m.optString("url", m.optString("command")), style = MaterialTheme.typography.labelSmall, color = extra.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (authLink != null) {
                        TextButton(onClick = { oauthUrl = authLink; oauthState = ""; oauthCode = ""; showOauthDialog = true }) { Text("OAuth") }
                    }
                    TextButton(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/connect", tok, JSONObject().put("name", name)) }
                            val nextAuth = res?.optString("authorizationUrl")?.takeIf { it.startsWith("https://") }
                            if (nextAuth != null) { oauthUrl = nextAuth; showOauthDialog = true }
                            reload()
                        }
                    }) { Text(t(1004)) }
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/test", tok, JSONObject().put("name", name)) } } }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, t(612), modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = {
                        mcpOriginal = name; mcpName = name; mcpKind = m.optString("kind", if (m.has("command")) "local" else "remote")
                        mcpUrl = m.optString("url"); mcpBearer = ""; mcpClientId = m.optString("clientId"); mcpClientSecret = ""
                        mcpCommand = m.optString("command"); mcpArgs = m.optJSONArray("args")?.toString().orEmpty()
                        mcpEnv = m.optJSONObject("env")?.toString().orEmpty()
                        showMcpDialog = true
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Edit, t(597), modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = {
                        deleteTarget = Triple(t(242), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/remove", tok, JSONObject().put("name", name)) }
                            reload()
                        }
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, t(242), tint = extra.danger, modifier = Modifier.size(16.dp)) }
                }
            }
        }

        SectionCard(
            title = t(576),
            trailing = {
                IconButton(onClick = {
                    sshOriginal = null; sshName = ""; sshHost = ""; sshPort = "22"; sshUser = ""
                    sshAuthType = "password"; sshSecret = ""; sshPassphrase = ""; sshDesc = ""
                    showSshDialog = true
                }) { Icon(Icons.Rounded.Add, t(587)) }
            },
        ) {
            val list = data?.optJSONArray("ssh").toObjectList()
            if (list.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            list.forEach { s ->
                val name = s.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text("${s.optString("username")}@${s.optString("host")}:${s.optInt("port", 22)}", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                        if (s.optString("description").isNotBlank()) Text(s.optString("description"), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/test", tok, JSONObject().put("name", name)) } } }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, t(612), modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = {
                        sshOriginal = name; sshName = name; sshHost = s.optString("host")
                        sshPort = s.optInt("port", 22).toString(); sshUser = s.optString("username")
                        sshAuthType = s.optString("authType", "password"); sshSecret = ""; sshPassphrase = ""; sshDesc = s.optString("description")
                        showSshDialog = true
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Edit, t(597), modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = {
                        deleteTarget = Triple(t(242), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/remove", tok, JSONObject().put("name", name)) }
                            reload()
                        }
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, t(242), tint = extra.danger, modifier = Modifier.size(16.dp)) }
                }
            }
        }

        SectionCard(
            title = t(577),
            trailing = {
                IconButton(onClick = {
                    secOriginal = null; secName = ""; secValue = ""; secDesc = ""
                    showSecretDialog = true
                }) { Icon(Icons.Rounded.Add, t(590)) }
            },
        ) {
            val list = data?.optJSONArray("secrets").toObjectList()
            if (list.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            list.forEach { sec ->
                val name = sec.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        if (sec.optString("description").isNotBlank()) Text(sec.optString("description"), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    IconButton(onClick = {
                        secOriginal = name; secName = name; secValue = ""; secDesc = sec.optString("description")
                        showSecretDialog = true
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Edit, t(597), modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = {
                        deleteTarget = Triple(t(242), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/remove", tok, JSONObject().put("name", name)) }
                            reload()
                        }
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, t(242), tint = extra.danger, modifier = Modifier.size(16.dp)) }
                }
            }
        }
    }

    ghLoginDialog?.let { info ->
        val code = info.optString("userCode").ifBlank { info.optString("code") }
        val link = info.optString("verificationUri").ifBlank { "https://github.com/login/device" }
        AlertDialog(
            onDismissRequest = { ghLoginDialog = null },
            title = { Text(t(226)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (code.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(code, style = UtaruMonoStyle.copy(fontWeight = FontWeight.Bold))
                                IconButton(onClick = { copyTextToClipboard(context, "github", code, t(2031)) }) {
                                    Icon(Icons.Rounded.ContentCopy, t(526), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) } }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t(24))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { reload() }) { Text(t(2034)) } },
            dismissButton = { TextButton(onClick = { ghLoginDialog = null }) { Text(t(27)) } },
        )
    }

    if (showMcpDialog) {
        AlertDialog(
            onDismissRequest = { showMcpDialog = false },
            title = { Text(if (mcpOriginal == null) t(240) else t(597)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mcpName, onValueChange = { mcpName = it }, label = { Text(t(227)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = mcpKind == "remote", onClick = { mcpKind = "remote" }, label = { Text(t(229)) })
                        FilterChip(selected = mcpKind == "local", onClick = { mcpKind = "local" }, label = { Text(t(230)) })
                    }
                    if (mcpKind == "remote") {
                        OutlinedTextField(value = mcpUrl, onValueChange = { mcpUrl = it }, label = { Text(t(231)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mcpBearer, onValueChange = { mcpBearer = it }, label = { Text(t(232)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mcpClientId, onValueChange = { mcpClientId = it }, label = { Text(t(234)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mcpClientSecret, onValueChange = { mcpClientSecret = it }, label = { Text(t(235)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    } else {
                        OutlinedTextField(value = mcpCommand, onValueChange = { mcpCommand = it }, label = { Text(t(237)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mcpArgs, onValueChange = { mcpArgs = it }, label = { Text(t(238)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mcpEnv, onValueChange = { mcpEnv = it }, label = { Text(t(239)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = mcpName.isNotBlank() && ((mcpKind == "remote" && mcpUrl.isNotBlank()) || (mcpKind == "local" && mcpCommand.isNotBlank())),
                    onClick = {
                        val orig = mcpOriginal
                        val body = JSONObject().put("name", mcpName.trim()).put("kind", mcpKind)
                        if (orig != null) body.put("originalName", orig)
                        if (mcpKind == "remote") {
                            body.put("url", mcpUrl.trim())
                            if (mcpBearer.isNotBlank()) body.put("bearer", mcpBearer)
                            if (mcpClientId.isNotBlank()) body.put("clientId", mcpClientId.trim())
                            if (mcpClientSecret.isNotBlank()) body.put("clientSecret", mcpClientSecret)
                        } else {
                            body.put("command", mcpCommand.trim())
                            if (mcpArgs.isNotBlank()) runCatching { JSONArray(mcpArgs) }.getOrNull()?.let { body.put("args", it) }
                            if (mcpEnv.isNotBlank()) runCatching { JSONObject(mcpEnv) }.getOrNull()?.let { body.put("env", it) }
                        }
                        showMcpDialog = false
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, if (orig == null) "integrations/mcp/add" else "integrations/mcp/update", tok, body) }
                            reload()
                        }
                    },
                ) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showMcpDialog = false }) { Text(t(12)) } },
        )
    }

    if (showOauthDialog) {
        AlertDialog(
            onDismissRequest = { showOauthDialog = false },
            title = { Text("OAuth") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    oauthUrl?.let { link ->
                        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) } }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(24))
                        }
                    }
                    OutlinedTextField(value = oauthState, onValueChange = { oauthState = it }, label = { Text("state") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = oauthCode, onValueChange = { oauthCode = it }, label = { Text(t(25)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = oauthState.isNotBlank() && oauthCode.isNotBlank(), onClick = {
                    showOauthDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "integrations/oauth/complete", tok, JSONObject().put("state", oauthState.trim()).put("code", oauthCode.trim())) }
                        reload()
                    }
                }) { Text(t(251)) }
            },
            dismissButton = { TextButton(onClick = { showOauthDialog = false }) { Text(t(12)) } },
        )
    }

    if (showSshDialog) {
        AlertDialog(
            onDismissRequest = { showSshDialog = false },
            title = { Text(if (sshOriginal == null) t(587) else t(597)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sshName, onValueChange = { sshName = it }, label = { Text(t(578)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sshHost, onValueChange = { sshHost = it }, label = { Text(t(579)) }, singleLine = true, modifier = Modifier.weight(2f))
                        OutlinedTextField(value = sshPort, onValueChange = { sshPort = it.filter(Char::isDigit) }, label = { Text(t(580)) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = sshUser, onValueChange = { sshUser = it }, label = { Text(t(581)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = sshAuthType == "password", onClick = { sshAuthType = "password" }, label = { Text(t(583)) })
                        FilterChip(selected = sshAuthType == "key", onClick = { sshAuthType = "key" }, label = { Text(t(584)) })
                    }
                    OutlinedTextField(
                        value = sshSecret,
                        onValueChange = { sshSecret = it },
                        label = { Text(if (sshAuthType == "key") t(584) else t(583)) },
                        visualTransformation = if (sshAuthType == "key") androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        minLines = if (sshAuthType == "key") 3 else 1,
                        singleLine = sshAuthType != "key",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (sshAuthType == "key") {
                        OutlinedTextField(value = sshPassphrase, onValueChange = { sshPassphrase = it }, label = { Text(t(585)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = sshDesc, onValueChange = { sshDesc = it }, label = { Text(t(586)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = sshName.isNotBlank() && sshHost.isNotBlank() && sshUser.isNotBlank(), onClick = {
                    val orig = sshOriginal
                    val body = JSONObject().put("name", sshName.trim()).put("host", sshHost.trim())
                        .put("port", sshPort.toIntOrNull() ?: 22).put("username", sshUser.trim())
                        .put("authType", sshAuthType).put("description", sshDesc.trim())
                    if (orig != null) body.put("originalName", orig)
                    if (sshSecret.isNotBlank()) body.put("secret", sshSecret)
                    if (sshPassphrase.isNotBlank()) body.put("passphrase", sshPassphrase)
                    showSshDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, if (orig == null) "integrations/ssh/add" else "integrations/ssh/update", tok, body) }
                        reload()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showSshDialog = false }) { Text(t(12)) } },
        )
    }

    if (showSecretDialog) {
        AlertDialog(
            onDismissRequest = { showSecretDialog = false },
            title = { Text(if (secOriginal == null) t(590) else t(597)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = secName, onValueChange = { secName = it }, label = { Text(t(588)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = secValue, onValueChange = { secValue = it }, label = { Text(t(589)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = secDesc, onValueChange = { secDesc = it }, label = { Text(t(586)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = secName.isNotBlank() && (secOriginal != null || secValue.isNotBlank()), onClick = {
                    val orig = secOriginal
                    val body = JSONObject().put("name", secName.trim()).put("description", secDesc.trim())
                    if (orig != null) body.put("originalName", orig)
                    if (secValue.isNotBlank()) body.put("value", secValue)
                    showSecretDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, if (orig == null) "integrations/secrets/add" else "integrations/secrets/update", tok, body) }
                        reload()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showSecretDialog = false }) { Text(t(12)) } },
        )
    }

    deleteTarget?.let { (title, name, action) ->
        ConfirmActionDialog(title, name, t(29), t(12), onConfirm = { scope.launch { action() } }, onDismiss = { deleteTarget = null })
    }
}

@Composable
fun SecurityScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var logEntries by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selectedProject by remember(state.state.projects) { mutableStateOf(state.state.projects.firstOrNull()?.name.orEmpty()) }
    var filterTool by remember { mutableStateOf("") }
    var policyData by remember { mutableStateOf<JSONObject?>(null) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val pickedTools = remember { mutableStateListOf<String>() }
    val pickedSkills = remember { mutableStateListOf<String>() }
    val pickedPlugins = remember { mutableStateListOf<String>() }

    var sRetention by remember { mutableStateOf("30") }
    var sAttempts by remember { mutableStateOf("3") }
    var sMinutes by remember { mutableStateOf("10") }
    var sStop by remember { mutableStateOf(true) }
    var sNotify by remember { mutableStateOf(true) }

    fun reload() {
        scope.launch {
            val req = JSONObject().put("action", "list")
            if (filterTool.isNotBlank()) req.put("tool", filterTool.trim())
            logEntries = repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, req) }?.optJSONArray("entries").toObjectList()
            if (selectedProject.isNotBlank()) {
                policyData = repo.runAuthed { b, tok -> repo.api.get(b, "policy?project=${UtaruUrls.encodeSegment(selectedProject)}", tok) }
            }
        }
    }
    LaunchedEffect(selectedProject) { reload() }

    AdminScaffold(t(615), showBackButton, onBack, onRefresh = ::reload) {
        SectionCard(
            title = t(1123),
            trailing = {
                TextButton(onClick = {
                    val sec = state.state.raw.optJSONObject("security") ?: JSONObject()
                    sRetention = sec.optInt("retention", 30).toString()
                    sAttempts = sec.optInt("attempts", 3).toString()
                    sMinutes = sec.optInt("minutes", 10).toString()
                    sStop = sec.optBoolean("stop", true)
                    sNotify = sec.optBoolean("notify", true)
                    showSettingsDialog = true
                }) { Text(t(295)) }
            },
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.state.projects.forEach { proj ->
                    FilterChip(selected = proj.name == selectedProject, onClick = { selectedProject = proj.name }, label = { Text(proj.name) })
                }
            }
            policyData?.optJSONObject("policy")?.let { pol ->
                Text(
                    "Tools: ${pol.optJSONArray("tools")?.length() ?: 0} · ${t(744)}: ${pol.optJSONArray("skills")?.length() ?: 0} · ${t(960)}: ${pol.optJSONArray("plugins")?.length() ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.subtleText,
                )
            }
            if (selectedProject.isNotBlank()) {
                OutlinedButton(onClick = {
                    val pol = policyData?.optJSONObject("policy") ?: JSONObject()
                    pickedTools.clear(); pickedTools.addAll(pol.optJSONArray("tools").toStringList())
                    pickedSkills.clear(); pickedSkills.addAll(pol.optJSONArray("skills").toStringList())
                    pickedPlugins.clear(); pickedPlugins.addAll(pol.optJSONArray("plugins").toStringList())
                    showPolicyDialog = true
                }) { Text(t(597)) }
            }
        }
        SectionCard(t(1113)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "read")) }; repo.refreshState(); reload() } }) { Text(t(2035)) }
                OutlinedButton(onClick = { confirmClear = true }) { Text(t(2036)) }
            }
            OutlinedTextField(
                value = filterTool,
                onValueChange = { filterTool = it },
                placeholder = { Text(t(1234)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = { IconButton(onClick = ::reload) { Icon(Icons.Rounded.Refresh, t(2034), modifier = Modifier.size(16.dp)) } },
            )
            if (logEntries.isEmpty()) Text(t(2028), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            logEntries.take(50).forEach { e ->
                Text(
                    "${e.optString("tool")} · ${e.optString("project")} · ${e.optString("action", e.optString("decision"))}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    if (showPolicyDialog) {
        val cat = policyData?.optJSONObject("catalog") ?: JSONObject()
        val allTools = cat.optJSONArray("tools").toObjectList().map { it.optString("id", it.optString("name")) }
            .ifEmpty { cat.optJSONArray("tools").toStringList() }
        val allSkills = cat.optJSONArray("skills").toObjectList().map { it.optString("path", it.optString("name")) }
            .ifEmpty { cat.optJSONArray("skills").toStringList() }
        val allPlugins = cat.optJSONArray("plugins").toObjectList().map { it.optString("id", it.optString("name")) }
            .ifEmpty { cat.optJSONArray("plugins").toStringList() }
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text("${t(2043)} · $selectedProject") },
            text = {
                Column(modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (allTools.isNotEmpty()) {
                        Text("Tools", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        allTools.forEach { id ->
                            SettingSwitchRow(id, id in pickedTools) { on -> if (on) pickedTools.add(id) else pickedTools.remove(id) }
                        }
                    }
                    if (allSkills.isNotEmpty()) {
                        HorizontalDivider()
                        Text(t(744), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        allSkills.forEach { id ->
                            SettingSwitchRow(id, id in pickedSkills) { on -> if (on) pickedSkills.add(id) else pickedSkills.remove(id) }
                        }
                    }
                    if (allPlugins.isNotEmpty()) {
                        HorizontalDivider()
                        Text(t(960), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        allPlugins.forEach { id ->
                            SettingSwitchRow(id, id in pickedPlugins) { on -> if (on) pickedPlugins.add(id) else pickedPlugins.remove(id) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showPolicyDialog = false
                    scope.launch {
                        val pol = JSONObject()
                            .put("tools", JSONArray(pickedTools.toList()))
                            .put("skills", JSONArray(pickedSkills.toList()))
                            .put("plugins", JSONArray(pickedPlugins.toList()))
                        repo.runAuthed { b, tok -> repo.api.post(b, "policy", tok, JSONObject().put("project", selectedProject).put("policy", pol)) }
                        reload()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showPolicyDialog = false }) { Text(t(12)) } },
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(t(1123)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sRetention, onValueChange = { sRetention = it.filter(Char::isDigit) }, label = { Text(t(1124)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sAttempts, onValueChange = { sAttempts = it.filter(Char::isDigit) }, label = { Text(t(1126)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sMinutes, onValueChange = { sMinutes = it.filter(Char::isDigit) }, label = { Text(t(1127)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SettingSwitchRow(t(1125), sStop) { sStop = it }
                    SettingSwitchRow(t(1128), sNotify) { sNotify = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showSettingsDialog = false
                    scope.launch {
                        val body = JSONObject()
                            .put("retention", (sRetention.toIntOrNull() ?: 30).coerceIn(1, 3650))
                            .put("attempts", (sAttempts.toIntOrNull() ?: 3).coerceIn(1, 100))
                            .put("minutes", (sMinutes.toIntOrNull() ?: 10).coerceIn(1, 1440))
                            .put("stop", sStop)
                            .put("notify", sNotify)
                        repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, body) }
                        repo.refreshState()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showSettingsDialog = false }) { Text(t(12)) } },
        )
    }

    if (confirmClear) {
        ConfirmActionDialog(t(2036), t(1113), t(2036), t(12), onConfirm = {
            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "clear")) }; reload() }
        }, onDismiss = { confirmClear = false })
    }
}

@Composable
fun AccountsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current

    var showAddEdit by remember { mutableStateOf(false) }
    var editProfileId by remember { mutableStateOf<String?>(null) }
    var newLabel by remember { mutableStateOf("") }
    var newProvider by remember { mutableStateOf("codex") }
    var newAccent by remember { mutableStateOf("") }

    var loginProfileId by remember { mutableStateOf<String?>(null) }
    var loginSessionId by remember { mutableStateOf<String?>(null) }
    var loginStatus by remember { mutableStateOf<JSONObject?>(null) }
    var loginCodeInput by remember { mutableStateOf("") }

    var storageProfileId by remember { mutableStateOf<String?>(null) }
    var storageItems by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

    var orchProfileId by remember { mutableStateOf<String?>(null) }
    var orchPlannerModel by remember { mutableStateOf("") }
    var orchPlannerEffort by remember { mutableStateOf("") }
    var orchExecModel by remember { mutableStateOf("") }
    var orchExecEffort by remember { mutableStateOf("") }

    var showRecoveryDialog by remember { mutableStateOf(false) }
    var recoveryItems by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var deleteAccount by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Poll active CLI login status
    LaunchedEffect(loginProfileId) {
        val pid = loginProfileId ?: return@LaunchedEffect
        while (loginProfileId == pid) {
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "profiles/${UtaruUrls.encodeSegment(pid)}/login", tok) }
            if (res != null) {
                loginStatus = res
                if (res.optBoolean("signedIn")) {
                    repo.refreshAll()
                    loginProfileId = null
                    break
                }
            }
            delay(2500)
        }
    }

    AdminScaffold(
        title = t(1174),
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = { scope.launch { repo.refreshAll() } },
        onAdd = { editProfileId = null; newLabel = ""; newProvider = "codex"; newAccent = ""; showAddEdit = true },
    ) {
        state.state.profiles.forEachIndexed { idx, profile ->
            val usage = state.usages[profile.id]
            SectionCard(
                title = profile.label,
                subtitle = "${profile.provider} · ${if (profile.signedIn) t(2057) else t(37)}",
                trailing = {
                    Row {
                        if (idx > 0) IconButton(onClick = {
                            val prev = state.state.profiles[idx - 1].id
                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "profiles/reorder", tok, JSONObject().put("profile", profile.id).put("before", prev)) }; repo.refreshState() }
                        }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.ArrowUpward, t(257), modifier = Modifier.size(16.dp)) }
                        if (idx < state.state.profiles.lastIndex) IconButton(onClick = {
                            val nextAfter = state.state.profiles.getOrNull(idx + 2)?.id
                            scope.launch {
                                val body = JSONObject().put("profile", profile.id)
                                if (nextAfter != null) body.put("before", nextAfter) else body.put("before", JSONObject.NULL)
                                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/reorder", tok, body) }
                                repo.refreshState()
                            }
                        }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.ArrowDownward, t(258), modifier = Modifier.size(16.dp)) }
                    }
                },
            ) {
                if (usage != null && usage.windows.isNotEmpty()) {
                    usage.windows.take(2).forEach { w ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(w.label, style = MaterialTheme.typography.labelSmall, color = extra.subtleText, modifier = Modifier.width(60.dp))
                            LinearProgressIndicator(progress = { w.remaining.coerceIn(0, 100) / 100f }, modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)))
                            Text("${w.remaining}%", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                        }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        loginCodeInput = ""
                        loginStatus = null
                        loginProfileId = profile.id
                        scope.launch {
                            val res = repo.runAuthed { b, tok ->
                                repo.api.post(b, "profiles/login", tok, JSONObject().put("profile", profile.id))
                            }
                            if (res != null) {
                                loginStatus = res
                                loginSessionId = res.optString("id").takeIf { it.isNotBlank() }
                            }
                        }
                    }) { Text(t(37)) }
                    OutlinedButton(onClick = {
                        editProfileId = profile.id; newLabel = profile.label; newProvider = profile.provider
                        newAccent = profile.accent.orEmpty(); showAddEdit = true
                    }) { Text(t(275)) }
                    OutlinedButton(onClick = {
                        storageProfileId = profile.id; storageItems = emptyList()
                        scope.launch {
                            val res = repo.runAuthed { b, tok ->
                                repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", profile.id).put("action", "list"))
                            }
                            storageItems = res?.optJSONArray("items").toObjectList()
                        }
                    }) { Text(t(1237)) }
                    if (profile.provider == "antigravity") {
                        OutlinedButton(onClick = {
                            orchProfileId = profile.id
                            scope.launch {
                                val res = repo.runAuthed { b, tok ->
                                    repo.api.post(b, "profiles/orchestrator", tok, JSONObject().put("profile", profile.id).put("action", "read"))
                                }
                                val o = res?.optJSONObject("orchestrator") ?: JSONObject()
                                val pl = o.optJSONObject("planner") ?: JSONObject()
                                val ex = o.optJSONObject("executor") ?: JSONObject()
                                orchPlannerModel = pl.optString("model"); orchPlannerEffort = pl.optString("effort")
                                orchExecModel = ex.optString("model"); orchExecEffort = ex.optString("effort")
                            }
                        }) { Text("Orchestrator") }
                    }
                    if ((usage?.availableResets ?: 0) > 0) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.resetUsage(b, tok, profile.id, UUID.randomUUID().toString()) }
                                repo.refreshUsage(profile.id, true)
                            }
                        }) { Text(t(53)) }
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/logout", tok, JSONObject().put("profile", profile.id)) }
                            repo.refreshAll()
                        }
                    }) { Text(t(1241)) }
                    TextButton(onClick = { deleteAccount = profile.id to profile.label }) { Text(t(29), color = extra.danger) }
                }
            }
        }

        SectionCard("CLI") {
            state.state.releases.forEach { rel ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(rel.provider, style = MaterialTheme.typography.bodyMedium)
                        Text("${rel.current} → ${rel.latest}", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    Button(
                        enabled = rel.available && !rel.busy && !rel.updating,
                        onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "cli/update", tok, JSONObject().put("provider", rel.provider)) }
                                repo.refreshState()
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Update, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (rel.updating) "${rel.updatePercent ?: 0}%" else t(1057))
                    }
                }
            }
        }

        SectionCard(t(702)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    showRecoveryDialog = true
                    scope.launch {
                        val res = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) }
                        recoveryItems = res?.optJSONArray("items").toObjectList()
                    }
                }) { Text(t(701)) }
            }
        }
    }

    if (showAddEdit) {
        AlertDialog(
            onDismissRequest = { showAddEdit = false },
            title = { Text(if (editProfileId == null) t(1174) else t(275)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editProfileId == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = newProvider == "codex", onClick = { newProvider = "codex" }, label = { Text("Codex") })
                            FilterChip(selected = newProvider == "antigravity", onClick = { newProvider = "antigravity" }, label = { Text("Antigravity") })
                        }
                    }
                    OutlinedTextField(value = newLabel, onValueChange = { newLabel = it }, label = { Text(t(823)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newAccent, onValueChange = { newAccent = it }, label = { Text("#RRGGBB") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = newLabel.isNotBlank(), onClick = {
                    val eid = editProfileId
                    showAddEdit = false
                    scope.launch {
                        val body = JSONObject().put("label", newLabel.trim())
                        if (newAccent.isNotBlank()) body.put("accent", newAccent.trim())
                        if (eid == null) {
                            body.put("provider", newProvider)
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles", tok, body) }
                        } else {
                            body.put("profile", eid)
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/edit", tok, body) }
                        }
                        repo.refreshAll()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showAddEdit = false }) { Text(t(12)) } },
        )
    }

    // Proper interactive CLI login dialog (zero raw JSON)
    loginProfileId?.let { pid ->
        val ls = loginStatus
        val stage = ls?.optString("stage").orEmpty()
        val url = ls?.optString("url").orEmpty().ifBlank { ls?.optString("link").orEmpty() }
        val code = ls?.optString("code").orEmpty().ifBlank { ls?.optString("deviceCode").orEmpty() }
        val needsInput = ls?.optBoolean("needsCode") == true || ls?.optBoolean("prompt") == true || stage.contains("code", true)
        AlertDialog(
            onDismissRequest = { loginProfileId = null },
            title = { Text(t(37)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = false, onClick = {
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/login", tok, JSONObject().put("profile", pid).put("loginMethod", "code")) }
                                if (res != null) { loginStatus = res; loginSessionId = res.optString("id").takeIf { it.isNotBlank() } }
                            }
                        }, label = { Text(t(25)) })
                        FilterChip(selected = false, onClick = {
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/login", tok, JSONObject().put("profile", pid).put("loginMethod", "oauth")) }
                                if (res != null) { loginStatus = res; loginSessionId = res.optString("id").takeIf { it.isNotBlank() } }
                            }
                        }, label = { Text(t(252)) })
                    }
                    if (stage.isNotBlank()) Text(stage, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                    if (code.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(code, style = UtaruMonoStyle.copy(fontWeight = FontWeight.Bold))
                                IconButton(onClick = { copyTextToClipboard(context, "login-code", code, t(2031)) }) {
                                    Icon(Icons.Rounded.ContentCopy, t(526), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (url.startsWith("https://")) {
                        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(24))
                        }
                    }
                    if (needsInput || loginCodeInput.isNotBlank() || loginSessionId != null) {
                        OutlinedTextField(value = loginCodeInput, onValueChange = { loginCodeInput = it }, label = { Text(t(25)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(enabled = loginCodeInput.isNotBlank(), onClick = {
                            val sid = loginSessionId ?: ls?.optString("id").orEmpty()
                            val submitted = loginCodeInput.trim()
                            loginCodeInput = ""
                            val ep = if (submitted.startsWith("http://") || submitted.startsWith("https://")) "sessions/oauth" else "sessions/login-code"
                            val payload = if (ep == "sessions/oauth") JSONObject().put("id", sid).put("callback", submitted) else JSONObject().put("id", sid).put("code", submitted)
                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, ep, tok, payload) } }
                        }, modifier = Modifier.fillMaxWidth()) { Text(t(251)) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "profiles/login/cancel", tok, JSONObject().put("profile", pid)) } }
                    loginProfileId = null
                }) { Text(t(12)) }
            },
        )
    }

    storageProfileId?.let { pid ->
        AlertDialog(
            onDismissRequest = { storageProfileId = null },
            title = { Text(t(1237)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "compact")) }
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "list")) }
                                storageItems = res?.optJSONArray("items").toObjectList()
                            }
                        }) { Text("Compact") }
                        OutlinedButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "clean")) }
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "list")) }
                                storageItems = res?.optJSONArray("items").toObjectList()
                            }
                        }) { Text(t(2036)) }
                        OutlinedButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "undo")) }
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "list")) }
                                storageItems = res?.optJSONArray("items").toObjectList()
                            }
                        }) { Text(t(2042)) }
                        OutlinedButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", pid).put("action", "delete-backups")) }
                            }
                        }) { Text(t(29)) }
                    }
                    if (storageItems.isEmpty()) Text(t(2028), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
                    storageItems.forEach { item ->
                        Text("${item.optString("title", item.optString("id"))} · ${item.optString("size")}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { storageProfileId = null }) { Text(t(27)) } },
        )
    }

    orchProfileId?.let { pid ->
        AlertDialog(
            onDismissRequest = { orchProfileId = null },
            title = { Text(t(1273)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(1274), style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(value = orchPlannerModel, onValueChange = { orchPlannerModel = it }, label = { Text(t(308)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = orchPlannerEffort, onValueChange = { orchPlannerEffort = it }, label = { Text(t(309)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    HorizontalDivider()
                    Text(t(1275), style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(value = orchExecModel, onValueChange = { orchExecModel = it }, label = { Text(t(308)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = orchExecEffort, onValueChange = { orchExecEffort = it }, label = { Text(t(309)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val orch = JSONObject()
                        .put("planner", JSONObject().put("model", orchPlannerModel.trim()).put("effort", orchPlannerEffort.trim()))
                        .put("executor", JSONObject().put("model", orchExecModel.trim()).put("effort", orchExecEffort.trim()))
                    orchProfileId = null
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "profiles/orchestrator", tok, JSONObject().put("profile", pid).put("action", "write").put("orchestrator", orch)) } }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { orchProfileId = null }) { Text(t(12)) } },
        )
    }

    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            title = { Text(t(702)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recoveryItems.isEmpty()) Text(t(704), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                    recoveryItems.forEach { item ->
                        val pid = item.optString("profile")
                        val id = item.optString("id")
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.optString("title", id), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("${item.optString("project")} · ${item.optString("kind")}", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "recovery/fix", tok, JSONObject().put("profile", pid).put("id", id)) }
                                    recoveryItems = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) }?.optJSONArray("items").toObjectList()
                                }
                            }) { Text(t(706)) }
                            IconButton(onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "recovery/delete", tok, JSONObject().put("profile", pid).put("id", id)) }
                                    recoveryItems = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) }?.optJSONArray("items").toObjectList()
                                }
                            }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, t(29), tint = extra.danger, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "recovery/fix-all", tok) }
                            recoveryItems = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) }?.optJSONArray("items").toObjectList()
                        }
                    }) { Text(t(706)) }
                    TextButton(onClick = {
                        scope.launch { recoveryItems = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) }?.optJSONArray("items").toObjectList() }
                    }) { Text(t(707)) }
                    TextButton(onClick = { showRecoveryDialog = false }) { Text(t(27)) }
                }
            },
        )
    }

    deleteAccount?.let { (id, label) ->
        ConfirmActionDialog(t(78), label, t(29), t(12), onConfirm = {
            scope.launch {
                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/delete", tok, JSONObject().put("profile", id).put("confirm", true)) }
                repo.refreshAll()
            }
        }, onDismiss = { deleteAccount = null })
    }
}

@Composable
fun SettingsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current

    var authStatus by remember { mutableStateOf<AuthStatus?>(null) }
    var sessions by remember { mutableStateOf<JSONObject?>(null) }
    var notifCfg by remember { mutableStateOf<AppNotificationSettings?>(null) }
    var voiceCfg by remember { mutableStateOf<JSONObject?>(null) }
    var bgNotif by remember { mutableStateOf(repo.store.bgNotifications) }
    var customThemes by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var permProjects by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

    var showUsernameDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showTotpDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showNotifDialog by remember { mutableStateOf(false) }
    var showServersDialog by remember { mutableStateOf(false) }
    var showPermsDialog by remember { mutableStateOf(false) }
    var showLogoutAllConfirm by remember { mutableStateOf(false) }

    var currentPass by remember { mutableStateOf("") }
    var firstValue by remember { mutableStateOf("") }
    var repeatValue by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    var totpSecret by remember { mutableStateOf<String?>(null) }
    var totpQrSvg by remember { mutableStateOf<String?>(null) }
    var totpUri by remember { mutableStateOf<String?>(null) }
    var totpVerifyCode by remember { mutableStateOf("") }
    var totpDisableMode by remember { mutableStateOf(false) }
    var recoveryCodes by remember { mutableStateOf<List<String>>(emptyList()) }

    var voiceEngine by remember { mutableStateOf("custom") }
    var voiceUrl by remember { mutableStateOf("") }
    var voiceModel by remember { mutableStateOf("") }
    var voiceLang by remember { mutableStateOf("") }
    var voiceKey by remember { mutableStateOf("") }

    var nEnabled by remember { mutableStateOf(false) }
    var nOnlyAway by remember { mutableStateOf(false) }
    var nChannel by remember { mutableStateOf("direct") }
    var nDetail by remember { mutableStateOf("short") }
    var nLang by remember { mutableStateOf("ru") }
    var nWeekly by remember { mutableStateOf(false) }
    var nFiveHour by remember { mutableStateOf(false) }
    var nWeeklyMin by remember { mutableStateOf("0") }
    var nFbProject by remember { mutableStateOf("") }
    var nFbApp by remember { mutableStateOf("") }
    var nFbKey by remember { mutableStateOf("") }
    var nFbSender by remember { mutableStateOf("") }
    var nFbSa by remember { mutableStateOf("") }
    var nNtfyUrl by remember { mutableStateOf("") }
    var nNtfyTopic by remember { mutableStateOf("") }
    var nNtfyAuth by remember { mutableStateOf("none") }
    var nNtfyToken by remember { mutableStateOf("") }
    var nNtfyUser by remember { mutableStateOf("") }
    var nNtfyPass by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            authStatus = repo.runAuthed { b, tok -> JsonParsers.parseAuthStatus(repo.api.get(b, "auth/status", tok)) }
            sessions = repo.runAuthed { b, tok -> repo.api.get(b, "auth/sessions", tok) }
            notifCfg = repo.runAuthed { b, tok -> repo.api.notifications(b, tok) }
            voiceCfg = repo.runAuthed { b, tok -> repo.api.get(b, "voice/config", tok) }
            customThemes = repo.runAuthed { b, tok -> repo.api.get(b, "appearance", tok) }?.optJSONArray("themes").toObjectList()
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold(t(295), showBackButton, onBack, onRefresh = ::reload) {
        SectionCard(t(573)) {
            Text(t(7), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to t(4), "en" to t(392), "ru" to t(393)).forEach { (code, label) ->
                    FilterChip(selected = state.language == code, onClick = { repo.updateLanguage(code) }, label = { Text(label) })
                }
            }
            Text(t(3), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to t(4), "dark" to t(5), "light" to t(6), "silver" to "Silver").forEach { (code, label) ->
                    FilterChip(selected = state.theme == code, onClick = { repo.updateTheme(code) }, label = { Text(label) })
                }
            }
            if (customThemes.isNotEmpty()) {
                Text("${t(3)} (server)", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    customThemes.forEach { th ->
                        Text(th.optString("name", th.optString("id")), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                }
            }
            Text(t(369), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("full" to t(370), "compact" to t(371), "minimal" to t(372)).forEach { (code, label) ->
                    FilterChip(selected = state.density == code, onClick = { repo.updateDensity(code) }, label = { Text(label) })
                }
            }
            SettingSwitchRow(t(2005), state.biometricLock) { repo.updateBiometricLock(it) }
            SettingSwitchRow(t(2022), bgNotif) { bgNotif = it; repo.store.bgNotifications = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showServersDialog = true }) { Text(t(2012)) }
                OutlinedButton(onClick = {
                    showPermsDialog = true
                    scope.launch {
                        permProjects = repo.runAuthed { b, tok -> repo.api.get(b, "projects/permissions", tok) }?.optJSONArray("projects").toObjectList()
                    }
                }) { Text(t(694)) }
            }
        }

        SectionCard(
            title = authStatus?.username?.ifBlank { state.activeServer?.username.orEmpty() }.orEmpty().ifBlank { t(615) },
            subtitle = state.activeServer?.baseUrl,
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { currentPass = ""; firstValue = authStatus?.username.orEmpty(); repeatValue = ""; dialogError = null; showUsernameDialog = true }) { Text(t(730)) }
                OutlinedButton(onClick = { currentPass = ""; firstValue = ""; repeatValue = ""; dialogError = null; showPasswordDialog = true }) { Text(t(731)) }
                OutlinedButton(onClick = { repo.logout(remoteRevoke = true) }) { Text(t(617)) }
                TextButton(onClick = { showLogoutAllConfirm = true }) { Text(t(618), color = extra.danger) }
            }
        }

        val totpOn = authStatus?.totpEnabled == true
        SectionCard(
            title = t(628),
            subtitle = if (totpOn) "${t(2059)} · ${authStatus?.recoveryRemaining ?: 0}" else t(2060),
            trailing = { Text(if (totpOn) "ON" else "OFF", style = MaterialTheme.typography.labelMedium, color = if (totpOn) extra.ok else extra.subtleText) },
        ) {
            Button(onClick = {
                currentPass = ""; totpSecret = null; totpQrSvg = null; totpUri = null
                totpVerifyCode = ""; totpDisableMode = false; recoveryCodes = emptyList(); dialogError = null
                showTotpDialog = true
            }) { Text(if (totpOn) t(637) else t(631)) }
        }

        SectionCard(
            title = t(616),
            subtitle = notifCfg?.let { "${it.channel} · ${if (it.enabled) t(2059) else t(2060)}" } ?: "—",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val n = notifCfg ?: AppNotificationSettings()
                    nEnabled = n.enabled; nOnlyAway = n.onlyWhenAway; nChannel = n.channel; nDetail = n.detailLevel; nLang = n.language
                    nWeekly = n.weeklyReset; nFiveHour = n.fiveHourReset; nWeeklyMin = n.weeklyMinimum.toString()
                    nFbProject = n.firebaseProjectId; nFbApp = n.firebaseAppId; nFbKey = n.firebaseApiKey; nFbSender = n.firebaseSenderId; nFbSa = ""
                    nNtfyUrl = n.ntfyUrl; nNtfyTopic = n.ntfyTopic; nNtfyAuth = n.ntfyAuthKind; nNtfyToken = n.ntfyToken; nNtfyUser = n.ntfyUsername; nNtfyPass = n.ntfyPassword
                    showNotifDialog = true
                }) { Text(t(295)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "notifications/test", tok) } } }) { Text(t(688)) }
            }
        }

        SectionCard(
            title = t(1258),
            subtitle = voiceCfg?.let { "${it.optString("engine", "browser")} ${it.optString("model")}".trim() } ?: "—",
        ) {
            OutlinedButton(onClick = {
                voiceEngine = voiceCfg?.optString("engine", "custom").orEmpty()
                voiceUrl = voiceCfg?.optString("url").orEmpty()
                voiceModel = voiceCfg?.optString("model").orEmpty()
                voiceLang = voiceCfg?.optString("language").orEmpty()
                voiceKey = ""
                showVoiceDialog = true
            }) { Text(t(295)) }
        }

        SectionCard(t(639)) {
            val webSessions = sessions?.optJSONArray("sessions").toObjectList()
            if (webSessions.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            webSessions.forEach { s ->
                val id = s.optString("id")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.optString("userAgent", id), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.optString("ip"), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "auth/sessions/revoke", tok, JSONObject().put("id", id)) }
                            reload()
                        }
                    }) { Text(t(242), color = extra.danger) }
                }
            }
        }

        SectionCard(t(640)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.rotateToken() } }) { Text(t(2015)) }
                Button(colors = ButtonDefaults.buttonColors(containerColor = extra.danger), onClick = { repo.logout(remoteRevoke = true) }) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(617))
                }
            }
            sessions?.optJSONArray("devices").toObjectList().forEach { d ->
                val id = d.optString("id")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(d.optString("name", id), style = MaterialTheme.typography.bodySmall)
                        Text(d.optString("platform", ""), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    if (id != state.activeServer?.deviceId) {
                        TextButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "auth/devices/revoke", tok, JSONObject().put("id", id)) }
                                reload()
                            }
                        }) { Text(t(242), color = extra.danger) }
                    } else {
                        Icon(Icons.Rounded.Check, null, tint = extra.ok, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (!state.notice.isNullOrBlank()) Text(state.notice, color = extra.ok, style = MaterialTheme.typography.bodySmall)
    }

    if (showServersDialog) {
        AlertDialog(
            onDismissRequest = { showServersDialog = false },
            title = { Text(t(2012)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.servers.forEach { srv ->
                        val active = srv.id == state.activeServer?.id
                        Row(modifier = Modifier.fillMaxWidth().clickable { repo.selectServer(srv.id); showServersDialog = false }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(srv.label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                                Text(srv.baseUrl, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                            }
                            if (active) Icon(Icons.Rounded.Check, null, tint = extra.ok, modifier = Modifier.size(16.dp))
                            IconButton(onClick = { repo.removeServer(srv.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Delete, t(29), tint = extra.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = { showServersDialog = false; repo.logout(remoteRevoke = false) }) { Text(t(2013)) }
                    TextButton(onClick = { showServersDialog = false }) { Text(t(27)) }
                }
            },
        )
    }

    if (showPermsDialog) {
        AlertDialog(
            onDismissRequest = { showPermsDialog = false },
            title = { Text(t(695)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (permProjects.isEmpty()) Text(t(2028), color = extra.subtleText)
                    permProjects.forEach { p ->
                        val name = p.optString("project", p.optString("name"))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "projects/permissions/reset", tok, JSONObject().put("project", name)) }
                                    permProjects = repo.runAuthed { b, tok -> repo.api.get(b, "projects/permissions", tok) }?.optJSONArray("projects").toObjectList()
                                }
                            }) { Text(t(694)) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPermsDialog = false }) { Text(t(27)) } },
        )
    }

    if (showUsernameDialog) {
        AlertDialog(
            onDismissRequest = { showUsernameDialog = false },
            title = { Text(t(730)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentPass, onValueChange = { currentPass = it }, label = { Text(t(625)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = firstValue, onValueChange = { firstValue = it }, label = { Text(t(581)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    dialogError?.let { Text(it, color = extra.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(enabled = currentPass.isNotBlank() && firstValue.isNotBlank(), onClick = {
                    scope.launch {
                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "auth/password", tok, JSONObject().put("currentPassword", currentPass).put("username", firstValue.trim())) }
                        if (res != null) { showUsernameDialog = false; reload() } else dialogError = repo.ui.value.error
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showUsernameDialog = false }) { Text(t(12)) } },
        )
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(t(731)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentPass, onValueChange = { currentPass = it }, label = { Text(t(625)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = firstValue, onValueChange = { firstValue = it }, label = { Text(t(583)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = repeatValue, onValueChange = { repeatValue = it }, label = { Text(t(621)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    dialogError?.let { Text(it, color = extra.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(enabled = currentPass.isNotBlank() && firstValue.length >= 8 && firstValue == repeatValue, onClick = {
                    scope.launch {
                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "auth/password", tok, JSONObject().put("currentPassword", currentPass).put("newPassword", firstValue)) }
                        if (res != null) { showPasswordDialog = false; reload() } else dialogError = repo.ui.value.error
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text(t(12)) } },
        )
    }

    if (showTotpDialog) {
        val totpOn = authStatus?.totpEnabled == true
        AlertDialog(
            onDismissRequest = { showTotpDialog = false },
            title = { Text(t(628)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedTextField(value = currentPass, onValueChange = { currentPass = it }, label = { Text(t(625)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (!totpOn && totpSecret == null) {
                        Button(enabled = currentPass.isNotBlank(), onClick = {
                            dialogError = null
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/begin", tok, JSONObject().put("currentPassword", currentPass)) }
                                if (res != null) {
                                    totpSecret = res.optString("secret")
                                    totpQrSvg = res.optString("qrSvg").takeIf { it.isNotBlank() }
                                    totpUri = res.optString("otpauthUri").takeIf { it.isNotBlank() }
                                } else dialogError = repo.ui.value.error
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(t(631)) }
                    }
                    if (totpOn && !totpDisableMode && recoveryCodes.isEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(enabled = currentPass.isNotBlank(), onClick = {
                                dialogError = null
                                scope.launch {
                                    val res = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/recovery", tok, JSONObject().put("currentPassword", currentPass)) }
                                    val arr = res?.optJSONArray("recoveryCodes")
                                    if (arr != null) recoveryCodes = List(arr.length()) { arr.optString(it) } else dialogError = repo.ui.value.error
                                }
                            }) { Text(t(637)) }
                            Button(colors = ButtonDefaults.buttonColors(containerColor = extra.danger), onClick = { totpDisableMode = true; dialogError = null }) { Text(t(632)) }
                        }
                    }
                    totpSecret?.let { sec ->
                        Text(t(633), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                        totpQrSvg?.let { svg -> QrCodeView(qrSvg = svg, size = 180.dp) }
                        Surface(shape = RoundedCornerShape(10.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(sec, style = UtaruMonoStyle)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { copyTextToClipboard(context, "totp", sec, t(2031)) }) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(t(2030))
                                    }
                                    totpUri?.let { uri ->
                                        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri())) } }) {
                                            Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(t(2029))
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(value = totpVerifyCode, onValueChange = { totpVerifyCode = it }, label = { Text(t(634)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(enabled = totpVerifyCode.isNotBlank(), onClick = {
                            dialogError = null
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/enable", tok, JSONObject().put("code", totpVerifyCode.trim())) }
                                if (res != null) {
                                    val arr = res.optJSONArray("recoveryCodes")
                                    recoveryCodes = if (arr != null) List(arr.length()) { arr.optString(it) } else emptyList()
                                    totpSecret = null; totpQrSvg = null; totpUri = null; totpVerifyCode = ""
                                    reload()
                                } else dialogError = repo.ui.value.error
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(t(635)) }
                    }
                    if (totpDisableMode) {
                        OutlinedTextField(value = totpVerifyCode, onValueChange = { totpVerifyCode = it }, label = { Text(t(623)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(enabled = currentPass.isNotBlank() && totpVerifyCode.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = extra.danger), onClick = {
                            dialogError = null
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/disable", tok, JSONObject().put("currentPassword", currentPass).put("code", totpVerifyCode.trim())) }
                                if (res != null) { showTotpDialog = false; reload() } else dialogError = repo.ui.value.error
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(t(632)) }
                    }
                    if (recoveryCodes.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t(636), style = MaterialTheme.typography.labelMedium)
                                Text(recoveryCodes.joinToString("\n"), style = UtaruMonoStyle)
                                OutlinedButton(onClick = { copyTextToClipboard(context, "recovery", recoveryCodes.joinToString("\n"), t(2031)) }) { Text(t(2030)) }
                            }
                        }
                    }
                    dialogError?.let { Text(it, color = extra.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { showTotpDialog = false }) { Text(t(27)) } },
        )
    }

    if (showNotifDialog) {
        AlertDialog(
            onDismissRequest = { showNotifDialog = false },
            title = { Text(t(616)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow(t(644), nEnabled) { nEnabled = it }
                    SettingSwitchRow(t(645), nOnlyAway) { nOnlyAway = it }
                    Text(t(646), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("direct" to t(647), "firebase" to "FCM", "ntfy" to "ntfy").forEach { (k, l) ->
                            FilterChip(selected = nChannel == k, onClick = { nChannel = k }, label = { Text(l) })
                        }
                    }
                    Text(t(670), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = nDetail == "short", onClick = { nDetail = "short" }, label = { Text("short") })
                        FilterChip(selected = nDetail == "full", onClick = { nDetail = "full" }, label = { Text("full") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = nLang == "ru", onClick = { nLang = "ru" }, label = { Text(t(393)) })
                        FilterChip(selected = nLang == "en", onClick = { nLang = "en" }, label = { Text(t(392)) })
                    }
                    HorizontalDivider()
                    Text(t(753), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                    SettingSwitchRow(t(754), nWeekly) { nWeekly = it }
                    SettingSwitchRow(t(755), nFiveHour) { nFiveHour = it }
                    OutlinedTextField(value = nWeeklyMin, onValueChange = { nWeeklyMin = it.filter(Char::isDigit) }, label = { Text(t(756)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (nChannel == "firebase") {
                        HorizontalDivider()
                        OutlinedTextField(value = nFbSa, onValueChange = { nFbSa = it }, label = { Text(t(674)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nFbProject, onValueChange = { nFbProject = it }, label = { Text(t(676)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nFbApp, onValueChange = { nFbApp = it }, label = { Text(t(677)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nFbKey, onValueChange = { nFbKey = it }, label = { Text(t(678)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nFbSender, onValueChange = { nFbSender = it }, label = { Text(t(679)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    if (nChannel == "ntfy") {
                        HorizontalDivider()
                        OutlinedTextField(value = nNtfyUrl, onValueChange = { nNtfyUrl = it }, label = { Text(t(682)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nNtfyTopic, onValueChange = { nNtfyTopic = it }, label = { Text(t(683)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("none" to t(685), "bearer" to "Bearer", "basic" to "Basic").forEach { (k, l) ->
                                FilterChip(selected = nNtfyAuth == k, onClick = { nNtfyAuth = k }, label = { Text(l) })
                            }
                        }
                        if (nNtfyAuth == "bearer") OutlinedTextField(value = nNtfyToken, onValueChange = { nNtfyToken = it }, label = { Text(t(686)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                        if (nNtfyAuth == "basic") {
                            OutlinedTextField(value = nNtfyUser, onValueChange = { nNtfyUser = it }, label = { Text(t(581)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = nNtfyPass, onValueChange = { nNtfyPass = it }, label = { Text(t(583)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val body = JSONObject()
                        .put("enabled", nEnabled).put("onlyWhenAway", nOnlyAway)
                        .put("channel", nChannel).put("detailLevel", nDetail).put("language", nLang)
                        .put("weeklyReset", nWeekly).put("fiveHourReset", nFiveHour)
                        .put("weeklyMinimum", (nWeeklyMin.toIntOrNull() ?: 0).coerceIn(0, 100))
                    if (nChannel == "firebase") {
                        val fb = JSONObject()
                        if (nFbSa.isNotBlank()) fb.put("serviceAccountJson", nFbSa)
                        fb.put("client", JSONObject().put("projectId", nFbProject.trim()).put("appId", nFbApp.trim()).put("apiKey", nFbKey.trim()).put("messagingSenderId", nFbSender.trim()))
                        body.put("firebase", fb)
                    }
                    if (nChannel == "ntfy") {
                        body.put("ntfy", JSONObject().put("url", nNtfyUrl.trim()).put("topic", nNtfyTopic.trim()).put("authKind", nNtfyAuth).put("token", nNtfyToken).put("username", nNtfyUser.trim()).put("password", nNtfyPass))
                    }
                    showNotifDialog = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "notifications", tok, body) }; reload() }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showNotifDialog = false }) { Text(t(12)) } },
        )
    }

    if (showVoiceDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            title = { Text(t(1258)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = voiceEngine == "browser", onClick = { voiceEngine = "browser" }, label = { Text(t(1259)) })
                        FilterChip(selected = voiceEngine == "custom", onClick = { voiceEngine = "custom" }, label = { Text(t(1260)) })
                    }
                    if (voiceEngine == "custom") {
                        OutlinedTextField(value = voiceUrl, onValueChange = { voiceUrl = it }, label = { Text(t(1261)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = voiceModel, onValueChange = { voiceModel = it }, label = { Text(t(1262)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = voiceLang, onValueChange = { voiceLang = it }, label = { Text(t(1263)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = voiceKey, onValueChange = { voiceKey = it }, label = { Text(t(1264)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val body = JSONObject().put("engine", voiceEngine)
                    if (voiceEngine == "custom") {
                        body.put("url", voiceUrl.trim()).put("model", voiceModel.trim()).put("language", voiceLang.trim())
                        if (voiceKey.isNotBlank()) body.put("apiKey", voiceKey)
                    }
                    showVoiceDialog = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "voice/config", tok, body) }; reload() }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showVoiceDialog = false }) { Text(t(12)) } },
        )
    }

    if (showLogoutAllConfirm) {
        ConfirmActionDialog(t(618), t(618), t(618), t(12), onConfirm = {
            scope.launch { repo.runAuthed { b, tok -> repo.api.logoutAll(b, tok) }; repo.logout(remoteRevoke = false) }
        }, onDismiss = { showLogoutAllConfirm = false })
    }
}
