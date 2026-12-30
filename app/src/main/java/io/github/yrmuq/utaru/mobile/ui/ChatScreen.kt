package io.github.yrmuq.utaru.mobile.ui

import io.github.yrmuq.utaru.mobile.data.ProfileItem
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Base64
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ApprovalItem
import io.github.yrmuq.utaru.mobile.data.AttachmentDraft
import io.github.yrmuq.utaru.mobile.data.AttachmentInput
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.applyScheduleEdit
import io.github.yrmuq.utaru.mobile.data.scheduleBody
import io.github.yrmuq.utaru.mobile.data.scheduleZone
import io.github.yrmuq.utaru.mobile.data.wallClock
import io.github.yrmuq.utaru.mobile.data.ChatFileRef
import io.github.yrmuq.utaru.mobile.data.ChatMessage
import io.github.yrmuq.utaru.mobile.data.ChatSettings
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
import kotlinx.coroutines.Job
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

internal sealed class TimelineEntry {
    abstract val key: String

    data class Single(
        val item: ChatMessage,
        override val key: String = "m_${item.id}",
    ) : TimelineEntry()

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

internal fun buildTimeline(
    items: List<ChatMessage>,
    density: String,
    sessionStatus: String?,
): List<TimelineEntry> {
    val usedKeys = HashSet<String>()
    fun uniqueKey(base: String): String {
        if (usedKeys.add(base)) return base
        var suffix = 2
        while (true) {
            val candidate = "${base}_$suffix"
            if (usedKeys.add(candidate)) return candidate
            suffix++
        }
    }

    if (density == "full") {
        return items
            .filter { it.role != "boundary" && !isHiddenMessage(it) }
            .map { TimelineEntry.Single(it, uniqueKey("m_${it.id}")) }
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
        val key = uniqueKey("wg_${density}_${anchor ?: pending.firstOrNull()?.id ?: turn ?: "cur"}")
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
                out.add(TimelineEntry.Single(item, uniqueKey("m_${item.id}")))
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
        out.add(TimelineEntry.WorkGroup(uniqueKey("wg_${density}_active"), emptyList(), cooked = false, problem = false, activeStatus = sessionStatus))
    }
    return out
}

private const val RU_LIST_LETTERS = "АБВГДЕЖЗИКЛМНОПРСТУФХЦЧШЩЭЮЯ"
private val AUTO_NUM_REGEX = Regex("^([ \\t]*)(\\d+)\\.[ \\t]+(.*)$")
private val AUTO_RU_REGEX = Regex("^([ \\t]*)([А-ЯЁ])\\.[ \\t]+(.*)$")
private val AUTO_EN_REGEX = Regex("^([ \\t]*)([A-Z])\\.[ \\t]+(.*)$")
private val AUTO_BULLET_REGEX = Regex("^([ \\t]*)-[ \\t]+(.*)$")

private fun nextRuListLetter(ch: Char): Char? = when (ch) {
    'Ё' -> 'Ж'
    'Й' -> 'К'
    'Ъ', 'Ы', 'Ь' -> 'Э'
    else -> {
        val idx = RU_LIST_LETTERS.indexOf(ch)
        if (idx >= 0 && idx + 1 < RU_LIST_LETTERS.length) RU_LIST_LETTERS[idx + 1] else null
    }
}

private fun nextEnListLetter(ch: Char): Char? = if (ch in 'A'..'Y') (ch.code + 1).toChar() else null

private fun renumberFollowingListLines(
    afterCursor: String,
    indent: String,
    kind: String,
    expectedStart: String,
    targetStart: String,
): String {
    val firstNl = afterCursor.indexOf('\n')
    if (firstNl < 0) return afterCursor
    val restOfLine = afterCursor.substring(0, firstNl)
    val tail = afterCursor.substring(firstNl + 1)
    val lines = tail.split('\n').toMutableList()

    fun advance(value: String): String? = when (kind) {
        "num" -> value.toLongOrNull()?.let { (it + 1L).toString() }
        "ru" -> value.firstOrNull()?.let { nextRuListLetter(it)?.toString() }
        "en" -> value.firstOrNull()?.let { nextEnListLetter(it)?.toString() }
        else -> null
    }

    val lineRegex = when (kind) {
        "num" -> Regex("^([ \\t]*)(\\d+)(\\.[ \\t]+.*)$")
        "ru" -> Regex("^([ \\t]*)([А-ЯЁ])(\\.[ \\t]+.*)$")
        "en" -> Regex("^([ \\t]*)([A-Z])(\\.[ \\t]+.*)$")
        else -> return afterCursor
    }

    var expected: String? = expectedStart
    var target: String? = targetStart
    var changed = false

    for (i in lines.indices) {
        val line = lines[i]
        if (line.isBlank()) break
        val m = lineRegex.matchEntire(line)
        if (m != null && m.groupValues[1] == indent) {
            val marker = m.groupValues[2]
            val exp = expected
            val tgt = target
            if (exp != null && tgt != null && marker == exp) {
                lines[i] = "${m.groupValues[1]}$tgt${m.groupValues[3]}"
                changed = true
                expected = advance(exp)
                target = advance(tgt)
                continue
            }
            break
        }
        // Keep deeper-indented sub-items or wrapped continuation lines untouched while continuing to scan siblings
        if (line.startsWith(indent) && line.length > indent.length && (line[indent.length] == ' ' || line[indent.length] == '\t')) {
            continue
        }
        break
    }

    return if (changed) restOfLine + "\n" + lines.joinToString("\n") else afterCursor
}

internal fun normalizeLeadingInvisible(value: TextFieldValue): TextFieldValue {
    val text = value.text
    if (text.isEmpty()) return value
    var hasSpecial = false
    for (ch in text) {
        if (ch == '\u00A0' || ch == '\u1680' || ch == '\u202F' || ch == '\u205F' || ch == '\u2060' ||
            ch == '\u3000' || ch == '\uFEFF' || ch in '\u2000'..'\u200D'
        ) {
            hasSpecial = true
            break
        }
    }
    if (!hasSpecial) return value

    val sb = StringBuilder(text.length)
    var selStart = value.selection.start.coerceIn(0, text.length)
    var selEnd = value.selection.end.coerceIn(0, text.length)
    var newStart = selStart
    var newEnd = selEnd
    var inLeading = true
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        if (ch == '\n') {
            sb.append(ch)
            inLeading = true
            i++
            continue
        }
        if (inLeading) {
            when {
                ch == '\u200B' || ch == '\u200C' || ch == '\u200D' || ch == '\u2060' || ch == '\uFEFF' -> {
                    if (i < selStart) newStart--
                    if (i < selEnd) newEnd--
                    i++
                    continue
                }
                ch == '\u00A0' || ch == '\u1680' || ch == '\u202F' || ch == '\u205F' || ch == '\u3000' || ch in '\u2000'..'\u200A' -> {
                    sb.append(' ')
                    i++
                    continue
                }
                ch == ' ' || ch == '\t' -> {
                    sb.append(ch)
                    i++
                    continue
                }
                else -> inLeading = false
            }
        }
        sb.append(ch)
        i++
    }
    val cleaned = sb.toString()
    if (cleaned == text) return value
    return value.copy(
        text = cleaned,
        selection = TextRange(newStart.coerceIn(0, cleaned.length), newEnd.coerceIn(0, cleaned.length)),
        composition = null,
    )
}

internal fun applyAutoListOnEnter(previous: TextFieldValue, incoming: TextFieldValue): TextFieldValue {
    if (!incoming.selection.collapsed) return incoming
    val selStart = minOf(previous.selection.start, previous.selection.end).coerceIn(0, previous.text.length)
    val selEnd = maxOf(previous.selection.start, previous.selection.end).coerceIn(0, previous.text.length)
    val prefix = previous.text.substring(0, selStart)
    val suffix = previous.text.substring(selEnd)
    val expectedText = "$prefix\n$suffix"
    val cursor = incoming.selection.start
    if (incoming.text != expectedText || cursor != prefix.length + 1) return incoming

    val lineStart = prefix.lastIndexOf('\n') + 1
    val currentLine = prefix.substring(lineStart)
    val restOfLine = suffix.substringBefore('\n')

    val indent: String
    val kind: String?
    val currentMarker: String?
    val nextMarker: String?
    val nextNextMarker: String?
    val nextPrefix: String?
    val isEmptyBody: Boolean
    val numMatch = AUTO_NUM_REGEX.matchEntire(currentLine)
    val ruMatch = if (numMatch == null) AUTO_RU_REGEX.matchEntire(currentLine) else null
    val enMatch = if (numMatch == null && ruMatch == null) AUTO_EN_REGEX.matchEntire(currentLine) else null
    val bulletMatch = if (numMatch == null && ruMatch == null && enMatch == null) AUTO_BULLET_REGEX.matchEntire(currentLine) else null

    when {
        numMatch != null -> {
            val num = numMatch.groupValues[2].toLongOrNull() ?: return incoming
            indent = numMatch.groupValues[1]
            kind = "num"
            currentMarker = num.toString()
            nextMarker = (num + 1L).toString()
            nextNextMarker = (num + 2L).toString()
            isEmptyBody = numMatch.groupValues[3].isBlank()
            nextPrefix = "$indent$nextMarker. "
        }
        ruMatch != null -> {
            val ch = ruMatch.groupValues[2][0]
            indent = ruMatch.groupValues[1]
            kind = "ru"
            currentMarker = ch.toString()
            val next = nextRuListLetter(ch)
            nextMarker = next?.toString()
            nextNextMarker = next?.let { nextRuListLetter(it)?.toString() }
            isEmptyBody = ruMatch.groupValues[3].isBlank()
            nextPrefix = nextMarker?.let { "$indent$it. " }
        }
        enMatch != null -> {
            val ch = enMatch.groupValues[2][0]
            indent = enMatch.groupValues[1]
            kind = "en"
            currentMarker = ch.toString()
            val next = nextEnListLetter(ch)
            nextMarker = next?.toString()
            nextNextMarker = next?.let { nextEnListLetter(it)?.toString() }
            isEmptyBody = enMatch.groupValues[3].isBlank()
            nextPrefix = nextMarker?.let { "$indent$it. " }
        }
        bulletMatch != null -> {
            indent = bulletMatch.groupValues[1]
            kind = null
            currentMarker = null
            nextMarker = null
            nextNextMarker = null
            isEmptyBody = bulletMatch.groupValues[2].isBlank()
            nextPrefix = "$indent- "
        }
        else -> return incoming
    }

    if (isEmptyBody) {
        if (restOfLine.isNotBlank()) return incoming
        val updatedSuffix = if (kind != null && nextMarker != null && currentMarker != null) {
            renumberFollowingListLines(suffix, indent, kind, expectedStart = nextMarker, targetStart = currentMarker)
        } else {
            suffix
        }
        val clearedText = previous.text.substring(0, lineStart) + updatedSuffix
        return incoming.copy(text = clearedText, selection = TextRange(lineStart), composition = null)
    }
    if (nextPrefix == null) return incoming

    val updatedSuffix = if (kind != null && nextMarker != null && nextNextMarker != null) {
        renumberFollowingListLines(suffix, indent, kind, expectedStart = nextMarker, targetStart = nextNextMarker)
    } else {
        suffix
    }
    val inserted = "\n$nextPrefix"
    val nextText = prefix + inserted + updatedSuffix
    val nextCursor = prefix.length + inserted.length
    return incoming.copy(text = nextText, selection = TextRange(nextCursor), composition = null)
}

private data class GalleryItem(
    val model: Any,
    val downloadUrl: String? = null,
    val label: String = "",
)

private val MD_IMAGE_REGEX = Regex("!\\[([^\\]]*)\\]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)")

private fun resolveAttachmentImageUrl(f: ChatFileRef, baseUrl: String, projectName: String): String = when {
    f.url.startsWith("https://") || f.url.startsWith("data:image/") -> f.url
    f.url.startsWith("/") && baseUrl.isNotBlank() -> UtaruUrls.fileUrl(baseUrl, f.url).orEmpty()
    f.name.isNotBlank() && baseUrl.isNotBlank() && f.isImageFile() -> UtaruUrls.uploadThumbnailUrl(baseUrl, projectName, f.name)
    else -> ""
}

private fun resolveMarkdownImageUrl(dest: String, baseUrl: String, projectName: String): String? {
    val d = dest.trim()
    if (d.startsWith("https://") || d.startsWith("data:image/")) return d
    if (baseUrl.isBlank()) return null
    val cleaned = d.removePrefix("sandbox:").removePrefix("file://")
    val local = when {
        cleaned.startsWith("/projects/") || cleaned.startsWith("/uploads/") || cleaned.startsWith("/api/uploads/") || cleaned.startsWith("/shared/public/") -> cleaned
        !d.contains("://") && !d.startsWith("#") && !d.startsWith("javascript:", true) && projectName.isNotBlank() -> {
            val rel = d.removePrefix("./").trimStart('/')
            if (rel.isNotEmpty() && !rel.contains("..")) "/projects/$projectName/$rel" else null
        }
        else -> null
    }
    return local?.let { UtaruUrls.fileUrl(baseUrl, it) }
}

private fun collectMessageGalleryItems(item: ChatMessage, baseUrl: String, projectName: String): List<GalleryItem> {
    val result = mutableListOf<GalleryItem>()
    val seenUrls = HashSet<String>()
    MD_IMAGE_REGEX.findAll(item.text).forEach { m ->
        val alt = m.groupValues[1]
        val dest = m.groupValues[2]
        val resolved = resolveMarkdownImageUrl(dest, baseUrl, projectName)
        if (!resolved.isNullOrBlank() && seenUrls.add(resolved)) {
            result.add(GalleryItem(model = resolved, downloadUrl = resolved.takeIf { it.startsWith("https://") }, label = alt))
        }
    }
    item.files.forEach { f ->
        if (!f.isImageFile()) return@forEach
        val url = resolveAttachmentImageUrl(f, baseUrl, projectName)
        val bytes = f.data.takeIf { it.isNotBlank() }?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
        val model: Any? = bytes ?: url.takeIf { it.isNotBlank() }
        if (model != null) {
            val dedupKey = url.ifBlank { "inline:${f.name}:${f.data.take(32)}" }
            if (seenUrls.add(dedupKey)) {
                result.add(GalleryItem(model = model, downloadUrl = url.takeIf { it.startsWith("https://") }, label = f.name))
            }
        }
    }
    return result
}

@Composable
fun ChatScreen(
    state: AppUiState,
    repo: UtaruRepository,
    onOpenDiff: (String) -> Unit,
    onReloadEmpty: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val chatTypo = LocalUtaruChatTypography.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val active = state.activeChat
    val chatScopeKey = active?.editorKey
    val draftKey = "${active?.profileId}/${active?.projectName}/${active?.draftChatId ?: "new"}"
    val provider = state.state.profiles.firstOrNull { it.id == active?.profileId }?.provider ?: state.chatSettings?.provider
    val settings = state.chatSettings

    fun clampSelection(range: TextRange, textLength: Int): TextRange =
        TextRange(range.start.coerceIn(0, textLength), range.end.coerceIn(0, textLength))

    // Seed draft text, skills & cursor synchronously from memory cache so re-entering a chat never flickers
    val initialCachedDraft = remember(chatScopeKey) {
        if (active != null && !active.isDemo) repo.peekDraft(active.profileId, active.projectName, active.draftChatId) else ""
    }
    val initialCachedSkills = remember(chatScopeKey) {
        if (active != null && !active.isDemo) repo.peekDraftSkills(active.profileId, active.projectName, active.draftChatId) else emptyList()
    }
    val initialSelection = remember(chatScopeKey) {
        val text = initialCachedDraft.orEmpty()
        if (active != null && !active.isDemo) {
            repo.loadDraftCursor(active.profileId, active.projectName, active.draftChatId)
                ?.let { clampSelection(TextRange(it.first, it.second), text.length) }
                ?: TextRange(text.length)
        } else {
            TextRange.Zero
        }
    }

    // Scoped per active chat so nothing leaks across chats
    var draft by remember(chatScopeKey) { mutableStateOf(TextFieldValue(initialCachedDraft.orEmpty(), initialSelection)) }
    var draftLoaded by remember(chatScopeKey) { mutableStateOf(initialCachedDraft != null && initialCachedSkills != null) }
    var editRevision by remember(chatScopeKey) { mutableLongStateOf(0L) }
    var sending by remember(chatScopeKey) { mutableStateOf(false) }
    var loadingAttachments by remember(chatScopeKey) { mutableStateOf(false) }
    var savedCursorSelection by remember(chatScopeKey) { mutableStateOf<TextRange?>(initialSelection) }
    var pendingCursorRestore by remember(chatScopeKey) { mutableStateOf(false) }
    var composerFocused by remember(chatScopeKey) { mutableStateOf(false) }
    val composerFocusRequester = remember(chatScopeKey) { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val attachments = remember(chatScopeKey) { mutableStateListOf<AttachmentDraft>() }
    val selectedSkills = remember(chatScopeKey) { mutableStateListOf<String>().apply { addAll(initialCachedSkills.orEmpty()) } }
    val expandedGroups = remember(chatScopeKey) { mutableStateMapOf<String, Boolean>() }
    val expandedItems = remember(chatScopeKey) { mutableStateMapOf<String, Boolean>() }
    var btwCard by remember(chatScopeKey) { mutableStateOf<Triple<String, String?, Boolean>?>(null) } // (question, answerOrError, loading)
    var stepsExpanded by remember(chatScopeKey) { mutableStateOf(false) }
    var initialScrolled by remember(chatScopeKey) { mutableStateOf(false) }
    var followBottom by remember(chatScopeKey) { mutableStateOf(true) }
    var forceScrollSignal by remember(chatScopeKey) { mutableIntStateOf(0) }
    var stopArmed by remember(chatScopeKey) { mutableStateOf(false) }
    val seenKeys = remember(chatScopeKey) { mutableSetOf<String>() }
    val animatingKeys = remember(chatScopeKey) { mutableStateMapOf<String, Boolean>() }

    var availableSkills by remember(chatScopeKey) { mutableStateOf<List<SkillItem>>(emptyList()) }
    var skillsLoading by remember(chatScopeKey) { mutableStateOf(false) }
    var showScheduleDialog by remember(chatScopeKey) { mutableStateOf(false) }
    var scheduleResponse by remember(chatScopeKey) { mutableStateOf(ScheduleResponse()) }
    var editMessageTarget by remember(chatScopeKey) { mutableStateOf<ChatMessage?>(null) }
    var editMessageText by remember(chatScopeKey) { mutableStateOf("") }
    var editQueueTarget by remember(chatScopeKey) { mutableStateOf<Triple<QueueItem, Boolean, Pair<List<String>, List<AttachmentDraft>>>?>(null) }
    var savingEdit by remember(chatScopeKey) { mutableStateOf(false) }
    var editError by remember(chatScopeKey) { mutableStateOf<String?>(null) }
    var editQueueText by remember(chatScopeKey) { mutableStateOf("") }
    var interruptConfirmQueue by remember(chatScopeKey) { mutableStateOf<QueueItem?>(null) }
    var rangeEditIdx by remember(chatScopeKey) { mutableStateOf<Int?>(null) }
    var rangeEditText by remember(chatScopeKey) { mutableStateOf("") }
    var galleryImages by remember(chatScopeKey) { mutableStateOf<Pair<List<GalleryItem>, Int>?>(null) }
    var markdownViewer by remember(chatScopeKey) { mutableStateOf<Triple<String, String, File>?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    var recording by remember { mutableStateOf(false) }
    var transcribing by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var speechStopTimeoutJob by remember { mutableStateOf<Job?>(null) }
    var voiceLastPartial by remember { mutableStateOf("") }
    var voiceSessionGen by remember { mutableStateOf(0) }

    DisposableEffect(chatScopeKey) {
        onDispose {
            if (active != null && !active.isDemo) {
                if (draft.text.isNotEmpty()) {
                    val sel = clampSelection(savedCursorSelection ?: draft.selection, draft.text.length)
                    repo.saveDraftCursor(active.profileId, active.projectName, active.draftChatId, sel.start, sel.end)
                }
                repo.flushPendingDraft()
            }
            speechStopTimeoutJob?.cancel()
            speechStopTimeoutJob = null
            voiceSessionGen += 1
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            recorder = null
            recording = false
            transcribing = false
        }
    }

    val isBusy = isBusyStatus(state.chatInfo?.status)
    val baseUrl = repo.currentBaseUrl()
    val profileObj = state.state.profiles.firstOrNull { it.id == active?.profileId }
    val isReadOnly = state.chatInfo?.writable == false

    // Auto-collapse two-tap Stop pill back to timer-only after 4s or when task finishes
    LaunchedEffect(stopArmed, isBusy) {
        if (!isBusy) {
            stopArmed = false
        } else if (stopArmed) {
            delay(4000)
            stopArmed = false
        }
    }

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
        if (active != null && !active.isDemo && (initialCachedDraft == null || initialCachedSkills == null)) {
            val loaded = repo.loadDraftBundle(active.profileId, active.projectName, active.draftChatId)
            draftLoaded = true
            if (editRevision != 0L || !repo.isCurrentDraft(loaded)) return@LaunchedEffect
            if (loaded.text != draft.text && draft.text.isEmpty()) {
                val savedRange = repo.loadDraftCursor(active.profileId, active.projectName, active.draftChatId)
                val initialSel = savedRange?.let { clampSelection(TextRange(it.first, it.second), loaded.text.length) }
                    ?: TextRange(loaded.text.length)
                draft = TextFieldValue(loaded.text, initialSel)
                savedCursorSelection = initialSel
            }
            if (loaded.skills.isNotEmpty() && selectedSkills.isEmpty()) {
                selectedSkills.addAll(loaded.skills)
            }
        }
    }

    LaunchedEffect(state.syncedDraft, draftKey, sending) {
        if (sending) return@LaunchedEffect
        val synced = state.syncedDraft ?: return@LaunchedEffect
        if (active == null || active.isDemo || synced.scopeKey != draftKey) return@LaunchedEffect
        if (!repo.isCurrentDraft(synced)) return@LaunchedEffect
        if (synced.text != draft.text) {
            val endSel = TextRange(synced.text.length)
            draft = TextFieldValue(synced.text, endSel)
            savedCursorSelection = endSel
        }
        if (synced.skills != selectedSkills.toList()) {
            selectedSkills.clear()
            selectedSkills.addAll(synced.skills)
        }
    }

    LaunchedEffect(state.sharedDraftText, state.sharedDraftFiles, chatScopeKey, draftLoaded) {
        if (active == null || active.isDemo || !draftLoaded) return@LaunchedEffect
        val text = state.sharedDraftText
        val files = state.sharedDraftFiles
        if (!text.isNullOrBlank() || files.isNotEmpty()) {
            if (!text.isNullOrBlank()) {
                val merged = if (draft.text.isBlank()) text else "${draft.text}\n$text"
                draft = TextFieldValue(merged, TextRange(merged.length))
            }
            val supported = files.filter { AttachmentInput.kind(it.name, it.mime, settings) == it.kind }
            if (supported.size != files.size || supported.size + attachments.size > 8) repo.setError("UTM-009 · ${t(1335)}")
            attachments.addAll(supported.take((8 - attachments.size).coerceAtLeast(0)))
            editRevision++
            repo.saveDraft(active.profileId, active.projectName, active.draftChatId, draft.text, selectedSkills.toList())
            repo.consumeSharedDraft()
        }
    }

    val density = LocalDensity.current
    val view = LocalView.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var prevImeBottomPx by remember(chatScopeKey) { mutableIntStateOf(0) }
    var pendingClearFocusAfterImeHide by remember(chatScopeKey) { mutableStateOf(false) }

    LaunchedEffect(composerFocused, pendingCursorRestore, imeBottomPx) {
        if (composerFocused && pendingCursorRestore) {
            savedCursorSelection?.let { saved ->
                val clamped = clampSelection(saved, draft.text.length)
                if (draft.selection != clamped) {
                    draft = draft.copy(selection = clamped)
                }
            }
            if (imeBottomPx > 0) {
                delay(140)
                pendingCursorRestore = false
            }
        }
    }

    val timeline = remember(state.chatMessages, state.density, state.chatInfo?.status) {
        buildTimeline(state.chatMessages, state.density, state.chatInfo?.status)
    }

    val isAtBottom by remember {
        derivedStateOf { !listState.canScrollForward }
    }
    val bottomSentinelIndex = timeline.size + (if (settings?.history == true) 1 else 0)

    // Resume following automatically once the user scrolls all the way back to the bottom
    LaunchedEffect(isAtBottom, listState.isScrollInProgress) {
        if (isAtBottom && !listState.isScrollInProgress) {
            followBottom = true
        }
    }

    // 1) On entering a chat, immediately land at the newest messages at the very bottom
    LaunchedEffect(chatScopeKey, timeline.size) {
        if (timeline.isNotEmpty() && !initialScrolled) {
            timeline.forEach { seenKeys.add(it.key) }
            followBottom = true
            listState.scrollToItem(bottomSentinelIndex)
            initialScrolled = true
        } else if (initialScrolled) {
            // Mark newly arrived user messages for smooth slide-up entrance
            var addedNew = false
            timeline.forEach { entry ->
                if (seenKeys.add(entry.key)) {
                    addedNew = true
                    if (entry is TimelineEntry.Single && entry.item.role == "user") {
                        animatingKeys[entry.key] = true
                    }
                }
            }
            if (addedNew && followBottom && timeline.isNotEmpty()) {
                listState.scrollToItem(bottomSentinelIndex)
            }
        }
    }

    // Keep pinned to the very bottom during streaming updates, steps, and approvals while following
    val lastMessage = state.chatMessages.lastOrNull()
    LaunchedEffect(
        state.chatMessages.size,
        lastMessage?.id,
        lastMessage?.text?.length,
        lastMessage?.files?.size,
        state.chatPhase?.kind,
        state.chatPhase?.title,
        state.chatSteps.size,
        state.chatApprovals.size,
        btwCard?.second?.length,
    ) {
        if (initialScrolled && followBottom && timeline.isNotEmpty()) {
            listState.scrollToItem(bottomSentinelIndex)
        }
    }

    fun findActivityWindow(): android.view.Window? {
        var c: Context = context
        while (c is ContextWrapper && c !is Activity) {
            c = c.baseContext
        }
        return (c as? Activity)?.window
    }

    fun hideKeyboardSmoothly() {
        val window = findActivityWindow()
        if (window != null) {
            WindowCompat.getInsetsController(window, view).hide(WindowInsetsCompat.Type.ime())
        } else {
            keyboardController?.hide()
        }
        if (imeBottomPx > 0) {
            pendingClearFocusAfterImeHide = true
        } else {
            pendingClearFocusAfterImeHide = false
            focusManager.clearFocus(force = false)
        }
    }

    // 2) After sending a message, jump to the bottom cleanly without fighting an active IME hide animation
    LaunchedEffect(forceScrollSignal) {
        if (forceScrollSignal > 0 && timeline.isNotEmpty()) {
            followBottom = true
            if (imeBottomPx > 0 || pendingClearFocusAfterImeHide) {
                listState.scrollToItem(bottomSentinelIndex)
            } else {
                listState.animateScrollToItem(bottomSentinelIndex)
            }
        }
    }

    // 3) Keep pinned to bottom as IME animates up/down while following; save cursor & clear focus when IME hides
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > prevImeBottomPx) {
            pendingClearFocusAfterImeHide = false
        }
        if (imeBottomPx != prevImeBottomPx && followBottom && timeline.isNotEmpty()) {
            listState.scrollToItem(bottomSentinelIndex)
        }
        if (prevImeBottomPx > 0 && imeBottomPx == 0) {
            val curSel = clampSelection(draft.selection, draft.text.length)
            savedCursorSelection = curSel
            if (active != null && !active.isDemo && draft.text.isNotEmpty()) {
                repo.saveDraftCursor(active.profileId, active.projectName, active.draftChatId, curSel.start, curSel.end)
            }
            pendingClearFocusAfterImeHide = false
            focusManager.clearFocus(force = false)
        } else if (imeBottomPx == 0 && pendingClearFocusAfterImeHide) {
            pendingClearFocusAfterImeHide = false
            focusManager.clearFocus(force = false)
        }
        prevImeBottomPx = imeBottomPx
    }

    val currentImeBottomPx by rememberUpdatedState(imeBottomPx)
    val currentHideKeyboardSmoothly by rememberUpdatedState(::hideKeyboardSmoothly)
    val hideKeyboardThresholdPx = with(density) { 18.dp.toPx() }
    val transcriptNestedScrollConnection = remember(chatScopeKey, hideKeyboardThresholdPx) {
        var upwardDragPx = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (abs(available.y) > 2f) {
                        stopArmed = false
                    }
                    if (available.y > 0f) {
                        followBottom = false
                        if (currentImeBottomPx > 0 || composerFocused) {
                            upwardDragPx += available.y
                            if (upwardDragPx >= hideKeyboardThresholdPx) {
                                upwardDragPx = 0f
                                val curSel = clampSelection(draft.selection, draft.text.length)
                                savedCursorSelection = curSel
                                if (active != null && !active.isDemo && draft.text.isNotEmpty()) {
                                    repo.saveDraftCursor(active.profileId, active.projectName, active.draftChatId, curSel.start, curSel.end)
                                }
                                pendingCursorRestore = true
                                currentHideKeyboardSmoothly()
                            }
                        }
                    } else if (available.y < 0f) {
                        upwardDragPx = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                upwardDragPx = 0f
                return Velocity.Zero
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        loadingAttachments = true
        scope.launch {
            try {
                for (uri in uris) {
                    val file = readUriAsAttachment(context, uri, settings, attachments.toList())
                    if (file != null) attachments.add(file) else repo.setError("UTM-009 · ${t(1335)}")
                }
            } finally {
                loadingAttachments = false
            }
        }
    }

    fun applyVoiceText(base: String, spoken: String) {
        val clean = spoken.trim()
        val merged = when {
            clean.isEmpty() -> base
            base.isBlank() -> clean
            base.endsWith(" ") || base.endsWith("\n") -> "$base$clean"
            else -> "$base $clean"
        }
        draft = TextFieldValue(merged, TextRange(merged.length))
        editRevision++
        savedCursorSelection = null
        pendingCursorRestore = false
        if (active != null && !active.isDemo) {
            repo.saveDraft(active.profileId, active.projectName, active.draftChatId, merged, selectedSkills.toList())
        }
    }

    fun cleanupSystemSpeech(cancel: Boolean) {
        speechStopTimeoutJob?.cancel()
        speechStopTimeoutJob = null
        val sr = speechRecognizer
        speechRecognizer = null
        if (sr != null) {
            if (cancel) runCatching { sr.cancel() }
            runCatching { sr.destroy() }
        }
        recording = false
        transcribing = false
    }

    val speechIntentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
                .trim()
            if (spoken.isNotEmpty()) {
                applyVoiceText(draft.text, spoken)
            }
        }
    }

    fun launchSpeechIntentFallback(): Boolean {
        if (!hasSpeechActivityIntent(context)) return false
        return runCatching {
            speechIntentLauncher.launch(buildSpeechIntent(context, state.voiceConfig.language, state.language))
            true
        }.getOrDefault(false)
    }

    fun startSystemSpeech() {
        cleanupSystemSpeech(cancel = true)
        val sr = runCatching { createSystemSpeechRecognizer(context) }.getOrNull()
        if (sr == null) {
            if (!launchSpeechIntentFallback()) repo.setError("UTM-010 · ${t(2062)}")
            return
        }
        val gen = voiceSessionGen + 1
        voiceSessionGen = gen
        val baseText = draft.text
        var ready = false
        voiceLastPartial = ""
        speechRecognizer = sr
        recording = true
        transcribing = false

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (gen != voiceSessionGen) return
                ready = true
                recording = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (gen != voiceSessionGen) return
                recording = false
                transcribing = true
                speechStopTimeoutJob?.cancel()
                speechStopTimeoutJob = scope.launch {
                    delay(2500)
                    if (gen == voiceSessionGen) cleanupSystemSpeech(cancel = true)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (gen != voiceSessionGen) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                    .trim()
                if (partial.isNotEmpty()) {
                    voiceLastPartial = partial
                    applyVoiceText(baseText, partial)
                }
            }

            override fun onResults(results: Bundle?) {
                if (gen != voiceSessionGen) return
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                    .trim()
                if (spoken.isNotEmpty()) {
                    applyVoiceText(baseText, spoken)
                } else if (voiceLastPartial.isNotEmpty()) {
                    applyVoiceText(baseText, voiceLastPartial)
                }
                cleanupSystemSpeech(cancel = false)
            }

            override fun onError(error: Int) {
                if (gen != voiceSessionGen) return
                cleanupSystemSpeech(cancel = false)
                if (!ready && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS && launchSpeechIntentFallback()) {
                    return
                }
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                    SpeechRecognizer.ERROR_CLIENT -> Unit
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> repo.setError("UTM-010 · ${t(2063)}")
                    else -> repo.setError("UTM-010 · ${speechErrorMessage(error, t(2062))}")
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = buildSpeechIntent(context, state.voiceConfig.language, state.language)
        try {
            sr.startListening(intent)
        } catch (e: Exception) {
            cleanupSystemSpeech(cancel = true)
            if (!launchSpeechIntentFallback()) {
                repo.setError("UTM-010 · ${e.message ?: t(2062)}")
            }
        }
    }

    fun stopSystemSpeech() {
        val sr = speechRecognizer
        if (sr == null) {
            recording = false
            transcribing = false
            return
        }
        val gen = voiceSessionGen
        recording = false
        transcribing = true
        runCatching { sr.stopListening() }
        speechStopTimeoutJob?.cancel()
        speechStopTimeoutJob = scope.launch {
            delay(2500)
            if (gen == voiceSessionGen) cleanupSystemSpeech(cancel = true)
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
            repo.setError("UTM-010 · ${e.message ?: t(2062)}")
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

    fun startVoiceInput() {
        if (state.voiceConfig.engine == "custom") startRecording() else startSystemSpeech()
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceInput() else repo.setError("UTM-010 · ${t(2063)}")
    }

    fun toggleVoice(onResult: (String) -> Unit) {
        if (recording) {
            if (speechRecognizer != null) stopSystemSpeech() else stopAndTranscribe(onResult)
        } else if (state.voiceConfig.engine != "custom" && !hasSystemSpeechService(context) && hasSpeechActivityIntent(context)) {
            if (!launchSpeechIntentFallback()) repo.setError("UTM-010 · ${t(2062)}")
        } else {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (ok) startVoiceInput() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openChatLink(dest: String, label: String, saveToDownloads: Boolean = false) {
        val origin = baseUrl
        val rawClean = dest.trim().removePrefix("sandbox:").removePrefix("file://")
        val sameHostPath = runCatching {
            if (rawClean.startsWith("http://", true) || rawClean.startsWith("https://", true)) {
                val parsed = java.net.URI(rawClean)
                val pathOnly = parsed.path.orEmpty()
                if (pathOnly.startsWith("/projects/") || pathOnly.startsWith("/uploads/") || pathOnly.startsWith("/shared/public/")) {
                    pathOnly
                } else null
            } else null
        }.getOrNull()
        val clean = (sameHostPath ?: rawClean).substringBefore('?').substringBefore('#')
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
                val isMarkdown = fileName.endsWith(".md", ignoreCase = true) || fileName.endsWith(".markdown", ignoreCase = true)
                if (isMarkdown && file.length() <= 2L * 1024L * 1024L) {
                    val mdText = withContext(Dispatchers.IO) { runCatching { file.readText(Charsets.UTF_8) }.getOrNull() }
                    if (mdText != null) {
                        markdownViewer = Triple(fileName, mdText, file)
                        return@launch
                    }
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
        if (active == null || sending || loadingAttachments || !draftLoaded) return
        if (!active.isDemo && active.sessionId == null) return
        val raw = draft.text.trim()
        // Intercept slash commands in composer
        if (!queue && attachments.isEmpty() && selectedSkills.isEmpty() && raw.startsWith("/")) {
            val parts = raw.substring(1).split(Regex("\\s+"), limit = 2)
            val cmdName = parts[0].lowercase()
            val cmdArg = parts.getOrNull(1).orEmpty().trim()
            when {
                cmdName == "btw" && cmdArg.isNotBlank() -> {
                    draft = TextFieldValue("")
                    savedCursorSelection = null
                    pendingCursorRestore = false
                    if (!active.isDemo) repo.saveDraft(active.profileId, active.projectName, active.draftChatId, "")
                    btwCard = Triple(cmdArg, null, true)
                    scope.launch {
                        val res = repo.chatCommand("btw", JSONObject().put("question", cmdArg))
                        val ans = res?.optString("answer")?.ifBlank { res.optString("text") }
                        btwCard = Triple(cmdArg, ans ?: repo.ui.value.error ?: t(1324), false)
                    }
                    return
                }
                cmdName == "diff" -> {
                    draft = TextFieldValue("")
                    savedCursorSelection = null
                    pendingCursorRestore = false
                    onOpenDiff(active.projectName)
                    return
                }
                cmdName == "thinking" -> {
                    draft = TextFieldValue("")
                    savedCursorSelection = null
                    pendingCursorRestore = false
                    scope.launch { repo.chatCommand("command", JSONObject().put("name", "thinking").put("text", cmdArg)) }
                    return
                }
                settings?.commands?.any { it.equals(cmdName, ignoreCase = true) } == true -> {
                    draft = TextFieldValue("")
                    savedCursorSelection = null
                    pendingCursorRestore = false
                    scope.launch { repo.chatCommand("command", JSONObject().put("name", cmdName).put("text", cmdArg)) }
                    return
                }
            }
        }
        if ((draft.text.isBlank() && attachments.isEmpty()) || draft.text.length > 200_000) {
            repo.setError("UTM-009 · ${t(1335)}")
            return
        }
        val textToSend = draft.text
        val filesToSend = attachments.toList()
        val skillsToSend = selectedSkills.toList()
        val revision = editRevision
        sending = true
        followBottom = true
        forceScrollSignal += 1
        hideKeyboardSmoothly()
        scope.launch {
            try {
                if (repo.ui.value.activeChat?.editorKey != chatScopeKey) return@launch
                val sent = repo.sendPrompt(textToSend, filesToSend, skillsToSend, queue = queue)
                if (sent && editRevision == revision && draft.text == textToSend && selectedSkills.toList() == skillsToSend) {
                    draft = TextFieldValue("")
                    savedCursorSelection = null
                    pendingCursorRestore = false
                    selectedSkills.clear()
                    attachments.removeAll { current -> filesToSend.any { it === current } }
                }
            } finally {
                sending = false
            }
        }
    }

    UtaruBackgroundBox(modifier = modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        if (active == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Text(
                    t(11),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.bgInk.muted,
                    textAlign = TextAlign.Center,
                )
                UtaruIconBtn(
                    onClick = { onReloadEmpty?.invoke() ?: repo.reloadChats() },
                    size = 44.dp,
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = t(1061),
                        tint = p.bgInk.muted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            return@UtaruBackgroundBox
        }

        val chatWidthFraction = m.chatWidthPercent.coerceIn(70, 100) / 100f
        var dockHeightPx by remember { mutableIntStateOf(0) }
        var composerHeightPx by remember { mutableIntStateOf(0) }
        val composerBottomPadDp = 7.dp
        val composerPillHeightDp = with(density) { composerHeightPx.toDp() }
        // Clip transcript at the composer pill's vertical midpoint so chat glides behind its rounded top corners
        // while staying cleanly hidden below the pill without adding an opaque seam over themed backgrounds.
        val transcriptClipBottomDp = if (composerHeightPx > 0) {
            composerBottomPadDp + (composerPillHeightDp / 2f)
        } else {
            56.dp
        }
        val dockHeightDp = with(density) { dockHeightPx.toDp() }
        val overlapHeightDp = (dockHeightDp - transcriptClipBottomDp).coerceAtLeast(0.dp)

        LaunchedEffect(dockHeightPx) {
            if (dockHeightPx > 0 && initialScrolled && followBottom && timeline.isNotEmpty()) {
                listState.scrollToItem(bottomSentinelIndex)
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Transcript area extends behind the upper half of the floating composer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = transcriptClipBottomDp),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().nestedScroll(transcriptNestedScrollConnection),
                    contentPadding = PaddingValues(top = 12.dp, bottom = overlapHeightDp + 54.dp, start = 4.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (settings?.history == true) {
                        item(key = "load-history") {
                            Box(modifier = Modifier.widthIn(max = 830.dp).fillMaxWidth(chatWidthFraction), contentAlignment = Alignment.Center) {
                                UtaruActionButton(onClick = { scope.launch { repo.chatCommand("history") } }) {
                                    Text(t(317), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    items(timeline, key = { it.key }) { entry ->
                        val animateEntrance = animatingKeys[entry.key] == true
                        val slideAnim = remember(entry.key) { Animatable(if (animateEntrance) 1f else 0f) }
                        LaunchedEffect(entry.key, animateEntrance) {
                            if (animateEntrance) {
                                slideAnim.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                                animatingKeys.remove(entry.key)
                            }
                        }
                        val slideOffsetPx = with(density) { 42.dp.toPx() } * slideAnim.value
                        Box(
                            modifier = Modifier
                                .animateItem(fadeInSpec = null, fadeOutSpec = null)
                                .widthIn(max = 830.dp)
                                .fillMaxWidth(chatWidthFraction)
                                .graphicsLayer {
                                    translationY = slideOffsetPx
                                    alpha = 1f - (slideAnim.value * 0.65f)
                                },
                        ) {
                            when (entry) {
                                is TimelineEntry.Single -> {
                                    val allowEdit = !isReadOnly && !isBusy && state.chatQueued.isEmpty() && state.chatApprovals.isEmpty() &&
                                        (entry.item.editTurn || (settings?.canFork == true && provider == "antigravity"))
                                    ChatTimelineItem(
                                        item = entry.item,
                                            account = profileObj,
                                        allowEdit = allowEdit,
                                        canFork = !isBusy && settings?.canFork == true,
                                        isIdle = !isBusy,
                                        baseUrl = baseUrl.orEmpty(),
                                        projectName = active.projectName,
                                        expanded = expandedItems[entry.item.id] ?: false,
                                        onToggleExpand = { expandedItems[entry.item.id] = !(expandedItems[entry.item.id] ?: false) },
                                        t = t,
                                        onLinkClick = { d, l -> openChatLink(d, l, false) },
                                        onSaveFile = { d, l -> openChatLink(d, l, true) },
                                        onImageClick = { url ->
                                            val all = collectMessageGalleryItems(entry.item, baseUrl.orEmpty(), active.projectName)
                                            val idx = all.indexOfFirst { it.downloadUrl == url || it.model == url || (url.startsWith("inline:") && it.label == url.removePrefix("inline:")) }
                                            if (all.isNotEmpty() && idx >= 0) {
                                                galleryImages = all to idx
                                            } else {
                                                galleryImages = listOf(GalleryItem(model = url, downloadUrl = url.takeIf { it.startsWith("https://") })) to 0
                                            }
                                        },
                                        onEdit = { editError = null; editMessageTarget = entry.item; editMessageText = entry.item.text },
                                        onFork = { scope.launch { repo.chatCommand("fork", JSONObject().put("itemId", entry.item.id)) } },
                                    )
                                }
                                is TimelineEntry.WorkGroup -> {
                                    // Web collapses active work groups by default unless user toggles them open
                                    val isOpen = expandedGroups[entry.key] ?: false
                                    val phaseText = if (!entry.cooked) {
                                        if (state.chatInfo?.status == "waiting") t(1326)
                                        else t.localizePhase(state.chatPhase).ifBlank { t(378) }
                                    } else ""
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
                                        onImageClick = { url ->
                                            val all = entry.items.flatMap { collectMessageGalleryItems(it, baseUrl.orEmpty(), active.projectName) }
                                            val idx = all.indexOfFirst { it.downloadUrl == url || it.model == url || (url.startsWith("inline:") && it.label == url.removePrefix("inline:")) }
                                            if (all.isNotEmpty() && idx >= 0) {
                                                galleryImages = all to idx
                                            } else {
                                                galleryImages = listOf(GalleryItem(model = url, downloadUrl = url.takeIf { it.startsWith("https://") })) to 0
                                            }
                                        },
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

                // Error banner if present
                if (!state.error.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .widthIn(max = 830.dp)
                            .fillMaxWidth(chatWidthFraction)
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

            // Transparent floating #web-chat-overlay row above the dock: [status] | [centered ↓ jump] | [amber Stop + timer]
            // Hide the small floating status pill whenever the active WorkGroup card is visible on screen (single live status like web)
            val activeWorkGroupKey = remember(timeline) {
                timeline.lastOrNull { it is TimelineEntry.WorkGroup && !it.cooked }?.key
            }
            val isWorkGroupVisible by remember(activeWorkGroupKey) {
                derivedStateOf {
                    activeWorkGroupKey != null && listState.layoutInfo.visibleItemsInfo.any { it.key == activeWorkGroupKey }
                }
            }
            val connectionNotice = when {
                state.chatInfo?.connecting == true -> t(42)
                state.chatConnection == "reconnecting" -> t(1320)
                state.offlineMode -> t(1319)
                else -> ""
            }
            val statusNotice = when {
                connectionNotice.isNotBlank() -> connectionNotice
                isWorkGroupVisible -> ""
                state.chatInfo?.status == "waiting" -> t(1326)
                isBusy -> t.localizePhase(state.chatPhase).ifBlank { t(378) }
                else -> ""
            }
            val showJump = !isAtBottom && !followBottom && timeline.isNotEmpty()
            if (statusNotice.isNotBlank() || showJump || isBusy) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = dockHeightDp)
                        .padding(horizontal = 4.dp, vertical = 5.dp)
                        .widthIn(max = 830.dp)
                        .fillMaxWidth(chatWidthFraction),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (statusNotice.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                        .background(p.input)
                                        .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                        .then(if (activeWorkGroupKey != null && isBusy) Modifier.clickable {
                                            val target = timeline.indexOfLast { it.key == activeWorkGroupKey }
                                            if (target >= 0) {
                                                expandedGroups[activeWorkGroupKey] = true
                                                followBottom = false
                                                scope.launch { listState.animateScrollToItem(target + if (settings?.history == true) 1 else 0) }
                                            }
                                        } else Modifier)
                                        .heightIn(min = 40.dp).padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (isBusy) UtaruActivityDot("working", activeColor = p.link, mutedColor = p.inputInk.muted)
                                Text(statusNotice, fontSize = m.chatOverlayText.sp, fontWeight = FontWeight.Medium, color = p.inputInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    if (showJump) {
                        Box(
                            modifier = Modifier
                                .size(m.chatJumpBtn.dp)
                                .clip(CircleShape)
                                .background(p.input)
                                .border(1.dp, p.border, CircleShape)
                                .clickable {
                                    followBottom = true
                                    scope.launch { listState.animateScrollToItem(bottomSentinelIndex) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, t(374), tint = p.inputInk.fg, modifier = Modifier.size((m.chatJumpBtn * 0.56f).dp))
                        }
                    }

                    Box(if (showJump) Modifier.weight(1f) else Modifier, contentAlignment = Alignment.CenterEnd) {
                        if (isBusy) {
                            val stopBackground = if (stopArmed) DangerBackground else p.warning
                            val elapsedSec = elapsedStartMs?.let { ((nowMs - it) / 1000L).toInt().coerceAtLeast(0) } ?: 0
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(stopBackground)
                                    .border(1.dp, stopBackground.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (stopArmed) {
                                            stopArmed = false
                                            scope.launch { repo.chatCommand("cancel") }
                                        } else {
                                            stopArmed = true
                                        }
                                    }
                                    .animateContentSize(animationSpec = tween(180))
                                    .heightIn(min = 40.dp).padding(horizontal = 13.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = formatElapsedClock(elapsedSec),
                                    style = UtaruMonoStyle.copy(fontSize = m.chatOverlayText.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (stopArmed) Color.White else p.warningInk.fg,
                                    maxLines = 1,
                                )
                                if (stopArmed) {
                                    Text(
                                        text = t(313),
                                        fontSize = m.chatOverlayText.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Floating dock over transcript bottom ---
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { dockHeightPx = it.height }
                    .padding(horizontal = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {

                // #web-chat-steps (collapsible with done/total)
                if (state.chatSteps.isNotEmpty() && state.density != "minimal") {
                    val done = state.chatSteps.count { it.status == "done" }
                    Column(
                        modifier = Modifier
                            .widthIn(max = 830.dp)
                            .fillMaxWidth(chatWidthFraction)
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
                            .fillMaxWidth(chatWidthFraction)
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
                            .fillMaxWidth(chatWidthFraction)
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
                                                val sk = JsonParsers.skillPaths(res)
                                                editError = null
                                                val fl = res.optJSONArray("files")?.let { a ->
                                                    List(a.length()) { i ->
                                                        val fo = a.optJSONObject(i) ?: return@List null
                                                        parseDraftAttachment(fo)
                                                    }.filterNotNull()
                                                }.orEmpty()
                                                editQueueTarget = Triple(q, res.optBoolean("resume"), sk to fl)
                                                editQueueText = res.optString("text", q.text)
                                            }
                                        }
                                    }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(1306), tint = p.approvalInk.muted, modifier = Modifier.size(14.dp)) }
                                }
                                val interruptsTurn = q.interrupt || isBusy
                                UtaruIconBtn(danger = interruptsTurn, onClick = {
                                    if (interruptsTurn) {
                                        interruptConfirmQueue = q
                                    } else {
                                        scope.launch {
                                            val payload = JSONObject().put("itemId", q.id).put("interrupt", false)
                                            state.chatTurnId?.let { payload.put("turnId", it) }
                                            repo.chatCommand("send-queued", payload)
                                        }
                                    }
                                }, size = 24.dp) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        if (interruptsTurn) t(1310) else t(1309),
                                        tint = if (interruptsTurn) Color.White else p.approvalInk.fg,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                UtaruIconBtn(danger = true, onClick = { scope.launch { repo.chatCommand("cancel-queued", JSONObject().put("itemId", q.id)) } }, size = 24.dp) {
                                    Icon(Icons.Rounded.Delete, t(29), modifier = Modifier.size(14.dp))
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
                            .fillMaxWidth(chatWidthFraction)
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

                val canSend = !isReadOnly && !sending && !loadingAttachments && draftLoaded && (active.sessionId != null || active.isDemo)

                // Shared floating #web-chat-input-panel (also reused by ScheduleDialog)
                val systemSpeechAvailable = remember(context) { isSystemSpeechAvailable(context) }
                val voiceAvailable = if (state.voiceConfig.engine == "custom") {
                    state.voiceConfig.url.isNotBlank()
                } else {
                    systemSpeechAvailable
                }
                UtaruComposerBar(
                    draft = draft,
                    onDraftChange = { incoming ->
                        val next = if (pendingCursorRestore && incoming.text == draft.text) {
                            val restored = savedCursorSelection?.let { clampSelection(it, incoming.text.length) }
                            if (restored != null) incoming.copy(selection = restored) else incoming
                        } else {
                            if (incoming.text != draft.text) {
                                pendingCursorRestore = false
                                applyAutoListOnEnter(draft, normalizeLeadingInvisible(incoming))
                            } else {
                                incoming
                            }
                        }
                        val textChanged = next.text != draft.text
                        if (textChanged) {
                            stopArmed = false
                            editRevision++
                        }
                        draft = next
                        if (imeBottomPx > 0 || textChanged) {
                            val clamped = clampSelection(next.selection, next.text.length)
                            savedCursorSelection = clamped
                            if (!active.isDemo && next.text.isNotEmpty()) {
                                repo.saveDraftCursor(active.profileId, active.projectName, active.draftChatId, clamped.start, clamped.end)
                            }
                        }
                        if (!active.isDemo && textChanged) {
                            repo.saveDraft(active.profileId, active.projectName, active.draftChatId, next.text, selectedSkills.toList())
                        }
                    },
                    attachments = attachments,
                    onRemoveAttachment = { idx -> if (idx in attachments.indices) attachments.removeAt(idx) },
                    onEditAttachmentRange = { idx ->
                        rangeEditIdx = idx
                        rangeEditText = attachments.getOrNull(idx)?.range.orEmpty()
                    },
                    onPreviewGallery = { items, start -> galleryImages = items to start },
                    selectedSkills = selectedSkills,
                    onRemoveSkill = { idx ->
                        if (idx !in selectedSkills.indices) return@UtaruComposerBar
                        selectedSkills.removeAt(idx)
                        editRevision++
                        if (!active.isDemo) {
                            repo.saveDraft(active.profileId, active.projectName, active.draftChatId, draft.text, selectedSkills.toList())
                        }
                    },
                    settings = settings,
                    selectedMode = settings?.modeCurrent,
                    onSelectMode = { id ->
                        scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "mode").put("value", id)) }
                    },
                    selectedModel = settings?.modelCurrent,
                    onSelectModel = { id ->
                        scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "model").put("value", id)) }
                    },
                    selectedEffort = settings?.effortCurrent,
                    onSelectEffort = { id ->
                        scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "effort").put("value", id)) }
                    },
                    selectedSummary = settings?.summaryCurrent,
                    onSelectSummary = { id ->
                        scope.launch { repo.chatCommand("settings", JSONObject().put("kind", "summary").put("value", id)) }
                    },
                    t = t,
                    onPickFiles = { filePicker.launch(arrayOf("*/*")) },
                    availableSkills = availableSkills,
                    skillsLoading = skillsLoading,
                    onLoadSkills = {
                        scope.launch {
                            skillsLoading = true
                            try {
                                availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                            } finally {
                                skillsLoading = false
                            }
                        }
                    },
                    onToggleSkill = { path ->
                        if (path in selectedSkills) selectedSkills.remove(path) else selectedSkills.add(path)
                        editRevision++
                        if (!active.isDemo) {
                            repo.saveDraft(active.profileId, active.projectName, active.draftChatId, draft.text, selectedSkills.toList())
                        }
                    },
                    showScheduleButton = !active.isDemo && active.chatId != null,
                    schedulePending = state.chatScheduledPending,
                    scheduleMissed = state.chatScheduledMissed,
                    onOpenSchedule = {
                        val chatId = active.chatId ?: return@UtaruComposerBar
                        scope.launch {
                            scheduleResponse = repo.runAuthed { b, tok ->
                                repo.api.getSchedule(b, tok, active.profileId, active.projectName, chatId)
                            } ?: return@launch
                            availableSkills = repo.runAuthed { b, tok -> repo.api.skills(b, tok, active.projectName) }.orEmpty()
                            showScheduleDialog = true
                        }
                    },
                    voiceAvailable = voiceAvailable,
                    recording = recording,
                    transcribing = transcribing,
                    onToggleVoice = {
                        toggleVoice { transcribed ->
                            val merged = if (draft.text.isBlank()) transcribed else "${draft.text} $transcribed"
                            draft = TextFieldValue(merged, TextRange(merged.length))
                            editRevision++
                            savedCursorSelection = null
                            pendingCursorRestore = false
                            if (!active.isDemo) repo.saveDraft(active.profileId, active.projectName, active.draftChatId, merged, selectedSkills.toList())
                        }
                    },
                    sendEnabled = canSend,
                    onSubmit = { submitComposer(queue = false) },
                    onEnqueue = if (isBusy && provider == "codex" && !isReadOnly) {
                        { submitComposer(queue = true) }
                    } else null,
                    focusRequester = composerFocusRequester,
                    interceptTapWhenClosed = imeBottomPx == 0,
                    onComposerTap = {
                        stopArmed = false
                        pendingClearFocusAfterImeHide = false
                        if (imeBottomPx == 0) {
                            val targetSel = savedCursorSelection?.let { clampSelection(it, draft.text.length) }
                                ?: TextRange(draft.text.length)
                            draft = draft.copy(selection = targetSel)
                            savedCursorSelection = targetSel
                            pendingCursorRestore = true
                        }
                        composerFocusRequester.requestFocus()
                        val window = findActivityWindow()
                        if (window != null) {
                            WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.ime())
                        } else {
                            keyboardController?.show()
                        }
                    },
                    onFocusChanged = { isFocused ->
                        composerFocused = isFocused
                        if (isFocused) stopArmed = false
                        if (isFocused && pendingCursorRestore) {
                            pendingClearFocusAfterImeHide = false
                            savedCursorSelection?.let { saved ->
                                draft = draft.copy(selection = clampSelection(saved, draft.text.length))
                            }
                            val window = findActivityWindow()
                            if (window != null) {
                                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.ime())
                            } else {
                                keyboardController?.show()
                            }
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 830.dp)
                        .fillMaxWidth(chatWidthFraction)
                        .padding(bottom = composerBottomPadDp)
                        .onSizeChanged { composerHeightPx = it.height },
                )
            }
        }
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
            onPreviewGallery = { items, start -> galleryImages = items to start },
            onDismiss = { showScheduleDialog = false },
            onUpdated = { scheduleResponse = it },
        )
    }

    markdownViewer?.let { (mdName, mdText, mdFile) ->
        val winInk = p.windowInk
        val isRu = t.code == "ru"
        var showRaw by remember(mdName, mdText) { mutableStateOf(false) }
        var mdCopied by remember(mdName, mdText) { mutableStateOf(false) }
        LaunchedEffect(mdCopied) {
            if (mdCopied) {
                delay(1500)
                mdCopied = false
            }
        }
        Dialog(
            onDismissRequest = { markdownViewer = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                shape = RoundedCornerShape(12.dp),
                color = p.windows,
                border = BorderStroke(1.dp, p.border),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.header)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "MD",
                            style = UtaruMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = p.link,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(p.accent.copy(alpha = 0.16f))
                                .border(1.dp, p.accent.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                        Text(
                            text = mdName,
                            style = MaterialTheme.typography.titleSmall,
                            color = p.headerInk.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        UtaruActionButton(
                            onClick = { showRaw = !showRaw },
                            selected = showRaw,
                            padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (showRaw) {
                                    if (isRu) "Оформление" else "Rendered"
                                } else {
                                    if (isRu) "Исходник" else "Source"
                                },
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        UtaruIconBtn(
                            onClick = {
                                copyTextToClipboard(context, mdName, mdText)
                                mdCopied = true
                            },
                            size = 30.dp,
                        ) {
                            Icon(
                                if (mdCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = t(43),
                                tint = if (mdCopied) p.success else p.headerInk.fg,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        UtaruIconBtn(
                            onClick = {
                                scope.launch {
                                    val saved = saveFileToDownloads(context, mdFile)
                                    Toast.makeText(context, if (saved) t(2056) else mdFile.name, Toast.LENGTH_SHORT).show()
                                }
                            },
                            size = 30.dp,
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = t(2050),
                                tint = p.headerInk.fg,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        UtaruIconBtn(
                            onClick = { markdownViewer = null },
                            size = 30.dp,
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = t(27),
                                tint = p.headerInk.fg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    UtaruDivider()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        SelectionContainer {
                            if (showRaw) {
                                Text(
                                    text = mdText,
                                    style = UtaruMonoStyle.copy(fontSize = 12.sp, lineHeight = 18.sp),
                                    color = winInk.fg,
                                )
                            } else {
                                MarkdownContent(
                                    markdown = mdText,
                                    textColor = winInk.fg,
                                    baseStyle = chatTypo.body,
                                    baseUrl = baseUrl,
                                    projectName = active?.projectName,
                                    onLinkClick = { d, l -> openChatLink(d, l, false) },
                                    onImageClick = { url ->
                                        galleryImages = listOf(GalleryItem(model = url, downloadUrl = url.takeIf { it.startsWith("https://") })) to 0
                                    },
                                    copiedLabel = t(43),
                                )
                            }
                        }
                    }
                }
            }
        }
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
                    editError?.let { Text(it, color = p.error, style = MaterialTheme.typography.bodySmall) }
                    if (target.files.isNotEmpty()) {
                        Text(t(751), style = MaterialTheme.typography.bodySmall, color = p.warningText)
                    }
                    UtaruInputField(value = editMessageText, onValueChange = { editMessageText = it }, singleLine = false, minLines = 3, maxLines = 8)
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = !savingEdit && editMessageText.isNotBlank(), danger = target.editTurn, accent = !target.editTurn, onClick = {
                    val latest = state.chatMessages.lastOrNull()?.id ?: target.id
                    val nextText = editMessageText
                    savingEdit = true
                    scope.launch {
                        try {
                            if (repo.chatCommand("edit", JSONObject().put("itemId", target.id).put("latest", latest).put("text", nextText)) != null) {
                                editMessageTarget = null
                            } else editError = repo.ui.value.error
                        } finally {
                            savingEdit = false
                        }
                    }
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
                if (savingEdit) return@AlertDialog
                editQueueTarget = null
                if (resume) scope.launch { repo.chatCommand("resume-queue", JSONObject().put("itemId", q.id)) }
            },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1306), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    editError?.let { Text(it, color = p.error, style = MaterialTheme.typography.bodySmall) }
                    UtaruInputField(value = editQueueText, onValueChange = { editQueueText = it }, singleLine = false, minLines = 2, maxLines = 6)
                    if (fl.isNotEmpty()) Text(fl.joinToString(", ") { it.name }, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
            },
            confirmButton = {
                UtaruActionButton(accent = true, enabled = !savingEdit && (fl.isNotEmpty() || editQueueText.isNotBlank()), onClick = {
                    val nextText = editQueueText
                    savingEdit = true
                    scope.launch {
                        try {
                            val body = JSONObject().put("itemId", q.id).put("text", nextText).put("skills", JSONArray(sk)).put("resume", resume)
                            if (fl.isNotEmpty()) body.put("files", JSONArray().apply { fl.forEach { put(it.toJson()) } })
                            if (repo.chatCommand("edit-queued", body) != null) editQueueTarget = null
                            else editError = repo.ui.value.error
                        } finally {
                            savingEdit = false
                        }
                    }
                }) { Text(t(1305), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = {
                UtaruActionButton(enabled = !savingEdit, onClick = {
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
                UtaruActionButton(danger = true, onClick = {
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
    galleryImages?.let { (items, startIdx) ->
        ZoomableGalleryDialog(
            items = items,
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
    var draft by remember(split.scope?.editorKey) { mutableStateOf("") }
    var sending by remember(split.scope?.editorKey) { mutableStateOf(false) }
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
            items(split.messages.filter { !isHiddenMessage(it) }.distinctBy { it.id }, key = { it.id }) { m ->
                ChatTimelineItem(
                    item = m,
                    allowEdit = false,
                    canFork = false,
                        account = repo.ui.value.state.profiles.firstOrNull { it.id == split.scope?.profileId },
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
                    .clickable(enabled = !sending && draft.isNotBlank() && split.scope?.sessionId != null) {
                        val txt = draft
                        sending = true
                        scope.launch {
                            try {
                                if (repo.ui.value.split.scope?.editorKey == split.scope?.editorKey &&
                                    repo.sendSplitPrompt(txt) && draft == txt) draft = ""
                            } finally {
                                sending = false
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ArrowUpward, t(312), tint = p.accentInk.fg, modifier = Modifier.size(20.dp))
            }
        }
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
                text = if (group.cooked) t(379) else phaseLabel.ifBlank { t(378) },
                style = chatTypo.workTitle,
                color = p.bgInk.muted,
                modifier = Modifier.weight(1f),
                maxLines = 1,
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
        account: ProfileItem? = null,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val chatTypo = LocalUtaruChatTypography.current
    val context = LocalContext.current
    val actionBtnSize = (m.uiIconBtnTouch - 4).coerceAtLeast(28).dp
    val actionIconSize = (m.uiControlIcon - 3).coerceAtLeast(15).dp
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
                val hasActions = item.text.isNotEmpty() || allowEdit
                Layout(
                    modifier = Modifier.fillMaxWidth(),
                    content = {
                        Surface(
                            shape = RoundedCornerShape(20.dp, 20.dp, 7.dp, 20.dp),
                            color = p.userBubble,
                            modifier = Modifier.widthIn(max = 620.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (item.text.isNotEmpty()) {
                                    SelectionContainer {
                                        MarkdownContent(
                                            markdown = item.text,
                                            textColor = p.inkFor(p.userBubble).fg,
                                            baseStyle = chatTypo.body,
                                            baseUrl = baseUrl,
                                            projectName = projectName,
                                            onLinkClick = onLinkClick,
                                            onImageClick = onImageClick,
                                            copiedLabel = t(43),
                                            preserveLeadingWhitespace = true,
                                        )
                                    }
                                }
                                if (item.files.isNotEmpty() || item.skills.isNotEmpty()) {
                                    AttachmentStrip(item, baseUrl, projectName, t(2050), onLinkClick, onSaveFile, onImageClick)
                                }
                            }
                        }
                        if (hasActions) {
                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (item.text.isNotEmpty()) {
                                    UtaruIconBtn(onClick = { copyTextToClipboard(context, "msg", item.text); copied = true }, size = actionBtnSize) {
                                        Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, t(43), tint = if (copied) p.success else p.bgInk.muted, modifier = Modifier.size(actionIconSize))
                                    }
                                }
                                if (allowEdit) {
                                    UtaruIconBtn(onClick = onEdit, size = actionBtnSize) {
                                        Icon(Icons.Rounded.Edit, t(749), tint = p.bgInk.muted, modifier = Modifier.size(actionIconSize))
                                    }
                                }
                            }
                        }
                    },
                ) { measurables, constraints ->
                    val loose = constraints.copy(minWidth = 0, minHeight = 0)
                    val bubble = measurables[0].measure(loose.copy(maxWidth = (loose.maxWidth * 0.91f).toInt()))
                    val actions = measurables.getOrNull(1)?.measure(loose)
                    val totalWidth = if (constraints.hasBoundedWidth) {
                        constraints.maxWidth
                    } else {
                        maxOf(bubble.width, actions?.width ?: 0)
                    }
                    val totalHeight = bubble.height + (actions?.height ?: 0)
                    layout(totalWidth, totalHeight) {
                        val bubbleX = (totalWidth - bubble.width).coerceAtLeast(0)
                        bubble.placeRelative(bubbleX, 0)
                        if (actions != null) {
                            val insetPx = 4.dp.roundToPx()
                            val maxActionsX = (totalWidth - actions.width).coerceAtLeast(0)
                            val actionsX = (bubbleX + insetPx).coerceIn(0, maxActionsX)
                            actions.placeRelative(actionsX, bubble.height)
                        }
                    }
                }
            }
        }

        "agent" -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                Surface(
                    shape = RoundedCornerShape(19.dp, 19.dp, 19.dp, 7.dp),
                    color = p.agentMessage,
                    border = BorderStroke(1.dp, p.border.copy(alpha = if (p.agentBordered) 1f else 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(start = 11.dp, end = 14.dp, top = 11.dp, bottom = 13.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MessageAvatar(account?.avatar, account?.provider, baseUrl)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    }
                val showFork = canFork && (!item.forkTurn.isNullOrBlank() || !item.acpMessageId.isNullOrBlank())
                val dur = item.durationMs?.takeIf { it > 0L && item.final }
                if (item.text.isNotEmpty() || showFork || dur != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.text.isNotEmpty()) {
                            UtaruIconBtn(onClick = { copyTextToClipboard(context, "msg", item.text); copied = true }, size = actionBtnSize) {
                                Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, t(43), tint = if (copied) p.success else p.bgInk.muted, modifier = Modifier.size(actionIconSize))
                            }
                        }
                        if (dur != null) {
                                Text(t(377, "time" to t.formatDuration(dur)), Modifier.weight(1f), style = chatTypo.meta, color = p.bgInk.muted)
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (showFork) {
                                UtaruIconBtn(enabled = isIdle, onClick = onFork, size = actionBtnSize) {
                                    Icon(Icons.Rounded.ForkRight, t(1226), tint = p.bgInk.muted, modifier = Modifier.size(actionIconSize + 1.dp))
                                }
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
            val resolvedUrl = resolveAttachmentImageUrl(f, baseUrl, projectName)
            val inlineBytes = remember(f.data) {
                if (f.data.isNotBlank() && f.isImageFile()) runCatching { Base64.decode(f.data, Base64.DEFAULT) }.getOrNull() else null
            }
            val imgModel: Any? = inlineBytes ?: resolvedUrl.takeIf { it.isNotBlank() }
            if (f.isImageFile() && imgModel != null) {
                AsyncImage(
                    model = imgModel,
                    contentDescription = f.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, p.border, RoundedCornerShape(8.dp))
                        .clickable { onImageClick(resolvedUrl.ifBlank { "inline:${f.name}" }) },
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
    val selectedMulti = remember(approval.id) { mutableStateMapOf<String, Set<String>>() }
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

        // Structured questions (single-choice radio, multi-choice checkboxes, custom input, optional fields)
        approval.questions.forEach { q ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (q.title.isNotBlank()) {
                    Text(q.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = ink.fg)
                }
                if (q.text.isNotBlank()) {
                    Text(q.text, style = MaterialTheme.typography.bodySmall, color = ink.muted)
                }
                if (q.multi && q.options.isNotEmpty()) {
                    val chosenSet = selectedMulti[q.id].orEmpty()
                    q.options.forEach { opt ->
                        val picked = opt.value in chosenSet
                        val toggle = {
                            if (!submitting) {
                                selectedMulti[q.id] = if (picked) chosenSet - opt.value else chosenSet + opt.value
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (picked) p.selected else Color.Transparent)
                                .clickable(enabled = !submitting) { toggle() }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Checkbox(checked = picked, onCheckedChange = { toggle() }, modifier = Modifier.size(18.dp))
                            Column {
                                Text(opt.label, style = MaterialTheme.typography.bodySmall, color = if (picked) p.selectedInk.fg else ink.fg)
                                if (opt.description.isNotBlank()) {
                                    Text(opt.description, style = MaterialTheme.typography.labelSmall, color = if (picked) p.selectedInk.muted else ink.muted)
                                }
                            }
                        }
                    }
                    if (q.allowOther) {
                        val otherSelected = "__other__" in chosenSet
                        val toggleOther = {
                            if (!submitting) {
                                selectedMulti[q.id] = if (otherSelected) chosenSet - "__other__" else chosenSet + "__other__"
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (otherSelected) p.selected else Color.Transparent)
                                .clickable(enabled = !submitting) { toggleOther() }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Checkbox(checked = otherSelected, onCheckedChange = { toggleOther() }, modifier = Modifier.size(18.dp))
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
                    }
                } else if (q.options.isNotEmpty()) {
                    q.options.forEach { opt ->
                        val picked = selectedRadio[q.id] == opt.value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (picked) p.selected else Color.Transparent)
                                .clickable(enabled = !submitting) { selectedRadio[q.id] = opt.value }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RadioButton(selected = picked, onClick = { if (!submitting) selectedRadio[q.id] = opt.value }, modifier = Modifier.size(18.dp))
                            Column {
                                Text(opt.label, style = MaterialTheme.typography.bodySmall, color = if (picked) p.selectedInk.fg else ink.fg)
                                if (opt.description.isNotBlank()) {
                                    Text(opt.description, style = MaterialTheme.typography.labelSmall, color = if (picked) p.selectedInk.muted else ink.muted)
                                }
                            }
                        }
                    }
                    if (q.allowOther) {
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
                        val ansObj = JSONObject()
                        var missingRequired = false
                        approval.questions.forEach { q ->
                            if (q.multi && q.options.isNotEmpty()) {
                                val chosenSet = selectedMulti[q.id].orEmpty()
                                val arr = JSONArray()
                                q.options.forEach { opt -> if (opt.value in chosenSet) arr.put(opt.value) }
                                if ("__other__" in chosenSet) {
                                    val extra = customAnswers[q.id].orEmpty().trim()
                                    if (extra.isNotEmpty()) arr.put(extra)
                                }
                                if (arr.length() == 0 && q.required) missingRequired = true
                                ansObj.put(q.id, arr)
                            } else {
                                val chosen = selectedRadio[q.id]
                                val finalVal = when {
                                    q.options.isEmpty() -> customAnswers[q.id].orEmpty()
                                    chosen == "__other__" -> customAnswers[q.id].orEmpty()
                                    !chosen.isNullOrBlank() -> chosen
                                    q.required -> q.options.firstOrNull()?.value.orEmpty()
                                    else -> ""
                                }
                                if (finalVal.isBlank() && q.required) missingRequired = true
                                ansObj.put(q.id, finalVal)
                            }
                        }
                        if (!missingRequired) {
                            submitting = true
                            onSubmit(ansObj)
                        }
                    },
                ) { Text(t(312), style = MaterialTheme.typography.bodySmall) }
                if (approval.cancellable) {
                    UtaruActionButton(
                        enabled = !submitting,
                        onClick = {
                            submitting = true
                            onSubmit("__cancel__")
                        },
                    ) { Text(t(27), style = MaterialTheme.typography.bodySmall) }
                }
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
private fun UtaruComposerBar(
    draft: TextFieldValue,
    onDraftChange: (TextFieldValue) -> Unit,
    attachments: List<AttachmentDraft>,
    onRemoveAttachment: (Int) -> Unit,
    onEditAttachmentRange: ((Int) -> Unit)? = null,
    onPreviewGallery: ((List<GalleryItem>, Int) -> Unit)? = null,
    selectedSkills: List<String>,
    onRemoveSkill: (Int) -> Unit,
    settings: ChatSettings?,
    selectedMode: String?,
    onSelectMode: (String) -> Unit,
    selectedModel: String?,
    onSelectModel: (String) -> Unit,
    selectedEffort: String?,
    onSelectEffort: (String) -> Unit,
    selectedSummary: String?,
    onSelectSummary: (String) -> Unit,
    t: I18n,
    onPickFiles: () -> Unit,
    availableSkills: List<SkillItem> = emptyList(),
    skillsLoading: Boolean = false,
    onLoadSkills: () -> Unit = {},
    onToggleSkill: (String) -> Unit = {},
    showScheduleButton: Boolean = true,
    schedulePending: Int = 0,
    scheduleMissed: Int = 0,
    onOpenSchedule: () -> Unit = {},
    voiceAvailable: Boolean = false,
    recording: Boolean = false,
    transcribing: Boolean = false,
    onToggleVoice: () -> Unit = {},
    onSubmit: () -> Unit,
    sendEnabled: Boolean = true,
    onEnqueue: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    interceptTapWhenClosed: Boolean = false,
    onComposerTap: (() -> Unit)? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val chatTypo = LocalUtaruChatTypography.current
    val context = LocalContext.current
    val view = LocalView.current
    val isRu = t.code == "ru"

    var showAddMenu by remember { mutableStateOf(false) }
    var addSubmenu by remember { mutableStateOf("root") }
    var addDismissedAt by remember { mutableLongStateOf(0L) }
    var showModeMenu by remember { mutableStateOf(false) }
    var modeDismissedAt by remember { mutableLongStateOf(0L) }
    var showModelMenu by remember { mutableStateOf(false) }
    var modelSubmenu by remember { mutableStateOf("root") }
    var modelDismissedAt by remember { mutableLongStateOf(0L) }

    val sendSize = m.composerSendBtn.coerceAtLeast(44).dp
        val hasPayload = draft.text.isNotBlank() || attachments.isNotEmpty()
        Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = p.input,
        border = BorderStroke(1.dp, p.border),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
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
                        val isImg = att.kind == "image" && !att.dataBase64.isNullOrBlank()
                        val imgBytes = remember(att.dataBase64) {
                            if (isImg) runCatching { Base64.decode(att.dataBase64, Base64.DEFAULT) }.getOrNull() else null
                        }
                        if (isImg && imgBytes != null) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, p.border, RoundedCornerShape(10.dp))
                                    .clickable(enabled = onPreviewGallery != null) {
                                        val draftImgs = attachments.mapNotNull { a ->
                                            if (a.kind == "image" && !a.dataBase64.isNullOrBlank()) {
                                                val b = runCatching { Base64.decode(a.dataBase64, Base64.DEFAULT) }.getOrNull()
                                                if (b != null) a to GalleryItem(model = b, downloadUrl = null, label = a.name) else null
                                            } else null
                                        }
                                        val start = draftImgs.indexOfFirst { it.first === att }.coerceAtLeast(0)
                                        if (draftImgs.isNotEmpty()) {
                                            onPreviewGallery?.invoke(draftImgs.map { it.second }, start)
                                        }
                                    },
                            ) {
                                AsyncImage(
                                    model = imgBytes,
                                    contentDescription = att.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(DangerBackground)
                                        .clickable { onRemoveAttachment(idx) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, t(27), tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        } else {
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
                                if (onEditAttachmentRange != null && att.kind in setOf("pdf", "audio", "video", "file")) {
                                    Text(
                                        text = att.range?.takeIf { it.isNotBlank() } ?: t(1312),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = p.link,
                                        modifier = Modifier.clickable { onEditAttachmentRange(idx) },
                                    )
                                }
                                Icon(
                                    Icons.Rounded.Close,
                                    t(27),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp).clip(CircleShape).background(DangerBackground).clickable { onRemoveAttachment(idx) },
                                )
                            }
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
                                tint = Color.White,
                                modifier = Modifier.size(16.dp).clip(CircleShape).background(DangerBackground).clickable { onRemoveSkill(idx) },
                            )
                        }
                    }
                }
            }

            // Text input area (#web-chat-input, JetBrains Mono)
            val composerTextSize = m.composerInputText.sp
            val composerTextStyle = chatTypo.body.copy(
                fontSize = composerTextSize,
                lineHeight = (composerTextSize.value * 1.42f).sp,
            )
            val inputContainerMod = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp, max = 168.dp)
                .let { base ->
                    if (onComposerTap != null && !interceptTapWhenClosed) {
                        base.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onComposerTap,
                        )
                    } else base
                }
                .padding(start = 15.dp, end = 12.dp, top = if (attachments.isNotEmpty() || selectedSkills.isNotEmpty()) 9.dp else 13.dp, bottom = 6.dp)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp, max = 168.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) {
                    Box(modifier = inputContainerMod) {
                        if (draft.text.isEmpty()) {
                            Text(
                                text = when {
                                    recording -> t(2064)
                                    transcribing -> t(1280)
                                    else -> t(307)
                                },
                                style = composerTextStyle,
                                color = p.inputInk.muted,
                            )
                        }
                        val textFieldMod = Modifier
                            .fillMaxWidth()
                            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                            .let { if (onFocusChanged != null) it.onFocusChanged { fs -> onFocusChanged(fs.isFocused) } else it }
                        BasicTextField(
                            value = draft,
                            onValueChange = onDraftChange,
                            textStyle = composerTextStyle.copy(color = p.inputInk.fg),
                            cursorBrush = SolidColor(p.inputInk.fg),
                            modifier = textFieldMod,
                        )
                    }
                    if (interceptTapWhenClosed && onComposerTap != null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onComposerTap,
                                ),
                        )
                    }
                }
                if (onEnqueue != null) {
                    Box(
                        Modifier.padding(end = 7.dp, top = 5.dp).size(sendSize)
                            .clip(RoundedCornerShape(14.dp)).background(p.buttons)
                            .clickable(enabled = sendEnabled && hasPayload && !recording && !transcribing,
                                onClickLabel = t(2052), onClick = onEnqueue),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+1", color = if (hasPayload && sendEnabled) p.link else p.buttonsInk.muted,
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }

            // #web-chat-toolbar: [+] [Clock?] ... [ModeShield] [Model · Effort] [Send/Mic]
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val composerTouch = m.composerIcon.plus(18).coerceIn(40, 48).dp
                // [+] menu with inline sliding Skills submenu
                Box {
                    Box(
                        modifier = Modifier
                            .size(composerTouch)
                            .clip(CircleShape)
                            .clickable {
                                val now = SystemClock.uptimeMillis()
                                if (showAddMenu) {
                                    showAddMenu = false
                                } else if (now - addDismissedAt > 250L) {
                                    showModeMenu = false
                                    showModelMenu = false
                                    addSubmenu = "root"
                                    showAddMenu = true
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, t(746), tint = p.inputInk.fg, modifier = Modifier.size(m.composerIcon.dp))
                    }
                    AnchoredAbovePopup(
                        expanded = showAddMenu,
                        onDismissRequest = {
                            showAddMenu = false
                            addDismissedAt = SystemClock.uptimeMillis()
                        },
                        horizontalAnchor = PopupHorizontalAnchor.START,
                        intrinsicWidth = false,
                    ) {
                        AnimatedContent(
                            targetState = addSubmenu,
                            transitionSpec = {
                                if (targetState != "root" && initialState == "root") {
                                    (slideInHorizontally(tween(200)) { -it } + fadeIn(tween(150)))
                                        .togetherWith(slideOutHorizontally(tween(200)) { it } + fadeOut(tween(150)))
                                } else if (targetState == "root" && initialState != "root") {
                                    (slideInHorizontally(tween(200)) { it } + fadeIn(tween(150)))
                                        .togetherWith(slideOutHorizontally(tween(200)) { -it } + fadeOut(tween(150)))
                                } else {
                                    fadeIn(tween(150)).togetherWith(fadeOut(tween(150)))
                                }
                            },
                            label = "addSubmenuSlide",
                        ) { currentAddSubmenu ->
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 160.dp, max = 280.dp)
                                    .width(IntrinsicSize.Max),
                            ) {
                                when (currentAddSubmenu) {
                                    "skills" -> {
                                        if (skillsLoading && availableSkills.isEmpty()) {
                                            Text(
                                                text = t(1206),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = p.submenuInk.muted,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            )
                                        } else if (availableSkills.isEmpty()) {
                                            Text(
                                                text = t(745),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = p.submenuInk.muted,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            )
                                        } else {
                                            availableSkills.forEach { sk ->
                                                val picked = sk.path in selectedSkills
                                                AnchoredPopupRow(
                                                    label = sk.name,
                                                    selected = picked,
                                                    onClick = {
                                                        showAddMenu = false
                                                        onToggleSkill(sk.path)
                                                    },
                                                )
                                            }
                                        }
                                        UtaruDivider()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { addSubmenu = "root" }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = t(27),
                                                tint = p.submenuInk.fg,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    else -> {
                                        AnchoredPopupRow(
                                            label = if (isRu) "Файлы" else "Files",
                                            leading = { Icon(Icons.Rounded.AttachFile, null, tint = p.submenuInk.fg, modifier = Modifier.size(18.dp)) },
                                            onClick = { showAddMenu = false; onPickFiles() },
                                        )
                                        AnchoredPopupRow(
                                            label = t(744),
                                            leading = { Icon(Icons.Rounded.Extension, null, tint = p.submenuInk.fg, modifier = Modifier.size(18.dp)) },
                                            trailing = {
                                                Icon(
                                                    Icons.Rounded.ChevronRight,
                                                    contentDescription = null,
                                                    tint = p.submenuInk.muted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            onClick = {
                                                onLoadSkills()
                                                addSubmenu = "skills"
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Schedule clock button (hidden inside ScheduleDialog)
                if (showScheduleButton) {
                    Box(
                        modifier = Modifier
                            .size(composerTouch)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSchedule),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (scheduleMissed > 0 || schedulePending > 0) {
                            Box(
                                modifier = Modifier
                                    .size(m.composerIcon.dp)
                                    .clip(CircleShape)
                                    .border(1.7.dp, if (scheduleMissed > 0) p.error else p.inputInk.fg, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (scheduleMissed > 0) "!" else "$schedulePending",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (scheduleMissed > 0) p.error else p.inputInk.fg,
                                )
                            }
                        } else {
                            Icon(Icons.Rounded.Schedule, t(715), tint = p.inputInk.fg, modifier = Modifier.size((m.composerIcon - 2).coerceAtLeast(16).dp))
                        }
                    }
                }


                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Mode shield (#web-chat-mode)
                        if (!settings?.modes.isNullOrEmpty()) {
                            val activeMode = selectedMode ?: settings?.modeCurrent.orEmpty()
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(composerTouch)
                                        .clip(CircleShape)
                                        .clickable {
                                            val now = SystemClock.uptimeMillis()
                                            if (showModeMenu) {
                                                showModeMenu = false
                                            } else if (now - modeDismissedAt > 250L) {
                                                showAddMenu = false
                                                showModelMenu = false
                                                showModeMenu = true
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    UtaruModeShield(modeId = activeMode, surfaceColor = p.input, size = (m.composerIcon - 1).coerceAtLeast(16).dp)
                                }
                                AnchoredAbovePopup(
                                    expanded = showModeMenu,
                                    onDismissRequest = {
                                        showModeMenu = false
                                        modeDismissedAt = SystemClock.uptimeMillis()
                                    },
                                    horizontalAnchor = PopupHorizontalAnchor.CENTER,
                                ) {
                                    settings?.modes.orEmpty().forEach { opt ->
                                        val cur = opt.id == activeMode
                                        AnchoredPopupRow(
                                            label = opt.label,
                                            selected = cur,
                                            leading = { UtaruModeShield(modeId = opt.id, surfaceColor = if (cur) p.selected else p.submenu, size = 18.dp) },
                                            onClick = {
                                                showModeMenu = false
                                                onSelectMode(opt.id)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Model + Effort selector (#web-chat-model)
                        if (!settings?.models.isNullOrEmpty()) {
                            val activeModel = selectedModel ?: settings?.modelCurrent
                            val activeEffort = selectedEffort ?: settings?.effortCurrent
                            val activeSummary = selectedSummary ?: settings?.summaryCurrent
                            val sortedModels = remember(settings?.models) { ModelLabelFormatter.sortModels(settings?.models.orEmpty()) }
                            val currentModelObj = sortedModels.firstOrNull { it.id == activeModel }
                            val formattedModel = ModelLabelFormatter.format(currentModelObj?.label ?: activeModel)
                            val effortShort = activeEffort?.takeIf { it.isNotBlank() && settings.efforts.isNotEmpty() }?.let { t.localizeEffort(it) }
                            val buttonLabel = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(formattedModel) }
                                    if (effortShort != null) withStyle(SpanStyle(color = p.inputInk.muted)) { append(" $effortShort") }
                                }
                            val allowedEfforts = remember(settings?.efforts, currentModelObj) {
                                val all = ModelLabelFormatter.sortEfforts(settings?.efforts.orEmpty())
                                val supported = currentModelObj?.efforts.orEmpty()
                                if (supported.isEmpty()) all else all.filter { it.id in supported }
                            }
                            Box(Modifier.weight(1f, fill = false), contentAlignment = Alignment.CenterEnd) {
                                Text(
                                    text = buttonLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (m.composerModelText - 1).coerceAtLeast(11).sp),
                                    color = p.inputInk.fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 230.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val now = SystemClock.uptimeMillis()
                                            if (showModelMenu) {
                                                showModelMenu = false
                                            } else if (now - modelDismissedAt > 250L) {
                                                showAddMenu = false
                                                showModeMenu = false
                                                modelSubmenu = "root"
                                                showModelMenu = true
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 11.dp),
                                )
                                AnchoredAbovePopup(
                                    expanded = showModelMenu,
                                    onDismissRequest = {
                                        showModelMenu = false
                                        modelDismissedAt = SystemClock.uptimeMillis()
                                    },
                                    horizontalAnchor = PopupHorizontalAnchor.CENTER,
                                    intrinsicWidth = false,
                                        pinFooter = true,
                                ) {
                                    AnimatedContent(
                                        targetState = modelSubmenu,
                                        transitionSpec = {
                                            if (targetState != "root" && initialState == "root") {
                                                (slideInHorizontally(tween(200)) { -it } + fadeIn(tween(150)))
                                                    .togetherWith(slideOutHorizontally(tween(200)) { it } + fadeOut(tween(150)))
                                            } else if (targetState == "root" && initialState != "root") {
                                                (slideInHorizontally(tween(200)) { it } + fadeIn(tween(150)))
                                                    .togetherWith(slideOutHorizontally(tween(200)) { -it } + fadeOut(tween(150)))
                                            } else {
                                                fadeIn(tween(150)).togetherWith(fadeOut(tween(150)))
                                            }
                                        },
                                        label = "modelSubmenuSlide",
                                    ) { currentSubmenu ->
                                        Column(
                                            modifier = Modifier
                                                .widthIn(min = 160.dp, max = 280.dp)
                                                .width(IntrinsicSize.Max),
                                        ) {
                                            when (currentSubmenu) {
                                                "effort" -> {
                                                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                                                            allowedEfforts.forEach { opt ->
                                                            val cur = opt.id == activeEffort
                                                            AnchoredPopupRow(
                                                                label = t.localizeEffort(opt.id),
                                                                selected = cur,
                                                                onClick = {
                                                                    showModelMenu = false
                                                                    onSelectEffort(opt.id)
                                                                },
                                                            )
                                                        }
                                                    }
                                                    UtaruDivider()
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { modelSubmenu = "root" }
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                                            contentDescription = t(27),
                                                            tint = p.submenuInk.fg,
                                                            modifier = Modifier.size(22.dp),
                                                        )
                                                    }
                                                }
                                                "summary" -> {
                                                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                                                            settings?.summaries.orEmpty().forEach { opt ->
                                                            val cur = opt.id == activeSummary
                                                            AnchoredPopupRow(
                                                                label = t.localizeSummary(opt.id),
                                                                selected = cur,
                                                                onClick = {
                                                                    showModelMenu = false
                                                                    onSelectSummary(opt.id)
                                                                },
                                                            )
                                                        }
                                                    }
                                                    UtaruDivider()
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { modelSubmenu = "root" }
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                                            contentDescription = t(27),
                                                            tint = p.submenuInk.fg,
                                                            modifier = Modifier.size(22.dp),
                                                        )
                                                    }
                                                }
                                                else -> {
                                                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                                                            sortedModels.forEach { opt ->
                                                            val cur = opt.id == activeModel
                                                            AnchoredPopupRow(
                                                                label = ModelLabelFormatter.format(opt.label.ifBlank { opt.id }),
                                                                selected = cur,
                                                                onClick = {
                                                                    showModelMenu = false
                                                                    onSelectModel(opt.id)
                                                                },
                                                            )
                                                        }
                                                    }
                                                    if (allowedEfforts.isNotEmpty() || !settings?.summaries.isNullOrEmpty()) {
                                                        UtaruDivider()
                                                    }
                                                    if (!settings?.summaries.isNullOrEmpty()) {
                                                        AnchoredPopupRow(
                                                            label = t(1220),
                                                            trailing = {
                                                                Icon(
                                                                    Icons.Rounded.ChevronRight,
                                                                    contentDescription = null,
                                                                    tint = p.submenuInk.muted,
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            },
                                                            onClick = { modelSubmenu = "summary" },
                                                        )
                                                    }
                                                    if (allowedEfforts.isNotEmpty()) {
                                                        AnchoredPopupRow(
                                                            label = if (isRu) "Мышление" else "Effort",
                                                            trailing = {
                                                                Icon(
                                                                    Icons.Rounded.ChevronRight,
                                                                    contentDescription = null,
                                                                    tint = p.submenuInk.muted,
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            },
                                                            onClick = { modelSubmenu = "effort" },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    }
                }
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
                        .size(sendSize)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(
                            when {
                                recording -> p.error
                                hasPayload && sendEnabled -> p.link
                                voiceAvailable -> p.link
                                else -> p.link.copy(alpha = 0.45f)
                            },
                        )
                        .clickable(enabled = recording || (sendEnabled && (hasPayload || (voiceAvailable && !transcribing)))) {
                            when {
                                recording -> onToggleVoice()
                                hasPayload -> {
                                    UtaruTactileFeedback.performSendHaptic(context, view)
                                    onSubmit()
                                }
                                voiceAvailable && !transcribing -> onToggleVoice()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val sendIconDp = (m.composerSendBtn * 0.58f).dp
                    when {
                        transcribing -> CircularProgressIndicator(modifier = Modifier.size((m.composerSendBtn * 0.47f).dp), strokeWidth = 2.dp, color = p.linkInk.fg)
                        recording -> Icon(Icons.Rounded.Stop, t(1256), tint = p.errorInk.fg, modifier = Modifier.size(sendIconDp))
                        hasPayload || !voiceAvailable -> Icon(Icons.Rounded.ArrowUpward, t(312), tint = p.linkInk.fg, modifier = Modifier.size(sendIconDp))
                        else -> Icon(Icons.Rounded.Mic, t(1255), tint = p.linkInk.fg, modifier = Modifier.size(sendIconDp))
                    }
                }
            }
        }
    }
}

private object UtaruTactileFeedback {
    private const val SAMPLE_RATE = 44_100
    private const val POOL_SIZE = 3
    private val lock = Any()
    private var pool: Array<AudioTrack>? = null
    private var poolIdx = 0
    private var lastTickMs = 0L

    private fun buildClickPcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.0075).toInt() // ~7.5 ms crisp iOS-style picker tick
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < 6) i / 6.0 else 1.0
            val env1 = exp(-t * 950.0)
            val env2 = exp(-t * 2100.0)
            val wave = (0.65 * sin(2.0 * PI * 1900.0 * t) * env1) +
                (0.35 * sin(2.0 * PI * 4300.0 * t) * env2)
            val sample = (wave * attack * 0.24 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun ensurePool(): Array<AudioTrack>? {
        pool?.let { return it }
        return runCatching {
            val pcm = buildClickPcm()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val bufferBytes = pcm.size * 2
            Array(POOL_SIZE) {
                AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                    .apply { write(pcm, 0, pcm.size) }
            }.also { pool = it }
        }.getOrNull()
    }

    fun playWheelTick(context: Context, view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val now = SystemClock.uptimeMillis()
        synchronized(lock) {
            if (now - lastTickMs < 24L) return
            lastTickMs = now
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            val tracks = ensurePool() ?: return
            val track = tracks[poolIdx]
            poolIdx = (poolIdx + 1) % tracks.size
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                track.reloadStaticData()
                track.play()
            }
        }
    }

    fun performSendHaptic(context: Context, view: View) {
        val vibrated = runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                } else {
                    VibrationEffect.createOneShot(24L, 190)
                }
                vibrator.vibrate(effect)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!vibrated) {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(constant)
        }
    }
}

@Composable
private fun WheelNumberPicker(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    syncKey: Any = Unit,
    padZero: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val count = range.last - range.first + 1
    if (count <= 0) return

    val loops = 400
    val totalItems = count * loops
    val centerBase = (loops / 2) * count
    val clampedInitial = (range.last - value).coerceIn(0, count - 1)
    val wheelState = rememberLazyListState(initialFirstVisibleItemIndex = centerBase + clampedInitial)
    val itemHeight = 40.dp
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val wheelDecelEasing = remember {
        Easing { t ->
            val u = 1f - t
            1f - u * u * (0.4f + 0.6f * u)
        }
    }

    val flingBehavior = remember(wheelState, itemHeightPx) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val currentOffsetPx = wheelState.firstVisibleItemScrollOffset.toFloat()
                val vItems = initialVelocity / itemHeightPx
                val isFlick = abs(vItems) >= 2.5f
                val decelItemsPerSec2 = 22f
                val rawDecayItems = if (isFlick) {
                    ((vItems * abs(vItems)) / (2f * decelItemsPerSec2)).coerceIn(-36f, 36f)
                } else {
                    0f
                }
                val projectedPx = currentOffsetPx + (rawDecayItems * itemHeightPx)
                val targetSlotDelta = (projectedPx / itemHeightPx).roundToInt()
                val snappedDeltaPx = (targetSlotDelta * itemHeightPx) - currentOffsetPx
                val distancePx = abs(snappedDeltaPx)
                if (distancePx < 0.5f) return 0f

                val durationMs = if (isFlick) {
                    ((2.6f * distancePx / abs(initialVelocity).coerceAtLeast(1f)) * 1000f)
                        .toInt()
                        .coerceIn(240, 1450)
                } else {
                    160
                }
                val easing = if (isFlick) wheelDecelEasing else FastOutSlowInEasing

                var lastVal = 0f
                AnimationState(initialValue = 0f).animateTo(
                    targetValue = snappedDeltaPx,
                    animationSpec = tween(durationMillis = durationMs, easing = easing),
                ) {
                    val delta = this.value - lastVal
                    val consumed = scrollBy(delta)
                    lastVal += consumed
                    if (abs(delta - consumed) > 1f) cancelAnimation()
                }
                return 0f
            }
        }
    }

    val wheelNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
        }
    }

    val centerIndex by remember {
        derivedStateOf {
            val layout = wheelState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo.minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }?.index
                ?: wheelState.firstVisibleItemIndex
        }
    }

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)
    var lastEmitted by remember { mutableIntStateOf(value) }
    LaunchedEffect(centerIndex) {
        val nextVal = range.last - (centerIndex % count)
        if (nextVal != lastEmitted) {
            lastEmitted = nextVal
            UtaruTactileFeedback.playWheelTick(context, view)
            currentOnValueChange(nextVal)
        }
    }

    // Only jump programmatically on explicit external sync (tab switch or Edit tapped), never mid-fling!
    LaunchedEffect(syncKey) {
        val target = currentValue
        if (target in range) {
            lastEmitted = target
            wheelState.scrollToItem(centerBase + (range.last - target))
        }
    }

    LazyColumn(
        state = wheelState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(itemHeight * 3)
            .nestedScroll(wheelNestedScroll),
    ) {
        items(totalItems) { idx ->
            val itemVal = range.last - (idx % count)
            val dist = abs(idx - centerIndex)
            val rowAlpha = when (dist) {
                0 -> 1f
                1 -> 0.42f
                else -> 0.16f
            }
            val rowScale = when (dist) {
                0 -> 1f
                1 -> 0.84f
                else -> 0.72f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (dist != 0) scope.launch { wheelState.animateScrollToItem(idx) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (padZero) itemVal.toString().padStart(2, '0') else itemVal.toString(),
                    style = UtaruMonoStyle.copy(
                        fontSize = 22.sp,
                        fontWeight = if (dist == 0) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = winInk.fg,
                    modifier = Modifier.graphicsLayer {
                        alpha = rowAlpha
                        scaleX = rowScale
                        scaleY = rowScale
                    },
                )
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
    onPreviewGallery: (List<GalleryItem>, Int) -> Unit,
    onDismiss: () -> Unit,
    onUpdated: (ScheduleResponse) -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = state.activeChat ?: return
    val chatId = active.chatId ?: return
    val settings = state.chatSettings

    var response by remember { mutableStateOf(initialResponse) }
    var editing by remember { mutableStateOf<ScheduleItem?>(null) }
    var scheduleBusy by remember { mutableStateOf(false) }
    val zone = remember(response.timezone) { scheduleZone(response.timezone) }
    val dateFormat = remember(zone) { java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(zone) }
    var kind by remember { mutableStateOf("time") } // Web defaults to Exact time!
    var exactHour by remember { mutableIntStateOf((initialResponse.serverWallHour ?: 12).coerceIn(0, 23)) }
    var exactMinute by remember { mutableIntStateOf((initialResponse.serverWallMinute ?: 0).coerceIn(0, 59)) }
    var timerHours by remember { mutableIntStateOf(0) }
    var timerMinutes by remember { mutableIntStateOf(30) }
    var editSyncNonce by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    val scheduleAttachments = remember { mutableStateListOf<AttachmentDraft>() }
    val scheduleSkills = remember { mutableStateListOf<String>() }
    var scheduleRangeIdx by remember { mutableStateOf<Int?>(null) }
    var scheduleRangeText by remember { mutableStateOf("") }
    var selMode by remember { mutableStateOf<String?>(null) }
    var selModel by remember { mutableStateOf<String?>(null) }
    var selEffort by remember { mutableStateOf<String?>(null) }
    var selSummary by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    val scheduleFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scheduleBusy = true
        scope.launch {
            try {
                for (uri in uris) {
                    val file = readUriAsAttachment(context, uri, settings, scheduleAttachments.toList())
                    if (file != null) scheduleAttachments.add(file) else formError = "UTM-009 · ${t(1335)}"
                }
            } finally {
                scheduleBusy = false
            }
        }
    }

    fun submitSchedule() {
        if (scheduleBusy) return
        formError = null
        val trimmed = draft.text.trim()
        if (trimmed.isEmpty() && scheduleAttachments.isEmpty() && scheduleSkills.isEmpty()) return
        val item = editing
        val body = active.scheduleBody().put("kind", kind).put("text", trimmed)
        if (kind == "time") {
            body.put("hour", exactHour).put("minute", exactMinute)
        } else {
            if (timerHours == 0 && timerMinutes == 0) {
                formError = t(757)
                return
            }
            body.put("hours", timerHours).put("minutes", timerMinutes)
        }
        if (selMode != null) body.put("mode", selMode)
        if (selModel != null) body.put("model", selModel)
        if (selEffort != null) body.put("effort", selEffort)
        val files = scheduleAttachments.toList()
        val skills = scheduleSkills.toList()
        body.applyScheduleEdit(item, response.timezone, files, skills)
        scheduleBusy = true
        scope.launch {
            try {
                val updated = repo.runAuthed(onError = { formError = it }) { b, tok ->
                    if (item == null) repo.api.createSchedule(b, tok, body)
                    else repo.api.updateSchedule(b, tok, body)
                } ?: return@launch
                response = updated
                onUpdated(updated)
                if (item != null && item.labels.isNotEmpty() && files.isEmpty() && skills.isEmpty()) {
                    val check = repo.runAuthed(onError = { formError = it }) { b, tok ->
                        repo.api.getScheduleItem(b, tok, active.profileId, active.projectName, chatId, item.id)
                    } ?: return@launch
                    if ((check.optJSONArray("files")?.length() ?: 0) != 0 || JsonParsers.skillPaths(check).isNotEmpty()) {
                        formError = t(2305)
                        return@launch
                    }
                }
                editing = null
                if (draft.text.trim() == trimmed && scheduleAttachments.toList() == files && scheduleSkills.toList() == skills) {
                    draft = TextFieldValue("")
                    scheduleAttachments.clear()
                    scheduleSkills.clear()
                }
            } finally {
                scheduleBusy = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 660.dp),
            shape = RoundedCornerShape(16.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(
                modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = t(715),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = winInk.fg,
                        )
                        val wallTime = if (response.serverWallHour != null && response.serverWallMinute != null) {
                            "${response.serverWallHour.toString().padStart(2, '0')}:${response.serverWallMinute.toString().padStart(2, '0')} · ${response.timezone}"
                        } else response.timezone
                        Text(
                            text = wallTime,
                            style = UtaruMonoStyle.copy(fontSize = 14.sp),
                            color = winInk.muted,
                        )
                    }
                    UtaruIconBtn(onClick = onDismiss, size = 32.dp) {
                        Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(18.dp))
                    }
                }

                // Kind tabs (Time | Timer)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.buttons).border(1.dp, p.border, RoundedCornerShape(8.dp)).padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val timeLabel = if (t.code == "ru") "Время" else "Time"
                    listOf("time" to timeLabel, "timer" to t(717)).forEach { (id, label) ->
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

                // iOS-style inertial wheel pickers at identical coordinates for both tabs (":" vs "/")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Shared center selection band across both wheels
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.selected.copy(alpha = 0.45f))
                            .border(1.dp, p.border.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val wheelSyncKey = "$kind:$editSyncNonce"
                        WheelNumberPicker(
                            value = if (kind == "time") exactHour else timerHours,
                            range = 0..23,
                            onValueChange = { next ->
                                if (kind == "time") exactHour = next else timerHours = next
                                formError = null
                            },
                            syncKey = wheelSyncKey,
                            padZero = true,
                            modifier = Modifier.width(68.dp),
                        )
                        Box(
                            modifier = Modifier.width(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (kind == "time") ":" else "/",
                                style = UtaruMonoStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                                color = winInk.fg,
                            )
                        }
                        WheelNumberPicker(
                            value = if (kind == "time") exactMinute else timerMinutes,
                            range = 0..59,
                            onValueChange = { next ->
                                if (kind == "time") exactMinute = next else timerMinutes = next
                                formError = null
                            },
                            syncKey = wheelSyncKey,
                            padZero = true,
                            modifier = Modifier.width(68.dp),
                        )
                    }
                }

                if (kind == "time") {
                    val now = java.time.Instant.ofEpochMilli(response.serverNow).atZone(zone)
                    val selected = editing
                    val unchanged = selected != null && selected.wallClock(response.timezone) == (exactHour to exactMinute)
                    val day = if (unchanged) java.time.Instant.ofEpochMilli(selected.runAt).atZone(zone).toLocalDate()
                        else now.toLocalDate().plusDays(if (exactHour * 60 + exactMinute <= now.hour * 60 + now.minute) 1 else 0)
                    val displayTime = day.atTime(exactHour, exactMinute).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                    Text("$displayTime · ${response.timezone}", style = MaterialTheme.typography.labelMedium, color = winInk.muted)
                }
                if (editing != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(t(726), style = MaterialTheme.typography.labelMedium, color = p.link)
                        UtaruActionButton(
                            enabled = !scheduleBusy,
                            onClick = {
                                editing = null
                                draft = TextFieldValue("")
                                scheduleAttachments.clear()
                                scheduleSkills.clear()
                                selMode = null
                                selModel = null
                                selEffort = null
                                selSummary = null
                                formError = null
                            },
                            padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        ) { Text(t(1307), style = MaterialTheme.typography.labelSmall) }
                    }
                }

                // Shared main composer bar (with schedule clock button hidden)
                UtaruComposerBar(
                    draft = draft,
                    onDraftChange = { incoming ->
                        draft = if (incoming.text != draft.text) applyAutoListOnEnter(draft, incoming) else incoming
                    },
                    attachments = scheduleAttachments,
                    onRemoveAttachment = { idx -> scheduleAttachments.removeAt(idx) },
                    onEditAttachmentRange = { idx ->
                        scheduleRangeIdx = idx
                        scheduleRangeText = scheduleAttachments.getOrNull(idx)?.range.orEmpty()
                    },
                    onPreviewGallery = onPreviewGallery,
                    selectedSkills = scheduleSkills,
                    onRemoveSkill = { idx -> scheduleSkills.removeAt(idx) },
                    settings = settings,
                    selectedMode = selMode ?: settings?.modeCurrent,
                    onSelectMode = { selMode = it },
                    selectedModel = selModel ?: settings?.modelCurrent,
                    onSelectModel = { selModel = it },
                    selectedEffort = selEffort ?: settings?.effortCurrent,
                    onSelectEffort = { selEffort = it },
                    selectedSummary = selSummary ?: settings?.summaryCurrent,
                    onSelectSummary = { selSummary = it },
                    t = t,
                    onPickFiles = { scheduleFilePicker.launch(arrayOf("*/*")) },
                    availableSkills = availableSkills,
                    onToggleSkill = { path ->
                        if (path in scheduleSkills) scheduleSkills.remove(path) else scheduleSkills.add(path)
                    },
                    showScheduleButton = false,
                    voiceAvailable = false,
                    sendEnabled = !scheduleBusy,
                    onSubmit = { submitSchedule() },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!formError.isNullOrBlank()) {
                    Text(formError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.error)
                }

                if (response.items.isNotEmpty()) {
                    UtaruDivider()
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
                                        dateFormat.format(java.time.Instant.ofEpochMilli(item.runAt)) + " · " + response.timezone,
                                        style = UtaruMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = winInk.fg,
                                    )
                                    if (isMissed) {
                                        Text(t(724), style = MaterialTheme.typography.labelSmall, color = p.error)
                                    }
                                }
                                Text(item.text, style = MaterialTheme.typography.bodySmall, color = winInk.fg, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            UtaruIconBtn(enabled = !scheduleBusy, onClick = {
                                scheduleBusy = true
                                formError = null
                                scope.launch {
                                    try {
                                        val full = repo.runAuthed(onError = { formError = it }) { b, tok ->
                                            repo.api.getScheduleItem(b, tok, active.profileId, active.projectName, chatId, item.id)
                                        } ?: return@launch
                                        editing = item
                                        draft = TextFieldValue(item.text, TextRange(item.text.length))
                                        kind = "time"
                                        val (hour, minute) = item.wallClock(response.timezone)
                                        exactHour = hour
                                        exactMinute = minute
                                        editSyncNonce += 1
                                        selMode = item.mode
                                        selModel = item.model
                                        selEffort = item.effort
                                        scheduleSkills.clear()
                                        scheduleSkills.addAll(JsonParsers.skillPaths(full))
                                        scheduleAttachments.clear()
                                        scheduleAttachments.addAll(full.optJSONArray("files").toObjectList().map(::parseDraftAttachment))
                                    } finally {
                                        scheduleBusy = false
                                    }
                                }
                            }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                            UtaruIconBtn(enabled = !scheduleBusy, danger = true, onClick = {
                                scheduleBusy = true
                                formError = null
                                scope.launch {
                                    try {
                                        val updated = repo.runAuthed(onError = { formError = it }) { b, tok ->
                                            repo.api.deleteSchedule(b, tok, active, item.id)
                                        } ?: return@launch
                                        if (editing?.id == item.id) editing = null
                                        response = updated
                                        onUpdated(updated)
                                    } finally {
                                        scheduleBusy = false
                                    }
                                }
                            }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
            }
        }
    }

    scheduleRangeIdx?.let { idx ->
        val att = scheduleAttachments.getOrNull(idx)
        if (att != null) {
            AlertDialog(
                onDismissRequest = { scheduleRangeIdx = null },
                containerColor = p.windows,
                titleContentColor = winInk.fg,
                textContentColor = winInk.fg,
                title = { Text(t(1312), style = MaterialTheme.typography.titleSmall) },
                text = {
                    UtaruInputField(
                        value = scheduleRangeText,
                        onValueChange = { scheduleRangeText = it },
                        placeholder = if (att.kind == "pdf") t(1314) else t(1315),
                    )
                },
                confirmButton = {
                    UtaruActionButton(accent = true, onClick = {
                        scheduleAttachments[idx] = att.copy(range = scheduleRangeText.trim().takeIf { it.isNotEmpty() })
                        scheduleRangeIdx = null
                    }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
                },
                dismissButton = { UtaruActionButton(onClick = { scheduleRangeIdx = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
            )
        }
    }
}

@Composable
private fun ZoomableGalleryDialog(
    items: List<GalleryItem>,
    startIndex: Int,
    t: I18n,
    onDownload: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (items.isEmpty()) return
    val initial = startIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = initial, pageCount = { items.size })
    var currentScale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.94f))) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentScale <= 1.02f,
                modifier = Modifier.fillMaxSize(),
            ) { pageIdx ->
                val item = items[pageIdx]
                var scale by remember(pageIdx, pagerState.currentPage) { mutableFloatStateOf(1f) }
                var offset by remember(pageIdx, pagerState.currentPage) { mutableStateOf(Offset.Zero) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pageIdx) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.02f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                    if (pageIdx == pagerState.currentPage) currentScale = scale
                                },
                            )
                        }
                        .pointerInput(pageIdx) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    if (pressedCount >= 2 || scale > 1.02f) {
                                        val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
                                        scale = nextScale
                                        offset = if (nextScale > 1.02f) offset + panChange else Offset.Zero
                                        if (pageIdx == pagerState.currentPage) currentScale = nextScale
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = item.model,
                        contentDescription = item.label.ifBlank { null },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
            }

            if (items.size > 1) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${items.size}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            val currentDownloadUrl = items.getOrNull(pagerState.currentPage)?.downloadUrl
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!currentDownloadUrl.isNullOrBlank()) {
                    UtaruActionButton(onClick = { onDownload(currentDownloadUrl) }) {
                        Icon(Icons.Rounded.Download, t(2050), modifier = Modifier.size(16.dp))
                    }
                }
                UtaruActionButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, t(741), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private fun parseDraftAttachment(file: JSONObject) = AttachmentDraft(
    name = file.optString("name"),
    kind = file.optString("kind"),
    mime = file.optString("mime"),
    text = file.opt("text") as? String,
    dataBase64 = file.opt("data") as? String,
    range = file.opt("range") as? String,
)

private suspend fun readUriAsAttachment(
    context: Context,
    uri: Uri,
    settings: ChatSettings?,
    current: List<AttachmentDraft>,
): AttachmentDraft? = withContext(Dispatchers.IO) {
    AttachmentInput.read(context, uri, settings, current)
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

private enum class PopupHorizontalAnchor { START, CENTER, END }

@Composable
private fun AnchoredAbovePopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    horizontalAnchor: PopupHorizontalAnchor = PopupHorizontalAnchor.CENTER,
    intrinsicWidth: Boolean = true,
    pinFooter: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    BackHandler(enabled = true, onBack = onDismissRequest)
    val p = LocalUtaruColors.current
    val density = LocalDensity.current
    val gapPx = with(density) { 2.dp.roundToPx() }
        val screen = LocalConfiguration.current.screenHeightDp.dp
        val ime = with(density) { WindowInsets.ime.getBottom(this).toDp() }
        val maxMenuHeight = (screen - ime - 104.dp).coerceAtLeast(156.dp)
    val marginPx = with(density) { 4.dp.roundToPx() }

    val positionProvider = remember(horizontalAnchor, gapPx, marginPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val preferredX = when (horizontalAnchor) {
                    PopupHorizontalAnchor.START -> anchorBounds.left
                    PopupHorizontalAnchor.CENTER -> anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                    PopupHorizontalAnchor.END -> anchorBounds.right - popupContentSize.width
                }
                val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                val x = preferredX.coerceIn(marginPx, maxX)
                val preferredY = anchorBounds.top - popupContentSize.height - gapPx
                val y = preferredY.coerceAtLeast(marginPx)
                return IntOffset(x, y)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(modifier = Modifier.padding(6.dp)) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 128.dp, max = 280.dp)
                    .heightIn(max = if (pinFooter) maxMenuHeight else minOf(360.dp, maxMenuHeight)),
                shape = RoundedCornerShape(19.dp),
                color = p.submenu,
                border = BorderStroke(1.dp, p.border),
                shadowElevation = 3.dp,
            ) {
                Column(
                    modifier = (if (intrinsicWidth) Modifier.width(IntrinsicSize.Max) else Modifier)
                        .then(if (pinFooter) Modifier else Modifier.verticalScroll(rememberScrollState()))
                        .padding(vertical = 4.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun AnchoredPopupRow(
    label: String,
    selected: Boolean = false,
    textColor: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val fg = textColor ?: if (selected) p.selectedInk.fg else p.submenuInk.fg
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) p.selected else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        leading?.invoke()
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = fg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

private fun hasSystemSpeechService(context: Context): Boolean {
    if (SpeechRecognizer.isRecognitionAvailable(context)) return true
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
        return true
    }
    return false
}

private fun hasSpeechActivityIntent(context: Context): Boolean =
    runCatching { Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).resolveActivity(context.packageManager) != null }
        .getOrDefault(false)

private fun isSystemSpeechAvailable(context: Context): Boolean =
    hasSystemSpeechService(context) || hasSpeechActivityIntent(context)

private fun createSystemSpeechRecognizer(context: Context): SpeechRecognizer? {
    if (SpeechRecognizer.isRecognitionAvailable(context)) {
        return SpeechRecognizer.createSpeechRecognizer(context)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
        return SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
    }
    return null
}

private fun buildSpeechIntent(context: Context, configuredLang: String, appLang: String): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        val langTag = resolveSpeechLanguageTag(configuredLang, appLang)
        if (langTag.isNotBlank()) {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
        }
    }

private fun resolveSpeechLanguageTag(configured: String, appLang: String): String {
    val raw = configured.trim().replace('_', '-')
    if (raw.isNotEmpty()) {
        return when (raw.lowercase(Locale.ROOT)) {
            "ru" -> "ru-RU"
            "en" -> "en-US"
            "de" -> "de-DE"
            "fr" -> "fr-FR"
            "es" -> "es-ES"
            "uk" -> "uk-UA"
            else -> raw
        }
    }
    return if (appLang == "ru") "ru-RU" else Locale.getDefault().toLanguageTag()
}

private fun speechErrorMessage(error: Int, baseMessage: String): String = when (error) {
    SpeechRecognizer.ERROR_NETWORK,
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "$baseMessage (network)"
    SpeechRecognizer.ERROR_AUDIO -> "$baseMessage (audio)"
    SpeechRecognizer.ERROR_SERVER -> "$baseMessage (server)"
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "$baseMessage (busy)"
    else -> baseMessage
}
