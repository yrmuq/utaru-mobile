package io.github.yrmuq.utaru.mobile.ui

import java.text.DateFormat
import java.util.Date
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.SelectOption
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
import io.github.yrmuq.utaru.mobile.data.serverErrorLabel
import io.github.yrmuq.utaru.mobile.data.UtaruException
import io.github.yrmuq.utaru.mobile.data.normalizeBotAvatar
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

// Valid bot conversation memory window values in minutes (-1 = unlimited)
private val botMemoryChoices = listOf(0, 15, 30, 60, 180, 360, 720, 1440, -1)
private val botRetentionChoices = listOf("1d", "7d", "1m", "3m", "6m", "12m", "forever")
private val botTtlChoices = listOf(0, 1, 6, 24, 72, 168)
private val defaultBotAlerts = listOf("completed", "failed", "approval", "quota")
private val agyVariantSuffixRegex = Regex("-(low|medium|high|xhigh|max)$")

internal data class BotModelOption(
    val id: String,
    val label: String,
    val sources: Map<String, List<String>>,
) {
    val efforts get() = sources.values.flatten().distinct()
    fun availableOn(effort: String) = sources.filterValues { effort.isBlank() || effort in it }.keys
}

internal fun botModelAccounts(
    tasks: List<JSONObject>,
    projects: List<ProjectItem>,
    profiles: List<ProfileItem>,
    backups: Collection<String>,
): List<ProfileItem> {
    val assigned = tasks.filter { !it.botFlag("archived") && !it.isNull("project") }
        .map { it.optString("project") }.toSet()
    val owners = projects.filter { it.name in assigned }.mapNotNull { it.profile }.toSet()
    return profiles.filter { !it.deleting && (it.id in owners || it.id in backups) }
}

internal fun botErrorLabel(message: String, t: I18n): String {
    val code = message.substringBefore(':')
    val label = serverErrorLabel(code) ?: return message
    return "$code · " + t(label)
}

private data class BotModelCatalogState(
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val hasAccounts: Boolean = false,
    val models: List<BotModelOption> = emptyList(),
    val failedAccounts: List<String> = emptyList(),
)

internal fun JSONObject.botFlag(key: String) = optBoolean(key) || optInt(key) != 0
internal fun recentBotChecks(tasks: List<JSONObject>) = tasks.asSequence()
    .filter { it.optLong("checked") > 0 && !it.isNull("result") && it.optString("result").isNotBlank() }
    .sortedByDescending { it.optLong("checked") }
    .take(3)
    .toList()

private fun botCheckLabel(item: JSONObject, t: I18n): String {
    val result = item.optString("result")
    return when {
        result == "sent" -> t(2463)
        result == "unchanged" -> t(898)
        result == "baseline" -> t(899)
        result.startsWith("found ") -> t(900) + " · " + result.substringAfter("found ")
        !item.isNull("result") && result.isNotBlank() -> result
        else -> listOf(item.optString("status"), item.optString("message", item.optString("detail")))
            .filter(String::isNotBlank).joinToString(" · ")
    }
}

private fun botCheckTime(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp))
internal fun JSONObject.canMessageTask() =
    !botFlag("archived") && !botFlag("suspended") && !isNull("project") && optString("project").isNotBlank()

internal data class BotDraft(
    val text: String = "",
    val sending: Boolean = false,
    val error: String? = null,
    val requestId: String? = null,
) {
    fun beginSend() = copy(sending = true, error = null, requestId = requestId ?: UUID.randomUUID().toString())

    fun sendRequest(botId: String, taskId: String): JSONObject = JSONObject()
        .put("action", "send").put("id", botId).put("taskId", taskId)
        .put("message", text.trim()).put("idempotencyKey", checkNotNull(requestId))
}

internal fun clearTaskRequest(botId: String, taskId: String): JSONObject = JSONObject()
    .put("action", "clearTask").put("id", botId).put("taskId", taskId)

internal fun botWorkspaceRequest(botId: String, taskId: String?, listing: Boolean): JSONObject =
    JSONObject().put("action", if (listing) "settings" else "read").put("id", botId).apply {
        if (!listing && !taskId.isNullOrBlank()) put("taskId", taskId)
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BotChatWorkspace(
    botId: String,
    state: AppUiState,
    repo: UtaruRepository,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initialTaskId: String? = null,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val chatTypo = LocalUtaruChatTypography.current
    val scope = rememberCoroutineScope()

    val summary = state.state.bots.firstOrNull { it.id == botId }
    var readData by remember(botId) { mutableStateOf<JSONObject?>(null) }
    var selectedTaskId by remember(botId, initialTaskId) { mutableStateOf(initialTaskId) }
    var taskList by remember(botId, initialTaskId) { mutableStateOf(initialTaskId == null) }
    BackHandler(enabled = !taskList) { taskList = true }
    val drafts = remember(botId) { mutableStateMapOf<String, BotDraft>() }
    var refresh by remember(botId) { mutableIntStateOf(0) }

    var showSettings by remember { mutableStateOf(false) }
    var settingsPayload by remember { mutableStateOf<JSONObject?>(null) }
    var showTaskEditor by remember { mutableStateOf<Pair<Boolean, JSONObject?>?>(null) } // (isNew, existingTask)
    var showLogs by remember { mutableStateOf<List<JSONObject>?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var confirmClearTask by remember(botId) { mutableStateOf<Pair<String, String>?>(null) }
    var confirmDeleteTask by remember(botId) { mutableStateOf<JSONObject?>(null) }

    fun reloadBot() { refresh++ }

    // Reading a transcript also acknowledges unread messages. List tasks without selecting one.
    LaunchedEffect(botId, selectedTaskId, refresh, taskList, state.serverEpoch) {
        val listing = taskList
        val tid = selectedTaskId
        while (true) {
            val body = botWorkspaceRequest(botId, tid, listing)
            val res = repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, body) }
            if (tid != selectedTaskId || listing != taskList || state.serverEpoch != repo.ui.value.serverEpoch) break
            if (res != null) {
                readData = res
                if (!listing) {
                    val selected = res.optJSONObject("selected")?.optString("id") ?: (res.opt("selected") as? String)
                    selectedTaskId = selected?.takeIf { it.isNotBlank() }
                    if (selectedTaskId == null) taskList = true
                }
            }
            delay(if (listing) 12000L else 3000L)
        }
    }

    val botObj = readData?.optJSONObject("bot")
    val tabs = remember(readData, taskList) {
        readData?.optJSONArray(if (taskList) "tasks" else "tabs").toObjectList()
    }
    val checks = remember(tabs, taskList) { if (taskList) recentBotChecks(tabs) else emptyList() }
    val activeTab = tabs.firstOrNull { it.optString("id") == selectedTaskId }
    val loadedId = readData?.optJSONObject("selected")?.optString("id") ?: (readData?.opt("selected") as? String)
    val transcript = readData?.takeIf { !taskList && loadedId != null && loadedId == selectedTaskId }
    val requests = remember(transcript) { transcript?.optJSONArray("requests").toObjectList() }
    val jobs = remember(transcript) { transcript?.optJSONArray("jobs").toObjectList() }
    val isPaused = botObj?.botFlag("paused") ?: summary?.paused ?: false
    val botTitle = botObj?.optString("name")?.ifBlank { summary?.title } ?: summary?.title ?: t(1175)
    val botAvatar = normalizeBotAvatar(botObj?.opt("avatar") ?: summary?.avatar)

    var loadingTask by remember(botId) { mutableStateOf(false) }
    fun editTask(id: String) {
        if (loadingTask) return
        val fromList = taskList
        loadingTask = true
        scope.launch {
            try {
                val res = repo.runAuthed { b, tok ->
                    repo.api.post(b, "bots", tok, JSONObject().put("action", "settings").put("id", botId))
                } ?: return@launch
                if (state.serverEpoch != repo.ui.value.serverEpoch || fromList != taskList) return@launch
                val fullTask = res.optJSONArray("tasks").toObjectList().firstOrNull { it.optString("id") == id }
                if ((fromList || id == selectedTaskId) && fullTask != null && !fullTask.botFlag("archived")) {
                    showTaskEditor = false to fullTask
                } else reloadBot()
            } finally { loadingTask = false }
        }
    }

    UtaruBackgroundBox(modifier = modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Bot header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.header)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                UtaruIconBtn(onClick = { if (taskList) onClose() else taskList = true }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, t(27), tint = p.headerInk.fg)
                }
                if (!taskList) UtaruBotAvatar(botAvatar, size = 28.dp, modifier = Modifier.background(p.buttons, RoundedCornerShape(10.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(botTitle, style = MaterialTheme.typography.titleSmall, color = p.headerInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!taskList && activeTab != null) {
                        Text(activeTab.optString("name"), color = p.headerInk.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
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
                if (taskList) UtaruIconBtn(danger = true, onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.Delete, t(810), modifier = Modifier.size(16.dp))
                }
            }
            UtaruDivider()

            state.error?.let { FormError(it, repo::clearMessages) }
            if (isPaused) {
                Text(t(947), style = MaterialTheme.typography.bodySmall, color = p.warningText, modifier = Modifier.padding(horizontal = 10.dp))
            }

            if (taskList) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        val providers = botObj?.optJSONArray("accounts").toStringList().mapNotNull { account ->
                            state.state.profiles.firstOrNull { it.id == account }?.provider
                        }.distinct().joinToString(" · ") { providerName(it) }
                        UtaruPanelCard(backgroundColor = p.sidebar) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UtaruBotAvatar(botAvatar, size = 32.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(botTitle, color = p.sidebarInk.fg, maxLines = 2,
                                        overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                    if (providers.isNotBlank()) Text(providers, style = MaterialTheme.typography.bodySmall, color = p.sidebarInk.muted)
                                }
                                UtaruActionButton(onClick = {
                                    scope.launch {
                                        repo.runAuthed { b, tok ->
                                            repo.api.post(b, "bots", tok, JSONObject().put("action", "pause").put("id", botId))
                                        }
                                        repo.refreshState()
                                        reloadBot()
                                    }
                                }) {
                                    Text(if (isPaused) t(812) else t(811), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(t(806), Modifier.weight(1f), color = p.bgInk.fg, fontWeight = FontWeight.SemiBold)
                            UtaruIconBtn(onClick = { showTaskEditor = true to null }) {
                                Icon(Icons.Rounded.Add, t(860), tint = p.link)
                            }
                        }
                    }
                    if (tabs.isEmpty()) item {
                        Text(t(if (readData?.has("tasks") != true) 378 else 1144), color = p.bgInk.muted)
                    }
                    items(tabs, key = { it.optString("id") }) { tab ->
                        val id = tab.optString("id")
                        val archived = tab.botFlag("archived")
                        val subtitle = when {
                            archived -> t(1139)
                            tab.botFlag("suspended") -> t(1143)
                            !tab.optBoolean("enabled", true) -> t(906)
                            tab.isNull("project") -> t(1142)
                            else -> listOf(tab.optString("project"), when (tab.optString("trigger")) {
                                "interval" -> t(863)
                                "schedule" -> listOf(t(864), tab.optString("time")).joinToString(" ").trim()
                                "once" -> listOf(tab.optString("date"), tab.optString("time")).joinToString(" ").trim()
                                "delay" -> t(866)
                                "webhook" -> t(1145)
                                else -> ""
                            }).filter(String::isNotBlank).joinToString(" · ")
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).combinedClickable(
                                onClick = { selectedTaskId = id; taskList = false },
                                onLongClick = if (archived) null else ({ editTask(id) }),
                                onLongClickLabel = t(861),
                            ),
                            shape = RoundedCornerShape(17.dp), color = p.sidebar, border = BorderStroke(1.dp, p.border),
                        ) {
                            Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                Icon(Icons.Rounded.Schedule, null, tint = p.link)
                                Column(Modifier.weight(1f)) {
                                    Text(tab.optString("name", id), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        color = p.sidebarInk.fg, fontWeight = FontWeight.SemiBold)
                                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.sidebarInk.muted)
                                }
                                if (tab.botFlag("unread")) UtaruStatusDot(p.activityColor(), 9.dp)
                                Icon(Icons.Rounded.ChevronRight, null, tint = p.sidebarInk.muted)
                            }
                        }
                    }
                    if (checks.isNotEmpty()) item {
                        Text(t(2462), modifier = Modifier.padding(vertical = 6.dp),
                            color = p.bgInk.fg, fontWeight = FontWeight.SemiBold)
                        UtaruPanelCard(backgroundColor = p.sidebar) {
                            checks.forEachIndexed { index, check ->
                                if (index > 0) UtaruDivider()
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val failed = check.optString("result").startsWith("UTR-")
                                    Icon(Icons.Rounded.Schedule, null, tint = if (failed) p.error else p.link)
                                    Column(Modifier.weight(1f)) {
                                        Text(check.optString("name"), color = p.sidebarInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(botCheckLabel(check, t) + " · " + botCheckTime(check.optLong("checked")),
                                            style = MaterialTheme.typography.bodySmall, color = p.sidebarInk.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {

                // Active task controls bar
                if (activeTab != null) {
                    val tid = activeTab.optString("id")
                    val archived = activeTab.botFlag("archived")
                    val suspended = activeTab.botFlag("suspended")
                    if (!archived && activeTab.isNull("project")) {
                        Text(t(1142), style = MaterialTheme.typography.bodySmall, color = p.warningText)
                    } else if (!archived && suspended) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(p.warning.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(t(1143), style = MaterialTheme.typography.bodySmall, color = p.warningText, modifier = Modifier.weight(1f))
                            UtaruActionButton(accent = true, onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "resumeTask").put("id", botId).put("taskId", tid)) }
                                    reloadBot()
                                }
                            }) { Text(t(812), style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UtaruActionButton(
                            enabled = !archived,
                            onClick = { editTask(tid) },
                        padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(13.dp))
                            Text(t(861), style = MaterialTheme.typography.labelSmall)
                        }
                        UtaruActionButton(enabled = activeTab.canMessageTask(), onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "check").put("id", botId).put("taskId", tid)) }
                                reloadBot()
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
                            onClick = { confirmClearTask = tid to activeTab.optString("name", tid) },
                            padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                        ) { Text(t(809), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(
                            danger = true,
                            onClick = { confirmDeleteTask = activeTab },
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
                    if (transcript == null) {
                        item { Text(t(378), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted) }
                    } else if (activeTab == null) {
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
                        val errorText = if (job.isNull("error")) "" else botErrorLabel(job.optString("error").trim(), t)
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
                                        color = p.userBubble,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .widthIn(max = 640.dp),
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            MarkdownContent(
                                                markdown = promptText,
                                                textColor = p.inkFor(p.userBubble).fg,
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
                                        border = BorderStroke(1.dp, p.border),
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .widthIn(max = 640.dp),
                                    ) {
                                        Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MessageAvatar(botAvatar, null, null)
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

                if (activeTab != null && activeTab.canMessageTask()) {
                    val tid = activeTab.optString("id")
                    val draft = drafts[tid] ?: BotDraft()
                    val canSend = draft.text.isNotBlank() && !draft.sending
                    fun sendDraft() {
                        if (!canSend || drafts[tid] !== draft) return
                        val attempt = draft.beginSend()
                        drafts[tid] = attempt
                        scope.launch {
                            var error: String? = null
                            val sent = repo.runAuthed(onError = { error = it }) { b, tok ->
                                repo.api.post(b, "bots", tok, attempt.sendRequest(botId, tid))
                            }
                            if (drafts[tid] !== attempt) return@launch
                            if (sent?.optString("jobId").isNullOrBlank()) {
                                drafts[tid] = attempt.copy(sending = false, error = error ?: t(13))
                            } else {
                                drafts.remove(tid)
                                if (selectedTaskId == tid) reloadBot()
                            }
                        }
                    }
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
                            value = draft.text,
                            enabled = !draft.sending,
                            onValueChange = { value ->
                                if (drafts[tid]?.sending != true && drafts[tid]?.text != value) drafts[tid] = BotDraft(value)
                            },
                            placeholder = t(912),
                            singleLine = false,
                            maxLines = 4,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (canSend) p.link else p.link.copy(alpha = 0.45f))
                                .clickable(enabled = canSend, onClick = ::sendDraft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, t(913), tint = p.linkInk.fg, modifier = Modifier.size(22.dp))
                        }
                    }
                    draft.error?.let { error ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(error, style = MaterialTheme.typography.bodySmall, color = p.error, modifier = Modifier.weight(1f))
                            UtaruActionButton(onClick = ::sendDraft) { Text(t(2400)) }
                        }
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
            onSaved = { savedId ->
                showTaskEditor = null
                selectedTaskId = savedId
                taskList = false
                    reloadBot()
            },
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
                    entries.take(40).forEach { entry ->
                        val at = entry.optLong("at")
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(botCheckLabel(entry, t), style = MaterialTheme.typography.bodyMedium, color = winInk.fg)
                            if (at > 0) Text(botCheckTime(at), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        }
                    }
                }
            },
            confirmButton = { UtaruActionButton(onClick = { showLogs = null }) { Text(t(918), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    confirmClearTask?.let { (tid, name) ->
        UtaruConfirmDialog(
            title = t(809),
            message = t(2401, "name" to name),
            confirmLabel = t(809),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmClearTask = null
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, clearTaskRequest(botId, tid)) }
                    reloadBot()
                }
            },
            onDismiss = { confirmClearTask = null },
        )
    }

    confirmDeleteTask?.let { task ->
        val tid = task.optString("id")
        UtaruConfirmDialog(
            title = t(908),
            message = task.optString("name", tid) + "\n" + t(if (task.botFlag("archived")) 1149 else 1148),
            confirmLabel = t(908),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmDeleteTask = null
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "removeTask").put("id", botId).put("taskId", tid)) } ?: return@launch
                    selectedTaskId = null
                        taskList = true
                    reloadBot()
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
                        repo.runAuthed { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "delete").put("id", botId)) } ?: return@launch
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
    var grokModel by remember(botId, initial) { mutableStateOf(cfg.optString("grok")) }
    var grokEffort by remember(botId, initial) { mutableStateOf(cfg.optString("grokEffort")) }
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
    var hassGrants by remember(botId, initial) { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(tab) {
        if (tab == "permissions") {
            val vault = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
            hassGrants = vault?.optJSONObject("hass")?.optJSONArray("tools").toObjectList()
                .map { it.optString("key") }.filter { hassPermissionText(it) != null }
        }
    }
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
    var saveError by remember { mutableStateOf<String?>(null) }

    val eligible = botModelAccounts(
        initial.optJSONArray("tasks").toObjectList(), state.state.projects, state.state.profiles, accounts,
    )
    var grokCatalog by remember(botId, initial, eligible) { mutableStateOf(BotModelCatalogState()) }
    var codexCatalog by remember(botId, initial, eligible) { mutableStateOf(BotModelCatalogState()) }
    var agyCatalog by remember(botId, initial, eligible) { mutableStateOf(BotModelCatalogState()) }

    val changedAccounts = accounts.toSet() != cfg.optJSONArray("accounts").toStringList().toSet()
    fun requiresCheck(model: String, effort: String, initialModel: String, initialEffort: String) =
        model.isNotBlank() && (changedAccounts || model != initialModel || effort != initialEffort)

    val toCheck = buildList {
        if (requiresCheck(grokModel, grokEffort, cfg.optString("grok"), cfg.optString("grokEffort"))) {
            add(Triple(grokCatalog, grokModel, grokEffort))
        }
        if (requiresCheck(codexModel, codexEffort, cfg.optString("codex"), cfg.optString("codexEffort"))) {
            add(Triple(codexCatalog, codexModel, codexEffort))
        }
        if (requiresCheck(agyModel, agyEffort, initialAgyModel, initialAgyEffort)) {
            add(Triple(agyCatalog, agyModel, agyEffort))
        }
    }
    val checkingSelection = toCheck.any { (catalog, _, _) -> !catalog.loaded || catalog.loading }
    val invalidSelection = toCheck.any { (catalog, model, effort) ->
        catalog.loaded && !catalog.loading && catalog.models.none { it.id == model && it.availableOn(effort).isNotEmpty() }
    }

    fun loadProviderModels(provider: String) {
        val matchingProfiles = eligible.filter { it.provider == provider }
        val setCatalog: (BotModelCatalogState) -> Unit = { next ->
            when (provider) {
                "grok" -> grokCatalog = next
                "codex" -> codexCatalog = next
                else -> agyCatalog = next
            }
        }
        setCatalog(
            (if (provider == "grok") grokCatalog else if (provider == "codex") codexCatalog else agyCatalog).copy(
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
                    val sources = prev?.sources.orEmpty() + (prof.id to efforts)
                    merged[id] = BotModelOption(id = id, label = label, sources = sources)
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

    LaunchedEffect(tab, eligible, checkingSelection) {
        if (tab == "models" || checkingSelection) {
            if (!grokCatalog.loaded && !grokCatalog.loading) loadProviderModels("grok")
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
                                Triple("grok", "Grok", grokCatalog),
                            ).forEach { (provider, title, catalog) ->
                                val currentModel = if (provider == "grok") grokModel else if (provider == "codex") codexModel else agyModel
                                val currentEffort = if (provider == "grok") grokEffort else if (provider == "codex") codexEffort else agyEffort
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
                                            if (provider == "grok") {
                                                grokModel = picked
                                                grokEffort = ""
                                            } else if (provider == "codex") {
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
                                            if (provider == "grok") grokEffort = picked else if (provider == "codex") codexEffort = picked else agyEffort = picked
                                        },
                                    )
                                    val supported = selectedItem?.availableOn(currentEffort).orEmpty()
                                    if (supported.isNotEmpty()) {
                                        val labels = eligible.filter { it.id in supported }.joinToString(", ") { it.label }
                                        Text(t(2494, "accounts" to labels), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                    }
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
                            Text(t(2493), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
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
                            if (hassGrants.isNotEmpty()) {
                                Text(t(2465), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                                Text(t(2485), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                                hassGrants.forEach { key ->
                                    hassPermissionText(key)?.let { textId ->
                                        UtaruSwitchRow(label = t(textId), checked = key in grants, onCheckedChange = { checked ->
                                            if (checked && key !in grants) grants.add(key)
                                            if (!checked) grants.remove(key)
                                        })
                                    }
                                }
                            }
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
                saveError?.let { FormError(it) { saveError = null } }
                if (checkingSelection || invalidSelection) {
                    Text(t(if (checkingSelection) 1169 else 2497), style = MaterialTheme.typography.bodySmall,
                        color = if (checkingSelection) winInk.muted else p.warning, modifier = Modifier.padding(horizontal = 12.dp))
                }
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    UtaruActionButton(enabled = !saving, onClick = onDismiss) { Text(t(814), style = MaterialTheme.typography.bodySmall) }
                    UtaruActionButton(
                        enabled = !saving && !checkingSelection && !invalidSelection && name.isNotBlank(),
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
                                .put("grok", grokModel.trim())
                                .put("grokEffort", if (grokModel.isNotBlank()) grokEffort.trim() else "")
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
                                saveError = null
                                val res = repo.runAuthed(onError = { saveError = it }) { b, tok -> repo.api.post(b, "bots", tok, body) }
                                saving = false
                                if (res != null) onSaved(res.optString("id").takeIf { it.isNotBlank() } ?: botId)
                                else if (saveError == null) saveError = t(13)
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

private data class GitHubMonitorKind(
    val label: Int,
    val events: Map<String, Int>,
    val filters: Map<String, Int>,
    val flag: Pair<String, Int>,
)

private val monitorKinds = mapOf(
    "releases" to GitHubMonitorKind(2435, mapOf("published" to 2438),
        mapOf("filter" to 879, "ignore" to 880), "prerelease" to 878),
    "issues" to GitHubMonitorKind(2436, mapOf("opened" to 881, "closed" to 882, "reopened" to 883),
        mapOf("labels" to 886), "omitBots" to 885),
    "pulls" to GitHubMonitorKind(2437, mapOf("opened" to 881, "closed" to 882, "merged" to 884),
        mapOf("author" to 887, "branch" to 888), "omitDraft" to 889),
)
private val commonMonitorFlags = listOf("combine" to 890, "latest" to 891)
private val repositoryPattern = Regex("[a-zA-Z0-9_-]+/[a-zA-Z0-9_.-]+")

internal data class MonitoredRepository(val name: String = "", val comment: String = "") {
    val validName get() = name.trim().length <= 160 && repositoryPattern.matches(name.trim()) &&
        name.trim().substringAfter('/') !in setOf(".", "..")
}

internal data class BotGitHubSource(
    val kind: String,
    val repositories: List<MonitoredRepository>,
    val eventsByKind: Map<String, List<String>>,
    val filters: Map<String, String>,
    val flags: Map<String, Boolean>,
) {
    companion object {
        fun read(task: JSONObject?): BotGitHubSource? {
            if (task?.optString("service") != "github") return null
            val kind = task.optString("kind")
            val flagKeys = monitorKinds.values.map { it.flag } + commonMonitorFlags
            return BotGitHubSource(
                kind = kind,
                repositories = task.optJSONArray("repos").toObjectList().map {
                    MonitoredRepository(it.optString("name"), it.optString("comment"))
                },
                eventsByKind = mapOf(kind to task.optJSONArray("events").toStringList()),
                filters = monitorKinds.values.flatMap { it.filters.keys }.associateWith { task.optString(it) },
                flags = flagKeys.associate { (key, _) -> key to task.optBoolean(key) },
            )
        }
    }

    // Remember each kind's choices while the editor is open. The server accepts only the active kind's events.
    val events: List<String> get() = eventsByKind[kind] ?: monitorKinds[kind]?.events?.keys.orEmpty().take(1)
    val duplicateNames get() = repositories.distinctBy { it.name.trim().lowercase(Locale.ROOT) }.size != repositories.size
    val valid get() = repositories.size in 1..100 && !duplicateNames &&
        repositories.all { it.validName && it.comment.trim().length <= 2000 } &&
        events.isNotEmpty() && events.all { monitorKinds[kind]?.events?.containsKey(it) == true } &&
        filters.values.all { it.trim().length <= 512 }

    fun toggleEvent(event: String): BotGitHubSource {
        val selected = if (event in events) events - event else events + event
        return copy(eventsByKind = eventsByKind + (kind to selected))
    }

    fun writeTo(task: JSONObject) {
        task.put("kind", kind).put("events", JSONArray(events))
        task.put("repos", JSONArray(repositories.map {
            JSONObject().put("name", it.name.trim()).put("comment", it.comment.trim())
        }))
        filters.forEach { (key, value) -> task.put(key, value.trim()) }
        flags.forEach { (key, value) -> task.put(key, value) }
    }
}

@Composable
private fun GitHubTaskFields(source: BotGitHubSource, t: I18n, onChange: (BotGitHubSource) -> Unit) {
    val p = LocalUtaruColors.current
    val kind = monitorKinds[source.kind]
    Text("GitHub · " + t(2408), style = MaterialTheme.typography.labelLarge, color = p.windowInk.fg)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        monitorKinds.forEach { (id, option) ->
            UtaruActionButton(selected = source.kind == id, onClick = { onChange(source.copy(kind = id)) }) {
                Text(t(option.label), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Text(t(874), style = MaterialTheme.typography.labelSmall, color = p.windowInk.muted)
    kind?.events?.forEach { (event, label) ->
        UtaruSwitchRow(
            label = t(label),
            checked = event in source.events,
            enabled = kind.events.size > 1 || event !in source.events,
            onCheckedChange = { onChange(source.toggleEvent(event)) },
        )
    }
    if (source.events.isEmpty()) Text(t(2439), color = p.error)
    Text(t(875), style = MaterialTheme.typography.labelLarge, color = p.windowInk.fg)
    source.repositories.forEachIndexed { index, entry ->
        fun update(next: MonitoredRepository?) {
            val rows = source.repositories.toMutableList()
            if (next == null) rows.removeAt(index) else rows[index] = next
            onChange(source.copy(repositories = rows))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            UtaruInputField(
                value = entry.name, onValueChange = { update(entry.copy(name = it)) },
                placeholder = "owner/repository", modifier = Modifier.weight(1f),
            )
            UtaruIconBtn(danger = true, onClick = { update(null) }) {
                Icon(Icons.Rounded.Delete, t(933), modifier = Modifier.size(16.dp))
            }
        }
        if (!entry.validName) Text(t(943), color = p.error, style = MaterialTheme.typography.bodySmall)
        UtaruInputField(
            value = entry.comment, onValueChange = { update(entry.copy(comment = it)) },
            placeholder = t(876), singleLine = false, maxLines = 4,
        )
        if (entry.comment.trim().length > 2000) Text(t(2440, "count" to 2000), color = p.error)
    }
    if (source.duplicateNames || source.repositories.size !in 1..100) Text(t(2441), color = p.error)
    UtaruActionButton(
        enabled = source.repositories.size < 100,
        onClick = { onChange(source.copy(repositories = source.repositories + MonitoredRepository())) },
    ) { Text(t(877), style = MaterialTheme.typography.labelSmall) }
    kind?.filters?.forEach { (key, label) ->
        val value = source.filters[key].orEmpty()
        Text(t(label), style = MaterialTheme.typography.labelSmall, color = p.windowInk.muted)
        UtaruInputField(value = value, onValueChange = { onChange(source.copy(filters = source.filters + (key to it))) })
        if (value.trim().length > 512) Text(t(2440, "count" to 512), color = p.error)
    }
    (listOfNotNull(kind?.flag) + commonMonitorFlags).forEach { (key, label) ->
        UtaruSwitchRow(
            label = t(label), checked = source.flags[key] == true,
            onCheckedChange = { onChange(source.copy(flags = source.flags + (key to it))) },
        )
    }
}

// Keep configured filters and overrides, but never send server-owned ids, flags or tokens as settings.
internal fun botTaskConfig(
    existing: JSONObject?, trigger: String, every: Int?, time: String, date: String, days: Set<Int>,
    github: BotGitHubSource? = BotGitHubSource.read(existing),
): JSONObject = JSONObject().apply {
    put("trigger", trigger)
    put("service", if (trigger == "webhook") "none" else existing?.optString("service").orEmpty().ifBlank { "none" })
    for (key in listOf("overrides", "combine", "latest")) {
        if (existing != null && !existing.isNull(key)) put(key, existing.get(key))
    }
    if (trigger != "webhook") github?.writeTo(this)
    when (trigger) {
        "interval", "delay" -> put("every", every)
        "schedule" -> put("time", time).put("days", JSONArray(days.sorted()))
        "once" -> put("time", time).put("date", date)
    }
}

@Composable
private fun BotTaskEditorDialog(
    botId: String,
    existing: JSONObject?,
    state: AppUiState,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val taskId = existing?.optString("id")?.takeIf { it.isNotBlank() }
    var name by remember(existing) { mutableStateOf(existing?.optString("name").orEmpty()) }
    var project by remember(existing) {
        mutableStateOf(if (existing == null) state.state.projects.firstOrNull()?.name.orEmpty()
            else existing.optString("project").takeUnless { existing.isNull("project") }.orEmpty())
    }
    var enabled by remember(existing) { mutableStateOf(existing?.optBoolean("enabled", true) ?: true) }
    var webhook by remember(existing) { mutableStateOf(existing?.optBoolean("webhook", false) ?: false) }
    var trigger by remember(existing) { mutableStateOf(existing?.optString("trigger", "webhook").orEmpty().ifBlank { "webhook" }) }
    var every by remember(existing) { mutableStateOf(existing?.optInt("every", 60)?.toString() ?: "60") }
    var time by remember(existing) { mutableStateOf(existing?.optString("time", "09:00").orEmpty().ifBlank { "09:00" }) }
    var message by remember(existing) { mutableStateOf(existing?.optString("message").orEmpty()) }
    var webhookToken by remember(existing) { mutableStateOf(existing?.optString("token").orEmpty()) }

    var github by remember(existing) { mutableStateOf(BotGitHubSource.read(existing)) }
    var date by remember(existing) { mutableStateOf(existing?.optString("date").orEmpty()) }
    var days by remember(existing) {
        val raw = existing?.optJSONArray("days")
        mutableStateOf(if (raw == null) (1..5).toSet() else (0 until raw.length()).map { raw.optInt(it) }.toSet())
    }
    val locale = remember(t.code) { Locale.forLanguageTag(t.code) }
    val hasProject = state.state.projects.any { it.name == project }
    val validMinutes = every.toIntOrNull()?.let { it in 1..525600 } == true
    val validTime = time.trim().matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]"))
    val validDate = remember(date) { runCatching { LocalDate.parse(date.trim()) }.isSuccess }
    val validSchedule = when (trigger) {
        "interval", "delay" -> validMinutes
        "schedule" -> validTime && days.isNotEmpty()
        "once" -> validTime && validDate
        else -> trigger == "webhook"
    }
    val validMessage = (trigger == "webhook" || message.isNotBlank()) && message.trim().length <= 32000
    var saving by remember { mutableStateOf(false) }
    var confirmMove by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    fun save() {
        if (saving) return
        val task = botTaskConfig(existing, trigger, every.toIntOrNull(), time.trim(), date.trim(), days, github)
            .put("name", name.trim())
            .put("project", project)
            .put("enabled", enabled)
            .put("webhook", webhook || trigger == "webhook")
            .put("message", message.trim())
        val body = JSONObject().put("action", "task").put("id", botId).put("task", task)
        if (taskId != null) body.put("taskId", taskId)
        saving = true
        saveError = null
        scope.launch {
            val res = repo.runAuthed(onError = { saveError = it }) { b, tok -> repo.api.post(b, "bots", tok, body) }
            saving = false
            val savedId = (res?.opt("taskId") as? String)?.takeIf(String::isNotBlank)
            if (savedId != null) onSaved(savedId)
            else if (saveError == null) saveError = t(2402)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(if (taskId == null) t(860) else t(861), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column {
                saveError?.let { FormError(it) { saveError = null } }
                if (saving) {
                    Text(t(378), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    return@Column
                }
                Column(modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(823), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = name, onValueChange = { name = it }, placeholder = t(929))
                    if (name.trim().length > 120) Text(t(2403), color = p.error)

                    Text(t(856), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.state.projects.forEach { proj ->
                            UtaruActionButton(onClick = { project = proj.name }, selected = project == proj.name) {
                                Text(proj.name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (!hasProject) Text(t(944), color = p.error)
                    UtaruSwitchRow(label = t(907), checked = enabled, onCheckedChange = { enabled = it })
                    if (trigger != "webhook") UtaruSwitchRow(label = t(852), checked = webhook, onCheckedChange = { webhook = it })

                    Text(t(862), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("webhook" to t(1145), "interval" to t(863), "schedule" to t(864), "delay" to t(866), "once" to t(865)).forEach { (id, label) ->
                            UtaruActionButton(enabled = id != "webhook" || existing?.optString("service") != "github", onClick = { trigger = id }, selected = trigger == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    if (trigger == "interval" || trigger == "delay") {
                        Text(t(867), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        UtaruInputField(value = every, onValueChange = { every = it.filter(Char::isDigit) })
                        if (!validMinutes) Text(t(2404), color = p.error)
                    }
                    if (trigger == "once") {
                        Text(t(871), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        UtaruInputField(value = date, onValueChange = { date = it }, placeholder = "YYYY-MM-DD")
                        if (!validDate) Text(t(2405), color = p.error)
                    }
                    if (trigger == "schedule" || trigger == "once") {
                        Text(listOfNotNull(t(870), state.serverInfo?.timezone).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        UtaruInputField(value = time, onValueChange = { time = it }, placeholder = "09:00")
                        if (!validTime) Text(t(2406), color = p.error)
                    }
                    if (trigger == "schedule") {
                        Text(t(869), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            DayOfWeek.values().forEach { day ->
                                val id = day.value % 7
                                UtaruActionButton(
                                    selected = id in days,
                                    onClick = { days = if (id in days) days - id else days + id },
                                    padding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) { Text(day.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                        if (days.isEmpty()) Text(t(2407), color = p.error)
                    }

                    val source = github
                    if (source != null) {
                        GitHubTaskFields(source, t) { github = it }
                    } else if (trigger != "webhook") {
                        Text(t(872) + " · " + t(873), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    }

                    Text(t(892), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = message, onValueChange = { message = it }, singleLine = false, minLines = 3, maxLines = 6)
                    if (!validMessage) Text(t(2409), color = p.error)

                    if (taskId != null && webhookToken.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(t(925), style = MaterialTheme.typography.labelSmall, color = winInk.muted, modifier = Modifier.weight(1f))
                            UtaruActionButton(onClick = { copyTextToClipboard(context, "webhook-token", webhookToken, t(854)) }) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(13.dp))
                                Text(t(853), style = MaterialTheme.typography.labelSmall)
                            }
                            UtaruActionButton(danger = true, onClick = {
                                scope.launch {
                                    val r = repo.runAuthed(onError = { saveError = it }) { b, tok -> repo.api.post(b, "bots", tok, JSONObject().put("action", "rotate").put("id", botId).put("taskId", taskId)) }
                                    r?.optString("token")?.takeIf { it.isNotBlank() }?.let { webhookToken = it }
                                }
                            }) { Text(t(855), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            UtaruActionButton(
                enabled = !saving && name.trim().length in 1..120 && hasProject && validSchedule && validMessage && github?.valid != false,
                accent = true,
                onClick = {
                    if (taskId != null && project != existing.optString("project")) confirmMove = true
                    else save()
                },
            ) { Text(t(if (saveError == null) 815 else 2400), style = MaterialTheme.typography.bodySmall) }
        },
        dismissButton = { UtaruActionButton(enabled = !saving, onClick = onDismiss) { Text(t(814), style = MaterialTheme.typography.bodySmall) } },
    )
    if (confirmMove) {
        UtaruConfirmDialog(
            title = t(861), message = t(1140), confirmLabel = t(815), cancelLabel = t(12),
            onConfirm = { confirmMove = false; save() },
            onDismiss = { confirmMove = false },
        )
    }
}
