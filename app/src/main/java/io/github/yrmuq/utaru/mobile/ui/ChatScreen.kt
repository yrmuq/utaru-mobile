package io.github.yrmuq.utaru.mobile.ui

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ApprovalItem
import io.github.yrmuq.utaru.mobile.data.AttachmentDraft
import io.github.yrmuq.utaru.mobile.data.ChatFileRef
import io.github.yrmuq.utaru.mobile.data.ChatMessage
import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.QueueItem
import io.github.yrmuq.utaru.mobile.data.ScheduleItem
import io.github.yrmuq.utaru.mobile.data.SkillItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date

private sealed class TimelineEntry {
    abstract val key: String

    data class Single(val item: ChatMessage) : TimelineEntry() {
        override val key: String = "m_${item.id}"
    }

    data class WorkGroup(
        override val key: String,
        val items: List<ChatMessage>,
        val cooked: Boolean,
        val problem: Boolean,
        val activeStatus: String?,
    ) : TimelineEntry()
}

private fun isBusyStatus(status: String?): Boolean =
    status == "working" || status == "waiting" || status == "busy"

private fun isFailureStatus(status: String?): Boolean =
    status in setOf("failed", "declined", "interrupted", "cancelled")

private fun hasItemWarning(item: ChatMessage): Boolean =
    item.warning || item.status == "completed_with_warnings"

private fun hasItemProblem(item: ChatMessage): Boolean =
    item.role == "error" || isFailureStatus(item.status) || hasItemWarning(item)

private val execLabelIds = mapOf(
    "cat" to 357, "head" to 357, "tail" to 357,
    "rg" to 358, "grep" to 358, "find" to 358,
    "ls" to 359, "curl" to 363, "wget" to 363,
    "git" to 366, "pytest" to 367, "make" to 368,
)

private val toolKindLabelIds = mapOf(
    "read" to 357, "search" to 358, "list" to 359,
    "edit" to 360, "write" to 361, "delete" to 362,
    "fetch" to 363, "think" to 364, "other" to 318,
)

private fun toolHeading(item: ChatMessage, t: I18n): String {
    val rawTitle = item.title.trim()
    toolKindLabelIds[item.kind]?.let { return t(it).ifBlank { rawTitle } }
    if (item.kind == "execute") {
        val cmd = rawTitle.replace(Regex("""^(?:[\w./-]+/)?(?:bash|zsh|sh)\s+-[il]*c\s+["']?"""), "").trimStart()
        val exe = Regex("""^[\w./+-]+(?=\s|$)""").find(cmd)?.value?.substringAfterLast('/')
        val task = Regex("""^(?:npm|pnpm|yarn)\s+(?:run\s+)?(test|build)(?:\s|$)""").find(cmd)?.groupValues?.getOrNull(1)
        if (task != null) return t(if (task == "test") 367 else 368)
        if (exe != null && execLabelIds.containsKey(exe)) return t(execLabelIds[exe]!!)
        return if (!exe.isNullOrBlank()) "${t(356)} · $exe" else t(356)
    }
    if (item.kind == "mcp") {
        return rawTitle.split(" · ").lastOrNull()?.replace(Regex("[_-]+"), " ")?.takeIf { it.isNotBlank() } ?: t(318)
    }
    return rawTitle.ifBlank { t(318) }
}

private fun formatDuration(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    val sec = s % 60L
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${sec.toString().padStart(2, '0')}s"
        else -> "${sec}s"
    }
}

private fun buildTimeline(
    items: List<ChatMessage>,
    density: String,
    sessionStatus: String?,
): List<TimelineEntry> {
    if (density == "full") {
        return items.filter { it.role != "boundary" && !isHiddenMessage(it) }.map { TimelineEntry.Single(it) }
    }
    val out = mutableListOf<TimelineEntry>()
    val pending = mutableListOf<ChatMessage>()
    var anchor: String? = null
    var turn: String? = null
    var outcome: String? = null
    var finished = false
    var grouped = false
    var problem = false

    fun flush(cooked: Boolean, force: Boolean = false) {
        if (pending.isEmpty() && !force) return
        val key = "wg_${density}_${anchor ?: pending.firstOrNull()?.id ?: turn ?: "cur"}"
        out.add(
            TimelineEntry.WorkGroup(
                key = key,
                items = pending.toList(),
                cooked = cooked,
                problem = problem || isFailureStatus(outcome),
                activeStatus = if (cooked) null else sessionStatus,
            ),
        )
        pending.clear()
        grouped = true
        problem = false
    }

    for (item in items) {
        if (item.turnId != null && turn != item.turnId) {
            flush(cooked = true)
            anchor = null
            finished = false
            grouped = false
            problem = false
            turn = item.turnId
            outcome = null
        }
        outcome = item.turnOutcome ?: outcome
        if (item.role == "boundary") {
            if (outcome != null && outcome != "completed") problem = true
            flush(cooked = true, force = density == "minimal" && !grouped && anchor != null)
            finished = true
        } else if (!isHiddenMessage(item)) {
            val isMain = item.role == "user" ||
                (item.role == "agent" && (density == "compact" || item.final || item.files.isNotEmpty()))
            if (isMain) {
                flush(cooked = true, force = density == "minimal" && item.final && !grouped)
                out.add(TimelineEntry.Single(item))
                anchor = item.id
                if (item.role == "user") {
                    finished = false
                    grouped = false
                } else if (item.role == "agent" && item.final) {
                    finished = true
                }
            } else {
                pending.add(item)
                if (hasItemProblem(item)) problem = true
            }
        }
    }
    val running = isBusyStatus(sessionStatus)
    val cooking = running && !finished && (outcome == null || outcome == "inProgress")
    flush(cooked = !cooking, force = cooking)
    if (running && !cooking) {
        out.add(TimelineEntry.WorkGroup("wg_${density}_active", emptyList(), cooked = false, problem = false, activeStatus = sessionStatus))
    }
    return out
}

private fun isHiddenMessage(item: ChatMessage): Boolean {
    if (item.role == "boundary") return true
    if (item.role == "tool" || item.role == "native") return false
    val hasBody = item.text.isNotBlank() || item.files.isNotEmpty() || item.skills.isNotEmpty()
    val speaker = item.role == "user" || item.role == "agent"
    return !hasBody && (speaker || item.title.isBlank())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: AppUiState,
    repo: UtaruRepository,
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSecurity: () -> Unit = {},
) {
    val t = repo.i18n
    val extra = LocalUtaruColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val active = state.activeChat
    val settings = state.chatSettings
    var draft by remember(active?.profileId, active?.projectName, active?.chatId) { mutableStateOf("") }
    val attachments = remember { mutableStateListOf<AttachmentDraft>() }
    val selectedSkills = remember { mutableStateListOf<String>() }

    var showAddMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var modelSubmenu by remember { mutableStateOf("root") }
    var showCommandsMenu by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var statusInfoJson by remember { mutableStateOf<JSONObject?>(null) }
    var showSkillsDialog by remember { mutableStateOf(false) }
    var availableSkills by remember { mutableStateOf<List<SkillItem>>(emptyList()) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var scheduleItems by remember { mutableStateOf<List<ScheduleItem>>(emptyList()) }
    var showBtwDialog by remember { mutableStateOf(false) }
    var btwQuestion by remember { mutableStateOf("") }
    var btwCardAnswer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editMessageText by remember { mutableStateOf("") }
    var editQueueTarget by remember { mutableStateOf<Triple<QueueItem, Boolean, Pair<List<String>, List<AttachmentDraft>>>?>(null) }
    var editQueueText by remember { mutableStateOf("") }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    val expandedItems = remember { mutableStateMapOf<String, Boolean>() }

    var recording by remember { mutableStateOf(false) }
    var transcribing by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
        }
    }

    val isBusy = isBusyStatus(state.chatInfo?.status)

    LaunchedEffect(state.chatInfo?.status, state.chatElapsedMs) {
        if (isBusy) {
            elapsedSec = ((state.chatElapsedMs ?: 0L) / 1000L).toInt()
            while (true) {
                delay(1000)
                elapsedSec += 1
            }
        } else {
            elapsedSec = 0
        }
    }

    LaunchedEffect(active?.profileId, active?.projectName, active?.chatId) {
        if (active != null) draft = repo.loadDraft(active.profileId, active.projectName, active.chatId)
    }

    LaunchedEffect(state.sharedDraftText, state.sharedDraftFiles) {
        val text = state.sharedDraftText
        val files = state.sharedDraftFiles
        if (!text.isNullOrBlank() || files.isNotEmpty()) {
            if (!text.isNullOrBlank()) draft = if (draft.isBlank()) text else "$draft\n$text"
            files.take((8 - attachments.size).coerceAtLeast(0)).forEach { attachments.add(it) }
            repo.consumeSharedDraft()
        }
    }

    val timeline = remember(state.chatMessages, state.density, state.chatInfo?.status) {
        buildTimeline(state.chatMessages, state.density, state.chatInfo?.status)
    }

    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount == 0 || last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(timeline.size, state.chatMessages.lastOrNull()?.text?.length) {
        if (timeline.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(timeline.lastIndex)
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            uris.take((8 - attachments.size).coerceAtLeast(0)).forEach { uri ->
                readUriAsAttachment(context, uri)?.let { attachments.add(it) }
            }
        }
    }

    fun startRecording() {
        try {
            val out = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64_000)
            r.setAudioSamplingRate(16_000)
            r.setOutputFile(out.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recordingFile = out
            recording = true
        } catch (e: Exception) {
            repo.setError("UTM-011 · ${e.message ?: "Cannot start recording"}")
        }
    }

    fun stopAndTranscribe(onResult: (String) -> Unit) {
        val r = recorder
        val file = recordingFile
        recorder = null
        recording = false
        if (r == null || file == null) return
        scope.launch {
            transcribing = true
            try {
                withContext(Dispatchers.IO) {
                    runCatching { r.stop() }
                    runCatching { r.release() }
                }
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val res = repo.runAuthed { base, tok ->
                    repo.api.post(base, "voice/transcribe", tok, JSONObject().put("audio", b64).put("mime", "audio/mp4").put("language", if (state.language == "ru") "ru" else ""))
                }
                val text = res?.optString("text").orEmpty().trim()
                if (text.isNotEmpty()) onResult(text)
            } catch (e: Exception) {
                repo.setError("UTM-011 · ${e.message ?: "Transcription failed"}")
            } finally {
                transcribing = false
                runCatching { file.delete() }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else repo.setError("UTM-011 · Microphone permission denied")
    }

    fun toggleVoice(onResult: (String) -> Unit) {
        if (recording) stopAndTranscribe(onResult)
        else {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (ok) startRecording() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openChatLink(dest: String, label: String, saveToDownloads: Boolean = false) {
        val baseUrl = repo.currentBaseUrl()
        if ((dest.startsWith("/projects/") || dest.startsWith("/uploads/") || dest.startsWith("/shared/public/")) && baseUrl != null) {
            val fileUrl = UtaruUrls.fileUrl(baseUrl, dest) ?: return
            val fileName = dest.substringAfterLast('/').ifBlank { label }
            scope.launch {
                val file = repo.downloadFileToCache(fileUrl, fileName) ?: return@launch
                if (saveToDownloads && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val saved = withContext(Dispatchers.IO) {
                        runCatching {
                            val cv = ContentValues().apply {
                                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                                put(MediaStore.Downloads.IS_PENDING, 1)
                            }
                            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: return@runCatching false
                            context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                            cv.clear()
                            cv.put(MediaStore.Downloads.IS_PENDING, 0)
                            context.contentResolver.update(uri, cv, null, null)
                            true
                        }.getOrDefault(false)
                    }
                    Toast.makeText(context, if (saved) t(2056) else file.name, Toast.LENGTH_SHORT).show()
                    if (saved) return@launch
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val mime = context.contentResolver.getType(uri) ?: "*/*"
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { context.startActivity(intent) }.onFailure {
                    Toast.makeText(context, file.name, Toast.LENGTH_SHORT).show()
                }
            }
        } else if (dest.startsWith("https://") || dest.startsWith("http://")) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, dest.toUri())) }
        }
    }

    val projectObj = state.state.projects.firstOrNull { it.name == active?.projectName }
    val chatTitle = projectObj?.chats?.firstOrNull { it.id == active?.chatId }?.title ?: active?.projectName ?: "Utaru"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // #active-session-bar equivalent
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            navigationIcon = {
                if (showMenuButton) {
                    IconButton(onClick = onOpenDrawer) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                }
            },
            title = {
                Column {
                    Text(chatTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                    val subtitle = when {
                        active == null -> t(2010)
                        state.chatPhase?.label?.isNotBlank() == true -> state.chatPhase.label
                        state.chatInfo?.connecting == true -> t(2018)
                        state.chatConnection == "reconnecting" -> t(2017)
                        state.offlineMode -> t(2016)
                        else -> active.projectName
                    }
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = extra.subtleText, maxLines = 1)
                }
            },
            actions = {
                if (active != null) {
                    if (!settings?.commands.isNullOrEmpty()) {
                        Box {
                            IconButton(onClick = { showCommandsMenu = true }) { Icon(Icons.Rounded.Terminal, t(311)) }
                            DropdownMenu(expanded = showCommandsMenu, onDismissRequest = { showCommandsMenu = false }) {
                                settings?.commands.orEmpty().forEach { cmd ->
                                    DropdownMenuItem(text = { Text("/$cmd") }, onClick = {
                                        showCommandsMenu = false
                                        scope.launch { repo.chatCommand("command", JSONObject().put("command", cmd)) }
                                    })
                                }
                            }
                        }
                    }
                    IconButton(onClick = { btwQuestion = ""; showBtwDialog = true }) { Icon(Icons.Rounded.HelpOutline, t(2024)) }
                    IconButton(onClick = {
                        val sid = active.sessionId ?: return@IconButton
                        scope.launch {
                            statusInfoJson = repo.runAuthed { b, tok -> repo.api.get(b, "chat/status?id=${UtaruUrls.encodeSegment(sid)}", tok) }
                            showStatusDialog = true
                        }
                    }) { Icon(Icons.Rounded.Info, t(1265)) }
                    IconButton(onClick = onOpenSecurity) {
                        Icon(Icons.Rounded.Security, t(1113), tint = if (state.state.securityUnread > 0) extra.warnAccent else MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
        )
        HorizontalDivider(color = extra.border.copy(alpha = 0.55f))

        if (!state.error.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(extra.danger.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.error, style = MaterialTheme.typography.bodySmall, color = extra.danger, modifier = Modifier.weight(1f))
                IconButton(onClick = { repo.clearMessages() }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Close, null, tint = extra.danger, modifier = Modifier.size(16.dp)) }
            }
        }

        if (active == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(2010), style = MaterialTheme.typography.titleMedium)
                    Text(t(2011), style = MaterialTheme.typography.bodyMedium, color = extra.subtleText)
                }
            }
            return@Column
        }

        // #web-chat-agents bar directly below header when subagents are present
        if (state.chatAgents.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.chatAgents.forEach { ag ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extra.surfaceRaised,
                        border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.SmartToy, null, tint = if (isBusyStatus(ag.status)) extra.ok else extra.subtleText, modifier = Modifier.size(14.dp))
                            Text(ag.title, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
            HorizontalDivider(color = extra.border.copy(alpha = 0.4f))
        }

        // Transcript
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (settings?.history == true) {
                    item(key = "load-history") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            OutlinedButton(onClick = { scope.launch { repo.chatCommand("history") } }) { Text(t(317)) }
                        }
                    }
                }
                items(timeline, key = { it.key }) { entry ->
                    when (entry) {
                        is TimelineEntry.Single -> ChatTimelineItem(
                            item = entry.item,
                            canFork = settings?.canFork == true,
                            isIdle = !isBusy,
                            baseUrl = repo.currentBaseUrl().orEmpty(),
                            projectName = active.projectName,
                            expanded = expandedItems[entry.item.id] ?: false,
                            onToggleExpand = { expandedItems[entry.item.id] = !(expandedItems[entry.item.id] ?: false) },
                            t = t,
                            onLinkClick = { d, l -> openChatLink(d, l, false) },
                            onSaveFile = { d, l -> openChatLink(d, l, true) },
                            onImageClick = { previewImageUrl = it },
                            onEdit = { editMessageTarget = entry.item; editMessageText = entry.item.text },
                            onFork = { scope.launch { repo.chatCommand("fork", JSONObject().put("itemId", entry.item.id)) } },
                        )
                        is TimelineEntry.WorkGroup -> {
                            val isOpen = expandedGroups[entry.key] ?: !entry.cooked
                            WorkGroupCard(
                                group = entry,
                                expanded = isOpen,
                                phaseLabel = if (!entry.cooked) state.chatPhase?.label.orEmpty() else "",
                                onToggle = { expandedGroups[entry.key] = !isOpen },
                                expandedItems = expandedItems,
                                baseUrl = repo.currentBaseUrl().orEmpty(),
                                projectName = active.projectName,
                                t = t,
                                onLinkClick = { d, l -> openChatLink(d, l, false) },
                                onSaveFile = { d, l -> openChatLink(d, l, true) },
                                onImageClick = { previewImageUrl = it },
                            )
                        }
                    }
                }
            }

            // #web-chat-overlay (jump button + Stop with elapsed timer)
            Row(
                modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isBusy) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extra.surfaceRaised,
                        border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
                        modifier = Modifier.clickable { scope.launch { repo.chatCommand("cancel") } },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("${elapsedSec / 60}:${(elapsedSec % 60).toString().padStart(2, '0')}", style = UtaruMonoStyle.copy(fontSize = 12.sp), color = extra.subtleText)
                            Text(t(313), style = MaterialTheme.typography.labelMedium, color = extra.danger)
                        }
                    }
                }
                if (!isNearBottom && timeline.size > 3) {
                    SmallFloatingActionButton(
                        onClick = { scope.launch { listState.animateScrollToItem(timeline.lastIndex) } },
                        containerColor = extra.surfaceRaised,
                    ) { Icon(Icons.Rounded.KeyboardArrowDown, null) }
                }
            }
        }

        // #web-chat-steps card
        if (state.chatSteps.isNotEmpty() && state.density != "minimal") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(extra.surfaceRaised)
                    .border(1.dp, extra.border, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(t(2026), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                state.chatSteps.take(6).forEach { step ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(if (step.status == "done") Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (step.status == "done") extra.ok else MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text(step.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // #web-chat-btw card
        btwCardAnswer?.let { (q, a) ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = extra.surfaceRaised,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(q, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { btwCardAnswer = null }, modifier = Modifier.size(22.dp)) { Icon(Icons.Rounded.Close, t(27), modifier = Modifier.size(14.dp)) }
                    }
                    SelectionContainer { Text(a, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        // #web-chat-queue
        if (state.chatQueued.isNotEmpty() || state.chatQueuePaused) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = extra.surfaceRaised,
                border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${t(2032)} (${state.chatQueued.size})", style = MaterialTheme.typography.labelMedium)
                        if (state.chatQueuePaused) TextButton(onClick = { scope.launch { repo.chatCommand("resume-queue") } }) { Text(t(2033)) }
                    }
                    state.chatQueued.forEach { q ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(q.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (q.editable && !q.locked) {
                                IconButton(onClick = {
                                    scope.launch {
                                        val res = repo.chatCommand("get-queued", JSONObject().put("itemId", q.id))
                                        if (res != null) {
                                            val skillsArr = res.optJSONArray("skills")
                                            val sk = if (skillsArr != null) List(skillsArr.length()) { skillsArr.optString(it) } else emptyList()
                                            val filesArr = res.optJSONArray("files")
                                            val fl = if (filesArr != null) List(filesArr.length()) { i ->
                                                val fo = filesArr.optJSONObject(i) ?: return@List null
                                                AttachmentDraft(fo.optString("name"), fo.optString("kind"), fo.optString("mime"), fo.optString("text").takeIf { it.isNotEmpty() }, fo.optString("data").takeIf { it.isNotEmpty() }, fo.optString("range").takeIf { it.isNotEmpty() })
                                            }.filterNotNull() else emptyList()
                                            editQueueTarget = Triple(q, res.optBoolean("resume"), sk to fl)
                                            editQueueText = res.optString("text", q.text)
                                        }
                                    }
                                }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp)) }
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val payload = JSONObject().put("itemId", q.id).put("interrupt", q.interrupt || isBusy)
                                    state.chatTurnId?.let { payload.put("turnId", it) }
                                    repo.chatCommand("send-queued", payload)
                                }
                            }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp)) }
                            IconButton(onClick = { scope.launch { repo.chatCommand("cancel-queued", JSONObject().put("itemId", q.id)) } }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // #web-chat-approvals (Vault blue / Provider amber)
        if (state.chatApprovals.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.chatApprovals.forEach { approval ->
                    ApprovalCard(approval = approval, vaultLabel = t(2023), providerLabel = t(2023), submitLabel = t(312)) { answer ->
                        scope.launch {
                            val payload = JSONObject().put("request", approval.id)
                            if (answer is String) payload.put("answer", answer) else if (answer is JSONObject) payload.put("answer", answer)
                            repo.chatCommand("answer", payload)
                        }
                    }
                }
            }
        }

        // #web-chat-input-panel: EXACT web structure — full-width textarea on top, toolbar row below!
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (attachments.isNotEmpty() || selectedSkills.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        attachments.forEachIndexed { idx, att ->
                            AssistChip(onClick = { attachments.removeAt(idx) }, label = { Text(att.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }, trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp)) })
                        }
                        selectedSkills.forEachIndexed { idx, skill ->
                            AssistChip(onClick = { selectedSkills.removeAt(idx) }, label = { Text("/$skill") }, leadingIcon = { Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(14.dp)) }, trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp)) })
                        }
                    }
                }

                // Full-width comfortable message input
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp, max = 160.dp)) {
                    if (draft.isEmpty()) {
                        Text(
                            text = when { recording -> t(2021); transcribing -> t(2019); else -> t(307) },
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.subtleText,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it; repo.saveDraft(active.profileId, active.projectName, active.chatId, it) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Bottom toolbar row: Left [+ ▾] [Clock] | Right [Mode shield] [Model ▾] [Mic/Send]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = extra.surfaceRaised,
                                border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
                                modifier = Modifier.clickable { showAddMenu = true },
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Icon(Icons.Rounded.Add, t(746), modifier = Modifier.size(16.dp))
                                    Icon(Icons.Rounded.ExpandMore, null, modifier = Modifier.size(14.dp))
                                }
                            }
                            DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                                DropdownMenuItem(text = { Text(t(746)) }, leadingIcon = { Icon(Icons.Rounded.AttachFile, null) }, onClick = { showAddMenu = false; filePicker.launch(arrayOf("*/*")) })
                                DropdownMenuItem(text = { Text(t(744)) }, leadingIcon = { Icon(Icons.Rounded.Extension, null) }, onClick = {
                                    showAddMenu = false
                                    scope.launch {
                                        availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                                        showSkillsDialog = true
                                    }
                                })
                            }
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    val chatId = active.chatId
                                    if (chatId != null) {
                                        scheduleItems = repo.runAuthed { b, tok -> repo.api.getSchedule(b, tok, active.profileId, active.projectName, chatId) }.orEmpty()
                                    }
                                    availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                                    showScheduleDialog = true
                                }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            val count = state.chatScheduledPending + state.chatScheduledMissed
                            if (count > 0) {
                                BadgedBox(badge = { Badge { Text("$count") } }) {
                                    Icon(Icons.Rounded.Schedule, t(715), tint = extra.subtleText, modifier = Modifier.size(19.dp))
                                }
                            } else {
                                Icon(Icons.Rounded.Schedule, t(715), tint = extra.subtleText, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (isBusy && (draft.isNotBlank() || attachments.isNotEmpty())) {
                            TextButton(onClick = {
                                val textToSend = draft; val filesToSend = attachments.toList(); val skillsToSend = selectedSkills.toList()
                                draft = ""; attachments.clear(); selectedSkills.clear()
                                scope.launch { repo.sendPrompt(textToSend, filesToSend, skillsToSend, queue = true) }
                            }) { Text(t(2052), style = MaterialTheme.typography.labelSmall) }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!settings?.modes.isNullOrEmpty()) {
                            Box {
                                IconButton(onClick = { showModeMenu = true }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Shield, t(320), tint = extra.subtleText, modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }) {
                                    settings?.modes.orEmpty().forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(if (opt.id == settings?.modeCurrent) "✓ ${opt.label}" else opt.label) },
                                            onClick = { showModeMenu = false; scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "mode").put("value", opt.id)) } },
                                        )
                                    }
                                }
                            }
                        }

                        if (!settings?.models.isNullOrEmpty()) {
                            val currentModelLabel = settings?.models?.firstOrNull { it.id == settings.modelCurrent }?.label ?: settings?.modelCurrent.orEmpty()
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = extra.surfaceRaised,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
                                    modifier = Modifier.clickable { modelSubmenu = "root"; showModelMenu = true },
                                ) {
                                    Text(
                                        currentModelLabel.take(18),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.subtleText,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                                DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
                                    when (modelSubmenu) {
                                        "effort" -> {
                                            DropdownMenuItem(text = { Text("← ${t(309)}") }, onClick = { modelSubmenu = "root" })
                                            settings?.efforts.orEmpty().forEach { opt ->
                                                DropdownMenuItem(
                                                    text = { Text(if (opt.id == settings?.effortCurrent) "✓ ${opt.label}" else opt.label) },
                                                    onClick = { showModelMenu = false; scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "effort").put("value", opt.id)) } },
                                                )
                                            }
                                        }
                                        "summary" -> {
                                            DropdownMenuItem(text = { Text("← Summary") }, onClick = { modelSubmenu = "root" })
                                            settings?.summaries.orEmpty().forEach { opt ->
                                                DropdownMenuItem(
                                                    text = { Text(if (opt.id == settings?.summaryCurrent) "✓ ${opt.label}" else opt.label) },
                                                    onClick = { showModelMenu = false; scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "summary").put("value", opt.id)) } },
                                                )
                                            }
                                        }
                                        else -> {
                                            settings?.models.orEmpty().forEach { opt ->
                                                DropdownMenuItem(
                                                    text = { Text(if (opt.id == settings?.modelCurrent) "✓ ${opt.label}" else opt.label) },
                                                    onClick = { showModelMenu = false; scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "model").put("value", opt.id)) } },
                                                )
                                            }
                                            if (!settings?.efforts.isNullOrEmpty()) {
                                                HorizontalDivider()
                                                DropdownMenuItem(text = { Text("${t(309)}: ${settings.effortCurrent} ▸") }, onClick = { modelSubmenu = "effort" })
                                            }
                                            if (!settings?.summaries.isNullOrEmpty()) {
                                                DropdownMenuItem(text = { Text("Summary: ${settings.summaryCurrent} ▸") }, onClick = { modelSubmenu = "summary" })
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Merged circular Mic / Send / Stop button
                        val hasPayload = draft.isNotBlank() || attachments.isNotEmpty() || selectedSkills.isNotEmpty()
                        IconButton(
                            onClick = {
                                if (hasPayload) {
                                    val textToSend = draft; val filesToSend = attachments.toList(); val skillsToSend = selectedSkills.toList()
                                    draft = ""; attachments.clear(); selectedSkills.clear()
                                    scope.launch { repo.sendPrompt(textToSend, filesToSend, skillsToSend, queue = false) }
                                } else if (!transcribing) {
                                    toggleVoice { transcribed ->
                                        draft = if (draft.isBlank()) transcribed else "$draft $transcribed"
                                        repo.saveDraft(active.profileId, active.projectName, active.chatId, draft)
                                    }
                                }
                            },
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(
                                when {
                                    recording -> extra.danger
                                    hasPayload -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                            ),
                        ) {
                            when {
                                transcribing -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                recording -> Icon(Icons.Rounded.Stop, t(2021), tint = Color.White, modifier = Modifier.size(18.dp))
                                hasPayload -> Icon(Icons.AutoMirrored.Rounded.Send, t(312), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                else -> Icon(Icons.Rounded.Mic, t(2020), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStatusDialog) {
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text(t(1265)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val info = statusInfoJson
                    if (info != null) {
                        val keys = info.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            Text("$k: ${info.opt(k)}", style = MaterialTheme.typography.bodySmall)
                        }
                    } else Text(t(2028), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showStatusDialog = false }) { Text(t(27)) } },
        )
    }

    if (showSkillsDialog) {
        AlertDialog(
            onDismissRequest = { showSkillsDialog = false },
            title = { Text(t(744)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (availableSkills.isEmpty()) Text(t(2028), color = extra.subtleText)
                    availableSkills.forEach { sk ->
                        val picked = sk.path in selectedSkills
                        FilterChip(selected = picked, onClick = { if (picked) selectedSkills.remove(sk.path) else selectedSkills.add(sk.path) }, label = { Text(sk.name) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSkillsDialog = false }) { Text(t(27)) } },
        )
    }

    if (showScheduleDialog) {
        ScheduleDialog(repo, state, scheduleItems, availableSkills, recording, transcribing, ::toggleVoice, { showScheduleDialog = false }) { scheduleItems = it }
    }

    if (showBtwDialog) {
        AlertDialog(
            onDismissRequest = { showBtwDialog = false },
            title = { Text(t(2024)) },
            text = { OutlinedTextField(value = btwQuestion, onValueChange = { btwQuestion = it }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = btwQuestion.isNotBlank(), onClick = {
                    val q = btwQuestion.trim(); showBtwDialog = false
                    scope.launch {
                        val res = repo.chatCommand("btw", JSONObject().put("question", q))
                        val ans = res?.optString("answer")?.ifBlank { res.optString("text") } ?: "OK"
                        btwCardAnswer = q to ans
                    }
                }) { Text(t(312)) }
            },
            dismissButton = { TextButton(onClick = { showBtwDialog = false }) { Text(t(12)) } },
        )
    }

    editMessageTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { editMessageTarget = null },
            title = { Text(t(749)) },
            text = { OutlinedTextField(value = editMessageText, onValueChange = { editMessageText = it }, minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = editMessageText.isNotBlank(), onClick = {
                    val latest = state.chatMessages.lastOrNull()?.id ?: target.id
                    val nextText = editMessageText; editMessageTarget = null
                    scope.launch { repo.chatCommand("edit", JSONObject().put("itemId", target.id).put("latest", latest).put("text", nextText)) }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { editMessageTarget = null }) { Text(t(12)) } },
        )
    }

    editQueueTarget?.let { (q, resume, extras) ->
        val (sk, fl) = extras
        AlertDialog(
            onDismissRequest = {
                editQueueTarget = null
                if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
            },
            title = { Text(t(2038)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = editQueueText, onValueChange = { editQueueText = it }, minLines = 2, maxLines = 6, modifier = Modifier.fillMaxWidth())
                    if (fl.isNotEmpty()) Text(fl.joinToString(", ") { it.name }, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val nextText = editQueueText; editQueueTarget = null
                    scope.launch {
                        val body = JSONObject().put("itemId", q.id).put("text", nextText).put("skills", JSONArray(sk)).put("resume", resume)
                        if (fl.isNotEmpty()) body.put("files", JSONArray().apply { fl.forEach { put(it.toJson()) } })
                        repo.chatCommand("edit-queued", body)
                    }
                }) { Text(t(14)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    editQueueTarget = null
                    if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
                }) { Text(t(12)) }
            },
        )
    }

    previewImageUrl?.let { url ->
        AlertDialog(
            onDismissRequest = { previewImageUrl = null },
            text = { AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit) },
            confirmButton = { TextButton(onClick = { previewImageUrl = null }) { Text(t(27)) } },
        )
    }
}

@Composable
private fun WorkGroupCard(
    group: TimelineEntry.WorkGroup,
    expanded: Boolean,
    phaseLabel: String,
    onToggle: () -> Unit,
    expandedItems: MutableMap<String, Boolean>,
    baseUrl: String,
    projectName: String,
    t: I18n,
    onLinkClick: (String, String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onImageClick: (String) -> Unit,
) {
    val extra = LocalUtaruColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .clip(RoundedCornerShape(9.dp))
            .border(1.dp, extra.border, RoundedCornerShape(9.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = group.items.isNotEmpty(), onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (group.cooked) {
                OutcomeDot(if (group.problem) "warning" else "completed")
            } else {
                CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 1.8.dp, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = if (group.cooked) t(379).ifBlank { "Worked" } else phaseLabel.ifBlank { t(356) },
                style = MaterialTheme.typography.labelMedium,
                color = extra.subtleText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (group.items.isNotEmpty()) {
                Icon(
                    if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = extra.subtleText,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        AnimatedVisibility(visible = expanded && group.items.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 7.dp, end = 7.dp, bottom = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                group.items.forEach { item ->
                    ChatTimelineItem(
                        item = item,
                        canFork = false,
                        isIdle = true,
                        baseUrl = baseUrl,
                        projectName = projectName,
                        expanded = expandedItems[item.id] ?: false,
                        onToggleExpand = { expandedItems[item.id] = !(expandedItems[item.id] ?: false) },
                        t = t,
                        onLinkClick = onLinkClick,
                        onSaveFile = onSaveFile,
                        onImageClick = onImageClick,
                        onEdit = {},
                        onFork = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun OutcomeDot(outcome: String) {
    val extra = LocalUtaruColors.current
    val bg = when (outcome) {
        "failed" -> extra.danger
        "warning" -> extra.warnAccent
        else -> extra.ok
    }
    Box(
        modifier = Modifier.size(14.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when (outcome) {
                "failed" -> Icons.Rounded.Remove
                "warning" -> Icons.Rounded.Warning
                else -> Icons.Rounded.Check
            },
            contentDescription = null,
            tint = Color(0xFF111319),
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
private fun ChatTimelineItem(
    item: ChatMessage,
    canFork: Boolean,
    isIdle: Boolean,
    baseUrl: String,
    projectName: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    t: I18n,
    onLinkClick: (String, String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onImageClick: (String) -> Unit,
    onEdit: () -> Unit,
    onFork: () -> Unit,
) {
    val extra = LocalUtaruColors.current
    val context = LocalContext.current

    when (item.role) {
        "user" -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                item.sentAt?.let { ts ->
                    Text(
                        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts)),
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.subtleText,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = extra.userBubble,
                    modifier = Modifier.widthIn(max = 520.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (item.text.isNotEmpty()) {
                            SelectionContainer {
                                Text(item.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        if (item.files.isNotEmpty() || item.skills.isNotEmpty()) {
                            AttachmentStrip(item, baseUrl, projectName, t(2050), onLinkClick, onSaveFile, onImageClick)
                        }
                    }
                }
                // Outside actions below bubble (matches web-message-unit[data-role="user"])
                Row(
                    modifier = Modifier.padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.text.isNotEmpty()) {
                        IconButton(onClick = { copyTextToClipboard(context, "msg", item.text, t(2031)) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.ContentCopy, t(2030), tint = extra.subtleText, modifier = Modifier.size(14.dp))
                        }
                    }
                    if (item.editTurn || canFork) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Edit, t(749), tint = extra.subtleText, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        "agent" -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = extra.assistantBubble,
                    modifier = Modifier.fillMaxWidth(0.94f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (item.text.isNotEmpty()) {
                            SelectionContainer {
                                MarkdownContent(markdown = item.text, textColor = MaterialTheme.colorScheme.onSurface, onLinkClick = onLinkClick, copiedLabel = t(2031))
                            }
                        }
                        if (item.files.isNotEmpty() || item.skills.isNotEmpty()) {
                            AttachmentStrip(item, baseUrl, projectName, t(2050), onLinkClick, onSaveFile, onImageClick)
                        }
                    }
                }
                // Outside footer below bubble (matches .web-message-footer: copy + fork + duration)
                val showFork = canFork && (!item.turnId.isNullOrBlank() || !item.acpMessageId.isNullOrBlank())
                val dur = item.durationMs?.takeIf { it > 0L }
                if (item.text.isNotEmpty() || showFork || dur != null) {
                    Row(
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.text.isNotEmpty()) {
                            IconButton(onClick = { copyTextToClipboard(context, "msg", item.text, t(2031)) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.ContentCopy, t(2030), tint = extra.subtleText, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (showFork) {
                            IconButton(enabled = isIdle, onClick = onFork, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.ForkRight, t(1226), tint = extra.subtleText, modifier = Modifier.size(15.dp))
                            }
                        }
                        if (dur != null) {
                            Text(formatDuration(dur), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                        }
                    }
                }
            }
        }

        "tool" -> {
            val ack = Regex("""^Action completed[.!]?$""", RegexOption.IGNORE_CASE).matches(item.text.trim())
            val titleText = toolHeading(item, t).replace(Regex("""\s+"""), " ")
            val hasBody = (!ack && item.text.isNotBlank()) || (item.title.isNotBlank() && (titleText != item.title.trim() || item.title.length > 72))
            val outcome = when {
                isFailureStatus(item.status) -> "failed"
                item.status == "completed" || item.status == "completed_with_warnings" || (item.status.isBlank() && ack) ->
                    if (hasItemWarning(item)) "warning" else "completed"
                else -> ""
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = hasBody, onClick = onToggleExpand).padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (outcome.isNotEmpty()) OutcomeDot(outcome)
                    Text(
                        text = if (titleText.length > 72) titleText.take(71) + "…" else titleText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = extra.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!item.autoReviewDecision.isNullOrBlank()) {
                        val esc = item.autoReviewDecision == "escalated"
                        Text(
                            t(if (esc) 1253 else 1252),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (esc) extra.warnAccent else extra.ok,
                        )
                    }
                    if (hasBody) {
                        Icon(if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight, null, tint = extra.subtleText, modifier = Modifier.size(15.dp))
                    }
                }
                if (expanded && hasBody) {
                    Surface(shape = RoundedCornerShape(7.dp), color = extra.codeBackground, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Text(
                            buildString {
                                if (item.title.isNotBlank() && titleText != item.title.trim()) append(item.title).append("\n")
                                if (!ack && item.text.isNotBlank()) append(item.text)
                            }.trim().take(4000),
                            style = UtaruMonoStyle.copy(fontSize = 11.5.sp),
                            color = extra.subtleText,
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(10.dp),
                        )
                    }
                }
            }
        }

        "error" -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, extra.danger, RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(item.title.ifBlank { t(354) }, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = extra.danger)
                if (item.text.isNotBlank()) {
                    Text(item.text, style = UtaruMonoStyle.copy(fontSize = 11.5.sp), color = extra.danger)
                }
            }
        }

        "thought", "plan", "native" -> {
            val label = item.title.ifBlank { if (item.role == "thought") t(364) else if (item.role == "native") "CLI" else t(2026) }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = item.text.isNotBlank(), onClick = onToggleExpand).padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = extra.subtleText, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (item.text.isNotBlank()) Icon(if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight, null, tint = extra.subtleText, modifier = Modifier.size(14.dp))
                }
                if (expanded && item.text.isNotBlank()) {
                    MarkdownContent(markdown = item.text, textColor = extra.subtleText, onLinkClick = onLinkClick, copiedLabel = t(2031), modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun AttachmentStrip(
    item: ChatMessage,
    baseUrl: String,
    projectName: String,
    tSave: String,
    onLinkClick: (String, String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onImageClick: (String) -> Unit,
) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item.files.forEach { file ->
            val isImg = file.mime.startsWith("image/") || file.kind == "image"
            val url = resolveFileUrl(baseUrl, projectName, file)
            val path = file.url.ifBlank { "/uploads/$projectName/${file.name}" }
            if (isImg && url != null) {
                AsyncImage(model = url, contentDescription = file.name, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).clickable { onImageClick(url) })
            } else {
                AssistChip(
                    onClick = { if (url != null) onLinkClick(path, file.name) },
                    label = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = { Icon(Icons.Rounded.Download, tSave, modifier = Modifier.size(14.dp).clickable { if (url != null) onSaveFile(path, file.name) }) },
                )
            }
        }
        item.skills.forEach { sk ->
            AssistChip(onClick = {}, label = { Text("/$sk", maxLines = 1) }, leadingIcon = { Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(14.dp)) })
        }
    }
}

private fun resolveFileUrl(baseUrl: String, projectName: String, file: ChatFileRef): String? {
    if (baseUrl.isBlank()) return null
    if (file.url.startsWith("/projects/") || file.url.startsWith("/uploads/") || file.url.startsWith("/shared/public/")) return UtaruUrls.fileUrl(baseUrl, file.url)
    if (file.name.isNotBlank() && projectName.isNotBlank()) return UtaruUrls.uploadThumbnailUrl(baseUrl, projectName, file.name)
    return null
}

@Composable
private fun ApprovalCard(
    approval: ApprovalItem,
    vaultLabel: String,
    providerLabel: String,
    submitLabel: String,
    onAnswer: (Any) -> Unit,
) {
    val extra = LocalUtaruColors.current
    val isVault = approval.tone.equals("vault", ignoreCase = true) || approval.title.contains("vault", ignoreCase = true)
    val bg = if (isVault) extra.vaultBg else extra.warnBg
    val border = if (isVault) extra.vaultBorder else extra.warnBorder
    val accent = if (isVault) extra.vaultAccent else extra.warnAccent
    val answers = remember(approval.id) { mutableStateMapOf<String, String>() }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bg).border(1.dp, border, RoundedCornerShape(10.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (isVault) Icons.Rounded.VpnKey else Icons.Rounded.Warning, null, tint = accent, modifier = Modifier.size(18.dp))
            Text(approval.title.ifBlank { if (isVault) vaultLabel else providerLabel }, style = MaterialTheme.typography.titleSmall, color = accent)
        }
        if (approval.text.isNotBlank()) Text(approval.text, style = MaterialTheme.typography.bodySmall)
        approval.questions.forEach { q ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(q.prompt, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.options.forEach { opt ->
                        val picked = answers[q.id] == opt
                        FilterChip(selected = picked, onClick = { answers[q.id] = opt }, label = { Text(opt) })
                    }
                }
            }
        }
        if (approval.options.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                approval.options.forEach { opt ->
                    val isDeny = opt.kind.contains("deny", true) || opt.kind.contains("reject", true) || opt.id.contains("deny", true)
                    Button(
                        onClick = {
                            if (approval.questions.isNotEmpty()) {
                                val obj = JSONObject(); answers.forEach { (k, v) -> obj.put(k, v) }; onAnswer(obj)
                            } else onAnswer(opt.id)
                        },
                        colors = if (isDeny) ButtonDefaults.buttonColors(containerColor = extra.danger) else ButtonDefaults.buttonColors(containerColor = accent),
                    ) { Text(opt.label) }
                }
            }
        } else if (approval.questions.isNotEmpty()) {
            Button(onClick = { val obj = JSONObject(); answers.forEach { (k, v) -> obj.put(k, v) }; onAnswer(obj) }) { Text(submitLabel) }
        }
    }
}

@Composable
private fun ScheduleDialog(
    repo: UtaruRepository,
    state: AppUiState,
    items: List<ScheduleItem>,
    skills: List<SkillItem>,
    recording: Boolean,
    transcribing: Boolean,
    onToggleVoice: ((String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onUpdated: (List<ScheduleItem>) -> Unit,
) {
    val t = repo.i18n
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    val active = state.activeChat ?: return
    val settings = state.chatSettings

    var editingId by remember { mutableStateOf<String?>(null) }
    var kind by remember { mutableStateOf("timer") }
    var text by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(0) }
    var hoursDelay by remember { mutableIntStateOf(1) }
    var minutesDelay by remember { mutableIntStateOf(0) }
    var selModel by remember { mutableStateOf(settings?.modelCurrent.orEmpty()) }
    var selEffort by remember { mutableStateOf(settings?.effortCurrent.orEmpty()) }
    var selMode by remember { mutableStateOf(settings?.modeCurrent.orEmpty()) }
    val pickedSkills = remember { mutableStateListOf<String>() }
    val schedFiles = remember { mutableStateListOf<AttachmentDraft>() }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            uris.take((8 - schedFiles.size).coerceAtLeast(0)).forEach { uri ->
                readUriAsAttachment(context, uri)?.let { schedFiles.add(it) }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(715)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kind == "timer", onClick = { kind = "timer" }, label = { Text(t(717)) })
                    FilterChip(selected = kind == "time", onClick = { kind = "time" }, label = { Text(t(716)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = (if (kind == "time") hour else hoursDelay).toString(),
                        onValueChange = { v -> val n = v.filter(Char::isDigit).toIntOrNull() ?: 0; if (kind == "time") hour = n.coerceIn(0, 23) else hoursDelay = n.coerceIn(0, 168) },
                        label = { Text("h") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = (if (kind == "time") minute else minutesDelay).toString(),
                        onValueChange = { v -> val n = v.filter(Char::isDigit).toIntOrNull() ?: 0; if (kind == "time") minute = n.coerceIn(0, 59) else minutesDelay = n.coerceIn(0, 59) },
                        label = { Text("m") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (schedFiles.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        schedFiles.forEachIndexed { idx, att ->
                            AssistChip(onClick = { schedFiles.removeAt(idx) }, label = { Text(att.name, maxLines = 1) }, trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp)) })
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { filePicker.launch(arrayOf("*/*")) }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.AttachFile, t(746), modifier = Modifier.size(18.dp)) }
                    OutlinedTextField(value = text, onValueChange = { text = it }, placeholder = { Text(t(307)) }, minLines = 2, maxLines = 4, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            if (text.isBlank() && !transcribing) {
                                onToggleVoice { spoken -> text = if (text.isBlank()) spoken else "$text $spoken" }
                            } else if (text.isNotBlank() && active.chatId != null) {
                                scope.launch {
                                    val body = JSONObject().put("text", text.trim()).put("kind", kind)
                                    if (kind == "time") body.put("hour", hour).put("minute", minute) else body.put("hours", hoursDelay).put("minutes", minutesDelay)
                                    if (pickedSkills.isNotEmpty()) body.put("skills", JSONArray(pickedSkills.toList()))
                                    if (schedFiles.isNotEmpty()) body.put("files", JSONArray().apply { schedFiles.forEach { put(it.toJson()) } })
                                    if (selModel.isNotBlank()) body.put("model", selModel)
                                    if (selEffort.isNotBlank()) body.put("effort", selEffort)
                                    if (selMode.isNotBlank()) body.put("mode", selMode)
                                    val next = if (editingId == null) {
                                        body.put("project", active.projectName).put("profile", active.profileId).put("chat", active.chatId)
                                        repo.runAuthed { b, tok -> repo.api.createSchedule(b, tok, body) }
                                    } else {
                                        body.put("id", editingId)
                                        repo.runAuthed { b, tok -> JsonParsers.parseScheduleItems(repo.api.post(b, "schedule/update", tok, body)) }
                                    }
                                    if (next != null) {
                                        onUpdated(next); text = ""; editingId = null; schedFiles.clear(); pickedSkills.clear()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(if (recording) extra.danger else MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(when { recording -> Icons.Rounded.Stop; text.isNotBlank() -> Icons.AutoMirrored.Rounded.Send; else -> Icons.Rounded.Mic }, null, tint = Color.White)
                    }
                }
                if (!settings?.models.isNullOrEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings?.models.orEmpty().forEach { opt ->
                            FilterChip(selected = selModel == opt.id, onClick = { selModel = opt.id }, label = { Text(opt.label) })
                        }
                    }
                }
                if (!settings?.efforts.isNullOrEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings?.efforts.orEmpty().forEach { opt ->
                            FilterChip(selected = selEffort == opt.id, onClick = { selEffort = opt.id }, label = { Text(opt.label) })
                        }
                    }
                }
                if (!settings?.modes.isNullOrEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings?.modes.orEmpty().forEach { opt ->
                            FilterChip(selected = selMode == opt.id, onClick = { selMode = opt.id }, label = { Text(opt.label) })
                        }
                    }
                }
                if (skills.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        skills.forEach { sk ->
                            val picked = sk.path in pickedSkills
                            FilterChip(selected = picked, onClick = { if (picked) pickedSkills.remove(sk.path) else pickedSkills.add(sk.path) }, label = { Text(sk.name) })
                        }
                    }
                }
                if (items.isNotEmpty()) {
                    HorizontalDivider()
                    items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.runAt)) + " · " + item.status, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                            }
                            IconButton(onClick = { editingId = item.id; text = item.text; selModel = item.model.orEmpty(); selEffort = item.effort.orEmpty(); selMode = item.mode.orEmpty() }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val next = repo.runAuthed { b, tok -> repo.api.deleteSchedule(b, tok, item.id) }
                                    if (next != null) onUpdated(next)
                                }
                            }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t(27)) } },
    )
}

private suspend fun readUriAsAttachment(context: Context, uri: Uri): AttachmentDraft? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "file"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        if (bytes.size > 16 * 1024 * 1024) return@runCatching null
        val kind = when {
            mime.startsWith("image/") -> "image"
            mime == "application/pdf" -> "pdf"
            mime.startsWith("audio/") -> "audio"
            mime.startsWith("video/") -> "video"
            mime.startsWith("text/") || mime.contains("json") -> "text"
            else -> "file"
        }
        if (kind == "text" && bytes.size <= 180_000) AttachmentDraft(name, kind, mime, text = String(bytes, Charsets.UTF_8))
        else AttachmentDraft(name, kind, mime, dataBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP))
    }.getOrNull()
}
