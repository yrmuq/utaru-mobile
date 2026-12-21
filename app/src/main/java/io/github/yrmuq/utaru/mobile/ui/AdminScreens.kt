package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.yrmuq.utaru.mobile.data.AppNotificationSettings
import io.github.yrmuq.utaru.mobile.data.AppUiState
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
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val extra = LocalUtaruColors.current
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            navigationIcon = {
                if (showMenuButton) {
                    IconButton(onClick = onOpenDrawer) { Icon(Icons.Rounded.Menu, contentDescription = "Menu") }
                }
            },
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            actions = {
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
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            }
            content()
        }
    }
}

@Composable
fun BotsScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newAlias by remember { mutableStateOf("") }
    var newInstructions by remember { mutableStateOf("") }
    var selectedBotId by remember { mutableStateOf<String?>(null) }
    var botDetail by remember { mutableStateOf<JSONObject?>(null) }
    var botLog by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }

    AdminScaffold(t(19), showMenuButton, onOpenDrawer, onRefresh = { scope.launch { repo.refreshState() } }) {
        Button(onClick = { showCreate = true }) {
            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("New bot")
        }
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
                        selectedBotId = bot.id
                        scope.launch {
                            botDetail = repo.runAuthed { b, tok ->
                                repo.api.post(b, "bots", tok, JSONObject().put("action", "jobs").put("id", bot.id))
                            }
                            botLog = repo.runAuthed { b, tok ->
                                repo.api.post(b, "bots", tok, JSONObject().put("action", "log").put("id", bot.id))
                            }?.optString("log").orEmpty()
                        }
                    }) { Text("Inspect") }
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
                    TextButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "delete").put("id", bot.id)) }
                            repo.refreshState()
                        }
                    }) { Text(t(14), color = extra.danger) }
                }
            }
        }
        selectedBotId?.let { botId ->
            SectionCard("Bot message & logs") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text(t(35)) },
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        enabled = messageText.isNotBlank(),
                        onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok ->
                                    repo.api.post(b, "bots", tok, JSONObject().put("action", "send").put("id", botId).put("text", messageText))
                                }
                                messageText = ""
                            }
                        },
                    ) { Text(t(36)) }
                }
                botDetail?.let { d ->
                    Text(d.toString(2).take(1500), style = UtaruMonoStyle, color = extra.subtleText)
                }
                if (botLog.isNotBlank()) {
                    Text(botLog.take(1500), style = UtaruMonoStyle)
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
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = newAlias, onValueChange = { newAlias = it }, label = { Text("Alias") }, singleLine = true)
                    OutlinedTextField(value = newInstructions, onValueChange = { newInstructions = it }, label = { Text("Instructions") }, minLines = 2)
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
                                        .put(
                                            "config",
                                            JSONObject()
                                                .put("name", newName.trim())
                                                .put("alias", newAlias.trim())
                                                .put("instructions", newInstructions.trim()),
                                        ),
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
}

@Composable
fun GitHubScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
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

    AdminScaffold(t(20), showMenuButton, onOpenDrawer, onRefresh = {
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
        detail?.let { d ->
            SectionCard("Detail") {
                Text(d.toString(2).take(2000), style = UtaruMonoStyle)
            }
        }
    }
}

@Composable
fun IntegrationsScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var mcpName by remember { mutableStateOf("") }
    var mcpUrl by remember { mutableStateOf("") }
    var oauthState by remember { mutableStateOf("") }
    var oauthCode by remember { mutableStateOf("") }
    var sshName by remember { mutableStateOf("") }
    var sshHost by remember { mutableStateOf("") }
    var sshUser by remember { mutableStateOf("") }
    var sshSecret by remember { mutableStateOf("") }
    var secName by remember { mutableStateOf("") }
    var secValue by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            data = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold("${t(22)} / Vault", showMenuButton, onOpenDrawer, onRefresh = ::reload) {
        val gh = data?.optJSONObject("github")
        SectionCard("GitHub", if (gh?.optBoolean("connected") == true) "Connected: ${gh.optString("login")}" else "Disconnected") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/login", tok) }; reload() } }) { Text("Login") }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/cancel", tok) }; reload() } }) { Text(t(12)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/logout", tok) }; reload() } }) { Text(t(32)) }
            }
        }
        SectionCard("MCP Servers") {
            data?.optJSONArray("mcp").toObjectList().forEach { m ->
                val name = m.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(m.optString("url", m.optString("command")), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/test", tok, JSONObject().put("name", name)) } } }) { Text(t(92)) }
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/remove", tok, JSONObject().put("name", name)) }; reload() } }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
            OutlinedTextField(value = mcpName, onValueChange = { mcpName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = mcpUrl, onValueChange = { mcpUrl = it }, label = { Text("Remote HTTPS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(enabled = mcpName.isNotBlank() && mcpUrl.isNotBlank(), onClick = {
                scope.launch {
                    repo.runAuthed { b, tok ->
                        repo.api.post(b, "integrations/mcp/add", tok, JSONObject().put("name", mcpName.trim()).put("kind", "remote").put("url", mcpUrl.trim()))
                    }
                    mcpName = ""; mcpUrl = ""
                    reload()
                }
            }) { Text("Add MCP") }
            HorizontalDivider()
            OutlinedTextField(value = oauthState, onValueChange = { oauthState = it }, label = { Text("OAuth state") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = oauthCode, onValueChange = { oauthCode = it }, label = { Text("OAuth code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(enabled = oauthState.isNotBlank() && oauthCode.isNotBlank(), onClick = {
                scope.launch {
                    repo.runAuthed { b, tok ->
                        repo.api.post(b, "integrations/oauth/complete", tok, JSONObject().put("state", oauthState.trim()).put("code", oauthCode.trim()))
                    }
                    oauthState = ""; oauthCode = ""
                    reload()
                }
            }) { Text("Complete OAuth") }
        }
        SectionCard("SSH Hosts") {
            data?.optJSONArray("ssh").toObjectList().forEach { s ->
                val name = s.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$name (${s.optString("username")}@${s.optString("host")})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/test", tok, JSONObject().put("name", name)) } } }) { Text(t(92)) }
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/remove", tok, JSONObject().put("name", name)) }; reload() } }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
            OutlinedTextField(value = sshName, onValueChange = { sshName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = sshHost, onValueChange = { sshHost = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = sshUser, onValueChange = { sshUser = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = sshSecret, onValueChange = { sshSecret = it }, label = { Text("Password / Key") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Button(enabled = sshName.isNotBlank() && sshHost.isNotBlank() && sshUser.isNotBlank(), onClick = {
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
                    sshName = ""; sshHost = ""; sshUser = ""; sshSecret = ""
                    reload()
                }
            }) { Text("Add SSH") }
        }
        SectionCard("Secrets") {
            data?.optJSONArray("secrets").toObjectList().forEach { sec ->
                val name = sec.optString("name")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/remove", tok, JSONObject().put("name", name)) }; reload() } }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
            OutlinedTextField(value = secName, onValueChange = { secName = it }, label = { Text("Secret name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = secValue, onValueChange = { secValue = it }, label = { Text("Value") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(enabled = secName.isNotBlank() && secValue.isNotBlank(), onClick = {
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/add", tok, JSONObject().put("name", secName.trim()).put("value", secValue)) }
                    secName = ""; secValue = ""
                    reload()
                }
            }) { Text("Add Secret") }
        }
    }
}

@Composable
fun ExtensionsScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var kind by remember { mutableStateOf("skills") }
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var githubUrl by remember { mutableStateOf("") }
    var pluginsState by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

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

    AdminScaffold("${t(23)} & ${t(24)}", showMenuButton, onOpenDrawer, onRefresh = ::reload) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = kind == "skills", onClick = { kind = "skills" }, label = { Text(t(23)) })
            FilterChip(selected = kind == "plugins", onClick = { kind = "plugins" }, label = { Text(t(24)) })
        }
        SectionCard("Import from GitHub") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = githubUrl, onValueChange = { githubUrl = it }, placeholder = { Text("https://github.com/owner/repo") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(enabled = githubUrl.isNotBlank(), onClick = {
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "github").put("url", githubUrl.trim()))
                        }
                        githubUrl = ""
                        reload()
                    }
                }) { Text("Import") }
            }
        }
        SectionCard(if (kind == "skills") t(23) else t(24)) {
            if (items.isEmpty()) Text(t(100), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            items.forEach { itObj ->
                val id = itObj.optString("id", itObj.optString("name"))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(itObj.optString("name", id), style = MaterialTheme.typography.bodyMedium)
                        Text(itObj.optString("version", ""), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "delete").put("id", id)) }
                            reload()
                        }
                    }) { Text(t(14), color = extra.danger) }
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
}

@Composable
fun SecurityScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var logEntries by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selectedProject by remember(state.state.projects) { mutableStateOf(state.state.projects.firstOrNull()?.name.orEmpty()) }
    var policyData by remember { mutableStateOf<JSONObject?>(null) }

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

    AdminScaffold(t(25), showMenuButton, onOpenDrawer, onRefresh = ::reload) {
        SectionCard(t(97), selectedProject.ifBlank { null }) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.state.projects.forEach { proj ->
                    FilterChip(selected = proj.name == selectedProject, onClick = { selectedProject = proj.name }, label = { Text(proj.name) })
                }
            }
            policyData?.let { p ->
                Text(p.toString(2).take(1200), style = UtaruMonoStyle, color = extra.subtleText)
            }
        }
        SectionCard(t(98)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "read")) }; repo.refreshState(); reload() } }) { Text(t(99)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "clear")) }; reload() } }) { Text(t(91)) }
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
}

@Composable
fun ProxyScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var status by remember { mutableStateOf<JSONObject?>(null) }
    var subUrl by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            status = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "status")) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold(t(26), showMenuButton, onOpenDrawer, onRefresh = ::reload) {
        SectionCard("Xray", status?.optString("version").orEmpty().ifBlank { "—" }) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "checkVersion")) }; reload() } }) { Text(t(95)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "install")) }; reload() } }) { Text(t(96)) }
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "disconnect")) }; reload() } }) { Text(t(94)) }
            }
        }
        SectionCard("Profiles") {
            status?.optJSONArray("profiles").toObjectList().forEach { p ->
                val id = p.optString("id")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(p.optString("name", id), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "connect").put("id", id)) }; reload() } }) { Text(t(93)) }
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "test").put("id", id)) } } }) { Text(t(92)) }
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "remove").put("id", id)) }; reload() } }) {
                        Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        SectionCard("Subscription") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = subUrl, onValueChange = { subUrl = it }, placeholder = { Text("https://…") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(enabled = subUrl.isNotBlank(), onClick = {
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "subscribe").put("url", subUrl.trim())) }
                        subUrl = ""
                        reload()
                    }
                }) { Text(t(13)) }
            }
        }
    }
}

@Composable
fun AccountsScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var newLabel by remember { mutableStateOf("") }
    var newProvider by remember { mutableStateOf("codex") }
    var loginInfo by remember { mutableStateOf<JSONObject?>(null) }
    var recoveryData by remember { mutableStateOf<JSONObject?>(null) }

    AdminScaffold("${t(27)} & ${t(28)}", showMenuButton, onOpenDrawer, onRefresh = { scope.launch { repo.refreshAll() } }) {
        SectionCard("Add account") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = newProvider == "codex", onClick = { newProvider = "codex" }, label = { Text("Codex") })
                FilterChip(selected = newProvider == "antigravity", onClick = { newProvider = "antigravity" }, label = { Text("Antigravity") })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = newLabel, onValueChange = { newLabel = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(enabled = newLabel.isNotBlank(), onClick = {
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "profiles", tok, JSONObject().put("provider", newProvider).put("label", newLabel.trim()))
                        }
                        newLabel = ""
                        repo.refreshAll()
                    }
                }) { Text(t(13)) }
            }
        }
        state.state.profiles.forEach { profile ->
            val usage = state.usages[profile.id]
            SectionCard(profile.label, "${profile.provider} · ${if (profile.signedIn) "signed in" else "signed out"}") {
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
                    TextButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "profiles/delete", tok, JSONObject().put("profile", profile.id).put("confirm", true))
                            }
                            repo.refreshAll()
                        }
                    }) { Text(t(14), color = extra.danger) }
                }
            }
        }
        loginInfo?.let { info ->
            SectionCard("CLI login") {
                Text(info.toString(2).take(1200), style = UtaruMonoStyle)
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
            recoveryData?.let { Text(it.toString(2).take(1200), style = UtaruMonoStyle, color = extra.subtleText) }
        }
    }
}

@Composable
fun SettingsScreen(state: AppUiState, repo: UtaruRepository, showMenuButton: Boolean, onOpenDrawer: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var sessions by remember { mutableStateOf<JSONObject?>(null) }
    var notifCfg by remember { mutableStateOf<AppNotificationSettings?>(null) }
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var totpBegin by remember { mutableStateOf<JSONObject?>(null) }
    var totpCode by remember { mutableStateOf("") }
    var voiceUrl by remember { mutableStateOf("") }
    var voiceModel by remember { mutableStateOf("") }
    var bgNotif by remember { mutableStateOf(repo.store.bgNotifications) }

    fun reload() {
        scope.launch {
            sessions = repo.runAuthed { b, tok -> repo.api.get(b, "auth/sessions", tok) }
            notifCfg = repo.runAuthed { b, tok -> repo.api.notifications(b, tok) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    AdminScaffold(t(21), showMenuButton, onOpenDrawer, onRefresh = ::reload) {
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
                Text(t(29) + " (service)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = bgNotif, onCheckedChange = {
                    bgNotif = it
                    repo.store.bgNotifications = it
                })
            }
        }

        SectionCard(t(29)) {
            val n = notifCfg
            if (n != null) {
                Text("Channel: ${n.channel} · Enabled: ${n.enabled}", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "notifications/test", tok) } } }) { Text(t(92)) }
                }
            }
        }

        SectionCard("Voice transcription") {
            OutlinedTextField(value = voiceUrl, onValueChange = { voiceUrl = it }, label = { Text("Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = voiceModel, onValueChange = { voiceModel = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(enabled = voiceUrl.isNotBlank(), onClick = {
                scope.launch {
                    repo.runAuthed { b, tok ->
                        repo.api.post(b, "voice/config", tok, JSONObject().put("engine", "custom").put("url", voiceUrl.trim()).put("model", voiceModel.trim()))
                    }
                }
            }) { Text(t(13)) }
        }

        SectionCard(t(25) + " & 2FA") {
            OutlinedTextField(value = currentPass, onValueChange = { currentPass = it }, label = { Text("Current password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("New password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = currentPass.isNotBlank() && newPass.length >= 8, onClick = {
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "auth/password", tok, JSONObject().put("currentPassword", currentPass).put("newPassword", newPass))
                        }
                        currentPass = ""; newPass = ""
                    }
                }) { Text(t(13)) }
                OutlinedButton(onClick = {
                    scope.launch { totpBegin = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/begin", tok) } }
                }) { Text("2FA setup") }
            }
            totpBegin?.let { tb ->
                Text(tb.optString("secret", tb.toString()), style = UtaruMonoStyle)
                OutlinedTextField(value = totpCode, onValueChange = { totpCode = it }, label = { Text(t(7)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(enabled = totpCode.isNotBlank(), onClick = {
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/enable", tok, JSONObject().put("code", totpCode.trim())) }
                        totpBegin = null; totpCode = ""
                    }
                }) { Text("Enable 2FA") }
            }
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
}
