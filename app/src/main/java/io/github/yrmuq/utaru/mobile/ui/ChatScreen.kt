package io.github.yrmuq.utaru.mobile.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ApprovalItem
import io.github.yrmuq.utaru.mobile.data.AttachmentDraft
import io.github.yrmuq.utaru.mobile.data.ChatFileRef
import io.github.yrmuq.utaru.mobile.data.ChatMessage
import io.github.yrmuq.utaru.mobile.data.QueueItem
import io.github.yrmuq.utaru.mobile.data.ScheduleItem
import io.github.yrmuq.utaru.mobile.data.SkillItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: AppUiState,
    repo: UtaruRepository,
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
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

    var showSettingsMenu by remember { mutableStateOf(false) }
    var showSkillsDialog by remember { mutableStateOf(false) }
    var availableSkills by remember { mutableStateOf<List<SkillItem>>(emptyList()) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var scheduleItems by remember { mutableStateOf<List<ScheduleItem>>(emptyList()) }
    var showBtwDialog by remember { mutableStateOf(false) }
    var btwQuestion by remember { mutableStateOf("") }
    var btwAnswer by remember { mutableStateOf<String?>(null) }
    var editMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editMessageText by remember { mutableStateOf("") }
    var editQueueTarget by remember { mutableStateOf<Triple<QueueItem, Boolean, List<String>>?>(null) }
    var editQueueText by remember { mutableStateOf("") }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var showAgentsSheet by remember { mutableStateOf(false) }

    // Voice recorder state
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

    // Load saved draft when active chat changes
    LaunchedEffect(active?.profileId, active?.projectName, active?.chatId) {
        if (active != null) {
            draft = repo.loadDraft(active.profileId, active.projectName, active.chatId)
        }
    }

    // Absorb Android Share intents
    LaunchedEffect(state.sharedDraftText, state.sharedDraftFiles) {
        val text = state.sharedDraftText
        val files = state.sharedDraftFiles
        if (!text.isNullOrBlank() || files.isNotEmpty()) {
            if (!text.isNullOrBlank()) {
                draft = if (draft.isBlank()) text else "$draft\n$text"
            }
            files.take((8 - attachments.size).coerceAtLeast(0)).forEach { attachments.add(it) }
            repo.consumeSharedDraft()
        }
    }

    // Auto-scroll when new messages arrive and user is near bottom
    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount == 0 || last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(state.chatMessages.size, state.chatMessages.lastOrNull()?.text?.length) {
        if (state.chatMessages.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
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
                    repo.api.post(
                        base,
                        "voice/transcribe",
                        tok,
                        JSONObject()
                            .put("audio", b64)
                            .put("mime", "audio/mp4")
                            .put("language", if (state.language == "ru") "ru" else ""),
                    )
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
        if (recording) {
            stopAndTranscribe(onResult)
        } else {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (ok) startRecording() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openChatLink(dest: String, label: String) {
        val baseUrl = repo.currentBaseUrl()
        if ((dest.startsWith("/projects/") || dest.startsWith("/uploads/") || dest.startsWith("/shared/public/")) && baseUrl != null) {
            val fileUrl = UtaruUrls.fileUrl(baseUrl, dest) ?: return
            scope.launch {
                val file = repo.downloadFileToCache(fileUrl, dest.substringAfterLast('/').ifBlank { label })
                if (file != null) {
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
            }
        } else if (dest.startsWith("https://") || dest.startsWith("http://")) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, dest.toUri())) }
        }
    }

    val projectObj = state.state.projects.firstOrNull { it.name == active?.projectName }
    val chatTitle = projectObj?.chats?.firstOrNull { it.id == active?.chatId }?.title
        ?: active?.projectName
        ?: t(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            navigationIcon = {
                if (showMenuButton) {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            title = {
                Column {
                    Text(chatTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                    val subtitle = when {
                        active == null -> t(78)
                        state.chatPhase?.label?.isNotBlank() == true -> state.chatPhase.label
                        state.chatInfo?.connecting == true -> t(57)
                        state.chatConnection == "reconnecting" -> t(58)
                        state.chatInfo?.status == "busy" -> t(51)
                        state.offlineMode -> t(59)
                        else -> active.projectName
                    }
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = extra.subtleText, maxLines = 1)
                }
            },
            actions = {
                if (active != null && state.chatAgents.isNotEmpty()) {
                    IconButton(onClick = { showAgentsSheet = true }) {
                        Icon(Icons.Rounded.SmartToy, contentDescription = t(60))
                    }
                }
                if (active != null) {
                    IconButton(
                        onClick = {
                            btwAnswer = null
                            btwQuestion = ""
                            showBtwDialog = true
                        },
                    ) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = t(62))
                    }
                    IconButton(onClick = { showSettingsMenu = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = t(21))
                    }
                    DropdownMenu(expanded = showSettingsMenu, onDismissRequest = { showSettingsMenu = false }) {
                        if (settings != null) {
                            if (settings.models.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Model: ${settings.modelCurrent}", fontWeight = FontWeight.SemiBold) },
                                    onClick = {},
                                    enabled = false,
                                )
                                settings.models.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(if (opt.id == settings.modelCurrent) "✓ ${opt.label}" else opt.label) },
                                        onClick = {
                                            showSettingsMenu = false
                                            scope.launch {
                                                repo.chatCommand("settings", JSONObject().put("kind", "model").put("value", opt.id))
                                            }
                                        },
                                    )
                                }
                                HorizontalDivider()
                            }
                            if (settings.efforts.isNotEmpty()) {
                                settings.efforts.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text("Effort: ${if (opt.id == settings.effortCurrent) "✓ " else ""}${opt.label}") },
                                        onClick = {
                                            showSettingsMenu = false
                                            scope.launch {
                                                repo.chatCommand("settings", JSONObject().put("kind", "effort").put("value", opt.id))
                                            }
                                        },
                                    )
                                }
                                HorizontalDivider()
                            }
                            if (settings.modes.isNotEmpty()) {
                                settings.modes.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text("Mode: ${if (opt.id == settings.modeCurrent) "✓ " else ""}${opt.label}") },
                                        onClick = {
                                            showSettingsMenu = false
                                            scope.launch {
                                                repo.chatCommand("settings", JSONObject().put("kind", "mode").put("value", opt.id))
                                            }
                                        },
                                    )
                                }
                                HorizontalDivider()
                            }
                            if (settings.summaries.isNotEmpty()) {
                                settings.summaries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text("Summary: ${if (opt.id == settings.summaryCurrent) "✓ " else ""}${opt.label}") },
                                        onClick = {
                                            showSettingsMenu = false
                                            scope.launch {
                                                repo.chatCommand("settings", JSONObject().put("kind", "summary").put("value", opt.id))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        DropdownMenuItem(
                            text = { Text(t(15) + " session", color = extra.danger) },
                            onClick = {
                                showSettingsMenu = false
                                scope.launch { repo.stopActiveSession() }
                            },
                        )
                    }
                }
            },
        )

        if (!state.error.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extra.danger.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.error, style = MaterialTheme.typography.bodySmall, color = extra.danger, modifier = Modifier.weight(1f))
                IconButton(onClick = { repo.clearMessages() }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, null, tint = extra.danger, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (active == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(78), style = MaterialTheme.typography.titleMedium)
                    Text(t(79), style = MaterialTheme.typography.bodyMedium, color = extra.subtleText)
                }
            }
            return@Column
        }

        // Steps card
        if (state.chatSteps.isNotEmpty() && state.density != "minimal") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, extra.border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(t(61), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                state.chatSteps.take(6).forEach { step ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            if (step.status == "done") Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (step.status == "done") extra.ok else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(step.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Transcript
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (state.density == "compact") 6.dp else 10.dp),
            ) {
                if (settings?.history == true) {
                    item(key = "load-history") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            OutlinedButton(onClick = { scope.launch { repo.chatCommand("history") } }) {
                                Text(t(50))
                            }
                        }
                    }
                }
                items(state.chatMessages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        density = state.density,
                        canFork = settings?.canFork == true,
                        baseUrl = repo.currentBaseUrl().orEmpty(),
                        projectName = active.projectName,
                        copiedLabel = t(47),
                        onLinkClick = ::openChatLink,
                        onImageClick = { previewImageUrl = it },
                        onEdit = {
                            editMessageTarget = msg
                            editMessageText = msg.text
                        },
                        onFork = {
                            scope.launch {
                                repo.chatCommand("fork", JSONObject().put("itemId", msg.id))
                            }
                        },
                    )
                }
            }

            if (!isNearBottom && state.chatMessages.size > 4) {
                SmallFloatingActionButton(
                    onClick = { scope.launch { listState.animateScrollToItem(state.chatMessages.lastIndex) } },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                }
            }
        }

        // Approvals (Vault blue / Provider amber)
        if (state.chatApprovals.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.chatApprovals.forEach { approval ->
                    ApprovalCard(
                        approval = approval,
                        vaultLabel = t(53),
                        providerLabel = t(52),
                        onAnswer = { answer ->
                            scope.launch {
                                val payload = JSONObject().put("request", approval.id)
                                if (answer is String) payload.put("answer", answer)
                                else if (answer is JSONObject) payload.put("answer", answer)
                                repo.chatCommand("answer", payload)
                            }
                        },
                    )
                }
            }
        }

        // Queue bar
        if (state.chatQueued.isNotEmpty() || state.chatQueuePaused) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, extra.border),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${t(43)} (${state.chatQueued.size})", style = MaterialTheme.typography.labelMedium)
                        if (state.chatQueuePaused) {
                            TextButton(onClick = { scope.launch { repo.chatCommand("resume-queue") } }) {
                                Text(t(44))
                            }
                        }
                    }
                    state.chatQueued.forEach { q ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(q.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (q.editable && !q.locked) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val res = repo.chatCommand("get-queued", JSONObject().put("itemId", q.id))
                                            if (res != null) {
                                                val skillsArr = res.optJSONArray("skills")
                                                val sk = if (skillsArr != null) List(skillsArr.length()) { skillsArr.optString(it) } else emptyList()
                                                editQueueTarget = Triple(q, res.optBoolean("resume"), sk)
                                                editQueueText = res.optString("text", q.text)
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val payload = JSONObject()
                                            .put("itemId", q.id)
                                            .put("interrupt", q.interrupt || state.chatInfo?.status == "busy")
                                        state.chatTurnId?.let { payload.put("turnId", it) }
                                        repo.chatCommand("send-queued", payload)
                                    }
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { scope.launch { repo.chatCommand("cancel-queued", JSONObject().put("itemId", q.id)) } },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, extra.border.copy(alpha = 0.6f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (attachments.isNotEmpty() || selectedSkills.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    attachments.forEachIndexed { idx, att ->
                        AssistChip(
                            onClick = { attachments.removeAt(idx) },
                            label = { Text(att.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp)) },
                        )
                    }
                    selectedSkills.forEachIndexed { idx, skill ->
                        AssistChip(
                            onClick = { selectedSkills.removeAt(idx) },
                            label = { Text("/$skill") },
                            leadingIcon = { Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(14.dp)) },
                            trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp)) },
                        )
                    }
                }
            }

            // Note: no context percentage pill in composer (removed per user decision).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = { filePicker.launch(arrayOf("*/*")) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = t(40), tint = extra.subtleText)
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                            showSkillsDialog = true
                        }
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.Rounded.Extension, contentDescription = t(23), tint = extra.subtleText)
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            val chatId = active.chatId
                            if (chatId != null) {
                                scheduleItems = repo.runAuthed { b, tok ->
                                    repo.api.getSchedule(b, tok, active.profileId, active.projectName, chatId)
                                }.orEmpty()
                            }
                            availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                            showScheduleDialog = true
                        }
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = t(41), tint = extra.subtleText)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        repo.saveDraft(active.profileId, active.projectName, active.chatId, it)
                    },
                    placeholder = {
                        Text(
                            when {
                                recording -> t(38)
                                transcribing -> t(39)
                                else -> t(35)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    maxLines = 5,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f),
                )

                val hasPayload = draft.isNotBlank() || attachments.isNotEmpty() || selectedSkills.isNotEmpty()
                val isBusy = state.chatInfo?.status == "busy"

                if (isBusy && !hasPayload && !recording && !transcribing) {
                    IconButton(
                        onClick = { scope.launch { repo.chatCommand("cancel") } },
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(extra.danger),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = t(45), tint = Color.White)
                    }
                } else {
                    // Merged dynamic mic/send button
                    IconButton(
                        onClick = {
                            if (hasPayload) {
                                val textToSend = draft
                                val filesToSend = attachments.toList()
                                val skillsToSend = selectedSkills.toList()
                                draft = ""
                                attachments.clear()
                                selectedSkills.clear()
                                scope.launch {
                                    repo.sendPrompt(textToSend, filesToSend, skillsToSend, queue = false)
                                }
                            } else if (!transcribing) {
                                toggleVoice { transcribed ->
                                    draft = if (draft.isBlank()) transcribed else "$draft $transcribed"
                                    repo.saveDraft(active.profileId, active.projectName, active.chatId, draft)
                                }
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    recording -> extra.danger
                                    hasPayload -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                            ),
                    ) {
                        when {
                            transcribing -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            recording -> Icon(Icons.Rounded.Stop, contentDescription = t(38), tint = Color.White)
                            hasPayload -> Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = t(36), tint = MaterialTheme.colorScheme.onPrimary)
                            else -> Icon(Icons.Rounded.Mic, contentDescription = t(37), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }

    // Skills picker dialog
    if (showSkillsDialog) {
        AlertDialog(
            onDismissRequest = { showSkillsDialog = false },
            title = { Text(t(23)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (availableSkills.isEmpty()) Text(t(100), color = extra.subtleText)
                    availableSkills.forEach { sk ->
                        val picked = sk.path in selectedSkills
                        FilterChip(
                            selected = picked,
                            onClick = { if (picked) selectedSkills.remove(sk.path) else selectedSkills.add(sk.path) },
                            label = { Text(sk.name) },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSkillsDialog = false }) { Text(t(15)) } },
        )
    }

    // Scheduled messages dialog (safe width, never pushes Send button off screen)
    if (showScheduleDialog) {
        ScheduleDialog(
            repo = repo,
            state = state,
            items = scheduleItems,
            skills = availableSkills,
            recording = recording,
            transcribing = transcribing,
            onToggleVoice = { cb -> toggleVoice(cb) },
            onDismiss = { showScheduleDialog = false },
            onCreated = { scheduleItems = it },
            onDeleted = { scheduleItems = it },
        )
    }

    // Side question (BTW) dialog
    if (showBtwDialog) {
        AlertDialog(
            onDismissRequest = { showBtwDialog = false },
            title = { Text(t(62)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = btwQuestion,
                        onValueChange = { btwQuestion = it },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    btwAnswer?.let { ans ->
                        SelectionContainer {
                            Text(ans, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = btwQuestion.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val res = repo.chatCommand("btw", JSONObject().put("question", btwQuestion.trim()))
                            btwAnswer = res?.optString("answer")?.ifBlank { res.optString("text") } ?: "OK"
                        }
                    },
                ) { Text(t(36)) }
            },
            dismissButton = { TextButton(onClick = { showBtwDialog = false }) { Text(t(15)) } },
        )
    }

    // Edit sent message dialog
    editMessageTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { editMessageTarget = null },
            title = { Text(t(49)) },
            text = {
                OutlinedTextField(value = editMessageText, onValueChange = { editMessageText = it }, minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    enabled = editMessageText.isNotBlank(),
                    onClick = {
                        val latest = state.chatMessages.lastOrNull()?.id ?: target.id
                        val nextText = editMessageText
                        editMessageTarget = null
                        scope.launch {
                            repo.chatCommand(
                                "edit",
                                JSONObject().put("itemId", target.id).put("latest", latest).put("text", nextText),
                            )
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { editMessageTarget = null }) { Text(t(12)) } },
        )
    }

    // Edit queued item dialog
    editQueueTarget?.let { (q, resume, sk) ->
        AlertDialog(
            onDismissRequest = {
                editQueueTarget = null
                if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
            },
            title = { Text(t(49)) },
            text = {
                OutlinedTextField(value = editQueueText, onValueChange = { editQueueText = it }, minLines = 2, maxLines = 6, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nextText = editQueueText
                        editQueueTarget = null
                        scope.launch {
                            repo.chatCommand(
                                "edit-queued",
                                JSONObject()
                                    .put("itemId", q.id)
                                    .put("text", nextText)
                                    .put("skills", JSONArray(sk))
                                    .put("resume", resume),
                            )
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editQueueTarget = null
                        if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
                    },
                ) { Text(t(12)) }
            },
        )
    }

    // Subagents dialog
    if (showAgentsSheet) {
        AlertDialog(
            onDismissRequest = { showAgentsSheet = false },
            title = { Text(t(60)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.chatAgents.forEach { ag ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ag.title, style = MaterialTheme.typography.bodyMedium)
                                if (ag.role.isNotBlank()) Text(ag.role, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                            }
                            Text(ag.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAgentsSheet = false }) { Text(t(15)) } },
        )
    }

    // Image preview dialog
    previewImageUrl?.let { url ->
        AlertDialog(
            onDismissRequest = { previewImageUrl = null },
            text = {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit,
                )
            },
            confirmButton = { TextButton(onClick = { previewImageUrl = null }) { Text(t(15)) } },
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    density: String,
    canFork: Boolean,
    baseUrl: String,
    projectName: String,
    copiedLabel: String,
    onLinkClick: (String, String) -> Unit,
    onImageClick: (String) -> Unit,
    onEdit: () -> Unit,
    onFork: () -> Unit,
) {
    val extra = LocalUtaruColors.current
    val context = LocalContext.current
    val isUser = message.role == "user"
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp,
            ),
            color = if (isUser) extra.userBubble else extra.assistantBubble,
            border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.55f)),
            modifier = Modifier.widthIn(max = 560.dp),
        ) {
            // Generous horizontal padding so text never touches bubble edges on phones
            Column(
                modifier = Modifier.padding(
                    horizontal = if (density == "compact") 14.dp else 16.dp,
                    vertical = if (density == "compact") 9.dp else 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (message.files.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        message.files.forEach { file ->
                            val isImg = file.mime.startsWith("image/") || file.kind == "image"
                            val url = resolveFileUrl(baseUrl, projectName, file)
                            if (isImg && url != null) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onImageClick(url) },
                                )
                            } else {
                                AssistChip(
                                    onClick = { if (url != null) onLinkClick(file.url.ifBlank { "/uploads/$projectName/${file.name}" }, file.name) },
                                    label = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                }
                if (message.text.isNotEmpty()) {
                    SelectionContainer {
                        if (isUser) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        } else {
                            MarkdownContent(
                                markdown = message.text,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                onLinkClick = onLinkClick,
                                copiedLabel = copiedLabel,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val meta = buildString {
                        message.sentAt?.let { append(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it))) }
                        message.durationMs?.let { if (it > 0) append(" · ${it / 1000}s") }
                    }
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = extra.subtleText, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Copy") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                onClick = {
                                    menuOpen = false
                                    copyTextToClipboard(context, "message", message.text, copiedLabel)
                                },
                            )
                            if (isUser) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                    onClick = {
                                        menuOpen = false
                                        onEdit()
                                    },
                                )
                            }
                            if (canFork) {
                                DropdownMenuItem(
                                    text = { Text("Fork") },
                                    leadingIcon = { Icon(Icons.Rounded.ForkRight, null) },
                                    onClick = {
                                        menuOpen = false
                                        onFork()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveFileUrl(baseUrl: String, projectName: String, file: ChatFileRef): String? {
    if (baseUrl.isBlank()) return null
    if (file.url.startsWith("/projects/") || file.url.startsWith("/uploads/") || file.url.startsWith("/shared/public/")) {
        return UtaruUrls.fileUrl(baseUrl, file.url)
    }
    if (file.name.isNotBlank() && projectName.isNotBlank()) {
        return UtaruUrls.uploadThumbnailUrl(baseUrl, projectName, file.name)
    }
    return null
}

@Composable
private fun ApprovalCard(
    approval: ApprovalItem,
    vaultLabel: String,
    providerLabel: String,
    onAnswer: (Any) -> Unit,
) {
    val extra = LocalUtaruColors.current
    val isVault = approval.tone.equals("vault", ignoreCase = true) || approval.title.contains("vault", ignoreCase = true)
    val bg = if (isVault) extra.vaultBg else extra.warnBg
    val border = if (isVault) extra.vaultBorder else extra.warnBorder
    val accent = if (isVault) extra.vaultAccent else extra.warnAccent

    val answers = remember(approval.id) { androidx.compose.runtime.mutableStateMapOf<String, String>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                if (isVault) Icons.Rounded.VpnKey else Icons.Rounded.Warning,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                approval.title.ifBlank { if (isVault) vaultLabel else providerLabel },
                style = MaterialTheme.typography.titleSmall,
                color = accent,
            )
        }
        if (approval.text.isNotBlank()) {
            Text(approval.text, style = MaterialTheme.typography.bodySmall)
        }
        approval.questions.forEach { q ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(q.prompt, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.options.forEach { opt ->
                        val picked = answers[q.id] == opt
                        FilterChip(
                            selected = picked,
                            onClick = { answers[q.id] = opt },
                            label = { Text(opt) },
                        )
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
                                val obj = JSONObject()
                                answers.forEach { (k, v) -> obj.put(k, v) }
                                onAnswer(obj)
                            } else {
                                onAnswer(opt.id)
                            }
                        },
                        colors = if (isDeny) {
                            ButtonDefaults.buttonColors(containerColor = extra.danger)
                        } else {
                            ButtonDefaults.buttonColors(containerColor = accent)
                        },
                    ) {
                        Text(opt.label)
                    }
                }
            }
        } else if (approval.questions.isNotEmpty()) {
            Button(
                onClick = {
                    val obj = JSONObject()
                    answers.forEach { (k, v) -> obj.put(k, v) }
                    onAnswer(obj)
                },
            ) { Text("Submit") }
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
    onCreated: (List<ScheduleItem>) -> Unit,
    onDeleted: (List<ScheduleItem>) -> Unit,
) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current
    val active = state.activeChat ?: return

    var kind by remember { mutableStateOf("timer") }
    var text by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(0) }
    var hoursDelay by remember { mutableIntStateOf(1) }
    var minutesDelay by remember { mutableIntStateOf(0) }
    val pickedSkills = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(42)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kind == "timer", onClick = { kind = "timer" }, label = { Text(t(85)) })
                    FilterChip(selected = kind == "time", onClick = { kind = "time" }, label = { Text(t(84)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = (if (kind == "time") hour else hoursDelay).toString(),
                        onValueChange = { v ->
                            val n = v.filter(Char::isDigit).toIntOrNull() ?: 0
                            if (kind == "time") hour = n.coerceIn(0, 23) else hoursDelay = n.coerceIn(0, 168)
                        },
                        label = { Text(t(86)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = (if (kind == "time") minute else minutesDelay).toString(),
                        onValueChange = { v ->
                            val n = v.filter(Char::isDigit).toIntOrNull() ?: 0
                            if (kind == "time") minute = n.coerceIn(0, 59) else minutesDelay = n.coerceIn(0, 59)
                        },
                        label = { Text(t(87)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                // Constrained multiline input so long text never pushes action buttons off screen
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text(t(35)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (text.isBlank() && !transcribing) {
                                onToggleVoice { spoken -> text = if (text.isBlank()) spoken else "$text $spoken" }
                            } else if (text.isNotBlank() && active.chatId != null) {
                                scope.launch {
                                    val body = JSONObject()
                                        .put("project", active.projectName)
                                        .put("profile", active.profileId)
                                        .put("chat", active.chatId)
                                        .put("text", text.trim())
                                        .put("kind", kind)
                                    if (kind == "time") {
                                        body.put("hour", hour).put("minute", minute)
                                    } else {
                                        body.put("hours", hoursDelay).put("minutes", minutesDelay)
                                    }
                                    if (pickedSkills.isNotEmpty()) body.put("skills", JSONArray(pickedSkills.toList()))
                                    val next = repo.runAuthed { b, tok -> repo.api.createSchedule(b, tok, body) }
                                    if (next != null) {
                                        onCreated(next)
                                        text = ""
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (recording) extra.danger else MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            when {
                                recording -> Icons.Rounded.Stop
                                text.isNotBlank() -> Icons.AutoMirrored.Rounded.Send
                                else -> Icons.Rounded.Mic
                            },
                            contentDescription = if (text.isNotBlank()) t(36) else t(37),
                            tint = Color.White,
                        )
                    }
                }
                if (skills.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        skills.forEach { sk ->
                            val picked = sk.path in pickedSkills
                            FilterChip(
                                selected = picked,
                                onClick = { if (picked) pickedSkills.remove(sk.path) else pickedSkills.add(sk.path) },
                                label = { Text(sk.name) },
                            )
                        }
                    }
                }
                if (items.isNotEmpty()) {
                    HorizontalDivider()
                    items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.runAt)) + " · " + item.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.subtleText,
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val next = repo.runAuthed { b, tok -> repo.api.deleteSchedule(b, tok, item.id) }
                                        if (next != null) onDeleted(next)
                                    }
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.Rounded.Delete, null, tint = extra.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t(15)) } },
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
        if (kind == "text" && bytes.size <= 180_000) {
            AttachmentDraft(name, kind, mime, text = String(bytes, Charsets.UTF_8))
        } else {
            AttachmentDraft(name, kind, mime, dataBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP))
        }
    }.getOrNull()
}
