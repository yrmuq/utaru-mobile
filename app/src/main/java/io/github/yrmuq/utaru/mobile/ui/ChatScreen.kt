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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.data.AgentItem
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ApprovalItem
import io.github.yrmuq.utaru.mobile.data.AttachmentDraft
import io.github.yrmuq.utaru.mobile.data.ChatFileRef
import io.github.yrmuq.utaru.mobile.data.ChatMessage
import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.QueueItem
import io.github.yrmuq.utaru.mobile.data.ScheduleItem
import io.github.yrmuq.utaru.mobile.data.ScheduleResponse
import io.github.yrmuq.utaru.mobile.data.SkillItem
import io.github.yrmuq.utaru.mobile.data.SplitChatState
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

// Exact verified IDs from English.ini:
// 356=Run command, 357=Read file, 358=Search, 359=List files, 360=Edit files,
// 361=Delete, 362=Move, 363=Fetch, 364=Compact context, 365=Image, 366=Git, 367=Run tests, 368=Build
private val toolKindLabelIds = mapOf(
    "read" to 357,
    "search" to 358,
    "webSearch" to 358,
    "list" to 359,
    "listFiles" to 359,
    "edit" to 360,
    "write" to 360,
    "delete" to 361,
    "move" to 362,
    "fetch" to 363,
    "contextCompaction" to 364,
    "imageView" to 365,
    "imageGeneration" to 365,
    "think" to 319,
    "other" to 318,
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

private fun formatElapsedClock(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    else "$m:${sec.toString().padStart(2, '0')}"
}

private fun formatMessageSentAt(ts: Long, t: I18n): String {
    val msgCal = Calendar.getInstance().apply { timeInMillis = ts }
    val nowCal = Calendar.getInstance()
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
    val sameYear = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - msgCal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "${t(375).replaceFirstChar { it.uppercase() }}, $timeStr"
        sameYear && dayDiff == 1 -> "${t(376).replaceFirstChar { it.uppercase() }}, $timeStr"
        else -> "${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(ts))}, $timeStr"
    }
}

private fun isHiddenMessage(item: ChatMessage): Boolean {
    if (item.role == "boundary") return true
    if (item.role == "tool" || item.role == "native") return false
    val hasBody = item.text.isNotBlank() || item.files.isNotEmpty() || item.skills.isNotEmpty()
    val speaker = item.role == "user" || item.role == "agent"
    return !hasBody && (speaker || item.title.isBlank())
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

@Composable
fun ChatScreen(
    state: AppUiState,
    repo: UtaruRepository,
    wideLayout: Boolean,
    onOpenSecurityJournal: () -> Unit,
    onOpenDiff: (String) -> Unit,
    onOpenOrchestrator: (String) -> Unit,
    onOpenSplitChat: (String, String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val chatTypo = LocalUtaruChatTypography.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val active = state.activeChat
    val chatScopeKey = "${active?.profileId}/${active?.projectName}/${active?.chatId}/${active?.sessionId}"
    val settings = state.chatSettings

    // Scoped per active chat so nothing leaks across chats
    var draft by remember(chatScopeKey) { mutableStateOf("") }
    val attachments = remember(chatScopeKey) { mutableStateListOf<AttachmentDraft>() }
    val selectedSkills = remember(chatScopeKey) { mutableStateListOf<String>() }
    val expandedGroups = remember(chatScopeKey) { mutableStateMapOf<String, Boolean>() }
    val expandedItems = remember(chatScopeKey) { mutableStateMapOf<String, Boolean>() }
    var btwCard by remember(chatScopeKey) { mutableStateOf<Triple<String, String?, Boolean>?>(null) } // (question, answerOrError, loading)
    var toolsTrayExpanded by remember { mutableStateOf(false) }
    var subagentsExpanded by remember(chatScopeKey) { mutableStateOf(false) }
    var swarmGoal by remember(chatScopeKey) { mutableStateOf("") }
    var stepsExpanded by remember(chatScopeKey) { mutableStateOf(false) }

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
    var scheduleResponse by remember { mutableStateOf(ScheduleResponse()) }
    var showBtwDialog by remember { mutableStateOf(false) }
    var btwQuestion by remember { mutableStateOf("") }
    var editMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editMessageText by remember { mutableStateOf("") }
    var editQueueTarget by remember { mutableStateOf<Triple<QueueItem, Boolean, Pair<List<String>, List<AttachmentDraft>>>?>(null) }
    var editQueueText by remember { mutableStateOf("") }
    var interruptConfirmQueue by remember { mutableStateOf<QueueItem?>(null) }
    var rangeEditIdx by remember { mutableStateOf<Int?>(null) }
    var rangeEditText by remember { mutableStateOf("") }
    var galleryImages by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    var recording by remember { mutableStateOf(false) }
    var transcribing by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }

    DisposableEffect(chatScopeKey) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            recorder = null
            recording = false
        }
    }

    val isBusy = isBusyStatus(state.chatInfo?.status)
    val baseUrl = repo.currentBaseUrl()
    val profileObj = state.state.profiles.firstOrNull { it.id == active?.profileId }
    val projectObj = state.state.projects.firstOrNull { it.name == active?.projectName }
    val chatObj = projectObj?.chats?.firstOrNull { it.id == active?.chatId }
    val chatTitle = if (active?.isDemo == true) t(432) else chatObj?.title?.ifBlank { t(30) } ?: active?.projectName ?: "Utaru"
    val isReadOnly = state.chatInfo?.writable == false

    // Wall-clock anchored elapsed timer (never drifts)
    val elapsedStartMs = remember(isBusy, state.chatElapsedMs) {
        if (isBusy && state.chatElapsedMs != null) System.currentTimeMillis() - state.chatElapsedMs else null
    }
    LaunchedEffect(isBusy, state.chatPhase?.startedAt, elapsedStartMs) {
        if (isBusy || state.chatPhase?.startedAt != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000)
            }
        }
    }

    LaunchedEffect(chatScopeKey) {
        if (active != null && !active.isDemo) {
            draft = repo.loadDraft(active.profileId, active.projectName, active.chatId)
            val cid = active.chatId
            if (cid != null) {
                val res = repo.runAuthed { b, tok -> repo.api.chatAgents(b, tok, active.profileId, active.projectName, cid) }
                swarmGoal = res?.optJSONObject("swarm")?.optString("goal").orEmpty()
            }
        }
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

    // Track whether the user is near the bottom sentinel item
    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount <= 1 || lastVisible >= info.totalItemsCount - 2
        }
    }
    val bottomSentinelIndex = timeline.size + (if (settings?.history == true) 1 else 0)
    LaunchedEffect(timeline.size, state.chatMessages.lastOrNull()?.text?.length) {
        if (timeline.isNotEmpty() && isNearBottom) {
            listState.scrollToItem(bottomSentinelIndex)
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            uris.take((8 - attachments.size).coerceAtLeast(0)).forEach { uri ->
                readUriAsAttachment(context, uri, settings)?.let { attachments.add(it) }
                    ?: repo.setError("UTM-009 · ${t(1335)}")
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
            repo.setError("UTM-010 · ${e.message ?: t(1257)}")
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
                val lang = state.voiceConfig.language.ifBlank { if (state.language == "ru") "ru" else "" }
                val res = repo.runAuthed { base, tok ->
                    repo.api.post(base, "voice/transcribe", tok, JSONObject().put("audio", b64).put("mime", "audio/mp4").put("language", lang))
                }
                val text = res?.optString("text").orEmpty().trim()
                if (text.isNotEmpty()) onResult(text)
            } catch (e: Exception) {
                repo.setError("UTM-011 · ${e.message ?: t(1654)}")
            } finally {
                transcribing = false
                runCatching { file.delete() }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else repo.setError("UTM-010 · ${t(1257)}")
    }

    fun toggleVoice(onResult: (String) -> Unit) {
        if (recording) stopAndTranscribe(onResult)
        else {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (ok) startRecording() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openChatLink(dest: String, label: String, saveToDownloads: Boolean = false) {
        val origin = baseUrl
        val clean = dest.trim().removePrefix("sandbox:").removePrefix("file://")
        if ((clean.startsWith("/projects/") || clean.startsWith("/uploads/") || clean.startsWith("/shared/public/")) && origin != null) {
            val fileUrl = UtaruUrls.fileUrl(origin, clean) ?: return
            val fileName = clean.substringAfterLast('/').ifBlank { label }
            scope.launch {
                val file = repo.downloadFileToCache(fileUrl, fileName) ?: return@launch
                if (saveToDownloads) {
                    val saved = saveFileToDownloads(context, file)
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
        } else if (dest.startsWith("https://") || dest.startsWith("http://") || dest.startsWith("mailto:")) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, dest.toUri())) }
        }
    }

    fun submitComposer(queue: Boolean) {
        if (active == null) return
        val raw = draft.trim()
        // Intercept slash commands in composer
        if (!queue && attachments.isEmpty() && selectedSkills.isEmpty() && raw.startsWith("/")) {
            val parts = raw.substring(1).split(Regex("\\s+"), limit = 2)
            val cmdName = parts[0].lowercase()
            val cmdArg = parts.getOrNull(1).orEmpty().trim()
            when {
                cmdName == "btw" && cmdArg.isNotBlank() -> {
                    draft = ""
                    btwCard = Triple(cmdArg, null, true)
                    scope.launch {
                        val res = repo.chatCommand("btw", JSONObject().put("question", cmdArg))
                        val ans = res?.optString("answer")?.ifBlank { res.optString("text") }
                        btwCard = Triple(cmdArg, ans ?: repo.ui.value.error ?: t(1324), false)
                    }
                    return
                }
                cmdName == "diff" -> {
                    draft = ""
                    onOpenDiff(active.projectName)
                    return
                }
                cmdName == "thinking" -> {
                    draft = ""
                    scope.launch { repo.chatCommand("command", JSONObject().put("name", "thinking").put("text", cmdArg)) }
                    return
                }
                settings?.commands?.any { it.equals(cmdName, ignoreCase = true) } == true -> {
                    draft = ""
                    scope.launch { repo.chatCommand("command", JSONObject().put("name", cmdName).put("text", cmdArg)) }
                    return
                }
            }
        }
        val textToSend = draft
        val filesToSend = attachments.toList()
        val skillsToSend = selectedSkills.toList()
        draft = ""
        attachments.clear()
        selectedSkills.clear()
        scope.launch { repo.sendPrompt(textToSend, filesToSend, skillsToSend, queue = queue) }
    }

    UtaruBackgroundBox(modifier = modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        if (active == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(t(11), style = MaterialTheme.typography.bodyMedium, color = p.bgInk.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
            }
            return@UtaruBackgroundBox
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Transcript area with floating #active-session-bar capsules on top!
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 52.dp, bottom = 12.dp, start = 9.dp, end = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (settings?.history == true) {
                        item(key = "load-history") {
                            Box(modifier = Modifier.widthIn(max = 830.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                UtaruActionButton(onClick = { scope.launch { repo.chatCommand("history") } }) {
                                    Text(t(317), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    items(timeline, key = { it.key }) { entry ->
                        Box(modifier = Modifier.widthIn(max = 830.dp).fillMaxWidth()) {
                            when (entry) {
                                is TimelineEntry.Single -> {
                                    val allowEdit = !isBusy && state.chatQueued.isEmpty() && state.chatApprovals.isEmpty() &&
                                        (entry.item.editTurn || (settings?.canFork == true && settings.provider == "antigravity"))
                                    ChatTimelineItem(
                                        item = entry.item,
                                        allowEdit = allowEdit,
                                        canFork = settings?.canFork == true,
                                        isIdle = !isBusy,
                                        baseUrl = baseUrl.orEmpty(),
                                        projectName = active.projectName,
                                        expanded = expandedItems[entry.item.id] ?: false,
                                        onToggleExpand = { expandedItems[entry.item.id] = !(expandedItems[entry.item.id] ?: false) },
                                        t = t,
                                        onLinkClick = { d, l -> openChatLink(d, l, false) },
                                        onSaveFile = { d, l -> openChatLink(d, l, true) },
                                        onImageClick = { url -> galleryImages = listOf(url) to 0 },
                                        onEdit = { editMessageTarget = entry.item; editMessageText = entry.item.text },
                                        onFork = { scope.launch { repo.chatCommand("fork", JSONObject().put("itemId", entry.item.id)) } },
                                    )
                                }
                                is TimelineEntry.WorkGroup -> {
                                    // Web collapses active work groups by default unless user toggles them open
                                    val isOpen = expandedGroups[entry.key] ?: false
                                    val phaseText = if (!entry.cooked) t.localizePhase(state.chatPhase).ifBlank { t(378) } else ""
                                    val phaseSec = state.chatPhase?.startedAt?.let { ((nowMs - it) / 1000L).toInt().coerceAtLeast(0) }
                                    WorkGroupCard(
                                        group = entry,
                                        expanded = isOpen,
                                        phaseLabel = phaseText,
                                        phaseSec = phaseSec,
                                        onToggle = { expandedGroups[entry.key] = !isOpen },
                                        expandedItems = expandedItems,
                                        baseUrl = baseUrl.orEmpty(),
                                        projectName = active.projectName,
                                        t = t,
                                        onLinkClick = { d, l -> openChatLink(d, l, false) },
                                        onSaveFile = { d, l -> openChatLink(d, l, true) },
                                        onImageClick = { url -> galleryImages = listOf(url) to 0 },
                                    )
                                }
                            }
                        }
                    }

                    // Bottom sentinel so scrollToItem always lands at the true bottom of tall streaming replies
                    item(key = "bottom-sentinel") {
                        Spacer(Modifier.height(2.dp))
                    }
                }

                // Floating twin-capsule #active-session-bar (75% header opacity)
                Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left capsule: #active-session-identity
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .height(38.dp)
                                .clip(RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp))
                                .background(p.header.copy(alpha = 0.78f))
                                .padding(start = 10.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (profileObj != null) {
                                UtaruAccountAvatar(profileObj.avatar, profileObj.provider, baseUrl, size = 18.dp)
                            }
                            Text(
                                text = listOfNotNull(
                                    profileObj?.label,
                                    active.projectName,
                                    chatTitle.takeIf { it != active.projectName },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = p.headerInk.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isReadOnly) {
                                Text(t(31), style = MaterialTheme.typography.labelSmall, color = p.headerInk.muted)
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        // Right capsule: #active-session-tools with sliding triangle tray
                        Row(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp))
                                .background(p.header.copy(alpha = 0.78f))
                                .padding(start = if (toolsTrayExpanded) 10.dp else 6.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AnimatedVisibility(visible = toolsTrayExpanded) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (!settings?.commands.isNullOrEmpty()) {
                                        Box {
                                            UtaruActionButton(
                                                onClick = { showCommandsMenu = true },
                                                padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp),
                                            ) { Text(t(311), style = MaterialTheme.typography.labelMedium) }
                                            DropdownMenu(expanded = showCommandsMenu, onDismissRequest = { showCommandsMenu = false }, modifier = Modifier.background(p.submenu)) {
                                                settings?.commands.orEmpty().forEach { cmd ->
                                                    DropdownMenuItem(
                                                        text = { Text("/$cmd", style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                        onClick = {
                                                            showCommandsMenu = false
                                                            scope.launch { repo.chatCommand("command", JSONObject().put("name", cmd).put("text", "")) }
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (!active.isDemo) {
                                        UtaruActionButton(
                                            onClick = { onOpenDiff(active.projectName) },
                                            padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp),
                                        ) { Text(t(1227), style = MaterialTheme.typography.labelMedium) }
                                    }
                                    if (settings?.canFork == true) {
                                        UtaruActionButton(
                                            enabled = !isBusy,
                                            onClick = { scope.launch { repo.chatCommand("fork") } },
                                            padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp),
                                        ) { Text(t(1225), style = MaterialTheme.typography.labelMedium) }
                                    }
                                    UtaruIconBtn(onClick = { btwQuestion = ""; showBtwDialog = true }, size = 26.dp) {
                                        Icon(Icons.Rounded.HelpOutline, t(1254), tint = p.headerInk.fg, modifier = Modifier.size(16.dp))
                                    }
                                    UtaruIconBtn(onClick = { scope.launch { repo.stopActiveSession() } }, size = 26.dp) {
                                        Icon(Icons.Rounded.Close, t(741), tint = p.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            UtaruIconBtn(onClick = { toolsTrayExpanded = !toolsTrayExpanded }, size = 26.dp) {
                                Text(if (toolsTrayExpanded) "▸" else "◂", fontSize = 11.sp, color = p.headerInk.fg)
                            }

                            if (!active.isDemo) {
                                UtaruIconBtn(
                                    onClick = {
                                        val sid = active.sessionId ?: return@UtaruIconBtn
                                        scope.launch {
                                            statusInfoJson = repo.runAuthed { b, tok -> repo.api.get(b, "chat/status?id=${UtaruUrls.encodeSegment(sid)}", tok) }
                                            showStatusDialog = true
                                        }
                                    },
                                    size = 26.dp,
                                ) {
                                    Icon(Icons.Rounded.Info, t(1265), tint = p.headerInk.fg, modifier = Modifier.size(17.dp))
                                }
                            }

                            Box {
                                UtaruIconBtn(onClick = onOpenSecurityJournal, size = 26.dp) {
                                    Icon(
                                        Icons.Rounded.Security,
                                        t(1113),
                                        tint = if (state.state.securityUnread > 0) p.warning else p.headerInk.fg,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                if (state.state.securityUnread > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.error)
                                            .padding(horizontal = 3.dp),
                                    ) {
                                        Text(
                                            text = if (state.state.securityUnread > 99) "99+" else "${state.state.securityUnread}",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = p.errorInk.fg,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Subagents & Swarm bar (#web-chat-agents)
                    if (state.chatAgents.isNotEmpty()) {
                        val activeCount = state.chatAgents.count { isBusyStatus(it.status) }
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .widthIn(max = 830.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(p.windows.copy(alpha = 0.94f))
                                .border(1.dp, p.border, RoundedCornerShape(9.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { subagentsExpanded = !subagentsExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                UtaruTreeCaret(expanded = subagentsExpanded, color = p.windowInk.muted)
                                Text(
                                    t(1329, "active" to activeCount, "total" to state.chatAgents.size),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = p.windowInk.fg,
                                )
                                if (swarmGoal.isNotBlank()) {
                                    Text(
                                        "· $swarmGoal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.windowInk.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (subagentsExpanded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    state.chatAgents.forEach { ag ->
                                        val clickableSub = !ag.chatId.isNullOrBlank()
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(p.buttons)
                                                .border(1.dp, p.border, RoundedCornerShape(999.dp))
                                                .clickable(enabled = clickableSub) {
                                                    val cid = ag.chatId ?: return@clickable
                                                    val pid = ag.profile ?: active.profileId
                                                    val prj = ag.project ?: active.projectName
                                                    if (wideLayout) onOpenSplitChat(pid, prj, cid)
                                                    else repo.openChat(pid, prj, cid)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            UtaruActivityDot(ag.status, activeColor = p.buttonsInk.fg, mutedColor = p.buttonsInk.muted)
                                            Text(ag.title.ifBlank { ag.role }, style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.fg, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Error banner if present
                    if (!state.error.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                .widthIn(max = 830.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(p.status)
                                .border(1.dp, p.error, RoundedCornerShape(7.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(state.error, style = MaterialTheme.typography.bodySmall, color = p.error, modifier = Modifier.weight(1f))
                            UtaruIconBtn(onClick = { repo.clearMessages() }, size = 22.dp) {
                                Icon(Icons.Rounded.Close, t(27), tint = p.error, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // --- Dock below transcript (never overlaps messages!) ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // #web-chat-overlay row: [sticky status] | [centered ↓ jump] | [amber Stop + timer]
                val statusNotice = when {
                    state.chatInfo?.connecting == true -> t(1327)
                    state.chatConnection == "reconnecting" -> t(1320)
                    state.offlineMode -> t(1319)
                    isBusy && !isNearBottom -> t.localizePhase(state.chatPhase).ifBlank { t(378) }
                    else -> ""
                }
                val showJump = !isNearBottom && timeline.size > 2
                if (statusNotice.isNotBlank() || showJump || isBusy) {
                    Row(
                        modifier = Modifier.widthIn(max = 830.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (statusNotice.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.windows)
                                        .border(1.dp, p.border, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (isBusy) UtaruActivityDot("working", activeColor = p.windowInk.fg, mutedColor = p.windowInk.muted)
                                    Text(statusNotice, style = MaterialTheme.typography.labelMedium, color = p.windowInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        if (showJump) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(p.input)
                                    .border(1.dp, p.border, CircleShape)
                                    .clickable { scope.launch { listState.animateScrollToItem(bottomSentinelIndex) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, t(374), tint = p.inputInk.fg, modifier = Modifier.size(18.dp))
                            }
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            if (isBusy) {
                                val elapsedSec = elapsedStartMs?.let { ((nowMs - it) / 1000L).toInt().coerceAtLeast(0) }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.warning)
                                        .border(1.dp, p.warning.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                        .clickable { scope.launch { repo.chatCommand("cancel") } }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (elapsedSec != null) {
                                        Text(formatElapsedClock(elapsedSec), style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.warningInk.fg)
                                    }
                                    Text(t(313), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = p.warningInk.fg)
                                }
                            }
                        }
                    }
                }

                // #web-chat-steps (collapsible with done/total)
                if (state.chatSteps.isNotEmpty() && state.density != "minimal") {
                    val done = state.chatSteps.count { it.status == "done" }
                    Column(
                        modifier = Modifier
                            .widthIn(max = 830.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.input)
                            .border(1.dp, p.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { stepsExpanded = !stepsExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UtaruTreeCaret(expanded = stepsExpanded, color = p.inputInk.muted)
                            Text(t(1248, "done" to done, "total" to state.chatSteps.size), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = p.inputInk.fg)
                        }
                        if (stepsExpanded) {
                            state.chatSteps.take(7).forEach { step ->
                                val (mark, col) = when (step.status) {
                                    "done" -> "✓" to p.success
                                    "in_progress" -> "●" to p.link
                                    "failed" -> "✕" to p.error
                                    "skipped" -> "–" to p.inputInk.muted
                                    else -> "○" to p.inputInk.muted
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                    Text(mark, fontSize = 11.sp, color = col, modifier = Modifier.width(12.dp))
                                    Text(
                                        step.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (step.status == "done") p.inputInk.muted else p.inputInk.fg,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (state.chatSteps.size > 7) {
                                Text("+${state.chatSteps.size - 7}", style = MaterialTheme.typography.labelSmall, color = p.inputInk.muted)
                            }
                        }
                    }
                }

                // #web-chat-btw card (Markdown rendered)
                btwCard?.let { (q, ans, loadingBtw) ->
                    Column(
                        modifier = Modifier
                            .widthIn(max = 830.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.windows)
                            .border(1.dp, p.link.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t(1254), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = p.windowInk.fg)
                            UtaruIconBtn(onClick = { btwCard = null }, size = 22.dp) {
                                Icon(Icons.Rounded.Close, t(27), tint = p.windowInk.muted, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(q, style = MaterialTheme.typography.bodySmall, color = p.windowInk.muted)
                        if (loadingBtw) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = p.link)
                        } else if (!ans.isNullOrBlank()) {
                            Box(modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                                SelectionContainer {
                                    MarkdownContent(
                                        markdown = ans,
                                        textColor = p.windowInk.fg,
                                        baseStyle = chatTypo.workCode,
                                        baseUrl = baseUrl,
                                        projectName = active.projectName,
                                        onLinkClick = { d, l -> openChatLink(d, l, false) },
                                        copiedLabel = t(43),
                                    )
                                }
                            }
                        }
                    }
                }

                // #web-chat-queue
                if (state.chatQueued.isNotEmpty() || state.chatQueuePaused) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 830.dp)
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (state.chatQueuePaused) {
                            UtaruActionButton(onClick = { scope.launch { repo.chatCommand("resume-queue") } }) {
                                Text(t(1308), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        state.chatQueued.forEach { q ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.approval)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(t(1304), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = p.link)
                                val summaryText = buildString {
                                    append(q.text)
                                    if (q.files.isNotEmpty()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(q.files.joinToString(", "))
                                    }
                                }
                                Text(summaryText, style = MaterialTheme.typography.bodySmall, color = p.approvalInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (q.editable && !q.locked) {
                                    UtaruIconBtn(onClick = {
                                        scope.launch {
                                            val res = repo.chatCommand("get-queued", JSONObject().put("itemId", q.id))
                                            if (res != null) {
                                                val sk = res.optJSONArray("skills")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty()
                                                val fl = res.optJSONArray("files")?.let { a ->
                                                    List(a.length()) { i ->
                                                        val fo = a.optJSONObject(i) ?: return@List null
                                                        AttachmentDraft(fo.optString("name"), fo.optString("kind"), fo.optString("mime"), fo.optString("text").takeIf { it.isNotEmpty() }, fo.optString("data").takeIf { it.isNotEmpty() }, fo.optString("range").takeIf { it.isNotEmpty() })
                                                    }.filterNotNull()
                                                }.orEmpty()
                                                editQueueTarget = Triple(q, res.optBoolean("resume"), sk to fl)
                                                editQueueText = res.optString("text", q.text)
                                            }
                                        }
                                    }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(1306), tint = p.approvalInk.muted, modifier = Modifier.size(14.dp)) }
                                }
                                UtaruIconBtn(onClick = {
                                    if (q.interrupt || isBusy) {
                                        interruptConfirmQueue = q
                                    } else {
                                        scope.launch {
                                            val payload = JSONObject().put("itemId", q.id).put("interrupt", false)
                                            state.chatTurnId?.let { payload.put("turnId", it) }
                                            repo.chatCommand("send-queued", payload)
                                        }
                                    }
                                }, size = 24.dp) { Icon(Icons.Rounded.PlayArrow, t(1309), tint = p.approvalInk.fg, modifier = Modifier.size(15.dp)) }
                                UtaruIconBtn(onClick = { scope.launch { repo.chatCommand("cancel-queued", JSONObject().put("itemId", q.id)) } }, size = 24.dp) {
                                    Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                // #web-chat-approvals (Vault blue vs Provider amber)
                if (state.chatApprovals.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 830.dp)
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.chatApprovals.forEach { approval ->
                            ApprovalCard(approval = approval, t = t) { answer ->
                                scope.launch {
                                    val payload = JSONObject().put("request", approval.id)
                                    payload.put("answer", answer)
                                    repo.chatCommand("answer", payload)
                                }
                            }
                        }
                    }
                }

                // Floating #web-chat-input-panel (rounded 26dp pill matching web 30px!)
                Surface(
                    modifier = Modifier
                        .widthIn(max = 830.dp)
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = p.input,
                    border = BorderStroke(1.dp, p.border),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Attachment & skill strip (#web-chat-files)
                        if (attachments.isNotEmpty() || selectedSkills.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 14.dp, end = 14.dp, top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                attachments.forEachIndexed { idx, att ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(p.buttons)
                                            .border(1.dp, p.border, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(att.name, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = p.buttonsInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                                        if (att.kind in setOf("pdf", "audio", "video", "file")) {
                                            Text(
                                                text = att.range?.takeIf { it.isNotBlank() } ?: t(1312),
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                                color = p.link,
                                                modifier = Modifier.clickable {
                                                    rangeEditIdx = idx
                                                    rangeEditText = att.range.orEmpty()
                                                },
                                            )
                                        }
                                        Icon(
                                            Icons.Rounded.Close,
                                            t(27),
                                            tint = p.error,
                                            modifier = Modifier.size(16.dp).clickable { attachments.removeAt(idx) },
                                        )
                                    }
                                }
                                selectedSkills.forEachIndexed { idx, skillPath ->
                                    val label = skillPath.substringBeforeLast("/SKILL.md").substringAfterLast('/')
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(p.link.copy(alpha = 0.12f))
                                            .border(1.dp, p.link.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.Extension, null, tint = p.link, modifier = Modifier.size(15.dp))
                                        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = p.inputInk.fg)
                                        Icon(
                                            Icons.Rounded.Close,
                                            t(27),
                                            tint = p.inputInk.muted,
                                            modifier = Modifier.size(16.dp).clickable { selectedSkills.removeAt(idx) },
                                        )
                                    }
                                }
                            }
                        }

                        // Text input area (#web-chat-input, JetBrains Mono)
                        val composerTextSize = (state.chatFontSize + 2).coerceAtLeast(15).sp
                        val composerTextStyle = chatTypo.body.copy(
                            fontSize = composerTextSize,
                            lineHeight = (composerTextSize.value * 1.42f).sp,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp, max = 168.dp)
                                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp),
                        ) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = when {
                                        recording -> t(1256)
                                        transcribing -> t(1280)
                                        else -> t(307)
                                    },
                                    style = composerTextStyle,
                                    color = p.inputInk.muted,
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = {
                                    draft = it
                                    if (!active.isDemo) repo.saveDraft(active.profileId, active.projectName, active.chatId, it)
                                },
                                textStyle = composerTextStyle.copy(color = p.inputInk.fg),
                                cursorBrush = SolidColor(p.inputInk.fg),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // #web-chat-toolbar: [+] [Clock] [Queue?] ... [ModeShield] [Model · Effort] [Send/Mic]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // [+] (clean plus button without dropdown caret)
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { showAddMenu = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Add, t(746), tint = p.inputInk.fg, modifier = Modifier.size(24.dp))
                                }
                                DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }, modifier = Modifier.background(p.submenu)) {
                                    DropdownMenuItem(
                                        text = { Text(t(743), style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.fg) },
                                        leadingIcon = { Icon(Icons.Rounded.AttachFile, null, tint = p.submenuInk.fg, modifier = Modifier.size(18.dp)) },
                                        onClick = { showAddMenu = false; filePicker.launch(arrayOf("*/*")) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t(744), style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.fg) },
                                        leadingIcon = { Icon(Icons.Rounded.Extension, null, tint = p.submenuInk.fg, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            showAddMenu = false
                                            scope.launch {
                                                availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                                                showSkillsDialog = true
                                            }
                                        },
                                    )
                                }
                            }

                            // Schedule clock button with centered count / ! inside circle
                            if (!active.isDemo && active.chatId != null) {
                                val schedPending = state.chatScheduledPending
                                val schedMissed = state.chatScheduledMissed
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            scope.launch {
                                                val chatId = active.chatId
                                                scheduleResponse = repo.runAuthed { b, tok ->
                                                    repo.api.getSchedule(b, tok, active.profileId, active.projectName, chatId)
                                                } ?: ScheduleResponse()
                                                availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                                                showScheduleDialog = true
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (schedMissed > 0 || schedPending > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .border(1.7.dp, if (schedMissed > 0) p.error else p.inputInk.fg, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (schedMissed > 0) "!" else "$schedPending",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (schedMissed > 0) p.error else p.inputInk.fg,
                                            )
                                        }
                                    } else {
                                        Icon(Icons.Rounded.Schedule, t(715), tint = p.inputInk.fg, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            // Right controls (#web-chat-send-controls)
                            val hasPayload = draft.isNotBlank() || attachments.isNotEmpty() || selectedSkills.isNotEmpty()
                            if (isBusy && hasPayload) {
                                UtaruActionButton(
                                    onClick = { submitComposer(queue = true) },
                                    padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) { Text(t(1304), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)) }
                            }

                            // Mode shield (#web-chat-mode)
                            if (!settings?.modes.isNullOrEmpty()) {
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable { showModeMenu = true },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        UtaruModeShield(modeId = settings?.modeCurrent.orEmpty(), surfaceColor = p.input, size = 23.dp)
                                    }
                                    DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }, modifier = Modifier.background(p.submenu)) {
                                        settings?.modes.orEmpty().forEach { opt ->
                                            val cur = opt.id == settings?.modeCurrent
                                            DropdownMenuItem(
                                                leadingIcon = { UtaruModeShield(modeId = opt.id, surfaceColor = p.submenu, size = 18.dp) },
                                                text = {
                                                    Text(
                                                        opt.label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal),
                                                        color = if (cur) p.selectedInk.fg else p.submenuInk.fg,
                                                    )
                                                },
                                                onClick = {
                                                    showModeMenu = false
                                                    scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "mode").put("value", opt.id)) }
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // Model + Effort selector (#web-chat-model)
                            if (!settings?.models.isNullOrEmpty()) {
                                val sortedModels = remember(settings?.models) { ModelLabelFormatter.sortModels(settings?.models.orEmpty()) }
                                val currentModelObj = sortedModels.firstOrNull { it.id == settings?.modelCurrent }
                                val formattedModel = ModelLabelFormatter.format(currentModelObj?.label ?: settings?.modelCurrent)
                                val effortShort = settings?.effortCurrent?.takeIf { it.isNotBlank() && settings.efforts.isNotEmpty() }?.let { t.localizeEffort(it) }
                                val buttonLabel = listOfNotNull(formattedModel.takeIf { it.isNotBlank() }, effortShort).joinToString(" ")
                                val allowedEfforts = remember(settings?.efforts, currentModelObj) {
                                    val all = ModelLabelFormatter.sortEfforts(settings?.efforts.orEmpty())
                                    val supported = currentModelObj?.efforts.orEmpty()
                                    if (supported.isEmpty()) all else all.filter { it.id in supported }
                                }
                                Box {
                                    Text(
                                        text = buttonLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                        color = p.inputInk.fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .widthIn(max = 200.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { modelSubmenu = "root"; showModelMenu = true }
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                    )
                                    DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }, modifier = Modifier.background(p.submenu)) {
                                        when (modelSubmenu) {
                                            "effort" -> {
                                                DropdownMenuItem(
                                                    text = { Text("← ${t(309)}", style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.muted) },
                                                    onClick = { modelSubmenu = "root" },
                                                )
                                                allowedEfforts.forEach { opt ->
                                                    val cur = opt.id == settings?.effortCurrent
                                                    DropdownMenuItem(
                                                        text = { Text((if (cur) "✓ " else "") + t.localizeEffort(opt.id), style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.fg) },
                                                        onClick = {
                                                            showModelMenu = false
                                                            scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "effort").put("value", opt.id)) }
                                                        },
                                                    )
                                                }
                                            }
                                            "summary" -> {
                                                DropdownMenuItem(
                                                    text = { Text("← ${t(1220)}", style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.muted) },
                                                    onClick = { modelSubmenu = "root" },
                                                )
                                                settings?.summaries.orEmpty().forEach { opt ->
                                                    val cur = opt.id == settings?.summaryCurrent
                                                    DropdownMenuItem(
                                                        text = { Text((if (cur) "✓ " else "") + t.localizeSummary(opt.id), style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.fg) },
                                                        onClick = {
                                                            showModelMenu = false
                                                            scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "summary").put("value", opt.id)) }
                                                        },
                                                    )
                                                }
                                            }
                                            else -> {
                                                sortedModels.forEach { opt ->
                                                    val cur = opt.id == settings?.modelCurrent
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                (if (cur) "✓ " else "") + ModelLabelFormatter.format(opt.label.ifBlank { opt.id }),
                                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal),
                                                                color = p.submenuInk.fg,
                                                            )
                                                        },
                                                        onClick = {
                                                            showModelMenu = false
                                                            scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "model").put("value", opt.id)) }
                                                        },
                                                    )
                                                }
                                                if (allowedEfforts.isNotEmpty()) {
                                                    UtaruDivider()
                                                    DropdownMenuItem(
                                                        text = { Text("${t(309)}: ${t.localizeEffort(settings?.effortCurrent.orEmpty())} ▸", style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.fg) },
                                                        onClick = { modelSubmenu = "effort" },
                                                    )
                                                }
                                                if (!settings?.summaries.isNullOrEmpty()) {
                                                    DropdownMenuItem(
                                                        text = { Text("${t(1220)}: ${t.localizeSummary(settings?.summaryCurrent.orEmpty())} ▸", style = MaterialTheme.typography.bodyMedium, color = p.submenuInk.fg) },
                                                        onClick = { modelSubmenu = "summary" },
                                                    )
                                                }
                                                if (profileObj?.provider == "antigravity" && !active.isDemo) {
                                                    UtaruDivider()
                                                    DropdownMenuItem(
                                                        text = { Text(t(1273), style = MaterialTheme.typography.bodyMedium, color = p.link) },
                                                        onClick = { showModelMenu = false; onOpenOrchestrator(profileObj.id) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Circular 38dp Send (Up Arrow) / Pulsing Mic button
                            val voiceAvailable = state.voiceConfig.engine == "custom" && state.voiceConfig.url.isNotBlank()
                            val pulseAlpha = if (recording) {
                                val tr = rememberInfiniteTransition(label = "voicePulse")
                                tr.animateFloat(
                                    initialValue = 1f,
                                    targetValue = 0.45f,
                                    animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
                                    label = "pulse",
                                ).value
                            } else 1f
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            recording -> p.error
                                            hasPayload -> p.accent
                                            voiceAvailable -> p.buttons
                                            else -> p.accent.copy(alpha = 0.45f)
                                        },
                                    )
                                    .clickable(enabled = recording || hasPayload || (voiceAvailable && !transcribing)) {
                                        when {
                                            recording -> toggleVoice { transcribed ->
                                                draft = if (draft.isBlank()) transcribed else "$draft $transcribed"
                                                if (!active.isDemo) repo.saveDraft(active.profileId, active.projectName, active.chatId, draft)
                                            }
                                            hasPayload -> submitComposer(queue = false)
                                            voiceAvailable && !transcribing -> toggleVoice { transcribed ->
                                                draft = if (draft.isBlank()) transcribed else "$draft $transcribed"
                                                if (!active.isDemo) repo.saveDraft(active.profileId, active.projectName, active.chatId, draft)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    transcribing -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = p.accentInk.fg)
                                    recording -> Icon(Icons.Rounded.Stop, t(1256), tint = p.errorInk.fg, modifier = Modifier.size(21.dp))
                                    hasPayload || !voiceAvailable -> Icon(Icons.Rounded.ArrowUpward, t(312), tint = p.accentInk.fg, modifier = Modifier.size(22.dp))
                                    else -> Icon(Icons.Rounded.Mic, t(1255), tint = p.buttonsInk.fg, modifier = Modifier.size(21.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Structured Chat Status Dialog (zero raw JSON!) ---
    if (showStatusDialog && active != null) {
        ChatStatusDialog(
            info = statusInfoJson,
            projectName = active.projectName,
            repo = repo,
            onDismiss = { showStatusDialog = false },
            onReload = {
                val sid = active.sessionId ?: return@ChatStatusDialog
                scope.launch {
                    statusInfoJson = repo.runAuthed { b, tok -> repo.api.get(b, "chat/status?id=${UtaruUrls.encodeSegment(sid)}", tok) }
                }
            },
        )
    }

    // Skills picker dialog
    if (showSkillsDialog) {
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { showSkillsDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(744), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (availableSkills.isEmpty()) Text(t(745), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    availableSkills.forEach { sk ->
                        val picked = sk.path in selectedSkills
                        UtaruActionButton(
                            onClick = { if (picked) selectedSkills.remove(sk.path) else selectedSkills.add(sk.path) },
                            selected = picked,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text((if (picked) "✓ " else "") + sk.name, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            },
            confirmButton = { UtaruActionButton(onClick = { showSkillsDialog = false }) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Attachment range dialog
    rangeEditIdx?.let { idx ->
        val winInk = p.windowInk
        val att = attachments.getOrNull(idx)
        val hintText = when (att?.kind) {
            "audio", "video" -> t(1315)
            else -> t(1313)
        }
        AlertDialog(
            onDismissRequest = { rangeEditIdx = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1312), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(hintText, style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    UtaruInputField(value = rangeEditText, onValueChange = { rangeEditText = it }, placeholder = "1-5")
                }
            },
            confirmButton = {
                UtaruActionButton(accent = true, onClick = {
                    if (idx in attachments.indices) {
                        attachments[idx] = attachments[idx].copy(range = rangeEditText.trim().takeIf { it.isNotEmpty() })
                    }
                    rangeEditIdx = null
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { rangeEditIdx = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Schedule dialog (server clock + edit preserves files/skills + exact time default)
    if (showScheduleDialog) {
        ScheduleDialog(
            repo = repo,
            state = state,
            initialResponse = scheduleResponse,
            availableSkills = availableSkills,
            onDismiss = { showScheduleDialog = false },
            onUpdated = { scheduleResponse = it },
        )
    }

    // /btw dialog
    if (showBtwDialog) {
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { showBtwDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1254), style = MaterialTheme.typography.titleSmall) },
            text = { UtaruInputField(value = btwQuestion, onValueChange = { btwQuestion = it }, singleLine = false, minLines = 2, maxLines = 4, placeholder = t(307)) },
            confirmButton = {
                UtaruActionButton(enabled = btwQuestion.isNotBlank(), accent = true, onClick = {
                    val q = btwQuestion.trim(); showBtwDialog = false
                    btwCard = Triple(q, null, true)
                    scope.launch {
                        val res = repo.chatCommand("btw", JSONObject().put("question", q))
                        val ans = res?.optString("answer")?.ifBlank { res.optString("text") }
                        btwCard = Triple(q, ans ?: repo.ui.value.error ?: t(1324), false)
                    }
                }) { Text(t(312), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showBtwDialog = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Edit user message dialog (with t(750) and t(751) warnings!)
    editMessageTarget?.let { target ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { editMessageTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(749), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(750), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    if (target.files.isNotEmpty()) {
                        Text(t(751), style = MaterialTheme.typography.bodySmall, color = p.warning)
                    }
                    UtaruInputField(value = editMessageText, onValueChange = { editMessageText = it }, singleLine = false, minLines = 3, maxLines = 8)
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = editMessageText.isNotBlank(), accent = true, onClick = {
                    val latest = state.chatMessages.lastOrNull()?.id ?: target.id
                    val nextText = editMessageText; editMessageTarget = null
                    scope.launch { repo.chatCommand("edit", JSONObject().put("itemId", target.id).put("latest", latest).put("text", nextText)) }
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { editMessageTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Edit queued message dialog
    editQueueTarget?.let { (q, resume, extras) ->
        val winInk = p.windowInk
        val (sk, fl) = extras
        AlertDialog(
            onDismissRequest = {
                editQueueTarget = null
                if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
            },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1306), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UtaruInputField(value = editQueueText, onValueChange = { editQueueText = it }, singleLine = false, minLines = 2, maxLines = 6)
                    if (fl.isNotEmpty()) Text(fl.joinToString(", ") { it.name }, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
            },
            confirmButton = {
                UtaruActionButton(accent = true, onClick = {
                    val nextText = editQueueText; editQueueTarget = null
                    scope.launch {
                        val body = JSONObject().put("itemId", q.id).put("text", nextText).put("skills", JSONArray(sk)).put("resume", resume)
                        if (fl.isNotEmpty()) body.put("files", JSONArray().apply { fl.forEach { put(it.toJson()) } })
                        repo.chatCommand("edit-queued", body)
                    }
                }) { Text(t(1305), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = {
                UtaruActionButton(onClick = {
                    editQueueTarget = null
                    if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
                }) { Text(t(1307), style = MaterialTheme.typography.bodySmall) }
            },
        )
    }

    // Interrupt confirmation for queued message
    interruptConfirmQueue?.let { q ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { interruptConfirmQueue = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1310), style = MaterialTheme.typography.titleSmall) },
            text = { Text(t(1311), style = MaterialTheme.typography.bodySmall, color = winInk.muted) },
            confirmButton = {
                UtaruActionButton(accent = true, onClick = {
                    interruptConfirmQueue = null
                    scope.launch {
                        val payload = JSONObject().put("itemId", q.id).put("interrupt", true)
                        state.chatTurnId?.let { payload.put("turnId", it) }
                        repo.chatCommand("send-queued", payload)
                    }
                }) { Text(t(1309), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { interruptConfirmQueue = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Zoomable Image Gallery Dialog
    galleryImages?.let { (urls, startIdx) ->
        ZoomableGalleryDialog(
            urls = urls,
            startIndex = startIdx,
            t = t,
            onDownload = { url ->
                scope.launch {
                    val f = repo.downloadFileToCache(url, url.substringAfterLast('/').ifBlank { "image.png" }) ?: return@launch
                    val saved = saveFileToDownloads(context, f)
                    Toast.makeText(context, if (saved) t(2056) else f.name, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { galleryImages = null },
        )
    }
}

@Composable
fun SplitChatPane(
    split: SplitChatState,
    repo: UtaruRepository,
    onPromote: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val scope = rememberCoroutineScope()
    var draft by remember(split.scope?.sessionId) { mutableStateOf("") }
    val listState = rememberLazyListState()

    Column(modifier = modifier.fillMaxSize().background(p.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.header)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                split.scope?.projectName.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = p.headerInk.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            UtaruIconBtn(onClick = onPromote, size = 24.dp) {
                Icon(Icons.Rounded.SwapHoriz, t(1271), tint = p.headerInk.fg, modifier = Modifier.size(15.dp))
            }
            UtaruIconBtn(onClick = onClose, size = 24.dp) {
                Icon(Icons.Rounded.Close, t(1272), tint = p.headerInk.fg, modifier = Modifier.size(15.dp))
            }
        }
        UtaruDivider()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(split.messages.filter { !isHiddenMessage(it) }, key = { it.id }) { m ->
                ChatTimelineItem(
                    item = m,
                    allowEdit = false,
                    canFork = false,
                    isIdle = true,
                    baseUrl = repo.currentBaseUrl().orEmpty(),
                    projectName = split.scope?.projectName.orEmpty(),
                    expanded = false,
                    onToggleExpand = {},
                    t = t,
                    onLinkClick = { _, _ -> },
                    onSaveFile = { _, _ -> },
                    onImageClick = {},
                    onEdit = {},
                    onFork = {},
                )
            }
        }
        if (split.approvals.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                split.approvals.forEach { ap ->
                    ApprovalCard(ap, t) { ans ->
                        scope.launch { repo.splitChatCommand("answer", JSONObject().put("request", ap.id).put("answer", ans)) }
                    }
                }
            }
        }
        UtaruDivider()
        Row(
            modifier = Modifier.fillMaxWidth().background(p.input).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            UtaruInputField(value = draft, onValueChange = { draft = it }, placeholder = t(307), singleLine = false, maxLines = 4, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(p.accent)
                    .clickable(enabled = draft.isNotBlank()) {
                        val txt = draft; draft = ""
                        scope.launch { repo.sendSplitPrompt(txt) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ArrowUpward, t(312), tint = p.accentInk.fg, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ChatStatusDialog(
    info: JSONObject?,
    projectName: String,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(t(1265), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (info == null) {
                    Text(t(1206), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                } else {
                    val sess = info.optJSONObject("info")
                    val set = info.optJSONObject("settings")
                    val perms = info.optJSONArray("permissions").toObjectList()
                    val reviews = info.optJSONArray("autoReview").toObjectList()

                    Text(t(1284), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                    StatusKvRow("Session", sess?.optString("id").orEmpty())
                    StatusKvRow("Status", sess?.optString("status").orEmpty())
                    StatusKvRow(t(308), set?.optJSONObject("model")?.optString("current").orEmpty())
                    StatusKvRow(t(320), set?.optJSONObject("mode")?.optString("current").orEmpty())
                    set?.optJSONObject("effort")?.optString("current")?.takeIf { it.isNotBlank() }?.let {
                        StatusKvRow(t(309), t.localizeEffort(it))
                    }

                    UtaruDivider()
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t(1266), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                        if (perms.isNotEmpty()) {
                            UtaruActionButton(danger = true, onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "projects/permissions/reset", tok, JSONObject().put("project", projectName)) }
                                    onReload()
                                }
                            }, padding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)) {
                                Text(t(1268), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (perms.isEmpty()) {
                        Text(t(1267), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    } else {
                        perms.forEach { pm ->
                            Text(
                                pm.optString("rule", pm.optString("key", pm.optString("tool"))),
                                style = UtaruMonoStyle.copy(fontSize = 11.sp),
                                color = winInk.fg,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).border(1.dp, p.border, RoundedCornerShape(5.dp)).padding(6.dp),
                            )
                        }
                    }

                    if (reviews.isNotEmpty()) {
                        UtaruDivider()
                        Text(t(1269), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                        reviews.take(10).forEach { rv ->
                            val dec = rv.optString("decision")
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).border(1.dp, p.border, RoundedCornerShape(5.dp)).padding(6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(rv.optString("title", rv.optString("tool")), style = MaterialTheme.typography.labelSmall, color = winInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(t(if (dec == "escalated") 1253 else 1252), style = MaterialTheme.typography.labelSmall, color = if (dec == "escalated") p.warning else p.success)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { UtaruActionButton(onClick = onDismiss) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
    )
}

@Composable
private fun StatusKvRow(k: String, v: String) {
    val winInk = LocalUtaruColors.current.windowInk
    if (v.isBlank()) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(k, style = MaterialTheme.typography.labelSmall, color = winInk.muted, modifier = Modifier.width(86.dp))
        Text(v, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.fg, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun WorkGroupCard(
    group: TimelineEntry.WorkGroup,
    expanded: Boolean,
    phaseLabel: String,
    phaseSec: Int?,
    onToggle: () -> Unit,
    expandedItems: MutableMap<String, Boolean>,
    baseUrl: String,
    projectName: String,
    t: I18n,
    onLinkClick: (String, String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onImageClick: (String) -> Unit,
) {
    val p = LocalUtaruColors.current
    val chatTypo = LocalUtaruChatTypography.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .border(1.dp, p.border, RoundedCornerShape(9.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = group.items.isNotEmpty(), onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (group.cooked) {
                OutcomeDot(if (group.problem) "warning" else "completed")
            } else {
                UtaruActivityDot("working", activeColor = p.bgInk.fg, mutedColor = p.bgInk.muted)
            }
            Text(
                text = if (group.cooked) {
                    if (group.problem) t(380) else t(379)
                } else phaseLabel.ifBlank { t(378) },
                style = chatTypo.workTitle,
                color = p.bgInk.muted,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!group.cooked && phaseSec != null && phaseSec > 0) {
                Text(t(1328, "seconds" to phaseSec), style = chatTypo.meta, color = p.bgInk.muted)
            }
            if (group.items.isNotEmpty()) {
                Text(if (expanded) "▾" else "▸", fontSize = 12.sp, color = p.bgInk.muted)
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
                        allowEdit = false,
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
    val p = LocalUtaruColors.current
    val (bg, fg) = when (outcome) {
        "failed" -> p.error to p.errorInk.fg
        "warning" -> p.warning to p.warningInk.fg
        else -> p.success to p.successInk.fg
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
            tint = fg,
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
private fun ChatTimelineItem(
    item: ChatMessage,
    allowEdit: Boolean,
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
    val p = LocalUtaruColors.current
    val chatTypo = LocalUtaruChatTypography.current
    val context = LocalContext.current
    var copied by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    when (item.role) {
        "user" -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                item.sentAt?.let { ts ->
                    Text(
                        formatMessageSentAt(ts, t),
                        style = chatTypo.meta,
                        color = p.bgInk.muted,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = p.accent,
                    modifier = Modifier.widthIn(max = 620.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (item.text.isNotEmpty()) {
                            SelectionContainer {
                                MarkdownContent(
                                    markdown = item.text,
                                    textColor = p.accentInk.fg,
                                    baseStyle = chatTypo.body,
                                    baseUrl = baseUrl,
                                    projectName = projectName,
                                    onLinkClick = onLinkClick,
                                    onImageClick = onImageClick,
                                    copiedLabel = t(43),
                                )
                            }
                        }
                        if (item.files.isNotEmpty() || item.skills.isNotEmpty()) {
                            AttachmentStrip(item, baseUrl, projectName, t(2050), onLinkClick, onSaveFile, onImageClick)
                        }
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.text.isNotEmpty()) {
                        UtaruIconBtn(onClick = { copyTextToClipboard(context, "msg", item.text); copied = true }, size = 24.dp) {
                            Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, t(43), tint = if (copied) p.success else p.bgInk.muted, modifier = Modifier.size(13.dp))
                        }
                    }
                    if (allowEdit) {
                        UtaruIconBtn(onClick = onEdit, size = 24.dp) {
                            Icon(Icons.Rounded.Edit, t(749), tint = p.bgInk.muted, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }

        "agent" -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = p.agentMessage,
                    border = if (p.agentBordered) BorderStroke(1.dp, p.border) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (item.text.isNotEmpty()) {
                            SelectionContainer {
                                MarkdownContent(
                                    markdown = item.text,
                                    textColor = p.agentInk.fg,
                                    baseStyle = chatTypo.body,
                                    baseUrl = baseUrl,
                                    projectName = projectName,
                                    onLinkClick = onLinkClick,
                                    onImageClick = onImageClick,
                                    copiedLabel = t(43),
                                )
                            }
                        }
                        if (item.files.isNotEmpty() || item.skills.isNotEmpty()) {
                            AttachmentStrip(item, baseUrl, projectName, t(2050), onLinkClick, onSaveFile, onImageClick)
                        }
                    }
                }
                val showFork = canFork && (!item.turnId.isNullOrBlank() || !item.acpMessageId.isNullOrBlank())
                val dur = item.durationMs?.takeIf { it > 0L && item.final }
                if (item.text.isNotEmpty() || showFork || dur != null) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.text.isNotEmpty()) {
                            UtaruIconBtn(onClick = { copyTextToClipboard(context, "msg", item.text); copied = true }, size = 24.dp) {
                                Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, t(43), tint = if (copied) p.success else p.bgInk.muted, modifier = Modifier.size(13.dp))
                            }
                        }
                        if (showFork) {
                            UtaruIconBtn(enabled = isIdle, onClick = onFork, size = 24.dp) {
                                Icon(Icons.Rounded.ForkRight, t(1226), tint = p.bgInk.muted, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (dur != null) {
                            Text(t(377, "time" to t.formatDuration(dur)), style = chatTypo.meta, color = p.bgInk.muted)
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.dp, p.border, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = hasBody, onClick = onToggleExpand),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (outcome.isNotEmpty()) OutcomeDot(outcome)
                    Text(
                        text = titleText,
                        style = chatTypo.workTitle,
                        color = p.bgInk.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!item.autoReviewDecision.isNullOrBlank()) {
                        val esc = item.autoReviewDecision == "escalated"
                        val badgeCol = if (esc) p.warning else p.success
                        Text(
                            t(if (esc) 1253 else 1252),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeCol,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeCol.copy(alpha = 0.12f))
                                .border(1.dp, badgeCol.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    if (hasBody) {
                        Text(if (expanded) "▾" else "▸", fontSize = 11.sp, color = p.bgInk.muted)
                    }
                }
                AnimatedVisibility(visible = expanded && hasBody) {
                    SelectionContainer {
                        Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (item.title.isNotBlank() && item.title.trim() != titleText) {
                                Text(item.title, style = chatTypo.workCode, color = p.bgInk.muted)
                            }
                            if (!ack && item.text.isNotBlank()) {
                                Text(
                                    item.text,
                                    style = chatTypo.workCode,
                                    color = p.codeInk.fg,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.code).padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        "thought", "plan" -> {
            val label = item.title.ifBlank { if (item.role == "plan") t(321) else t(319) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.dp, p.border, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleExpand),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, style = chatTypo.workTitle.copy(fontWeight = FontWeight.SemiBold), color = p.bgInk.muted)
                    Text(if (expanded) "▾" else "▸", fontSize = 11.sp, color = p.bgInk.muted)
                }
                AnimatedVisibility(visible = expanded && item.text.isNotBlank()) {
                    Box(modifier = Modifier.padding(top = 6.dp)) {
                        SelectionContainer {
                            MarkdownContent(
                                markdown = item.text,
                                textColor = p.bgInk.muted,
                                baseStyle = chatTypo.workCode,
                                baseUrl = baseUrl,
                                projectName = projectName,
                                onLinkClick = onLinkClick,
                                copiedLabel = t(43),
                            )
                        }
                    }
                }
            }
        }

        "native" -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.dp, p.border, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(item.title.ifBlank { item.text }, style = chatTypo.workTitle, color = p.bgInk.muted)
                Text(
                    "⌘ CLI",
                    style = UtaruMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = p.buttonsInk.fg,
                    modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(p.buttons).border(1.dp, p.border, RoundedCornerShape(5.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        "error" -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.dp, p.error, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleExpand),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(item.title.ifBlank { t(408) }, style = chatTypo.workTitle.copy(fontWeight = FontWeight.SemiBold), color = p.error)
                    Text(if (expanded) "▾" else "▸", fontSize = 11.sp, color = p.error)
                }
                if (expanded || item.text.length < 180) {
                    SelectionContainer {
                        Text(item.text, style = chatTypo.workCode, color = p.error, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentStrip(
    item: ChatMessage,
    baseUrl: String,
    projectName: String,
    saveLabel: String,
    onLinkClick: (String, String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onImageClick: (String) -> Unit,
) {
    val p = LocalUtaruColors.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item.files.forEach { f ->
            val resolvedUrl = when {
                f.url.startsWith("https://") || f.url.startsWith("data:image/") -> f.url
                f.url.startsWith("/") && baseUrl.isNotBlank() -> UtaruUrls.fileUrl(baseUrl, f.url) ?: ""
                f.name.isNotBlank() && baseUrl.isNotBlank() && f.kind == "image" -> UtaruUrls.uploadThumbnailUrl(baseUrl, projectName, f.name)
                else -> ""
            }
            if (f.kind == "image" && resolvedUrl.isNotBlank()) {
                AsyncImage(
                    model = resolvedUrl,
                    contentDescription = f.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, p.border, RoundedCornerShape(8.dp))
                        .clickable { onImageClick(resolvedUrl) },
                )
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(p.buttons)
                        .border(1.dp, p.border, RoundedCornerShape(7.dp))
                        .clickable {
                            val dest = f.url.ifBlank { "/uploads/$projectName/${f.name}" }
                            onLinkClick(dest, f.name)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.AttachFile, null, tint = p.buttonsInk.muted, modifier = Modifier.size(13.dp))
                    Text(f.name, style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.fg, maxLines = 1)
                    if (f.range.isNotBlank()) {
                        Text(f.range, style = MaterialTheme.typography.labelSmall, color = p.link)
                    }
                    Icon(
                        Icons.Rounded.Download,
                        saveLabel,
                        tint = p.buttonsInk.muted,
                        modifier = Modifier.size(13.dp).clickable {
                            val dest = f.url.ifBlank { "/uploads/$projectName/${f.name}" }
                            onSaveFile(dest, f.name)
                        },
                    )
                }
            }
        }
        item.skills.forEach { sk ->
            val label = sk.substringBeforeLast("/SKILL.md").substringAfterLast('/')
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.link.copy(alpha = 0.14f))
                    .border(1.dp, p.link.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Extension, null, tint = p.link, modifier = Modifier.size(12.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = p.accentInk.fg)
            }
        }
    }
}

@Composable
private fun ApprovalCard(
    approval: ApprovalItem,
    t: I18n,
    onSubmit: (Any) -> Unit,
) {
    val p = LocalUtaruColors.current
    val isVault = approval.tone.equals("vault", ignoreCase = true)
    val bg = if (isVault) p.vaultApproval else p.approval
    val ink = if (isVault) p.vaultApprovalInk else p.approvalInk
    val borderCol = if (isVault) p.vaultBorder else p.warning

    var submitting by remember(approval.id) { mutableStateOf(false) }
    val selectedRadio = remember(approval.id) { mutableStateMapOf<String, String>() }
    val customAnswers = remember(approval.id) { mutableStateMapOf<String, String>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = approval.title.ifBlank { if (isVault) t(2023) else t(45) },
            style = MaterialTheme.typography.titleSmall,
            color = ink.fg,
        )
        if (approval.text.isNotBlank()) {
            SelectionContainer {
                Text(approval.text, style = UtaruMonoStyle.copy(fontSize = 12.sp), color = ink.muted)
            }
        }

        // Structured questions (radio options with description + "Your own answer" + secret password field)
        approval.questions.forEach { q ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (q.title.isNotBlank()) {
                    Text(q.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = ink.fg)
                }
                if (q.text.isNotBlank()) {
                    Text(q.text, style = MaterialTheme.typography.bodySmall, color = ink.muted)
                }
                if (q.options.isNotEmpty()) {
                    q.options.forEach { opt ->
                        val picked = selectedRadio[q.id] == opt.label
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (picked) p.selected else Color.Transparent)
                                .clickable(enabled = !submitting) { selectedRadio[q.id] = opt.label }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RadioButton(selected = picked, onClick = { if (!submitting) selectedRadio[q.id] = opt.label }, modifier = Modifier.size(18.dp))
                            Column {
                                Text(opt.label, style = MaterialTheme.typography.bodySmall, color = if (picked) p.selectedInk.fg else ink.fg)
                                if (opt.description.isNotBlank()) {
                                    Text(opt.description, style = MaterialTheme.typography.labelSmall, color = if (picked) p.selectedInk.muted else ink.muted)
                                }
                            }
                        }
                    }
                    // "Your own answer" radio + field
                    val otherSelected = selectedRadio[q.id] == "__other__"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (otherSelected) p.selected else Color.Transparent)
                            .clickable(enabled = !submitting) { selectedRadio[q.id] = "__other__" }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RadioButton(selected = otherSelected, onClick = { if (!submitting) selectedRadio[q.id] = "__other__" }, modifier = Modifier.size(18.dp))
                        Text(t(747), style = MaterialTheme.typography.bodySmall, color = if (otherSelected) p.selectedInk.fg else ink.fg)
                    }
                    if (otherSelected) {
                        UtaruInputField(
                            value = customAnswers[q.id].orEmpty(),
                            onValueChange = { customAnswers[q.id] = it },
                            placeholder = t(747),
                            visualTransformation = if (q.secret) PasswordVisualTransformation() else VisualTransformation.None,
                        )
                    }
                } else {
                    UtaruInputField(
                        value = customAnswers[q.id].orEmpty(),
                        onValueChange = { customAnswers[q.id] = it },
                        placeholder = t(747),
                        visualTransformation = if (q.secret) PasswordVisualTransformation() else VisualTransformation.None,
                    )
                }
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (approval.questions.isNotEmpty()) {
                UtaruActionButton(
                    enabled = !submitting,
                    accent = true,
                    onClick = {
                        submitting = true
                        val ansObj = JSONObject()
                        approval.questions.forEach { q ->
                            val chosen = selectedRadio[q.id]
                            val finalVal = when {
                                q.options.isEmpty() -> customAnswers[q.id].orEmpty()
                                chosen == "__other__" -> customAnswers[q.id].orEmpty()
                                !chosen.isNullOrBlank() -> chosen
                                else -> q.options.firstOrNull()?.label.orEmpty()
                            }
                            ansObj.put(q.id, finalVal)
                        }
                        onSubmit(ansObj)
                    },
                ) { Text(t(312), style = MaterialTheme.typography.bodySmall) }
            }
            approval.options.forEach { opt ->
                val label = when (opt.kind) {
                    "allow_once" -> t(396)
                    "allow_always" -> t(397)
                    "reject_once" -> t(398)
                    "reject_always" -> t(399)
                    else -> opt.label
                }
                val isDeny = opt.kind.startsWith("reject") || opt.id.contains("deny", true)
                UtaruActionButton(
                    enabled = !submitting,
                    danger = isDeny,
                    accent = opt.kind == "allow_once",
                    onClick = {
                        submitting = true
                        onSubmit(opt.id)
                    },
                ) { Text(label, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun ScheduleDialog(
    repo: UtaruRepository,
    state: AppUiState,
    initialResponse: ScheduleResponse,
    availableSkills: List<SkillItem>,
    onDismiss: () -> Unit,
    onUpdated: (ScheduleResponse) -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()
    val active = state.activeChat ?: return
    val chatId = active.chatId ?: return
    val settings = state.chatSettings

    var response by remember { mutableStateOf(initialResponse) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingFiles by remember { mutableStateOf<List<AttachmentDraft>>(emptyList()) }
    var editingSkills by remember { mutableStateOf<List<String>>(emptyList()) }
    var kind by remember { mutableStateOf("time") } // Web defaults to Exact time!
    var hourText by remember { mutableStateOf((initialResponse.serverWallHour ?: 12).toString().padStart(2, '0')) }
    var minuteText by remember { mutableStateOf((initialResponse.serverWallMinute ?: 0).toString().padStart(2, '0')) }
    var hoursDelay by remember { mutableStateOf("0") }
    var minsDelay by remember { mutableStateOf("30") }
    var msgText by remember { mutableStateOf("") }
    var selMode by remember { mutableStateOf<String?>(null) }
    var selModel by remember { mutableStateOf<String?>(null) }
    var selEffort by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp),
            shape = RoundedCornerShape(12.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(
                modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(t(715), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                        val wallTime = if (response.serverWallHour != null && response.serverWallMinute != null) {
                            "${response.serverWallHour.toString().padStart(2, '0')}:${response.serverWallMinute.toString().padStart(2, '0')} · ${response.timezone}"
                        } else response.timezone
                        Text(wallTime, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                    }
                    UtaruIconBtn(onClick = onDismiss, size = 26.dp) {
                        Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp))
                    }
                }

                // Kind tabs (Exact time | Timer)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.buttons).border(1.dp, p.border, RoundedCornerShape(8.dp)).padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("time" to t(716), "timer" to t(717)).forEach { (id, label) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (kind == id) p.selected else Color.Transparent)
                                .clickable { kind = id; formError = null }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (kind == id) p.selectedInk.fg else p.buttonsInk.muted)
                        }
                    }
                }

                // Time / Timer inputs
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    if (kind == "time") {
                        UtaruInputField(value = hourText, onValueChange = { hourText = it.filter(Char::isDigit).take(2) }, placeholder = "HH", monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                        Text(":", style = UtaruMonoStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = winInk.muted)
                        UtaruInputField(value = minuteText, onValueChange = { minuteText = it.filter(Char::isDigit).take(2) }, placeholder = "MM", monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                    } else {
                        UtaruInputField(value = hoursDelay, onValueChange = { hoursDelay = it.filter(Char::isDigit).take(2) }, placeholder = "0h", monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                        Text(t(868), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        UtaruInputField(value = minsDelay, onValueChange = { minsDelay = it.filter(Char::isDigit).take(3) }, placeholder = "30m", monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                        Text(t(867), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    }
                }

                UtaruInputField(value = msgText, onValueChange = { msgText = it }, placeholder = t(307), singleLine = false, minLines = 3, maxLines = 6, monospace = true)

                if (!formError.isNullOrBlank()) {
                    Text(formError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.error)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (editingId != null) {
                        UtaruActionButton(onClick = {
                            editingId = null; msgText = ""; editingFiles = emptyList(); editingSkills = emptyList(); formError = null
                        }) { Text(t(1307), style = MaterialTheme.typography.bodySmall) }
                    }
                    UtaruActionButton(
                        enabled = msgText.isNotBlank() || editingFiles.isNotEmpty(),
                        accent = true,
                        onClick = {
                            formError = null
                            val body = JSONObject().put("kind", kind).put("text", msgText.trim())
                            if (kind == "time") {
                                val h = hourText.toIntOrNull()
                                val m = minuteText.toIntOrNull()
                                if (h == null || m == null || h !in 0..23 || m !in 0..59) {
                                    formError = t(757)
                                    return@UtaruActionButton
                                }
                                body.put("hour", h).put("minute", m)
                            } else {
                                val h = hoursDelay.toIntOrNull() ?: 0
                                val m = minsDelay.toIntOrNull() ?: 0
                                if (h == 0 && m == 0) {
                                    formError = t(757)
                                    return@UtaruActionButton
                                }
                                body.put("hours", h).put("minutes", m)
                            }
                            if (selMode != null) body.put("mode", selMode)
                            if (selModel != null) body.put("model", selModel)
                            if (selEffort != null) body.put("effort", selEffort)
                            if (editingFiles.isNotEmpty()) body.put("files", JSONArray().apply { editingFiles.forEach { put(it.toJson()) } })
                            if (editingSkills.isNotEmpty()) body.put("skills", JSONArray(editingSkills))

                            scope.launch {
                                val updated = if (editingId == null) {
                                    body.put("profile", active.profileId).put("project", active.projectName).put("chat", chatId)
                                    repo.runAuthed { b, tok -> repo.api.createSchedule(b, tok, body) }
                                } else {
                                    body.put("id", editingId)
                                    repo.runAuthed { b, tok -> repo.api.updateSchedule(b, tok, body) }
                                }
                                if (updated != null) {
                                    response = updated
                                    onUpdated(updated)
                                    editingId = null; msgText = ""; editingFiles = emptyList(); editingSkills = emptyList()
                                }
                            }
                        },
                    ) { Text(if (editingId == null) t(312) else t(14), style = MaterialTheme.typography.bodySmall) }
                }

                UtaruDivider()
                if (response.items.isEmpty()) {
                    Text(t(724), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                } else {
                    response.items.forEach { item ->
                        val isMissed = item.status == "missed"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (isMissed) p.error else p.border, RoundedCornerShape(8.dp))
                                .padding(9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(item.runAt)),
                                        style = UtaruMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = winInk.fg,
                                    )
                                    if (isMissed) {
                                        Text(t(723), style = MaterialTheme.typography.labelSmall, color = p.error)
                                    }
                                }
                                Text(item.text, style = MaterialTheme.typography.bodySmall, color = winInk.fg, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            UtaruIconBtn(onClick = {
                                scope.launch {
                                    // Load full schedule item including preserved files & skills!
                                    val full = repo.runAuthed { b, tok -> repo.api.getScheduleItem(b, tok, active.profileId, active.projectName, chatId, item.id) }
                                    editingId = item.id
                                    msgText = item.text
                                    kind = "time"
                                    val cal = Calendar.getInstance().apply { timeInMillis = item.runAt }
                                    hourText = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
                                    minuteText = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
                                    selMode = item.mode
                                    selModel = item.model
                                    selEffort = item.effort
                                    editingSkills = full?.optJSONArray("skills")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty()
                                    editingFiles = full?.optJSONArray("files").toObjectList().map { fo ->
                                        AttachmentDraft(fo.optString("name"), fo.optString("kind"), fo.optString("mime"), fo.optString("text").takeIf { it.isNotEmpty() }, fo.optString("data").takeIf { it.isNotEmpty() }, fo.optString("range").takeIf { it.isNotEmpty() })
                                    }
                                }
                            }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                            UtaruIconBtn(onClick = {
                                scope.launch {
                                    val updated = repo.runAuthed { b, tok -> repo.api.deleteSchedule(b, tok, item.id) }
                                    if (updated != null) {
                                        response = updated
                                        onUpdated(updated)
                                    }
                                }
                            }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableGalleryDialog(
    urls: List<String>,
    startIndex: Int,
    t: I18n,
    onDownload: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalUtaruColors.current
    var idx by remember { mutableIntStateOf(startIndex.coerceIn(0, (urls.size - 1).coerceAtLeast(0))) }
    var scale by remember(idx) { mutableFloatStateOf(1f) }
    var offset by remember(idx) { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f))) {
            val currentUrl = urls.getOrNull(idx).orEmpty()
            AsyncImage(
                model = currentUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(idx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale > 1f) offset + pan else Offset.Zero
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UtaruActionButton(onClick = { onDownload(currentUrl) }) {
                    Icon(Icons.Rounded.Download, t(2050), modifier = Modifier.size(16.dp))
                }
                UtaruActionButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, t(741), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private suspend fun readUriAsAttachment(
    context: Context,
    uri: Uri,
    settings: io.github.yrmuq.utaru.mobile.data.ChatSettings?,
): AttachmentDraft? = withContext(Dispatchers.IO) {
    runCatching {
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        var name = "file"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val ext = name.substringAfterLast('.', "").lowercase()
        val textExts = setOf("txt", "md", "json", "yml", "yaml", "xml", "csv", "log", "kt", "java", "js", "mjs", "ts", "py", "sh", "css", "html", "ini", "toml", "c", "h", "cpp", "rs", "go")
        val kind = when {
            mime.startsWith("image/") -> "image"
            mime == "application/pdf" || ext == "pdf" -> "pdf"
            mime.startsWith("audio/") -> "audio"
            mime.startsWith("video/") -> "video"
            mime.startsWith("text/") || ext in textExts -> "text"
            else -> "file"
        }
        // Respect server capability flags and web size limits
        if (kind == "image" && (settings?.attachmentsImage == false || bytes.size > 5 * 1024 * 1024)) return@runCatching null
        if (kind == "text" && (settings?.attachmentsText == false || bytes.size > 200 * 1024)) return@runCatching null
        if (kind == "pdf" && settings?.attachmentsPdf == false) return@runCatching null
        if (kind == "audio" && settings?.attachmentsAudio == false) return@runCatching null
        if (kind == "video" && settings?.attachmentsVideo == false) return@runCatching null
        if (bytes.size > 16 * 1024 * 1024) return@runCatching null

        if (kind == "text") {
            AttachmentDraft(name, kind, mime, text = String(bytes, Charsets.UTF_8), sizeBytes = bytes.size.toLong())
        } else {
            AttachmentDraft(name, kind, mime, dataBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP), sizeBytes = bytes.size.toLong())
        }
    }.getOrNull()
}

private suspend fun saveFileToDownloads(context: Context, file: File): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            file.copyTo(File(dir, file.name), overwrite = true)
            true
        }
    }.getOrDefault(false)
}
