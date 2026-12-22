package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64

@Composable
fun BotsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var showEdit by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var bName by remember { mutableStateOf("") }
    var bAlias by remember { mutableStateOf("") }
    var bInstructions by remember { mutableStateOf("") }
    var bProfile by remember { mutableStateOf(state.state.profiles.firstOrNull()?.id.orEmpty()) }
    var bProject by remember { mutableStateOf("") }
    var bModel by remember { mutableStateOf("") }
    var bMemory by remember { mutableStateOf("20") }

    var inspectBot by remember { mutableStateOf<Pair<String, String>?>(null) }
    var jobsList by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var tasksList by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var logEntries by remember { mutableStateOf<List<String>>(emptyList()) }
    var messageText by remember { mutableStateOf("") }
    var showTaskDialog by remember { mutableStateOf(false) }
    var taskText by remember { mutableStateOf("") }
    var deleteBotTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun loadBot(id: String) {
        scope.launch {
            val jr = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "jobs").put("id", id)) }
            jobsList = jr?.optJSONArray("jobs").toObjectList()
            val sr = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "read").put("id", id)) }
            tasksList = sr?.optJSONArray("tasks").toObjectList()
            val lr = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "log").put("id", id)) }
            val rawLog = lr?.optString("log").orEmpty()
            logEntries = if (rawLog.isNotBlank()) rawLog.lines().filter { it.isNotBlank() }.takeLast(40)
            else lr?.optJSONArray("entries").toObjectList().map { "${it.optString("time")} ${it.optString("text", it.optString("message"))}" }
        }
    }

    AdminScaffold(
        title = t(1175),
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = { scope.launch { repo.refreshState() } },
        onAdd = {
            editingId = null; bName = ""; bAlias = ""; bInstructions = ""
            bProfile = state.state.profiles.firstOrNull()?.id.orEmpty(); bProject = ""; bModel = ""; bMemory = "20"
            showEdit = true
        },
    ) {
        if (state.state.bots.isEmpty()) {
            SectionCard(t(2028)) { Text(t(2028), color = extra.subtleText, style = MaterialTheme.typography.bodySmall) }
        }
        state.state.bots.forEachIndexed { idx, bot ->
            SectionCard(
                title = "${bot.name}${if (bot.alias.isNotBlank()) " (@${bot.alias})" else ""}",
                subtitle = if (bot.paused) t(2058) else if (bot.approval) t(2023) else t(2057),
                trailing = {
                    Row {
                        if (idx > 0) IconButton(onClick = {
                            val ids = state.state.bots.map { it.id }.toMutableList()
                            ids.removeAt(idx); ids.add(idx - 1, bot.id)
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }
                                repo.refreshState()
                            }
                        }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.ArrowUpward, t(257), modifier = Modifier.size(16.dp)) }
                        if (idx < state.state.bots.lastIndex) IconButton(onClick = {
                            val ids = state.state.bots.map { it.id }.toMutableList()
                            ids.removeAt(idx); ids.add(idx + 1, bot.id)
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }
                                repo.refreshState()
                            }
                        }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.ArrowDownward, t(258), modifier = Modifier.size(16.dp)) }
                    }
                },
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        inspectBot = bot.id to bot.name
                        jobsList = emptyList(); tasksList = emptyList(); logEntries = emptyList(); messageText = ""
                        loadBot(bot.id)
                    }) { Text(t(2024)) }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "read").put("id", bot.id)) }
                            val cfg = res?.optJSONObject("config") ?: res ?: JSONObject()
                            editingId = bot.id
                            bName = cfg.optString("name", bot.name)
                            bAlias = cfg.optString("alias", bot.alias)
                            bInstructions = cfg.optString("instructions")
                            bProfile = res?.optString("profile").orEmpty().ifBlank { state.state.profiles.firstOrNull()?.id.orEmpty() }
                            bProject = res?.optString("project").orEmpty()
                            bModel = cfg.optString("model")
                            bMemory = cfg.optInt("memory", 20).toString()
                            showEdit = true
                        }
                    }) { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text(t(597)) }
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "pause").put("id", bot.id).put("paused", !bot.paused)) }
                            repo.refreshState()
                        }
                    }) {
                        Icon(if (bot.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (bot.paused) t(2057) else t(2058))
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "duplicate").put("id", bot.id)) }
                            repo.refreshState()
                        }
                    }) { Text(t(2045)) }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "rotate").put("id", bot.id)) }
                            if (res != null) repo.setNotice(t(2054))
                        }
                    }) { Text(t(2015)) }
                    TextButton(onClick = { deleteBotTarget = bot.id to bot.name }) { Text(t(29), color = extra.danger) }
                }
            }
        }
    }

    if (showEdit) {
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text(if (editingId == null) t(1175) else t(597)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text(t(823)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bAlias, onValueChange = { bAlias = it }, label = { Text("@alias") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bInstructions, onValueChange = { bInstructions = it }, label = { Text(t(586)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.state.profiles.forEach { p ->
                            FilterChip(selected = bProfile == p.id, onClick = { bProfile = p.id }, label = { Text(p.label) })
                        }
                    }
                    OutlinedTextField(value = bProject, onValueChange = { bProject = it }, label = { Text(t(8)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bModel, onValueChange = { bModel = it }, label = { Text(t(308)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bMemory, onValueChange = { bMemory = it.filter(Char::isDigit) }, label = { Text("Memory") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = bName.isNotBlank(),
                    onClick = {
                        val id = editingId
                        val cfg = JSONObject()
                            .put("name", bName.trim())
                            .put("alias", bAlias.trim())
                            .put("instructions", bInstructions.trim())
                            .put("memory", bMemory.toIntOrNull() ?: 20)
                        if (bModel.isNotBlank()) cfg.put("model", bModel.trim())
                        showEdit = false
                        scope.launch {
                            val body = JSONObject()
                                .put("action", if (id == null) "create" else "settings")
                                .put("profile", bProfile)
                                .put("config", cfg)
                            if (id != null) body.put("id", id)
                            if (bProject.isNotBlank()) body.put("project", bProject.trim())
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text(t(12)) } },
        )
    }

    inspectBot?.let { (botId, botName) ->
        AlertDialog(
            onDismissRequest = { inspectBot = null },
            title = { Text(botName) },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = messageText, onValueChange = { messageText = it }, placeholder = { Text(t(307)) }, modifier = Modifier.weight(1f))
                        Button(
                            enabled = messageText.isNotBlank(),
                            onClick = {
                                val text = messageText
                                messageText = ""
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "send").put("id", botId).put("text", text)) }
                                    loadBot(botId)
                                }
                            },
                        ) { Text(t(312)) }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { taskText = ""; showTaskDialog = true }) { Text(t(2045)) }
                        OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "test").put("id", botId)) }; loadBot(botId) } }) { Text(t(2037)) }
                        OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "check").put("id", botId)) }; loadBot(botId) } }) { Text(t(612)) }
                        OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "clear").put("id", botId)) }; loadBot(botId) } }) { Text(t(2036)) }
                        OutlinedButton(onClick = { loadBot(botId) }) { Icon(Icons.Rounded.Refresh, t(2034), modifier = Modifier.size(15.dp)) }
                    }
                    if (tasksList.isNotEmpty()) {
                        Text(t(715), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        tasksList.forEach { task ->
                            val tid = task.optString("id")
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(task.optString("text", task.optString("prompt", tid)), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                IconButton(onClick = {
                                    scope.launch {
                                        repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "removeTask").put("id", botId).put("taskId", tid)) }
                                        loadBot(botId)
                                    }
                                }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, t(29), tint = extra.danger, modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                    if (jobsList.isNotEmpty()) {
                        HorizontalDivider()
                        jobsList.take(20).forEach { job ->
                            val jid = job.optString("id")
                            val status = job.optString("status")
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.optString("text", job.optString("title", jid)), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(status, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                                }
                                if (status == "running" || status == "queued" || status == "pending") {
                                    TextButton(onClick = {
                                        scope.launch {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "cancel").put("id", botId).put("jobId", jid)) }
                                            loadBot(botId)
                                        }
                                    }) { Text(t(313), color = extra.danger) }
                                }
                            }
                        }
                    }
                    if (logEntries.isNotEmpty()) {
                        HorizontalDivider()
                        logEntries.forEach { line -> Text(line, style = UtaruMonoStyle, color = extra.subtleText) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectBot = null }) { Text(t(27)) } },
        )
    }

    if (showTaskDialog && inspectBot != null) {
        val botId = inspectBot!!.first
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text(t(715)) },
            text = { OutlinedTextField(value = taskText, onValueChange = { taskText = it }, minLines = 2, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = taskText.isNotBlank(), onClick = {
                    val txt = taskText.trim()
                    showTaskDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "task").put("id", botId).put("text", txt)) }
                        loadBot(botId)
                    }
                }) { Text(t(299)) }
            },
            dismissButton = { TextButton(onClick = { showTaskDialog = false }) { Text(t(12)) } },
        )
    }

    deleteBotTarget?.let { (id, name) ->
        ConfirmActionDialog(t(29), name, t(29), t(12), onConfirm = {
            scope.launch {
                repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "delete").put("id", id)) }
                repo.refreshState()
            }
        }, onDismiss = { deleteBotTarget = null })
    }
}

@Composable
fun GitHubScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var repos by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var includeArchived by remember { mutableStateOf(false) }
    var includeShared by remember { mutableStateOf(false) }
    var selectedRepo by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("issues") }
    var itemState by remember { mutableStateOf("open") }
    var page by remember { mutableStateOf(1) }
    var overview by remember { mutableStateOf<JSONObject?>(null) }
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var detail by remember { mutableStateOf<JSONObject?>(null) }

    fun loadRepos(refresh: Boolean = false) {
        scope.launch {
            repos = repo.runAuthed { b, tok ->
                repo.api.post(
                    b,
                    "github/projects",
                    tok,
                    JSONObject().put("action", "repos").put("refresh", refresh).put("archived", includeArchived).put("shared", includeShared),
                ).optJSONArray("repos").toObjectList()
            }.orEmpty()
        }
    }

    fun loadItems(repoName: String, k: String, st: String, p: Int) {
        scope.launch {
            items = repo.runAuthed { b, tok ->
                repo.api.post(
                    b,
                    "github/projects",
                    tok,
                    JSONObject().put("action", "items").put("repo", repoName).put("kind", k).put("state", st).put("page", p),
                )
            }?.optJSONArray("items").toObjectList()
        }
    }

    LaunchedEffect(includeArchived, includeShared) { loadRepos() }

    AdminScaffold("GitHub ${t(8)}", showBackButton, onBack, onRefresh = { loadRepos(true) }) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = includeArchived, onClick = { includeArchived = !includeArchived }, label = { Text(t(1181)) })
            FilterChip(selected = includeShared, onClick = { includeShared = !includeShared }, label = { Text(t(1182)) })
        }
        SectionCard(t(1180)) {
            if (repos.isEmpty()) Text(t(2028), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            repos.forEach { r ->
                val full = r.optString("nameWithOwner", r.optString("name"))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selectedRepo == full) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else extra.surfaceRaised)
                        .clickable {
                            selectedRepo = full; page = 1
                            scope.launch {
                                overview = repo.runAuthed { b, tok ->
                                    repo.api.post(b, "github/projects", tok, JSONObject().put("action", "overview").put("repo", full))
                                }
                            }
                            loadItems(full, kind, itemState, 1)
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
                overview?.let { ov ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (ov.has("stars")) Text("★ ${ov.optInt("stars")}", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                        if (ov.has("openIssues")) Text("Issues: ${ov.optInt("openIssues")}", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                        if (ov.has("defaultBranch")) Text(ov.optString("defaultBranch"), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("issues", "pulls", "actions").forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k; page = 1; loadItems(selectedRepo, k, itemState, 1) }, label = { Text(k) })
                    }
                    if (kind != "actions") {
                        FilterChip(selected = itemState == "open", onClick = { itemState = "open"; page = 1; loadItems(selectedRepo, kind, "open", 1) }, label = { Text("open") })
                        FilterChip(selected = itemState == "closed", onClick = { itemState = "closed"; page = 1; loadItems(selectedRepo, kind, "closed", 1) }, label = { Text("closed") })
                    }
                }
                if (items.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                items.forEach { item ->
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
                            .padding(vertical = 7.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("#$id ${item.optString("title", item.optString("name"))}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            val author = item.optString("author").ifBlank { item.optJSONObject("user")?.optString("login").orEmpty() }
                            if (author.isNotBlank()) Text(author, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                        }
                        Text(item.optString("state", item.optString("conclusion", item.optString("status"))), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    HorizontalDivider(color = extra.border.copy(alpha = 0.4f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = page > 1, onClick = { page -= 1; loadItems(selectedRepo, kind, itemState, page) }) { Text("← $page") }
                    TextButton(enabled = items.size >= 20, onClick = { page += 1; loadItems(selectedRepo, kind, itemState, page) }) { Text("${page + 1} →") }
                }
            }
        }
    }

    detail?.let { d ->
        val url = d.optString("url", d.optString("html_url"))
        val body = d.optString("body")
        val comments = d.optJSONArray("comments").toObjectList()
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(d.optString("title", d.optString("name"))) },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val stateStr = d.optString("state", d.optString("conclusion", d.optString("status")))
                    val author = d.optString("author").ifBlank { d.optJSONObject("user")?.optString("login").orEmpty() }
                    if (stateStr.isNotBlank() || author.isNotBlank()) {
                        Text("$stateStr · $author".trim(' ', '·'), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    if (body.isNotBlank()) {
                        MarkdownContent(markdown = body, onLinkClick = { link, _ ->
                            if (link.startsWith("https://")) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) }
                        })
                    }
                    if (comments.isNotEmpty()) {
                        HorizontalDivider()
                        comments.forEach { c ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(c.optString("author", c.optJSONObject("user")?.optString("login").orEmpty()), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                MarkdownContent(markdown = c.optString("body"), copiedLabel = t(2031))
                            }
                            HorizontalDivider(color = extra.border.copy(alpha = 0.4f))
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (url.startsWith("https://")) {
                        TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }) {
                            Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(t(24))
                        }
                    }
                    TextButton(onClick = { detail = null }) { Text(t(27)) }
                }
            },
        )
    }
}

@Composable
fun ProxyScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var status by remember { mutableStateOf<JSONObject?>(null) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var pType by remember { mutableStateOf("xray") }
    var pMode by remember { mutableStateOf("link") }
    var pName by remember { mutableStateOf("") }
    var pLink by remember { mutableStateOf("") }
    var pJson by remember { mutableStateOf("") }
    var pProtocol by remember { mutableStateOf("vless") }
    var pUuid by remember { mutableStateOf("") }
    var pAddress by remember { mutableStateOf("") }
    var pPort by remember { mutableStateOf("443") }
    var pUser by remember { mutableStateOf("") }
    var pPass by remember { mutableStateOf("") }

    var showSubDialog by remember { mutableStateOf(false) }
    var subName by remember { mutableStateOf("") }
    var subUrl by remember { mutableStateOf("") }
    var subHours by remember { mutableStateOf("24") }

    var showRoutingDialog by remember { mutableStateOf(false) }
    var rBlock by remember { mutableStateOf(false) }
    var rLocal by remember { mutableStateOf(true) }
    var rDns by remember { mutableStateOf(true) }
    var rAuto by remember { mutableStateOf(false) }
    var rFallback by remember { mutableStateOf(false) }

    var deleteProfile by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun reload() {
        scope.launch {
            status = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "status")) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    val stateName = when (status?.optString("state")) {
        "online" -> t(1008)
        "connecting" -> t(1007)
        "failed" -> t(1009)
        else -> t(1006)
    }

    AdminScaffold(
        title = t(1000),
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = ::reload,
        onAdd = {
            editingProfileId = null; pType = "xray"; pMode = "link"; pName = ""; pLink = ""; pJson = ""
            pAddress = ""; pPort = "443"; pUser = ""; pPass = ""; showProfileDialog = true
        },
    ) {
        SectionCard(
            title = "Xray · $stateName",
            subtitle = listOfNotNull(
                status?.optString("version")?.takeIf { it.isNotBlank() },
                status?.optString("latest")?.takeIf { it.isNotBlank() }?.let { "→ $it" },
            ).joinToString(" "),
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "checkVersion")) }; reload() } }) { Text(t(1056)) }
                Button(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "install")) }; reload() } }) {
                    Text(if (status?.optString("version").isNullOrBlank()) t(1054) else t(1057))
                }
                if (!status?.optString("previous").isNullOrBlank()) {
                    OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "rollback")) }; reload() } }) { Text(t(1058)) }
                }
                if (!status?.optString("desired").isNullOrBlank()) {
                    OutlinedButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "disconnect")) }; reload() } }) { Text(t(1005)) }
                }
                OutlinedButton(onClick = {
                    val s = status?.optJSONObject("settings") ?: JSONObject()
                    rBlock = s.optBoolean("block"); rLocal = s.optBoolean("local", true); rDns = s.optBoolean("dns", true)
                    rAuto = s.optBoolean("automatic"); rFallback = s.optBoolean("fallback")
                    showRoutingDialog = true
                }) { Text(t(295)) }
            }
        }

        SectionCard(t(1000)) {
            val profiles = status?.optJSONArray("profiles").toObjectList()
            if (profiles.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            profiles.forEachIndexed { idx, p ->
                val id = p.optString("id")
                val name = p.optString("name", id)
                val active = id == status?.optString("active")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        Text(p.optString("protocol", p.optString("type")), style = MaterialTheme.typography.labelSmall, color = if (active) extra.ok else extra.subtleText)
                    }
                    if (idx > 0) IconButton(onClick = {
                        val ids = profiles.map { it.optString("id") }.toMutableList()
                        ids.removeAt(idx); ids.add(idx - 1, id)
                        scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.ArrowUpward, t(257), modifier = Modifier.size(16.dp)) }
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "connect").put("id", id)) }; reload() } }) { Text(t(1004)) }
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "test").put("id", id)) } } }) { Text(t(1047)) }
                    IconButton(onClick = {
                        scope.launch {
                            val ins = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "inspect").put("id", id)) }
                            if (ins != null) {
                                editingProfileId = id
                                pType = ins.optString("type", "xray")
                                pMode = ins.optString("mode", "link")
                                pName = ins.optString("name", name)
                                pJson = ins.optString("json")
                                val f = ins.optJSONObject("fields") ?: JSONObject()
                                pLink = f.optString("link"); pAddress = f.optString("address"); pPort = f.optString("port", "443")
                                pUser = f.optString("username"); pPass = ""
                                showProfileDialog = true
                            }
                        }
                    }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Edit, t(597), modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = { deleteProfile = id to name }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Delete, t(29), tint = extra.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        SectionCard(
            title = t(1030),
            trailing = { IconButton(onClick = { subName = ""; subUrl = ""; subHours = "24"; showSubDialog = true }) { Icon(Icons.Rounded.Add, t(1030)) } },
        ) {
            val subs = status?.optJSONArray("subscriptions").toObjectList()
            if (subs.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
            subs.forEach { s ->
                val sid = s.optString("id")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.optString("name", sid), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "refresh").put("id", sid)) }; reload() } }) { Text(t(1061)) }
                    IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "unsubscribe").put("id", sid)) }; reload() } }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Delete, t(29), tint = extra.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(if (editingProfileId == null) t(1002) else t(597)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("xray" to "Xray", "socks" to "SOCKS5", "http" to "HTTP").forEach { (k, l) ->
                            FilterChip(selected = pType == k, onClick = { pType = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text(t(823)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (pType == "xray") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = pMode == "link", onClick = { pMode = "link" }, label = { Text(t(1013)) })
                            FilterChip(selected = pMode == "manual", onClick = { pMode = "manual" }, label = { Text(t(1014)) })
                            FilterChip(selected = pMode == "json", onClick = { pMode = "json" }, label = { Text(t(1015)) })
                        }
                        when (pMode) {
                            "link" -> OutlinedTextField(value = pLink, onValueChange = { pLink = it }, label = { Text(t(1017)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                            "manual" -> {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("vless" to "VLESS", "vmess" to "VMess", "trojan" to "Trojan", "shadowsocks" to "SS").forEach { (k, l) ->
                                        FilterChip(selected = pProtocol == k, onClick = { pProtocol = k }, label = { Text(l) })
                                    }
                                }
                                OutlinedTextField(value = pAddress, onValueChange = { pAddress = it }, label = { Text(t(1020)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pPort, onValueChange = { pPort = it.filter(Char::isDigit) }, label = { Text(t(1021)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                if (pProtocol == "vless" || pProtocol == "vmess") {
                                    OutlinedTextField(value = pUuid, onValueChange = { pUuid = it }, label = { Text("UUID") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                                } else {
                                    OutlinedTextField(value = pPass, onValueChange = { pPass = it }, label = { Text(t(1023)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                                }
                            }
                            else -> OutlinedTextField(value = pJson, onValueChange = { pJson = it }, label = { Text(t(1018)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        }
                    } else {
                        OutlinedTextField(value = pAddress, onValueChange = { pAddress = it }, label = { Text(t(1020)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pPort, onValueChange = { pPort = it.filter(Char::isDigit) }, label = { Text(t(1021)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pUser, onValueChange = { pUser = it }, label = { Text(t(1022)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pPass, onValueChange = { pPass = it }, label = { Text(t(1023)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(enabled = pName.isNotBlank(), onClick = {
                    val prof = JSONObject().put("name", pName.trim())
                    if (pType == "xray") {
                        when (pMode) {
                            "link" -> prof.put("link", pLink.trim())
                            "manual" -> {
                                prof.put("protocol", pProtocol).put("address", pAddress.trim()).put("port", pPort.toIntOrNull() ?: 443)
                                if (pProtocol == "vless" || pProtocol == "vmess") prof.put("uuid", pUuid.trim()) else prof.put("password", pPass)
                            }
                            else -> prof.put("json", pJson.trim())
                        }
                    } else {
                        prof.put("protocol", pType).put("address", pAddress.trim()).put("port", pPort.toIntOrNull() ?: 1080)
                            .put("username", pUser.trim()).put("password", pPass)
                    }
                    val body = JSONObject().put("action", "save").put("profile", prof)
                    editingProfileId?.let { body.put("id", it) }
                    showProfileDialog = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, body) }; reload() }
                }) { Text(t(815)) }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text(t(814)) } },
        )
    }

    if (showSubDialog) {
        AlertDialog(
            onDismissRequest = { showSubDialog = false },
            title = { Text(t(1030)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text(t(823)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subUrl, onValueChange = { subUrl = it }, placeholder = { Text("https://…") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subHours, onValueChange = { subHours = it.filter(Char::isDigit) }, label = { Text(t(1021)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = subUrl.isNotBlank(), onClick = {
                    showSubDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "proxy", tok, JSONObject().put("action", "subscribe").put("name", subName.trim()).put("url", subUrl.trim()).put("hours", subHours.toIntOrNull() ?: 24))
                        }
                        reload()
                    }
                }) { Text(t(815)) }
            },
            dismissButton = { TextButton(onClick = { showSubDialog = false }) { Text(t(814)) } },
        )
    }

    if (showRoutingDialog) {
        AlertDialog(
            onDismissRequest = { showRoutingDialog = false },
            title = { Text(t(295)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingSwitchRow("Block", rBlock) { rBlock = it }
                    SettingSwitchRow("Local bypass", rLocal) { rLocal = it }
                    SettingSwitchRow("DNS", rDns) { rDns = it }
                    SettingSwitchRow("Auto", rAuto) { rAuto = it }
                    SettingSwitchRow("Fallback", rFallback) { rFallback = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showRoutingDialog = false
                    scope.launch {
                        val s = JSONObject().put("block", rBlock).put("local", rLocal).put("dns", rDns).put("automatic", rAuto).put("fallback", rFallback)
                        repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "settings").put("settings", s)) }
                        reload()
                    }
                }) { Text(t(815)) }
            },
            dismissButton = { TextButton(onClick = { showRoutingDialog = false }) { Text(t(814)) } },
        )
    }

    deleteProfile?.let { (id, name) ->
        ConfirmActionDialog(t(29), name, t(29), t(12), onConfirm = {
            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "remove").put("id", id)) }; reload() }
        }, onDismiss = { deleteProfile = null })
    }
}

@Composable
fun ExtensionsScreen(state: AppUiState, repo: UtaruRepository, showBackButton: Boolean, onBack: () -> Unit) {
    val t = repo.i18n
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    var kind by remember { mutableStateOf("skills") }
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var trashItems by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var showTrash by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var githubUrl by remember { mutableStateOf("") }
    var pluginsState by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var editPackage by remember { mutableStateOf<Triple<String, String?, List<JSONObject>>?>(null) }
    var selectedFileIdx by remember { mutableStateOf(0) }
    var fileDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun reload() {
        scope.launch {
            items = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "list"))
            }?.optJSONArray("items").toObjectList()
            trashItems = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "trash"))
            }?.optJSONArray("items").toObjectList()
            pluginsState = repo.runAuthed { b, tok ->
                repo.api.post(b, "plugins", tok, JSONObject().put("action", "list"))
            }?.optJSONArray("plugins").toObjectList()
        }
    }
    LaunchedEffect(kind) { reload() }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } } ?: return@launch
            val b64 = Base64.getEncoder().encodeToString(bytes)
            repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "unpack").put("data", b64)) }
            reload()
        }
    }

    AdminScaffold(
        title = "${t(744)} & ${t(960)}",
        showBackButton = showBackButton,
        onBack = onBack,
        onRefresh = ::reload,
        onAdd = { githubUrl = ""; showImport = true },
    ) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = kind == "skills", onClick = { kind = "skills" }, label = { Text(t(744)) })
            FilterChip(selected = kind == "plugins", onClick = { kind = "plugins" }, label = { Text(t(960)) })
            OutlinedButton(onClick = { showTrash = true }) { Text("${t(2048)} (${trashItems.size})") }
            OutlinedButton(onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) }) { Text("ZIP") }
        }
        SectionCard(if (kind == "skills") t(744) else t(960)) {
            if (items.isEmpty()) Text(t(2028), color = extra.subtleText, style = MaterialTheme.typography.bodySmall)
            items.forEach { itObj ->
                val id = itObj.optString("id", itObj.optString("name"))
                val label = itObj.optString("name", id)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).clickable {
                        scope.launch {
                            val opened = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id)) }
                            val files = opened?.optJSONArray("files").toObjectList()
                            if (files.isNotEmpty()) {
                                selectedFileIdx = 0
                                fileDraft = files[0].optString("data")
                                editPackage = Triple(id, opened?.optString("version"), files)
                            }
                        }
                    }) {
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                        Text(itObj.optString("version", ""), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            val exp = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "export").put("id", id)) }
                            val b64 = exp?.optString("data").orEmpty()
                            if (b64.isNotBlank()) {
                                val file = File(context.cacheDir, "${label.replace(Regex("[^A-Za-z0-9._-]"), "_")}.zip")
                                withContext(Dispatchers.IO) { file.writeBytes(Base64.getDecoder().decode(b64)) }
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                runCatching { context.startActivity(Intent(Intent.ACTION_SEND).apply { type = "application/zip"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }) }
                            }
                        }
                    }) { Text(t(2047)) }
                    IconButton(onClick = { deleteTarget = id to label }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Delete, t(29), tint = extra.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        if (pluginsState.isNotEmpty()) {
            SectionCard(t(960)) {
                pluginsState.forEachIndexed { idx, p ->
                    val id = p.optString("id")
                    val enabled = p.optBoolean("enabled", true)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(p.optString("name", id), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (idx > 0) IconButton(onClick = {
                            val ids = pluginsState.map { it.optString("id") }.toMutableList()
                            ids.removeAt(idx); ids.add(idx - 1, id)
                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                        }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.ArrowUpward, t(257), modifier = Modifier.size(15.dp)) }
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
            title = { Text(t(2046)) },
            text = { OutlinedTextField(value = githubUrl, onValueChange = { githubUrl = it }, placeholder = { Text("https://github.com/owner/repo") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = githubUrl.isNotBlank(), onClick = {
                    showImport = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "github").put("url", githubUrl.trim())) }
                        reload()
                    }
                }) { Text(t(2046)) }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text(t(12)) } },
        )
    }

    if (showTrash) {
        AlertDialog(
            onDismissRequest = { showTrash = false },
            title = { Text(t(2048)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (trashItems.isEmpty()) Text(t(2028), color = extra.subtleText)
                    trashItems.forEach { tr ->
                        val tid = tr.optString("id", tr.optString("name"))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr.optString("name", tid), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "restore").put("id", tid)) }; reload() } }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.RestoreFromTrash, t(2042), modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "purge").put("id", tid)) }; reload() } }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Delete, t(2049), tint = extra.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTrash = false }) { Text(t(27)) } },
        )
    }

    editPackage?.let { (id, version, files) ->
        AlertDialog(
            onDismissRequest = { editPackage = null },
            title = { Text(id) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        files.forEachIndexed { idx, f ->
                            FilterChip(selected = selectedFileIdx == idx, onClick = {
                                selectedFileIdx = idx
                                fileDraft = f.optString("data")
                            }, label = { Text(f.optString("path")) })
                        }
                    }
                    OutlinedTextField(value = fileDraft, onValueChange = { fileDraft = it }, minLines = 6, maxLines = 12, textStyle = UtaruMonoStyle, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val arr = JSONArray()
                    files.forEachIndexed { idx, f ->
                        val copy = JSONObject(f.toString())
                        if (idx == selectedFileIdx) copy.put("data", fileDraft)
                        arr.put(copy)
                    }
                    editPackage = null
                    scope.launch {
                        val body = JSONObject().put("kind", kind).put("action", "save").put("id", id).put("files", arr)
                        if (!version.isNullOrBlank()) body.put("version", version)
                        repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, body) }
                        reload()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { editPackage = null }) { Text(t(12)) } },
        )
    }

    deleteTarget?.let { (id, label) ->
        ConfirmActionDialog(t(29), label, t(29), t(12), onConfirm = {
            scope.launch {
                val opened = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id)) }
                val body = JSONObject().put("kind", kind).put("action", "delete").put("id", id)
                opened?.optString("version")?.takeIf { it.isNotBlank() }?.let { body.put("version", it) }
                repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, body) }
                reload()
            }
        }, onDismiss = { deleteTarget = null })
    }
}
