package io.github.yrmuq.utaru.mobile.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

// Valid bot conversation memory window values in minutes (-1 = unlimited)
private val botMemoryChoices = listOf(0, 15, 30, 60, 180, 360, 720, 1440, -1)
private val botRetentionChoices = listOf("1d", "7d", "30d", "90d", "forever")

@Composable
fun BotChatWorkspace(
    botId: String,
    state: AppUiState,
    repo: UtaruRepository,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val chatTypo = LocalUtaruChatTypography.current
    val scope = rememberCoroutineScope()

    val summary = state.state.bots.firstOrNull { it.id == botId }
    var readData by remember(botId) { mutableStateOf<JSONObject?>(null) }
    var selectedTaskId by remember(botId) { mutableStateOf<String?>(null) }
    var composerText by remember(botId, selectedTaskId) { mutableStateOf("") }

    var showSettings by remember { mutableStateOf(false) }
    var settingsPayload by remember { mutableStateOf<JSONObject?>(null) }
    var showTaskEditor by remember { mutableStateOf<Pair<Boolean, JSONObject?>?>(null) } // (isNew, existingTask)
    var showLogs by remember { mutableStateOf<List<JSONObject>?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun reloadBot(taskId: String? = selectedTaskId) {
        scope.launch {
            val body = JSONObject().put("action", "read").put("id", botId)
            if (!taskId.isNullOrBlank()) body.put("taskId", taskId)
            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
            if (res != null) {
                readData = res
                val sel = res.optString("selected").takeIf { it.isNotBlank() }
                if (sel != null) selectedTaskId = sel
            }
        }
    }

    LaunchedEffect(botId) { reloadBot(null) }

    val botObj = readData?.optJSONObject("bot")
    val tabs = remember(readData) { readData?.optJSONArray("tabs").toObjectList() }
    val activeTab = tabs.firstOrNull { it.optString("id") == selectedTaskId } ?: tabs.firstOrNull()
    val messages = remember(readData) { readData?.optJSONArray("messages").toObjectList() }
    val requests = remember(readData) { readData?.optJSONArray("requests").toObjectList() }
    val jobs = remember(readData) { readData?.optJSONArray("jobs").toObjectList() }
    val isPaused = botObj?.optBoolean("paused") ?: summary?.paused ?: false
    val botTitle = botObj?.optString("name")?.ifBlank { summary?.title } ?: summary?.title ?: t(1175)
    val botAvatar = botObj?.optInt("avatar", summary?.avatar ?: 0) ?: summary?.avatar ?: 0

    UtaruBackgroundBox(modifier = modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Bot header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.header)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UtaruBotAvatar(botAvatar, size = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(botTitle, style = MaterialTheme.typography.titleSmall, color = p.headerInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (isPaused) Text(t(906), style = MaterialTheme.typography.labelSmall, color = p.warning)
                }
                UtaruIconBtn(onClick = {
                    scope.launch {
                        // Contract: { action: "pause", id } toggles pause (no extra "paused" key!)
                        repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "pause").put("id", botId)) }
                        repo.refreshState()
                        reloadBot()
                    }
                }) {
                    Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (isPaused) t(812) else t(811), tint = p.headerInk.fg, modifier = Modifier.size(17.dp))
                }
                UtaruIconBtn(onClick = {
                    scope.launch {
                        settingsPayload = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "settings").put("id", botId)) }
                        if (settingsPayload != null) showSettings = true
                    }
                }) { Icon(Icons.Rounded.Settings, t(805), tint = p.headerInk.fg, modifier = Modifier.size(17.dp)) }
                UtaruIconBtn(onClick = { reloadBot() }) {
                    Icon(Icons.Rounded.Refresh, t(1247), tint = p.headerInk.fg, modifier = Modifier.size(16.dp))
                }
                UtaruIconBtn(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.Delete, t(810), tint = p.error, modifier = Modifier.size(16.dp))
                }
                UtaruIconBtn(onClick = onClose) {
                    Icon(Icons.Rounded.Close, t(918), tint = p.headerInk.fg, modifier = Modifier.size(16.dp))
                }
            }
            UtaruDivider()

            // Horizontal task tabs bar (.bot-task-tabs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.header.copy(alpha = 0.65f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                tabs.forEach { tab ->
                    val tid = tab.optString("id")
                    val sel = tid == activeTab?.optString("id")
                    UtaruActionButton(
                        onClick = { selectedTaskId = tid; reloadBot(tid) },
                        selected = sel,
                        padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(tab.optString("name", tid), style = MaterialTheme.typography.labelMedium)
                        if (tab.optBoolean("suspended")) UtaruStatusDot(p.error, size = 6.dp)
                    }
                }
                UtaruActionButton(
                    onClick = { showTaskEditor = true to null },
                    padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Rounded.Add, t(860), modifier = Modifier.size(14.dp))
                    Text(t(860), style = MaterialTheme.typography.labelMedium)
                }
            }
            UtaruDivider()

            // Active task controls bar
            if (activeTab != null) {
                val tid = activeTab.optString("id")
                val suspended = activeTab.optBoolean("suspended")
                if (suspended) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(p.warning.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(t(1143), style = MaterialTheme.typography.bodySmall, color = p.warning, modifier = Modifier.weight(1f))
                        UtaruActionButton(accent = true, onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "resumeTask").put("id", botId).put("taskId", tid)) }
                                reloadBot(tid)
                            }
                        }) { Text(t(812), style = MaterialTheme.typography.labelMedium) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UtaruActionButton(onClick = { showTaskEditor = false to activeTab }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(13.dp))
                        Text(t(861), style = MaterialTheme.typography.labelSmall)
                    }
                    UtaruActionButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "check").put("id", botId).put("taskId", tid)) }
                            reloadBot(tid)
                        }
                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(922), style = MaterialTheme.typography.labelSmall) }
                    UtaruActionButton(onClick = {
                        scope.launch {
                            // Server returns JSONArray for bots/log!
                            val arr = repo.runAuthed { b, tok -> repo.api.postArray(b, "bots", tok, JSONObject().put("action", "log").put("id", botId).put("taskId", tid)) }
                            showLogs = arr.toObjectList()
                        }
                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(895), style = MaterialTheme.typography.labelSmall) }
                    UtaruActionButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "clear").put("id", botId).put("taskId", tid)) }
                            reloadBot(tid)
                        }
                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(809), style = MaterialTheme.typography.labelSmall) }
                    UtaruActionButton(danger = true, onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "removeTask").put("id", botId).put("taskId", tid)) }
                            selectedTaskId = null
                            reloadBot(null)
                        }
                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(908), style = MaterialTheme.typography.labelSmall) }
                }
            }

            // Bot transcript feed
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (activeTab == null) {
                    item { Text(t(1144), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted) }
                } else if (messages.isEmpty() && jobs.isEmpty()) {
                    item { Text(t(939), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted) }
                }

                // Inline Vault permission approval cards (action: "permission")
                items(requests, key = { it.optString("id") }) { req ->
                    val reqId = req.optString("id")
                    Column(
                        modifier = Modifier
                            .widthIn(max = 830.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.vaultApproval)
                            .border(1.dp, p.vaultBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(req.optString("title", t(850)), style = MaterialTheme.typography.titleSmall, color = p.vaultApprovalInk.fg)
                        val desc = req.optString("detail", req.optString("text"))
                        if (desc.isNotBlank()) Text(desc, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.vaultApprovalInk.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UtaruActionButton(accent = true, onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "permission").put("id", botId).put("requestId", reqId).put("decision", "once")) }
                                    reloadBot()
                                }
                            }) { Text(t(916), style = MaterialTheme.typography.bodySmall) }
                            UtaruActionButton(onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "permission").put("id", botId).put("requestId", reqId).put("decision", "always")) }
                                    reloadBot()
                                }
                            }) { Text(t(917), style = MaterialTheme.typography.bodySmall) }
                            UtaruActionButton(danger = true, onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "permission").put("id", botId).put("requestId", reqId).put("decision", "deny")) }
                                    reloadBot()
                                }
                            }) { Text(t(915), style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }

                // Messages
                items(messages, key = { it.optString("id", it.toString().hashCode().toString()) }) { m ->
                    val role = m.optString("role")
                    val text = m.optString("text", m.optString("content"))
                    val isUser = role == "user"
                    Box(modifier = Modifier.widthIn(max = 830.dp).fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isUser) p.accent else p.agentMessage,
                            border = if (!isUser && p.agentBordered) BorderStroke(1.dp, p.border) else null,
                            modifier = Modifier
                                .align(if (isUser) Alignment.CenterEnd else Alignment.CenterStart)
                                .widthIn(max = 640.dp),
                        ) {
                            Box(modifier = Modifier.padding(11.dp)) {
                                MarkdownContent(
                                    markdown = text,
                                    textColor = if (isUser) p.accentInk.fg else p.agentInk.fg,
                                    baseStyle = chatTypo.body,
                                    copiedLabel = t(43),
                                )
                            }
                        }
                    }
                }

                // Active/recent jobs queue
                if (jobs.isNotEmpty()) {
                    items(jobs.take(10), key = { "job_${it.optString("id")}" }) { job ->
                        val jid = job.optString("id")
                        val jStat = job.optString("status")
                        Row(
                            modifier = Modifier
                                .widthIn(max = 830.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(p.windows)
                                .border(1.dp, p.border, RoundedCornerShape(7.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UtaruStatusDot(
                                when (jStat) {
                                    "running" -> p.link
                                    "completed" -> p.success
                                    "failed" -> p.error
                                    else -> p.warning
                                },
                                size = 8.dp,
                            )
                            Text(job.optString("message", jid), style = MaterialTheme.typography.bodySmall, color = p.windowInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(jStat, style = MaterialTheme.typography.labelSmall, color = p.windowInk.muted)
                            if (jStat in setOf("running", "queued", "waiting")) {
                                UtaruActionButton(danger = true, onClick = {
                                    scope.launch {
                                        repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "cancel").put("id", botId).put("jobId", jid)) }
                                        reloadBot()
                                    }
                                }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(814), style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }

            // Bottom rounded bot composer (sends { action: "send", id, taskId, message }!)
            if (activeTab != null) {
                val tid = activeTab.optString("id")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(p.input)
                        .border(1.dp, p.border, RoundedCornerShape(22.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UtaruInputField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        placeholder = t(912),
                        singleLine = false,
                        maxLines = 4,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (composerText.isNotBlank()) p.accent else p.accent.copy(alpha = 0.45f))
                            .clickable(enabled = composerText.isNotBlank()) {
                                val msg = composerText.trim()
                                composerText = ""
                                scope.launch {
                                    repo.runAuthed { b, tok ->
                                        repo.api.post(b, "bots", tok, JSONObject().put("action", "send").put("id", botId).put("taskId", tid).put("message", msg))
                                    }
                                    reloadBot(tid)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, t(913), tint = p.accentInk.fg, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }

    if (showSettings && settingsPayload != null) {
        BotSettingsDialog(
            botId = botId,
            initial = settingsPayload!!,
            state = state,
            repo = repo,
            onDismiss = { showSettings = false },
            onSaved = { _ -> showSettings = false; scope.launch { repo.refreshState() }; reloadBot() },
        )
    }

    showTaskEditor?.let { (_, existingTask) ->
        BotTaskEditorDialog(
            botId = botId,
            existing = existingTask,
            state = state,
            repo = repo,
            onDismiss = { showTaskEditor = null },
            onSaved = { showTaskEditor = null; reloadBot() },
        )
    }

    showLogs?.let { entries ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { showLogs = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(895), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (entries.isEmpty()) Text(t(936), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    entries.takeLast(40).forEach { e ->
                        Text(
                            "${e.optString("status")} · ${e.optString("message", e.optString("detail"))}",
                            style = UtaruMonoStyle.copy(fontSize = 11.sp),
                            color = winInk.fg,
                        )
                    }
                }
            },
            confirmButton = { UtaruActionButton(onClick = { showLogs = null }) { Text(t(918), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    if (showDeleteConfirm) {
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(810), style = MaterialTheme.typography.titleSmall) },
            text = { Text(t(859), style = MaterialTheme.typography.bodySmall, color = winInk.muted) },
            confirmButton = {
                UtaruActionButton(danger = true, onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "delete").put("id", botId)) }
                        repo.refreshState()
                        onClose()
                    }
                }) { Text(t(29), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showDeleteConfirm = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }
}

@Composable
fun BotSettingsDialog(
    botId: String?, // null = create new bot
    initial: JSONObject,
    state: AppUiState,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onSaved: (String?) -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    val cfg = initial.optJSONObject("config") ?: initial
    var tab by remember { mutableStateOf("general") }
    var name by remember { mutableStateOf(cfg.optString("name")) }
    var alias by remember { mutableStateOf(cfg.optString("alias")) }
    var avatar by remember { mutableIntStateOf(cfg.optInt("avatar", 0)) }
    var instructions by remember { mutableStateOf(cfg.optString("instructions")) }
    var memory by remember { mutableIntStateOf(cfg.optInt("memory", 60).takeIf { it in botMemoryChoices } ?: 60) }
    var retention by remember { mutableStateOf(cfg.optString("retention", "30d")) }
    var policy by remember { mutableStateOf(cfg.optString("policy", "wait")) }
    var codexModel by remember { mutableStateOf(cfg.optString("codex")) }
    var codexEffort by remember { mutableStateOf(cfg.optString("codexEffort")) }
    var agyModel by remember { mutableStateOf(cfg.optString("antigravity")) }
    var agyEffort by remember { mutableStateOf(cfg.optString("antigravityEffort")) }
    var weeklyMin by remember { mutableStateOf(cfg.optInt("weekly", 10).toString()) }
    var fiveMin by remember { mutableStateOf(cfg.optInt("five", 10).toString()) }
    val accounts = remember { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("accounts").toStringList()) } }
    val skills = remember { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("skills").toStringList()) } }
    val grants = remember { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("grants").toStringList()) } }
    val alerts = remember { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("alerts").toStringList()) } }
    var writable by remember { mutableStateOf(cfg.optBoolean("writable", true)) }
    var privateFiles by remember { mutableStateOf(cfg.optBoolean("privateFiles", false)) }
    var webSearch by remember { mutableStateOf(cfg.optBoolean("webSearch", true)) }
    var saving by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 640.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(if (botId == null) t(804) else t(805), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    UtaruIconBtn(onClick = onDismiss) { Icon(Icons.Rounded.Close, t(918), tint = winInk.fg, modifier = Modifier.size(16.dp)) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    listOf(
                        "general" to t(816),
                        "models" to t(817),
                        "accounts" to t(818),
                        "permissions" to t(820),
                        "alerts" to t(821),
                    ).forEach { (id, label) ->
                        UtaruActionButton(onClick = { tab = id }, selected = tab == id) { Text(label, style = MaterialTheme.typography.labelMedium) }
                    }
                }
                UtaruDivider()

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (tab) {
                        "general" -> {
                            Text(t(823), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = name, onValueChange = { name = it }, placeholder = "Bot")
                            Text(t(824), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = alias, onValueChange = { alias = it }, placeholder = "bot-id")
                            Text(t(919), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            BuiltInBotAvatars.chunked(5).forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { idx ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (avatar == idx) p.selected else p.buttons)
                                                .border(1.dp, if (avatar == idx) p.link else p.border, RoundedCornerShape(6.dp))
                                                .clickable { avatar = idx }
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) { UtaruBotAvatar(idx, size = 34.dp) }
                                    }
                                }
                            }
                            Text(t(825), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = instructions, onValueChange = { instructions = it }, singleLine = false, minLines = 3, maxLines = 6)

                            Text(t(826), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                botMemoryChoices.forEach { m ->
                                    val label = when (m) {
                                        0 -> t(833)
                                        -1 -> t(834)
                                        else -> if (m >= 60) t(836, "count" to m / 60) else t(835, "count" to m)
                                    }
                                    UtaruActionButton(onClick = { memory = m }, selected = memory == m) { Text(label, style = MaterialTheme.typography.labelSmall) }
                                }
                            }

                            Text(t(827), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                botRetentionChoices.forEach { r ->
                                    UtaruActionButton(onClick = { retention = r }, selected = retention == r) { Text(r, style = MaterialTheme.typography.labelSmall) }
                                }
                            }

                            Text(t(829), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf("wait" to t(830), "parallel" to t(831), "worktree" to t(832)).forEach { (id, label) ->
                                    UtaruActionButton(onClick = { policy = id }, selected = policy == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }

                        "models" -> {
                            Text("Codex · ${t(839)}", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = codexModel, onValueChange = { codexModel = it }, placeholder = t(1163))
                            Text("Codex · ${t(1132)}", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = codexEffort, onValueChange = { codexEffort = it }, placeholder = "high")
                            Text("Antigravity · ${t(839)}", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = agyModel, onValueChange = { agyModel = it }, placeholder = t(1163))
                            Text("Antigravity · ${t(1132)}", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = agyEffort, onValueChange = { agyEffort = it }, placeholder = "high")
                        }

                        "accounts" -> {
                            Text(t(843), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                            state.state.profiles.forEach { prof ->
                                val picked = prof.id in accounts
                                UtaruSwitchRow(
                                    label = prof.label,
                                    checked = picked,
                                    onCheckedChange = {
                                        if (it) {
                                            if (prof.id !in accounts) accounts.add(prof.id)
                                        } else {
                                            accounts.remove(prof.id)
                                        }
                                    },
                                )
                            }
                            Text(t(841), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = weeklyMin, onValueChange = { weeklyMin = it.filter(Char::isDigit) })
                            Text(t(842), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            UtaruInputField(value = fiveMin, onValueChange = { fiveMin = it.filter(Char::isDigit) })
                        }

                        "permissions" -> {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t(951), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                                Switch(checked = writable, onCheckedChange = { writable = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t(1303), style = MaterialTheme.typography.bodySmall, color = winInk.fg, modifier = Modifier.weight(1f))
                                Switch(checked = privateFiles, onCheckedChange = { privateFiles = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t(1410), style = MaterialTheme.typography.bodySmall, color = winInk.fg, modifier = Modifier.weight(1f))
                                Switch(checked = webSearch, onCheckedChange = { webSearch = it })
                            }
                        }

                        "alerts" -> {
                            listOf("completed" to t(848), "failed" to t(849), "approval" to t(850), "quota" to t(851)).forEach { (id, label) ->
                                val on = id in alerts
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                                    Switch(checked = on, onCheckedChange = { if (it) { if (id !in alerts) alerts.add(id) } else alerts.remove(id) })
                                }
                            }
                        }
                    }
                }

                UtaruDivider()
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    UtaruActionButton(enabled = !saving, onClick = onDismiss) { Text(t(814), style = MaterialTheme.typography.bodySmall) }
                    UtaruActionButton(
                        enabled = !saving && name.isNotBlank(),
                        accent = true,
                        onClick = {
                            saving = true
                            val nextCfg = JSONObject()
                                .put("name", name.trim())
                                .put("alias", alias.trim())
                                .put("avatar", avatar)
                                .put("instructions", instructions.trim())
                                .put("memory", memory)
                                .put("retention", retention)
                                .put("policy", policy)
                                .put("weekly", weeklyMin.toIntOrNull() ?: 10)
                                .put("five", fiveMin.toIntOrNull() ?: 10)
                                .put("accounts", JSONArray(accounts))
                                .put("skills", JSONArray(skills))
                                .put("grants", JSONArray(grants))
                                .put("alerts", JSONArray(alerts))
                                .put("writable", writable)
                                .put("privateFiles", privateFiles)
                                .put("webSearch", webSearch)
                            if (codexModel.isNotBlank()) nextCfg.put("codex", codexModel.trim())
                            if (codexEffort.isNotBlank()) nextCfg.put("codexEffort", codexEffort.trim())
                            if (agyModel.isNotBlank()) nextCfg.put("antigravity", agyModel.trim())
                            if (agyEffort.isNotBlank()) nextCfg.put("antigravityEffort", agyEffort.trim())

                            scope.launch {
                                val body = JSONObject()
                                    .put("action", if (botId == null) "create" else "save")
                                    .put("config", nextCfg)
                                if (botId != null) body.put("id", botId)
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
                                saving = false
                                if (res != null) onSaved(res.optString("id").takeIf { it.isNotBlank() } ?: botId)
                            }
                        },
                    ) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun BotTaskEditorDialog(
    botId: String,
    existing: JSONObject?,
    state: AppUiState,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val taskId = existing?.optString("id")?.takeIf { it.isNotBlank() }
    var name by remember { mutableStateOf(existing?.optString("name").orEmpty()) }
    var project by remember { mutableStateOf(existing?.optString("project").orEmpty().ifBlank { state.state.projects.firstOrNull()?.name.orEmpty() }) }
    var enabled by remember { mutableStateOf(existing?.optBoolean("enabled", true) ?: true) }
    var webhook by remember { mutableStateOf(existing?.optBoolean("webhook", false) ?: false) }
    var trigger by remember { mutableStateOf(existing?.optString("trigger", "webhook").orEmpty().ifBlank { "webhook" }) }
    var every by remember { mutableStateOf(existing?.optInt("every", 60)?.toString() ?: "60") }
    var time by remember { mutableStateOf(existing?.optString("time", "09:00").orEmpty().ifBlank { "09:00" }) }
    var message by remember { mutableStateOf(existing?.optString("message").orEmpty()) }
    var webhookToken by remember { mutableStateOf(existing?.optString("token").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(if (taskId == null) t(860) else t(861), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t(823), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(value = name, onValueChange = { name = it }, placeholder = t(929))

                Text(t(856), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    state.state.projects.forEach { proj ->
                        UtaruActionButton(onClick = { project = proj.name }, selected = project == proj.name) {
                            Text(proj.name, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t(907), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t(852), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    Switch(checked = webhook, onCheckedChange = { webhook = it })
                }

                Text(t(862), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("webhook" to t(1145), "interval" to t(863), "schedule" to t(864), "delay" to t(866)).forEach { (id, label) ->
                        UtaruActionButton(onClick = { trigger = id }, selected = trigger == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                if (trigger == "interval" || trigger == "delay") {
                    Text(t(867), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = every, onValueChange = { every = it.filter(Char::isDigit) })
                }
                if (trigger == "schedule") {
                    Text(t(870), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = time, onValueChange = { time = it }, placeholder = "09:00")
                }

                Text(t(892), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(value = message, onValueChange = { message = it }, singleLine = false, minLines = 3, maxLines = 6)

                if (taskId != null && webhookToken.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t(925), style = MaterialTheme.typography.labelSmall, color = winInk.muted, modifier = Modifier.weight(1f))
                        UtaruActionButton(onClick = { copyTextToClipboard(context, "webhook-token", webhookToken, t(854)) }) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(13.dp))
                            Text(t(853), style = MaterialTheme.typography.labelSmall)
                        }
                        UtaruActionButton(onClick = {
                            scope.launch {
                                val r = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "rotate").put("id", botId).put("taskId", taskId)) }
                                r?.optString("token")?.takeIf { it.isNotBlank() }?.let { webhookToken = it }
                            }
                        }) { Text(t(855), style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        },
        confirmButton = {
            UtaruActionButton(enabled = name.isNotBlank() && project.isNotBlank(), accent = true, onClick = {
                val taskObj = JSONObject()
                    .put("name", name.trim())
                    .put("project", project)
                    .put("enabled", enabled)
                    .put("webhook", webhook)
                    .put("trigger", trigger)
                    .put("message", message.trim())
                if (trigger == "interval" || trigger == "delay") taskObj.put("every", every.toIntOrNull() ?: 60)
                if (trigger == "schedule") taskObj.put("time", time.trim())
                scope.launch {
                    val body = JSONObject().put("action", "task").put("id", botId).put("task", taskObj)
                    if (taskId != null) body.put("taskId", taskId)
                    val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
                    if (res != null) onSaved()
                }
            }) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
        },
        dismissButton = { UtaruActionButton(onClick = onDismiss) { Text(t(814), style = MaterialTheme.typography.bodySmall) } },
    )
}
