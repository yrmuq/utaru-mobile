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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminScaffold(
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
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                }
            },
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            actions = {
                if (onAdd != null) {
                    IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, contentDescription = "Add") }
                }
                if (onRefresh != null) {
                    IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, contentDescription = "Refresh") }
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
private fun SectionCard(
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
private fun ConfirmActionDialog(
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
fun BotsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newAlias by remember { mutableStateOf("") }
    var newInstructions by remember { mutableStateOf("") }
    var inspectBot by remember { mutableStateOf<Pair<String, String>?>(null) }
    var botDetail by remember { mutableStateOf<JSONObject?>(null) }
    var botLog by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }
    var deleteBotTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    AdminScaffold(
        title = t(19),
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = { scope.launch { repo.refreshState() } },
        onAdd = { showCreate = true },
    ) {
        if (state.state.bots.isEmpty()) {
            SectionCard(t(100)) { Text("No bots configured.", color = extra.subtleText, style = MaterialTheme.typography.bodySmall) }
        }
        state.state.bots.forEach { bot ->
            SectionCard(
                title = "${bot.name}${if (bot.alias.isNotBlank()) " (@${bot.alias})" else ""}",
                subtitle = if (bot.paused) "Paused" else if (bot.approval) "Approval required" else "Active",
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        inspectBot = bot.id to bot.name
                        botDetail = null
                        botLog = ""
                        messageText = ""
                        scope.launch {
                            botDetail = repo.runAuthed { b, tok ->
                                repo.api.post(b, "bots", tok, JSONObject().put("action", "jobs").put("id", bot.id))
                            }
                            botLog = repo.runAuthed { b, tok ->
                                repo.api.post(b, "bots", tok, JSONObject().put("action", "log").put("id", bot.id))
                            }?.optString("log").orEmpty()
                        }
                    }) { Text("Open") }
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "bots", tok, JSONObject().put("action", "pause").put("id", bot.id).put("paused", !bot.paused))
                            }
                            repo.refreshState()
                        }
                    }) {
                        Icon(if (bot.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (bot.paused) "Resume" else "Pause")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "duplicate").put("id", bot.id)) }
                            repo.refreshState()
                        }
                    }) { Text("Duplicate") }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "rotate").put("id", bot.id)) }
                            if (res != null) repo.setNotice("Token rotated")
                        }
                    }) { Text(t(83)) }
                    TextButton(onClick = { deleteBotTarget = bot.id to bot.name }) { Text(t(14), color = extra.danger) }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New bot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newAlias, onValueChange = { newAlias = it }, label = { Text("Alias") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newInstructions, onValueChange = { newInstructions = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val profileId = state.state.profiles.firstOrNull()?.id.orEmpty()
                        showCreate = false
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(
                                    b,
                                    "bots",
                                    tok,
                                    JSONObject()
                                        .put("action", "create")
                                        .put("profile", profileId)
                                        .put("config", JSONObject().put("name", newName.trim()).put("alias", newAlias.trim()).put("instructions", newInstructions.trim())),
                                )
                            }
                            newName = ""; newAlias = ""; newInstructions = ""
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(t(12)) } },
        )
    }

    inspectBot?.let { (botId, botName) ->
        AlertDialog(
            onDismissRequest = { inspectBot = null },
            title = { Text(botName) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = messageText, onValueChange = { messageText = it }, placeholder = { Text(t(35)) }, modifier = Modifier.weight(1f))
                        Button(
                            enabled = messageText.isNotBlank(),
                            onClick = {
                                val text = messageText
                                messageText = ""
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "send").put("id", botId).put("text", text)) }
                                }
                            },
                        ) { Text(t(36)) }
                    }
                    botDetail?.let { d -> Text(d.toString(2).take(1500), style = UtaruMonoStyle, color = extra.subtleText) }
                    if (botLog.isNotBlank()) Text(botLog.take(1500), style = UtaruMonoStyle)
                }
            },
            confirmButton = { TextButton(onClick = { inspectBot = null }) { Text(t(15)) } },
        )
    }

    deleteBotTarget?.let { (id, name) ->
        ConfirmActionDialog(
            title = t(14),
            message = name,
            confirmText = t(14),
            cancelText = t(12),
            onConfirm = {
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "delete").put("id", id)) }
                    repo.refreshState()
                }
            },
            onDismiss = { deleteBotTarget = null },
        )
    }
}

@Composable
fun GitHubScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var repos by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selectedRepo by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("issues") }
    var overview by remember { mutableStateOf<JSONObject?>(null) }
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var detail by remember { mutableStateOf<JSONObject?>(null) }

    LaunchedEffect(Unit) {
        repos = repo.runAuthed { b, tok ->
            repo.api.post(b, "github/projects", tok, JSONObject().put("action", "repos")).optJSONArray("repos").toObjectList()
        }.orEmpty()
    }

    AdminScaffold(t(20), showBackButton, onBack, onRefresh = {
        scope.launch {
            repos = repo.runAuthed { b, tok ->
                repo.api.post(b, "github/projects", tok, JSONObject().put("action", "repos").put("refresh", true)).optJSONArray("repos").toObjectList()
            }.orEmpty()
        }
    }) {
        SectionCard("Repositories") {
            if (repos.isEmpty()) Text(t(100), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            repos.forEach { r ->
                val full = r.optString("nameWithOwner", r.optString("name"))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selectedRepo == full) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else extra.surfaceRaised)
                        .clickable {
                            selectedRepo = full
                            scope.launch {
                                overview = repo.runAuthed { b, tok ->
                                    repo.api.post(b, "github/projects", tok, JSONObject().put("action", "overview").put("repo", full))
                                }
                                items = repo.runAuthed { b, tok ->
                                    repo.api.post(b, "github/projects", tok, JSONObject().put("action", "items").put("repo", full).put("kind", kind))
                                }?.optJSONArray("items").toObjectList()
                            }
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(full, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(r.optString("visibility", ""), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                }
            }
        }
        if (selectedRepo.isNotBlank()) {
            SectionCard(selectedRepo, overview?.optString("description")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("issues", "pulls", "actions").forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = {
                                kind = k
                                scope.launch {
                                    items = repo.runAuthed { b, tok ->
                                        repo.api.post(b, "github/projects", tok, JSONObject().put("action", "items").put("repo", selectedRepo).put("kind", k))
                                    }?.optJSONArray("items").toObjectList()
                                }
                            },
                            label = { Text(k) },
                        )
                    }
                }
                items.take(30).forEach { item ->
                    val id = item.optInt("number", item.optInt("id"))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    detail = repo.runAuthed { b, tok ->
                                        repo.api.post(b, "github/projects", tok, JSONObject().put("action", "detail").put("repo", selectedRepo).put("kind", kind).put("id", id))
                                    }
                                }
                            }
                            .padding(vertical = 6.dp),
                    ) {
                        Text("#$id ${item.optString("title", item.optString("name"))}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(item.optString("state", item.optString("status")), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                }
            }
        }
    }

    detail?.let { d ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(d.optString("title", d.optString("name", "Detail"))) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(d.toString(2).take(2500), style = UtaruMonoStyle)
                }
            },
            confirmButton = { TextButton(onClick = { detail = null }) { Text(t(15)) } },
        )
    }
}

@Composable
fun IntegrationsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var data by remember { mutableStateOf<JSONObject?>(null) }

    var showMcpDialog by remember { mutableStateOf(false) }
    var mcpName by remember { mutableStateOf("") }
    var mcpUrl by remember { mutableStateOf("") }
    var showOauthDialog by remember { mutableStateOf(false) }
    var oauthState by remember { mutableStateOf("") }
    var oauthCode by remember { mutableStateOf("") }
    var showSshDialog by remember { mutableStateOf(false) }
    var sshName by remember { mutableStateOf("") }
    var sshHost by remember { mutableStateOf("") }
    var sshUser by remember { mutableStateOf("") }
    var sshSecret by remember { mutableStateOf("") }
    var showSecretDialog by remember { mutableStateOf(false) }
    var secName by remember { mutableStateOf("") }
    var secValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Triple<String, String, suspend () -> Unit>?>(null) }

    fun reload() {
        scope.launch {
            data = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold("${t(22)} / Vault", showBackButton, onBack, onRefresh = ::reload) {
        val gh = data?.optJSONObject("github")
        SectionCard("GitHub", if (gh?.optBoolean("connected") == true) "Connected: ${gh.optString("login")}" else "Disconnected") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/login", tok) }; reload() } }) { Text("Login") }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/cancel", tok) }; reload() } }) { Text(t(12)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/logout", tok) }; reload() } }) { Text(t(32)) }
            }
        }

        SectionCard(
            title = "MCP Servers",
            trailing = {
                Row {
                    TextButton(onClick = { oauthState = ""; oauthCode = ""; showOauthDialog = true }) { Text("OAuth") }
                    IconButton(onClick = { mcpName = ""; mcpUrl = ""; showMcpDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add MCP")
                    }
                }
            },
        ) {
            val list = data?.optJSONArray("mcp").toObjectList()
            if (list.isEmpty()) Text(t(100), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            list.forEach { m ->
                val name = m.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(m.optString("url", m.optString("command")), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/test", tok, JSONObject().put("name", name)) } } }) { Text(t(92)) }
                    IconButton(onClick = {
                        deleteTarget = Triple(t(14), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/remove", tok, JSONObject().put("name", name)) }
                            reload()
                        }
                    }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        SectionCard(
            title = "SSH Hosts",
            trailing = {
                IconButton(onClick = { sshName = ""; sshHost = ""; sshUser = ""; sshSecret = ""; showSshDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add SSH")
                }
            },
        ) {
            val list = data?.optJSONArray("ssh").toObjectList()
            if (list.isEmpty()) Text(t(100), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            list.forEach { s ->
                val name = s.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$name (${s.optString("username")}@${s.optString("host")})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/test", tok, JSONObject().put("name", name)) } } }) { Text(t(92)) }
                    IconButton(onClick = {
                        deleteTarget = Triple(t(14), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/remove", tok, JSONObject().put("name", name)) }
                            reload()
                        }
                    }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        SectionCard(
            title = "Secrets",
            trailing = {
                IconButton(onClick = { secName = ""; secValue = ""; showSecretDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Secret")
                }
            },
        ) {
            val list = data?.optJSONArray("secrets").toObjectList()
            if (list.isEmpty()) Text(t(100), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            list.forEach { sec ->
                val name = sec.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        deleteTarget = Triple(t(14), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/remove", tok, JSONObject().put("name", name)) }
                            reload()
                        }
                    }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showMcpDialog) {
        AlertDialog(
            onDismissRequest = { showMcpDialog = false },
            title = { Text("Add MCP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mcpName, onValueChange = { mcpName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mcpUrl, onValueChange = { mcpUrl = it }, label = { Text("Remote HTTPS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = mcpName.isNotBlank() && mcpUrl.isNotBlank(),
                    onClick = {
                        showMcpDialog = false
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "integrations/mcp/add", tok, JSONObject().put("name", mcpName.trim()).put("kind", "remote").put("url", mcpUrl.trim()))
                            }
                            reload()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showMcpDialog = false }) { Text(t(12)) } },
        )
    }

    if (showOauthDialog) {
        AlertDialog(
            onDismissRequest = { showOauthDialog = false },
            title = { Text("Complete OAuth") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = oauthState, onValueChange = { oauthState = it }, label = { Text("OAuth state") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = oauthCode, onValueChange = { oauthCode = it }, label = { Text("OAuth code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = oauthState.isNotBlank() && oauthCode.isNotBlank(),
                    onClick = {
                        showOauthDialog = false
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "integrations/oauth/complete", tok, JSONObject().put("state", oauthState.trim()).put("code", oauthCode.trim()))
                            }
                            reload()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showOauthDialog = false }) { Text(t(12)) } },
        )
    }

    if (showSshDialog) {
        AlertDialog(
            onDismissRequest = { showSshDialog = false },
            title = { Text("Add SSH") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sshName, onValueChange = { sshName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sshHost, onValueChange = { sshHost = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sshUser, onValueChange = { sshUser = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sshSecret, onValueChange = { sshSecret = it }, label = { Text("Password / Key") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = sshName.isNotBlank() && sshHost.isNotBlank() && sshUser.isNotBlank(),
                    onClick = {
                        showSshDialog = false
                        scope.launch {
                            val authType = if (sshSecret.contains("PRIVATE KEY")) "key" else "password"
                            repo.runAuthed { b, tok ->
                                repo.api.post(
                                    b,
                                    "integrations/ssh/add",
                                    tok,
                                    JSONObject().put("name", sshName.trim()).put("host", sshHost.trim()).put("username", sshUser.trim()).put("authType", authType).put("secret", sshSecret),
                                )
                            }
                            reload()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showSshDialog = false }) { Text(t(12)) } },
        )
    }

    if (showSecretDialog) {
        AlertDialog(
            onDismissRequest = { showSecretDialog = false },
            title = { Text("Add Secret") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = secName, onValueChange = { secName = it }, label = { Text("Secret name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = secValue, onValueChange = { secValue = it }, label = { Text("Value") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = secName.isNotBlank() && secValue.isNotBlank(),
                    onClick = {
                        showSecretDialog = false
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/add", tok, JSONObject().put("name", secName.trim()).put("value", secValue)) }
                            reload()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showSecretDialog = false }) { Text(t(12)) } },
        )
    }

    deleteTarget?.let { (title, name, action) ->
        ConfirmActionDialog(title, name, t(14), t(12), onConfirm = { scope.launch { action() } }, onDismiss = { deleteTarget = null })
    }
}

@Composable
fun ExtensionsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var kind by remember { mutableStateOf("skills") }
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var showImport by remember { mutableStateOf(false) }
    var githubUrl by remember { mutableStateOf("") }
    var pluginsState by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var deleteTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun reload() {
        scope.launch {
            items = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "list"))
            }?.optJSONArray("items").toObjectList()
            pluginsState = repo.runAuthed { b, tok ->
                repo.api.post(b, "plugins", tok, JSONObject().put("action", "list"))
            }?.optJSONArray("plugins").toObjectList()
        }
    }
    LaunchedEffect(kind) { reload() }

    AdminScaffold(
        title = "${t(23)} & ${t(24)}",
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = ::reload,
        onAdd = { githubUrl = ""; showImport = true },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = kind == "skills", onClick = { kind = "skills" }, label = { Text(t(23)) })
            FilterChip(selected = kind == "plugins", onClick = { kind = "plugins" }, label = { Text(t(24)) })
        }
        SectionCard(if (kind == "skills") t(23) else t(24)) {
            if (items.isEmpty()) Text(t(100), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            items.forEach { itObj ->
                val id = itObj.optString("id", itObj.optString("name"))
                val label = itObj.optString("name", id)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                        Text(itObj.optString("version", ""), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    TextButton(onClick = { deleteTarget = id to label }) { Text(t(14), color = extra.danger) }
                }
            }
        }
        if (pluginsState.isNotEmpty()) {
            SectionCard("${t(24)} (global)") {
                pluginsState.forEach { p ->
                    val id = p.optString("id")
                    val enabled = p.optBoolean("enabled", true)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.optString("name", id), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { next ->
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "set").put("id", id).put("value", next)) }
                                reload()
                            }
                        })
                    }
                }
            }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Import from GitHub") },
            text = {
                OutlinedTextField(value = githubUrl, onValueChange = { githubUrl = it }, placeholder = { Text("https://github.com/owner/repo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    enabled = githubUrl.isNotBlank(),
                    onClick = {
                        showImport = false
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "github").put("url", githubUrl.trim()))
                            }
                            reload()
                        }
                    },
                ) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text(t(12)) } },
        )
    }

    deleteTarget?.let { (id, label) ->
        ConfirmActionDialog(t(14), label, t(14), t(12), onConfirm = {
            scope.launch {
                repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "delete").put("id", id)) }
                reload()
            }
        }, onDismiss = { deleteTarget = null })
    }
}

@Composable
fun SecurityScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var logEntries by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selectedProject by remember(state.state.projects) { mutableStateOf(state.state.projects.firstOrNull()?.name.orEmpty()) }
    var policyData by remember { mutableStateOf<JSONObject?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            logEntries = repo.runAuthed { b, tok ->
                repo.api.post(b, "security/log", tok, JSONObject().put("action", "list"))
            }?.optJSONArray("entries").toObjectList()
            if (selectedProject.isNotBlank()) {
                policyData = repo.runAuthed { b, tok ->
                    repo.api.get(b, "policy?project=${UtaruUrls.encodeSegment(selectedProject)}", tok)
                }
            }
        }
    }
    LaunchedEffect(selectedProject) { reload() }

    AdminScaffold(t(25), showBackButton, onBack, onRefresh = ::reload) {
        SectionCard(t(97), selectedProject.ifBlank { null }) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.state.projects.forEach { proj ->
                    FilterChip(selected = proj.name == selectedProject, onClick = { selectedProject = proj.name }, label = { Text(proj.name) })
                }
            }
            policyData?.let { p ->
                val pol = p.optJSONObject("policy")
                if (pol != null) {
                    val tools = pol.optJSONArray("tools")?.length() ?: 0
                    val skills = pol.optJSONArray("skills")?.length() ?: 0
                    val plugins = pol.optJSONArray("plugins")?.length() ?: 0
                    Text("Tools: $tools · Skills: $skills · Plugins: $plugins", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                }
            }
        }
        SectionCard(t(98)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "read")) }; repo.refreshState(); reload() } }) { Text(t(99)) }
                OutlinedButton(onClick = { confirmClear = true }) { Text(t(91)) }
            }
            if (logEntries.isEmpty()) Text(t(100), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            logEntries.take(40).forEach { e ->
                Text(
                    "${e.optString("tool")} · ${e.optString("project")} · ${e.optString("action", e.optString("decision"))}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    if (confirmClear) {
        ConfirmActionDialog(t(91), t(98), t(91), t(12), onConfirm = {
            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "clear")) }; reload() }
        }, onDismiss = { confirmClear = false })
    }
}

@Composable
fun ProxyScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var status by remember { mutableStateOf<JSONObject?>(null) }
    var showSubDialog by remember { mutableStateOf(false) }
    var subUrl by remember { mutableStateOf("") }
    var deleteProfile by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun reload() {
        scope.launch {
            status = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "status")) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold(
        title = t(26),
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = ::reload,
        onAdd = { subUrl = ""; showSubDialog = true },
    ) {
        SectionCard("Xray", status?.optString("version").orEmpty().ifBlank { "—" }) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "checkVersion")) }; reload() } }) { Text(t(95)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "install")) }; reload() } }) { Text(t(96)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "disconnect")) }; reload() } }) { Text(t(94)) }
            }
        }
        SectionCard("Profiles") {
            val profiles = status?.optJSONArray("profiles").toObjectList()
            if (profiles.isEmpty()) Text(t(100), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            profiles.forEach { p ->
                val id = p.optString("id")
                val name = p.optString("name", id)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "connect").put("id", id)) }; reload() } }) { Text(t(93)) }
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "test").put("id", id)) } } }) { Text(t(92)) }
                    IconButton(onClick = { deleteProfile = id to name }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showSubDialog) {
        AlertDialog(
            onDismissRequest = { showSubDialog = false },
            title = { Text("Subscription") },
            text = {
                OutlinedTextField(value = subUrl, onValueChange = { subUrl = it }, placeholder = { Text("https://…") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    enabled = subUrl.isNotBlank(),
                    onClick = {
                        showSubDialog = false
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "subscribe").put("url", subUrl.trim())) }
                            reload()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showSubDialog = false }) { Text(t(12)) } },
        )
    }

    deleteProfile?.let { (id, name) ->
        ConfirmActionDialog(t(14), name, t(14), t(12), onConfirm = {
            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "remove").put("id", id)) }; reload() }
        }, onDismiss = { deleteProfile = null })
    }
}

@Composable
fun AccountsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var showAdd by remember { mutableStateOf(false) }
    var newLabel by remember { mutableStateOf("") }
    var newProvider by remember { mutableStateOf("codex") }
    var loginInfo by remember { mutableStateOf<JSONObject?>(null) }
    var recoveryData by remember { mutableStateOf<JSONObject?>(null) }
    var deleteAccount by remember { mutableStateOf<Pair<String, String>?>(null) }

    AdminScaffold(
        title = "${t(27)} & ${t(28)}",
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = { scope.launch { repo.refreshAll() } },
        onAdd = { newLabel = ""; showAdd = true },
    ) {
        state.state.profiles.forEach { profile ->
            val usage = state.usages[profile.id]
            SectionCard(profile.label, "${profile.provider} · ${if (profile.signedIn) "signed in" else "signed out"}") {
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
                        scope.launch {
                            loginInfo = repo.runAuthed { b, tok ->
                                repo.api.post(b, "profiles/login", tok, JSONObject().put("profile", profile.id))
                            }
                        }
                    }) { Text("Login") }
                    OutlinedButton(onClick = { scope.launch { repo.refreshUsage(profile.id, true) } }) { Text(t(82)) }
                    if ((usage?.availableResets ?: 0) > 0) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.resetUsage(b, tok, profile.id, UUID.randomUUID().toString()) }
                                repo.refreshUsage(profile.id, true)
                            }
                        }) { Text("Reset credits") }
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/logout", tok, JSONObject().put("profile", profile.id)) }
                            repo.refreshAll()
                        }
                    }) { Text(t(32)) }
                    TextButton(onClick = { deleteAccount = profile.id to profile.label }) { Text(t(14), color = extra.danger) }
                }
            }
        }
        SectionCard("CLI updates") {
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
                        Text(if (rel.updating) "${rel.updatePercent ?: 0}%" else t(96))
                    }
                }
            }
        }
        SectionCard(t(28)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { recoveryData = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) } } }) { Text("Scan") }
                Button(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "recovery/fix-all", tok) }; recoveryData = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) } } }) { Text("Fix all") }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = newProvider == "codex", onClick = { newProvider = "codex" }, label = { Text("Codex") })
                        FilterChip(selected = newProvider == "antigravity", onClick = { newProvider = "antigravity" }, label = { Text("Antigravity") })
                    }
                    OutlinedTextField(value = newLabel, onValueChange = { newLabel = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = newLabel.isNotBlank(),
                    onClick = {
                        showAdd = false
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "profiles", tok, JSONObject().put("provider", newProvider).put("label", newLabel.trim()))
                            }
                            repo.refreshAll()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(t(12)) } },
        )
    }

    loginInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { loginInfo = null },
            title = { Text("CLI login") },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(info.toString(2).take(1500), style = UtaruMonoStyle)
                }
            },
            confirmButton = { TextButton(onClick = { loginInfo = null }) { Text(t(15)) } },
        )
    }

    recoveryData?.let { data ->
        AlertDialog(
            onDismissRequest = { recoveryData = null },
            title = { Text(t(28)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(data.toString(2).take(1500), style = UtaruMonoStyle)
                }
            },
            confirmButton = { TextButton(onClick = { recoveryData = null }) { Text(t(15)) } },
        )
    }

    deleteAccount?.let { (id, label) ->
        ConfirmActionDialog(t(14), label, t(14), t(12), onConfirm = {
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

    // Modal dialog states (no inline text boxes on cards)
    var showUsernameDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showTotpDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showNotifDialog by remember { mutableStateOf(false) }
    var showLogoutAllConfirm by remember { mutableStateOf(false) }

    // Dialog form fields
    var currentPass by remember { mutableStateOf("") }
    var firstValue by remember { mutableStateOf("") }
    var repeatValue by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    var totpSecret by remember { mutableStateOf<String?>(null) }
    var totpUri by remember { mutableStateOf<String?>(null) }
    var totpVerifyCode by remember { mutableStateOf("") }
    var totpDisableMode by remember { mutableStateOf(false) }
    var recoveryCodes by remember { mutableStateOf<List<String>>(emptyList()) }

    var voiceUrl by remember { mutableStateOf("") }
    var voiceModel by remember { mutableStateOf("") }
    var voiceKey by remember { mutableStateOf("") }

    var notifEnabled by remember { mutableStateOf(false) }
    var notifOnlyAway by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            authStatus = repo.runAuthed { b, tok ->
                io.github.yrmuq.utaru.mobile.data.JsonParsers.parseAuthStatus(repo.api.get(b, "auth/status", tok))
            }
            sessions = repo.runAuthed { b, tok -> repo.api.get(b, "auth/sessions", tok) }
            notifCfg = repo.runAuthed { b, tok -> repo.api.notifications(b, tok) }
            voiceCfg = repo.runAuthed { b, tok -> repo.api.get(b, "voice/config", tok) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold(t(21), showBackButton, onBack, onRefresh = ::reload) {
        SectionCard(t(30)) {
            Text(t(63), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to t(65), "en" to "English", "ru" to "Русский").forEach { (code, label) ->
                    FilterChip(selected = state.language == code, onClick = { repo.updateLanguage(code) }, label = { Text(label) })
                }
            }
            Text(t(64), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to t(65), "dark" to t(66), "light" to t(67), "silver" to t(68)).forEach { (code, label) ->
                    FilterChip(selected = state.theme == code, onClick = { repo.updateTheme(code) }, label = { Text(label) })
                }
            }
            Text(t(71), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("full" to t(72), "compact" to t(73), "minimal" to t(74)).forEach { (code, label) ->
                    FilterChip(selected = state.density == code, onClick = { repo.updateDensity(code) }, label = { Text(label) })
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t(69), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = state.biometricLock, onCheckedChange = { repo.updateBiometricLock(it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${t(29)} (service)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = bgNotif, onCheckedChange = {
                    bgNotif = it
                    repo.store.bgNotifications = it
                })
            }
        }

        // Account card — mirrors web UI: buttons open dialogs, no raw inline fields
        SectionCard(
            title = authStatus?.username?.ifBlank { state.activeServer?.username.orEmpty() }.orEmpty().ifBlank { t(25) },
            subtitle = state.activeServer?.baseUrl,
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    currentPass = ""; firstValue = authStatus?.username.orEmpty(); repeatValue = ""; dialogError = null
                    showUsernameDialog = true
                }) { Text(t(88)) }
                OutlinedButton(onClick = {
                    currentPass = ""; firstValue = ""; repeatValue = ""; dialogError = null
                    showPasswordDialog = true
                }) { Text(t(5)) }
                OutlinedButton(onClick = { repo.logout(remoteRevoke = true) }) { Text(t(32)) }
                TextButton(onClick = { showLogoutAllConfirm = true }) { Text("Sign out all", color = extra.danger) }
            }
        }

        // 2FA card — mirrors web UI: badge + single button opening modal dialog
        val totpOn = authStatus?.totpEnabled == true
        SectionCard(
            title = "2FA (TOTP)",
            subtitle = if (totpOn) "Enabled · Recovery codes: ${authStatus?.recoveryRemaining ?: 0}" else "Disabled",
            trailing = {
                Text(
                    if (totpOn) "ON" else "OFF",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (totpOn) extra.ok else extra.subtleText,
                )
            },
        ) {
            Button(onClick = {
                currentPass = ""; totpSecret = null; totpUri = null; totpVerifyCode = ""
                totpDisableMode = false; recoveryCodes = emptyList(); dialogError = null
                showTotpDialog = true
            }) { Text(if (totpOn) "Manage 2FA" else "Enable 2FA") }
        }

        // Notifications summary card
        SectionCard(
            title = t(29),
            subtitle = notifCfg?.let { "Channel: ${it.channel} · ${if (it.enabled) "ON" else "OFF"}" } ?: "—",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    notifEnabled = notifCfg?.enabled ?: false
                    notifOnlyAway = notifCfg?.onlyWhenAway ?: false
                    showNotifDialog = true
                }) { Text(t(21)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "notifications/test", tok) } } }) { Text(t(92)) }
            }
        }

        // Voice summary card — no inline URL/Model boxes
        SectionCard(
            title = "Voice transcription",
            subtitle = voiceCfg?.let { "${it.optString("engine", "browser")} ${it.optString("model")}".trim() } ?: "—",
        ) {
            OutlinedButton(onClick = {
                voiceUrl = voiceCfg?.optString("url").orEmpty()
                voiceModel = voiceCfg?.optString("model").orEmpty()
                voiceKey = ""
                showVoiceDialog = true
            }) { Text(t(21)) }
        }

        SectionCard(t(31)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.rotateToken() } }) { Text(t(83)) }
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = extra.danger),
                    onClick = { repo.logout(remoteRevoke = true) },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(32))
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
                        }) { Text("Revoke", color = extra.danger) }
                    } else {
                        Icon(Icons.Rounded.Check, null, tint = extra.ok, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (!state.notice.isNullOrBlank()) {
            Text(state.notice, color = extra.ok, style = MaterialTheme.typography.bodySmall)
        }
    }

    // Change username dialog
    if (showUsernameDialog) {
        AlertDialog(
            onDismissRequest = { showUsernameDialog = false },
            title = { Text(t(88)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentPass, onValueChange = { currentPass = it }, label = { Text("Current password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = firstValue, onValueChange = { firstValue = it }, label = { Text(t(4)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    dialogError?.let { Text(it, color = extra.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    enabled = currentPass.isNotBlank() && firstValue.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok ->
                                repo.api.post(b, "auth/password", tok, JSONObject().put("currentPassword", currentPass).put("username", firstValue.trim()))
                            }
                            if (res != null) { showUsernameDialog = false; reload() }
                            else dialogError = repo.ui.value.error
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showUsernameDialog = false }) { Text(t(12)) } },
        )
    }

    // Change password dialog
    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(t(5)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentPass, onValueChange = { currentPass = it }, label = { Text("Current password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = firstValue, onValueChange = { firstValue = it }, label = { Text("New password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = repeatValue, onValueChange = { repeatValue = it }, label = { Text("Repeat password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    dialogError?.let { Text(it, color = extra.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    enabled = currentPass.isNotBlank() && firstValue.length >= 8 && firstValue == repeatValue,
                    onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok ->
                                repo.api.post(b, "auth/password", tok, JSONObject().put("currentPassword", currentPass).put("newPassword", firstValue))
                            }
                            if (res != null) { showPasswordDialog = false; reload() }
                            else dialogError = repo.ui.value.error
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text(t(12)) } },
        )
    }

    // 2FA dialog — exact progressive flow from web UI
    if (showTotpDialog) {
        val totpOn = authStatus?.totpEnabled == true
        AlertDialog(
            onDismissRequest = { showTotpDialog = false },
            title = { Text("2FA (TOTP)") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text("Current password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!totpOn && totpSecret == null) {
                        Button(
                            enabled = currentPass.isNotBlank(),
                            onClick = {
                                dialogError = null
                                scope.launch {
                                    val res = repo.runAuthed { b, tok ->
                                        repo.api.post(b, "auth/totp/begin", tok, JSONObject().put("currentPassword", currentPass))
                                    }
                                    if (res != null) {
                                        totpSecret = res.optString("secret")
                                        totpUri = res.optString("otpauthUri").takeIf { it.isNotBlank() }
                                    } else {
                                        dialogError = repo.ui.value.error
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Start 2FA setup") }
                    }
                    if (totpOn && !totpDisableMode && recoveryCodes.isEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = currentPass.isNotBlank(),
                                onClick = {
                                    dialogError = null
                                    scope.launch {
                                        val res = repo.runAuthed { b, tok ->
                                            repo.api.post(b, "auth/totp/recovery", tok, JSONObject().put("currentPassword", currentPass))
                                        }
                                        val arr = res?.optJSONArray("recoveryCodes")
                                        if (arr != null) recoveryCodes = List(arr.length()) { arr.optString(it) }
                                        else dialogError = repo.ui.value.error
                                    }
                                },
                            ) { Text("New recovery codes") }
                            Button(
                                colors = ButtonDefaults.buttonColors(containerColor = extra.danger),
                                onClick = { totpDisableMode = true; dialogError = null },
                            ) { Text("Disable") }
                        }
                    }
                    totpSecret?.let { sec ->
                        Surface(shape = RoundedCornerShape(10.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(sec, style = UtaruMonoStyle)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { copyTextToClipboard(context, "totp", sec, t(47)) }) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(t(46))
                                    }
                                    totpUri?.let { uri ->
                                        OutlinedButton(onClick = {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri())) }
                                        }) {
                                            Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Open app")
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = totpVerifyCode,
                            onValueChange = { totpVerifyCode = it },
                            label = { Text(t(7)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            enabled = totpVerifyCode.isNotBlank(),
                            onClick = {
                                dialogError = null
                                scope.launch {
                                    val res = repo.runAuthed { b, tok ->
                                        repo.api.post(b, "auth/totp/enable", tok, JSONObject().put("code", totpVerifyCode.trim()))
                                    }
                                    if (res != null) {
                                        val arr = res.optJSONArray("recoveryCodes")
                                        recoveryCodes = if (arr != null) List(arr.length()) { arr.optString(it) } else emptyList()
                                        totpSecret = null; totpUri = null; totpVerifyCode = ""
                                        reload()
                                    } else {
                                        dialogError = repo.ui.value.error
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Confirm 2FA") }
                    }
                    if (totpDisableMode) {
                        OutlinedTextField(
                            value = totpVerifyCode,
                            onValueChange = { totpVerifyCode = it },
                            label = { Text(t(7)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            enabled = currentPass.isNotBlank() && totpVerifyCode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = extra.danger),
                            onClick = {
                                dialogError = null
                                scope.launch {
                                    val res = repo.runAuthed { b, tok ->
                                        repo.api.post(
                                            b,
                                            "auth/totp/disable",
                                            tok,
                                            JSONObject().put("currentPassword", currentPass).put("code", totpVerifyCode.trim()),
                                        )
                                    }
                                    if (res != null) { showTotpDialog = false; reload() }
                                    else dialogError = repo.ui.value.error
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Disable 2FA") }
                    }
                    if (recoveryCodes.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Save these recovery codes:", style = MaterialTheme.typography.labelMedium)
                                Text(recoveryCodes.joinToString("\n"), style = UtaruMonoStyle)
                                OutlinedButton(onClick = { copyTextToClipboard(context, "recovery", recoveryCodes.joinToString("\n"), t(47)) }) {
                                    Text(t(46))
                                }
                            }
                        }
                    }
                    dialogError?.let { Text(it, color = extra.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { showTotpDialog = false }) { Text(t(15)) } },
        )
    }

    // Notifications dialog
    if (showNotifDialog) {
        AlertDialog(
            onDismissRequest = { showNotifDialog = false },
            title = { Text(t(29)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Enabled")
                        Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Only when away")
                        Switch(checked = notifOnlyAway, onCheckedChange = { notifOnlyAway = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showNotifDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "notifications", tok, JSONObject().put("enabled", notifEnabled).put("onlyWhenAway", notifOnlyAway))
                        }
                        reload()
                    }
                }) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showNotifDialog = false }) { Text(t(12)) } },
        )
    }

    // Voice dialog
    if (showVoiceDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            title = { Text("Voice transcription") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = voiceUrl, onValueChange = { voiceUrl = it }, label = { Text("Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = voiceModel, onValueChange = { voiceModel = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = voiceKey, onValueChange = { voiceKey = it }, label = { Text("API key (optional)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = voiceUrl.isNotBlank(),
                    onClick = {
                        showVoiceDialog = false
                        scope.launch {
                            val body = JSONObject().put("engine", "custom").put("url", voiceUrl.trim()).put("model", voiceModel.trim())
                            if (voiceKey.isNotBlank()) body.put("apiKey", voiceKey)
                            repo.runAuthed { b, tok -> repo.api.post(b, "voice/config", tok, body) }
                            reload()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showVoiceDialog = false }) { Text(t(12)) } },
        )
    }

    if (showLogoutAllConfirm) {
        ConfirmActionDialog(
            title = "Sign out all",
            message = "Revoke all devices and web sessions?",
            confirmText = t(32),
            cancelText = t(12),
            onConfirm = {
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.logoutAll(b, tok) }
                    repo.logout(remoteRevoke = false)
                }
            },
            onDismiss = { showLogoutAllConfirm = false },
        )
    }
}
