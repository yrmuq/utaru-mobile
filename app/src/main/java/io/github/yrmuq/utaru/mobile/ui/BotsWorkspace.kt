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
import androidx.compose.foundation.layout.height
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
import io.github.yrmuq.utaru.mobile.data.SelectOption
import io.github.yrmuq.utaru.mobile.data.UtaruException
import io.github.yrmuq.utaru.mobile.data.normalizeBotAvatar
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

// Valid bot conversation memory window values in minutes (-1 = unlimited)
private val botMemoryChoices = listOf(0, 15, 30, 60, 180, 360, 720, 1440, -1)
private val botRetentionChoices = listOf("1d", "7d", "1m", "3m", "6m", "12m", "forever")
private val botTtlChoices = listOf(0, 1, 6, 24, 72, 168)
private val defaultBotAlerts = listOf("completed", "failed", "approval", "quota")
private val agyVariantSuffixRegex = Regex("-(low|medium|high|xhigh|max)$")

private data class BotModelOption(
    val id: String,
    val label: String,
    val efforts: List<String>,
)

private data class BotModelCatalogState(
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val hasAccounts: Boolean = false,
    val models: List<BotModelOption> = emptyList(),
    val failedAccounts: List<String> = emptyList(),
)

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
    var confirmClearTaskId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteTask by remember { mutableStateOf<Pair<String, String>?>(null) } // (taskId, taskName)

    fun reloadBot(taskId: String? = selectedTaskId) {
        scope.launch {
            val body = JSONObject().put("action", "read").put("id", botId)
            if (!taskId.isNullOrBlank()) body.put("taskId", taskId)
            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
            if (res != null) {
                readData = res
                val sel = res.optJSONObject("selected")?.optString("id")?.takeIf { it.isNotBlank() }
                    ?: res.optString("selected").takeIf { it.isNotBlank() && !it.startsWith("{") }
                if (sel != null) selectedTaskId = sel
            }
        }
    }

    LaunchedEffect(botId) { reloadBot(null) }

    LaunchedEffect(botId, selectedTaskId) {
        while (true) {
            delay(3000)
            val body = JSONObject().put("action", "read").put("id", botId)
            val tid = selectedTaskId
            if (!tid.isNullOrBlank()) body.put("taskId", tid)
            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
            if (res != null) {
                readData = res
                val sel = res.optJSONObject("selected")?.optString("id")?.takeIf { it.isNotBlank() }
                    ?: res.optString("selected").takeIf { it.isNotBlank() && !it.startsWith("{") }
                if (sel != null && selectedTaskId.isNullOrBlank()) selectedTaskId = sel
            }
        }
    }

    val botObj = readData?.optJSONObject("bot")
    val tabs = remember(readData) { readData?.optJSONArray("tabs").toObjectList() }
    val activeTab = tabs.firstOrNull { it.optString("id") == selectedTaskId } ?: tabs.firstOrNull()
    val requests = remember(readData) { readData?.optJSONArray("requests").toObjectList() }
    val jobs = remember(readData) { readData?.optJSONArray("jobs").toObjectList() }
    val isPaused = botObj?.optBoolean("paused") ?: summary?.paused ?: false
    val botTitle = botObj?.optString("name")?.ifBlank { summary?.title } ?: summary?.title ?: t(1175)
    val botAvatar = normalizeBotAvatar(botObj?.opt("avatar") ?: summary?.avatar)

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
                UtaruIconBtn(danger = true, onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.Delete, t(810), modifier = Modifier.size(16.dp))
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
                    UtaruActionButton(
                        onClick = {
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "settings").put("id", botId)) }
                                val fullTask = res?.optJSONArray("tasks")?.toObjectList()?.firstOrNull { it.optString("id") == tid }
                                showTaskEditor = false to (fullTask ?: activeTab)
                            }
                        },
                        padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                    ) {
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
                    UtaruActionButton(
                        danger = true,
                        onClick = { confirmClearTaskId = tid },
                        padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                    ) { Text(t(809), style = MaterialTheme.typography.labelSmall) }
                    UtaruActionButton(
                        danger = true,
                        onClick = { confirmDeleteTask = tid to activeTab.optString("name", tid) },
                        padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                    ) { Text(t(908), style = MaterialTheme.typography.labelSmall) }
                }
            }

            // Bot transcript feed
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (activeTab == null) {
                    item { Text(t(1144), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted) }
                } else if (jobs.isEmpty() && requests.isEmpty()) {
                    item { Text(t(939), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted) }
                }

                // Bot conversation jobs (each job carries user/trigger prompt + bot response or error)
                items(jobs, key = { "job_${it.optString("id")}" }) { job ->
                    val jid = job.optString("id")
                    val jStat = job.optString("status")
                    val promptText = job.optString("message").trim()
                    val responseText = job.optString("response").trim()
                    val errorText = job.optString("error").trim()
                    val isPending = jStat in setOf("queued", "waiting")
                    val isActiveJob = jStat == "running" || isPending

                    Column(
                        modifier = Modifier.widthIn(max = 830.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (promptText.isNotBlank()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.accent,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .widthIn(max = 640.dp),
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        MarkdownContent(
                                            markdown = promptText,
                                            textColor = p.accentInk.fg,
                                            baseStyle = chatTypo.body,
                                            copiedLabel = t(43),
                                        )
                                    }
                                }
                            }
                        }

                        if (responseText.isNotBlank()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.agentMessage,
                                    border = if (p.agentBordered) BorderStroke(1.dp, p.border) else null,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .widthIn(max = 640.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            UtaruBotAvatar(botAvatar, size = 18.dp)
                                            Text(botTitle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = p.agentInk.muted)
                                        }
                                        MarkdownContent(
                                            markdown = responseText,
                                            textColor = p.agentInk.fg,
                                            baseStyle = chatTypo.body,
                                            copiedLabel = t(43),
                                        )
                                    }
                                }
                            }
                        }

                        if (errorText.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.error.copy(alpha = 0.12f))
                                    .border(1.dp, p.error.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                UtaruStatusDot(p.error, size = 8.dp)
                                Text(errorText, style = MaterialTheme.typography.bodySmall, color = p.error, modifier = Modifier.weight(1f))
                            }
                        }

                        if (isActiveJob || (responseText.isBlank() && errorText.isBlank())) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.windows)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                UtaruStatusDot(
                                    when (jStat) {
                                        "running" -> p.link
                                        "completed" -> p.success
                                        "failed", "cancelled" -> p.error
                                        else -> p.warning
                                    },
                                    size = 8.dp,
                                )
                                Text(jStat, style = MaterialTheme.typography.labelSmall, color = p.windowInk.muted, modifier = Modifier.weight(1f))
                                if (isPending) {
                                    UtaruActionButton(
                                        danger = true,
                                        onClick = {
                                            scope.launch {
                                                repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "cancel").put("id", botId).put("jobId", jid)) }
                                                reloadBot()
                                            }
                                        },
                                        padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    ) { Text(t(814), style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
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

    confirmClearTaskId?.let { tid ->
        UtaruConfirmDialog(
            title = t(809),
            message = t(858),
            confirmLabel = t(809),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmClearTaskId = null
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "clear").put("id", botId).put("taskId", tid)) }
                    reloadBot(tid)
                }
            },
            onDismiss = { confirmClearTaskId = null },
        )
    }

    confirmDeleteTask?.let { (tid, taskName) ->
        UtaruConfirmDialog(
            title = t(908),
            message = if (t.code == "ru") "Удалить задачу «$taskName»?" else "Delete task \"$taskName\"?",
            confirmLabel = t(908),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmDeleteTask = null
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "removeTask").put("id", botId).put("taskId", tid)) }
                    selectedTaskId = null
                    reloadBot(null)
                }
            },
            onDismiss = { confirmDeleteTask = null },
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

    val cfg = remember(botId, initial) {
        initial.optJSONObject("bot") ?: initial.optJSONObject("config") ?: initial
    }
    var tab by remember(botId, initial) { mutableStateOf("general") }
    var name by remember(botId, initial) { mutableStateOf(cfg.optString("name")) }
    var alias by remember(botId, initial) { mutableStateOf(cfg.optString("alias")) }
    var avatar by remember(botId, initial) { mutableStateOf(normalizeBotAvatar(cfg.opt("avatar"))) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    val isRu = t.code == "ru"
    var instructions by remember(botId, initial) { mutableStateOf(cfg.optString("instructions")) }
    var memory by remember(botId, initial) { mutableIntStateOf(cfg.optInt("memory", 60).takeIf { it in botMemoryChoices } ?: 60) }
    var retention by remember(botId, initial) {
        mutableStateOf(cfg.optString("retention", "6m").takeIf { it in botRetentionChoices } ?: "6m")
    }
    var ttl by remember(botId, initial) { mutableIntStateOf(cfg.optInt("ttl", 0).takeIf { it in botTtlChoices } ?: 0) }
    var policy by remember(botId, initial) {
        mutableStateOf(cfg.optString("policy", "wait").takeIf { it in listOf("wait", "parallel", "worktree") } ?: "wait")
    }
    var codexModel by remember(botId, initial) { mutableStateOf(cfg.optString("codex")) }
    var codexEffort by remember(botId, initial) { mutableStateOf(cfg.optString("codexEffort")) }
    val (initialAgyModel, initialAgyEffort) = remember(botId, initial) {
        val rawModel = cfg.optString("antigravity")
        val rawEffort = cfg.optString("antigravityEffort")
        val variant = agyVariantSuffixRegex.find(rawModel)
        if (variant != null) {
            rawModel.substring(0, variant.range.first) to rawEffort.ifBlank { variant.groupValues[1] }
        } else {
            rawModel to rawEffort
        }
    }
    var agyModel by remember(botId, initial) { mutableStateOf(initialAgyModel) }
    var agyEffort by remember(botId, initial) { mutableStateOf(initialAgyEffort) }
    var weeklyMin by remember(botId, initial) { mutableStateOf(cfg.optInt("weekly", 5).toString()) }
    var fiveMin by remember(botId, initial) { mutableStateOf(cfg.optInt("five", 15).toString()) }
    val accounts = remember(botId, initial) { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("accounts").toStringList()) } }
    val skills = remember(botId, initial) { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("skills").toStringList()) } }
    val existingPlugins = remember(botId, initial) { cfg.optJSONObject("plugins") }
    val grants = remember(botId, initial) { mutableStateListOf<String>().apply { addAll(cfg.optJSONArray("grants").toStringList()) } }
    val alerts = remember(botId, initial) {
        mutableStateListOf<String>().apply {
            val savedAlerts = cfg.optJSONArray("alerts")
            addAll(if (savedAlerts != null) savedAlerts.toStringList() else defaultBotAlerts)
        }
    }
    var writable by remember(botId, initial) { mutableStateOf(cfg.optBoolean("writable", true)) }
    var privateFiles by remember(botId, initial) { mutableStateOf(cfg.optBoolean("privateFiles", false)) }
    var webSearch by remember(botId, initial) { mutableStateOf(cfg.optBoolean("webSearch", true)) }
    var saving by remember { mutableStateOf(false) }

    var codexCatalog by remember(botId, initial) { mutableStateOf(BotModelCatalogState()) }
    var agyCatalog by remember(botId, initial) { mutableStateOf(BotModelCatalogState()) }

    fun loadProviderModels(provider: String) {
        val matchingProfiles = state.state.profiles.filter { it.provider == provider && !it.deleting }
        val setCatalog: (BotModelCatalogState) -> Unit = { next ->
            if (provider == "codex") codexCatalog = next else agyCatalog = next
        }
        setCatalog(
            (if (provider == "codex") codexCatalog else agyCatalog).copy(
                loading = true,
                hasAccounts = matchingProfiles.isNotEmpty(),
            ),
        )
        scope.launch {
            val merged = LinkedHashMap<String, BotModelOption>()
            val failed = mutableListOf<String>()
            for (prof in matchingProfiles) {
                val res = repo.runAuthed { b, tok ->
                    try {
                        Result.success(repo.api.postArray(b, "bots", tok, JSONObject().put("action", "models").put("profile", prof.id)))
                    } catch (e: UtaruException) {
                        if (e.status == 401 && e.code == "UTR-006") throw e
                        Result.failure(e)
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }
                val arr = res?.getOrNull()
                if (arr == null) {
                    val errCode = (res?.exceptionOrNull() as? UtaruException)?.code ?: "UTR-117"
                    failed.add("${prof.label} ($errCode)")
                    continue
                }
                for (item in arr.toObjectList()) {
                    val id = item.optString("id").trim()
                    if (id.isEmpty()) continue
                    val label = item.optString("label").ifBlank { id }
                    val efforts = item.optJSONArray("efforts").toStringList()
                    val prev = merged[id]
                    val combinedEfforts = ((prev?.efforts.orEmpty()) + efforts).distinct()
                    merged[id] = BotModelOption(id = id, label = label, efforts = combinedEfforts)
                }
            }
            val sortedIds = ModelLabelFormatter.sortModels(
                merged.values.map { SelectOption(it.id, it.label) },
            ).map { it.id }
            val sortedModels = sortedIds.mapNotNull { merged[it] }
            setCatalog(
                BotModelCatalogState(
                    loading = false,
                    loaded = true,
                    hasAccounts = matchingProfiles.isNotEmpty(),
                    models = sortedModels,
                    failedAccounts = failed,
                ),
            )
        }
    }

    LaunchedEffect(tab) {
        if (tab == "models") {
            if (!codexCatalog.loaded && !codexCatalog.loading) loadProviderModels("codex")
            if (!agyCatalog.loaded && !agyCatalog.loading) loadProviderModels("antigravity")
        }
    }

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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    UtaruGlidingTabDock(
                        tabs = listOf(
                            "general" to t(816),
                            "models" to t(817),
                            "accounts" to t(818),
                            "permissions" to t(820),
                            "alerts" to t(821),
                        ),
                        selected = tab,
                        onSelect = { tab = it },
                    )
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(p.input)
                                        .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                        .clickable { showEmojiPicker = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    UtaruBotAvatar(avatar, size = 28.dp)
                                }
                                UtaruActionButton(
                                    onClick = { showEmojiPicker = true },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                ) {
                                    Text(
                                        if (isRu) "Выбрать эмодзи" else "Choose emoji",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                if (avatar != "🤖") {
                                    UtaruIconBtn(
                                        onClick = { avatar = "🤖" },
                                        size = 44.dp,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = t(27),
                                            tint = winInk.muted,
                                            modifier = Modifier.size(18.dp),
                                        )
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
                                    val label = when {
                                        r == "forever" -> t(834)
                                        r.endsWith("d") -> t(837, "count" to r.removeSuffix("d").toInt())
                                        r.endsWith("m") -> t(838, "count" to r.removeSuffix("m").toInt())
                                        else -> r
                                    }
                                    UtaruActionButton(onClick = { retention = r }, selected = retention == r) { Text(label, style = MaterialTheme.typography.labelSmall) }
                                }
                            }

                            Text(t(829), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf("wait" to t(830), "parallel" to t(831), "worktree" to t(832)).forEach { (id, label) ->
                                    UtaruActionButton(
                                        enabled = id != "worktree" || writable,
                                        onClick = { policy = id },
                                        selected = policy == id,
                                    ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }

                        "models" -> {
                            listOf(
                                Triple("codex", "Codex", codexCatalog),
                                Triple("antigravity", "Antigravity", agyCatalog),
                            ).forEach { (provider, title, catalog) ->
                                val currentModel = if (provider == "codex") codexModel else agyModel
                                val currentEffort = if (provider == "codex") codexEffort else agyEffort
                                val selectedItem = catalog.models.firstOrNull { it.id == currentModel }
                                val modelOptions = buildList {
                                    add("" to t(839))
                                    if (currentModel.isNotBlank() && selectedItem == null) {
                                        add(currentModel to ModelLabelFormatter.format(currentModel))
                                    }
                                    catalog.models.forEach { item ->
                                        add(item.id to ModelLabelFormatter.format(item.label.ifBlank { item.id }))
                                    }
                                }
                                val selectedModelLabel = modelOptions.firstOrNull { it.first == currentModel }?.second ?: t(839)

                                val defaultModel = currentModel.isBlank()
                                val availableEfforts = if (defaultModel) emptyList() else selectedItem?.efforts.orEmpty()
                                val sortedEfforts = ModelLabelFormatter.sortEfforts(availableEfforts.map { SelectOption(it, it) }).map { it.id }
                                val effortOptions = buildList {
                                    add("" to t(1163))
                                    if (!defaultModel && currentEffort.isNotBlank() && currentEffort !in sortedEfforts) {
                                        add(currentEffort to t.localizeEffort(currentEffort))
                                    }
                                    sortedEfforts.forEach { level ->
                                        add(level to t.localizeEffort(level))
                                    }
                                }
                                val selectedEffortValue = if (defaultModel) "" else currentEffort
                                val selectedEffortLabel = effortOptions.firstOrNull { it.first == selectedEffortValue }?.second ?: t(1163)
                                val effortEnabled = !catalog.loading && !defaultModel && (sortedEfforts.isNotEmpty() || currentEffort.isNotBlank())

                                val mismatch = catalog.loaded && currentModel.isNotBlank() && (
                                    selectedItem == null || (currentEffort.isNotBlank() && currentEffort !in selectedItem.efforts)
                                )
                                val statusText = when {
                                    catalog.loading -> t(1169)
                                    catalog.failedAccounts.isNotEmpty() -> t(1170, "accounts" to catalog.failedAccounts.joinToString(", "))
                                    catalog.loaded && catalog.models.isEmpty() -> t(1171)
                                    mismatch -> t(1172)
                                    else -> ""
                                }

                                UtaruPanelCard(
                                    backgroundColor = p.buttons.copy(alpha = 0.45f),
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(10.dp),
                                ) {
                                    Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                                    Text(t(308), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                    UtaruPillDropdown(
                                        selectedLabel = selectedModelLabel,
                                        options = modelOptions,
                                        selectedValue = currentModel,
                                        enabled = !catalog.loading,
                                        fillMaxWidth = true,
                                        onSelect = { picked ->
                                            if (provider == "codex") {
                                                codexModel = picked
                                                codexEffort = ""
                                            } else {
                                                agyModel = picked
                                                agyEffort = ""
                                            }
                                        },
                                    )
                                    Text(t(309), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                    UtaruPillDropdown(
                                        selectedLabel = selectedEffortLabel,
                                        options = effortOptions,
                                        selectedValue = selectedEffortValue,
                                        enabled = effortEnabled,
                                        fillMaxWidth = true,
                                        onSelect = { picked ->
                                            if (defaultModel) return@UtaruPillDropdown
                                            if (provider == "codex") codexEffort = picked else agyEffort = picked
                                        },
                                    )
                                    if (statusText.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                statusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (mismatch || catalog.failedAccounts.isNotEmpty()) p.warning else winInk.muted,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (!catalog.loading && catalog.hasAccounts) {
                                                UtaruActionButton(
                                                    onClick = { loadProviderModels(provider) },
                                                    padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                                ) {
                                                    Text(t(1061), style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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
                            UtaruSwitchRow(
                                label = t(951),
                                checked = writable,
                                onCheckedChange = { next ->
                                    writable = next
                                    if (!next && policy == "worktree") policy = "wait"
                                },
                            )
                            UtaruSwitchRow(label = t(1303), checked = privateFiles, onCheckedChange = { privateFiles = it })
                            UtaruSwitchRow(label = t(1410), checked = webSearch, onCheckedChange = { webSearch = it })
                        }

                        "alerts" -> {
                            listOf("completed" to t(848), "failed" to t(849), "approval" to t(850), "quota" to t(851)).forEach { (id, label) ->
                                val on = id in alerts
                                UtaruSwitchRow(
                                    label = label,
                                    checked = on,
                                    onCheckedChange = { if (it) { if (id !in alerts) alerts.add(id) } else alerts.remove(id) },
                                )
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
                                .put("ttl", ttl)
                                .put("policy", if (!writable && policy == "worktree") "wait" else policy)
                                .put("weekly", weeklyMin.toIntOrNull()?.coerceIn(0, 100) ?: 5)
                                .put("five", fiveMin.toIntOrNull()?.coerceIn(0, 100) ?: 15)
                                .put("accounts", JSONArray(accounts))
                                .put("skills", JSONArray(skills))
                                .put("grants", JSONArray(grants))
                                .put("alerts", JSONArray(alerts))
                                .put("writable", writable)
                                .put("privateFiles", privateFiles)
                                .put("webSearch", webSearch)
                                .put("codex", codexModel.trim())
                                .put("codexEffort", if (codexModel.isNotBlank()) codexEffort.trim() else "")
                                .put("antigravity", agyModel.trim())
                                .put("antigravityEffort", if (agyModel.isNotBlank()) agyEffort.trim() else "")
                            if (existingPlugins != null) nextCfg.put("plugins", existingPlugins)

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

    if (showEmojiPicker) {
        EmojiPickerDialog(
            currentEmoji = avatar,
            isRu = isRu,
            onSelect = { picked ->
                avatar = normalizeBotAvatar(picked)
                showEmojiPicker = false
            },
            onDismiss = { showEmojiPicker = false },
        )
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
    var name by remember(existing) { mutableStateOf(existing?.optString("name").orEmpty()) }
    var project by remember(existing) { mutableStateOf(existing?.optString("project").orEmpty().ifBlank { state.state.projects.firstOrNull()?.name.orEmpty() }) }
    var enabled by remember(existing) { mutableStateOf(existing?.optBoolean("enabled", true) ?: true) }
    var webhook by remember(existing) { mutableStateOf(existing?.optBoolean("webhook", false) ?: false) }
    var trigger by remember(existing) { mutableStateOf(existing?.optString("trigger", "webhook").orEmpty().ifBlank { "webhook" }) }
    var every by remember(existing) { mutableStateOf(existing?.optInt("every", 60)?.toString() ?: "60") }
    var time by remember(existing) { mutableStateOf(existing?.optString("time", "09:00").orEmpty().ifBlank { "09:00" }) }
    var message by remember(existing) { mutableStateOf(existing?.optString("message").orEmpty()) }
    var webhookToken by remember(existing) { mutableStateOf(existing?.optString("token").orEmpty()) }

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

                UtaruSwitchRow(label = t(907), checked = enabled, onCheckedChange = { enabled = it })
                UtaruSwitchRow(label = t(852), checked = webhook, onCheckedChange = { webhook = it })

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
                        UtaruActionButton(danger = true, onClick = {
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
                existing?.optString("service")?.takeIf { it.isNotBlank() }?.let { taskObj.put("service", it) }
                existing?.optString("date")?.takeIf { it.isNotBlank() }?.let { taskObj.put("date", it) }
                existing?.optJSONArray("days")?.let { taskObj.put("days", it) }
                existing?.optJSONObject("overrides")?.let { taskObj.put("overrides", it) }
                if (existing?.has("combine") == true) taskObj.put("combine", existing.optBoolean("combine"))
                if (existing?.has("latest") == true) taskObj.put("latest", existing.optBoolean("latest"))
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
