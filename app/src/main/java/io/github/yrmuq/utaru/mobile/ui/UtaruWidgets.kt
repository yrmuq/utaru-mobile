package io.github.yrmuq.utaru.mobile.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.yrmuq.utaru.mobile.data.SelectOption
import io.github.yrmuq.utaru.mobile.data.normalizeBotAvatar
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val LegacyAnimalAvatars = setOf(
    "fox", "deer", "bear", "rabbit", "panda", "otter", "owl", "frog", "dog", "raccoon",
)

fun providerDefaultAccent(provider: String): Color = when (provider.lowercase()) {
    "grok" -> Color(0xFF8975C9)
    "codex" -> Color(0xFF10A37F)
    else -> Color(0xFF3B82F6)
}

fun resolveAccountAccent(accent: String?, provider: String): Color =
    accent?.takeIf { IniThemeEngine.hexRegex.matches(it) }?.let { IniThemeEngine.parseHex(it) }
        ?: providerDefaultAccent(provider)

internal val DangerBackground = Color(0xFFCC1919)

private val LiquidStretchEasing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)
private val LiquidSettleEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * UI Design 4.9: Flat solid pill for primary/selected/danger, hollow outlined pill for secondary.
 */
@Composable
fun UtaruActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    accent: Boolean = false,
    selected: Boolean = false,
    padding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val resolvedPadding = padding ?: PaddingValues(horizontal = 16.dp, vertical = m.uiButtonPadV.dp.coerceAtLeast(9.dp))
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "btnScale",
    )
    val isSolid = danger || accent || selected
    val bg by animateColorAsState(
        targetValue = when {
            danger -> DangerBackground
            accent || selected -> p.link
            pressed && enabled -> p.buttons
            else -> p.buttons
        },
        animationSpec = tween(durationMillis = 160),
        label = "btnBg",
    )
    val fg = when {
        danger -> Color.White
        accent || selected -> p.linkInk.fg
        else -> p.buttonsInk.fg
    }
    val borderStroke = if (isSolid) null else BorderStroke(1.dp, p.border.copy(alpha = 0.75f))
    val pressAlpha = if (isSolid && pressed && enabled) 0.88f else 1f

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = (if (enabled) 1f else 0.45f) * pressAlpha
            }
            .heightIn(min = 44.dp).clip(RoundedCornerShape(15.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(15.dp),
        color = bg,
        border = borderStroke,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(
                modifier = Modifier.padding(resolvedPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                content = content,
            )
        }
    }
}

@Composable
fun UtaruIconBtn(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    danger: Boolean = false,
    content: @Composable () -> Unit,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val resolvedSize = size ?: m.uiIconBtnTouch.dp
    val bg = when {
        danger -> DangerBackground
        active -> p.selected
        else -> Color.Transparent
    }
    val border = if (active) p.border else Color.Transparent
    Box(
        modifier = modifier
            .size(resolvedSize)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(7.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (danger) CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
        else content()
    }
}

/**
 * UI Design 4.5: Arc Soft Pill + visible outline at rest, accent-soft + accent border on focus.
 * Full capsule for single-line inputs, 18dp rounded for multiline textareas.
 */
@Composable
fun UtaruInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 8,
    enabled: Boolean = true,
    monospace: Boolean = false,
    shape: Shape = RoundedCornerShape(14.dp),
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = if (singleLine) 10.dp else 10.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalUtaruColors.current
    val ink = p.inputInk
    var focused by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        targetValue = if (focused) p.link.copy(alpha = 0.16f) else p.input,
        animationSpec = tween(durationMillis = 180),
        label = "inpBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) p.link else p.border,
        animationSpec = tween(durationMillis = 180),
        label = "inpBorder",
    )
    val textStyle = (if (monospace) UtaruMonoStyle else MaterialTheme.typography.bodyMedium).copy(color = ink.fg)
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        leading?.invoke()
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, style = textStyle, color = ink.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = textStyle,
                cursorBrush = SolidColor(p.link),
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun UtaruPanelCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalUtaruColors.current.windows,
    borderColor: Color = LocalUtaruColors.current.border,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun UtaruProviderBadge(provider: String, size: Dp = 18.dp) {
    val p = LocalUtaruColors.current
    val isCodex = provider.equals("codex", ignoreCase = true)
    val bg = if (provider == "grok") Color(0xFF68519F) else if (isCodex) p.success else p.accent
    val fg = if (provider == "grok") Color.White else if (isCodex) p.successInk.fg else p.accentInk.fg
    val letter = providerName(provider).take(1)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(5.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg, lineHeight = 10.sp)
    }
}

@Composable
fun UtaruAccountAvatar(
    avatar: String?,
    provider: String,
    baseUrl: String?,
    size: Dp = 22.dp,
) {
    val raw = avatar?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
    if (raw == null) {
        UtaruProviderBadge(provider, size = size.coerceAtMost(20.dp))
        return
    }
    val normalized = raw.removeSuffix(".webp")
    val displayEmoji = if (normalized in LegacyAnimalAvatars) "🐹" else raw
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = displayEmoji,
            fontSize = (size.value * 0.78f).sp,
        )
    }
}

@Composable
fun UtaruBotAvatar(
    avatar: String?,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier,
) {
    val displayEmoji = normalizeBotAvatar(avatar)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = displayEmoji,
            fontSize = (size.value * 0.78f).sp,
        )
    }
}

@Composable
internal fun MessageAvatar(avatar: String?, provider: String?, baseUrl: String?) {
    val p = LocalUtaruColors.current
    val firstLine = with(LocalDensity.current) { LocalUtaruChatTypography.current.body.lineHeight.toDp() }
    Box(
        Modifier.height(firstLine).width(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.requiredSize(28.dp).background(p.buttons, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center) {
            if (provider == null) UtaruBotAvatar(avatar, size = 22.dp)
            else UtaruAccountAvatar(avatar, provider, baseUrl, size = 22.dp)
        }
    }
}

@Composable
fun UtaruActivityDot(
    activity: String,
    activeColor: Color = LocalUtaruColors.current.activityColor(),
    mutedColor: Color = LocalUtaruColors.current.sidebarInk.muted,
) {
    val p = LocalUtaruColors.current
    when (activity) {
        "working", "busy" -> {
            val transition = rememberInfiniteTransition(label = "snake")
            val phase by transition.animateFloat(
                initialValue = 0f,
                targetValue = 4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "snakePhase",
            )
            Canvas(modifier = Modifier.size(12.dp)) {
                val r = 2.dp.toPx()
                val off = 3.dp.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f
                // Order: top-left, top-right, bottom-right, bottom-left
                val pts = listOf(
                    Offset(cx - off, cy - off),
                    Offset(cx + off, cy - off),
                    Offset(cx + off, cy + off),
                    Offset(cx - off, cy + off),
                )
                val head = phase.toInt() % 4
                pts.forEachIndexed { idx, pt ->
                    val alpha = if (idx == head) 1f else 0.25f
                    drawCircle(color = activeColor.copy(alpha = alpha), radius = r, center = pt)
                }
            }
        }
        "waiting" -> {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(p.warning))
        }
        "unread" -> {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(activeColor))
        }
        else -> {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).border(1.dp, mutedColor, CircleShape))
        }
    }
}

@Composable
fun UtaruStatusDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(size).clip(CircleShape).background(color))
}

@Composable
fun UtaruTreeCaret(
    expanded: Boolean,
    color: Color = LocalUtaruColors.current.sidebarInk.muted,
    size: Dp = 10.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (expanded) {
                moveTo(w * 0.15f, h * 0.25f)
                lineTo(w * 0.85f, h * 0.25f)
                lineTo(w * 0.5f, h * 0.78f)
                close()
            } else {
                moveTo(w * 0.25f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.5f)
                lineTo(w * 0.25f, h * 0.85f)
                close()
            }
        }
        drawPath(path, color = color, style = Fill)
    }
}

/**
 * Exact Utaru security mode shield: solid fill in category color + contrast stroke + optional mini badge.
 */
@Composable
fun UtaruModeShield(
    modeId: String,
    surfaceColor: Color,
    size: Dp = 18.dp,
) {
    val p = LocalUtaruColors.current
    val ink = p.inkFor(surfaceColor)
    val (fillColor, badge) = when (modeId.lowercase()) {
        "accept-edits", "auto-edit", "edits", "on-request" -> p.success to null
        "plan" -> p.accent to null
        "never", "turbo", "bypass", "yolo", "unrestricted", "full-auto" -> p.warning to null
        "auto-review", "auto" -> p.border to "A"
        else -> p.border to null
    }
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                lineTo(w * 0.88f, h * 0.22f)
                lineTo(w * 0.88f, h * 0.50f)
                cubicTo(w * 0.88f, h * 0.74f, w * 0.68f, h * 0.88f, w * 0.5f, h * 0.94f)
                cubicTo(w * 0.32f, h * 0.88f, w * 0.12f, h * 0.74f, w * 0.12f, h * 0.50f)
                lineTo(w * 0.12f, h * 0.22f)
                close()
            }
            drawPath(path, color = fillColor, style = Fill)
            drawPath(path, color = ink.outline, style = Stroke(width = 1.4.dp.toPx()))
        }
        if (badge != null) {
            Text(
                text = badge,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 8.sp,
                color = ink.fg,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(surfaceColor, RoundedCornerShape(2.dp))
                    .padding(horizontal = 1.dp),
            )
        }
    }
}

@Composable
fun SidebarToggleIcon(color: Color) {
    Canvas(modifier = Modifier.size(width = 17.dp, height = 13.dp)) {
        val stroke = 1.2.dp.toPx()
        drawRect(color = color, size = androidx.compose.ui.geometry.Size(size.width * 0.45f, size.height))
        drawRoundRect(
            color = color,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            style = Stroke(width = stroke),
        )
    }
}

@Composable
fun UtaruReadOnlyBadge(modifier: Modifier = Modifier) {
    val p = LocalUtaruColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(p.buttons)
            .border(1.dp, p.border, RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "ro",
            style = UtaruMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
            color = p.buttonsInk.fg,
            maxLines = 1,
        )
    }
}

@Composable
fun UtaruDivider(modifier: Modifier = Modifier, alpha: Float = 1f) {
    val p = LocalUtaruColors.current
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(p.border.copy(alpha = alpha)))
}

/**
 * Formats model names and sorts models/efforts by tier and version.
 */
object ModelLabelFormatter {
    private val effortOrder = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max", "ultra", "persistent")
    private val vendorRegex = Regex("^(gemini|gpt|claude)[\\s_-]+(.+)$", RegexOption.IGNORE_CASE)
    private val versionFirstRegex = Regex("^(\\d+(?:[.-]\\d+)*)[\\s_-]+(.+)$")
    private val wordsFirstRegex = Regex("^([a-z][a-z\\s_-]*?)[\\s_-]+(\\d+(?:[.-]\\d+)*)$", RegexOption.IGNORE_CASE)
    private val versionOnlyRegex = Regex("^\\d+(?:[.-]\\d+)*$")
    private val versionExtractRegex = Regex("\\b(\\d+(?:\\.\\d+)*)\\b")
    private val weakTier2 = Regex("\\b(?:nano|lite|mini|micro|haiku)\\b", RegexOption.IGNORE_CASE)
    private val weakTier1 = Regex("\\b(?:flash|fast|spark)\\b", RegexOption.IGNORE_CASE)
    private val strongTier1 = Regex("\\b(?:pro|plus)\\b", RegexOption.IGNORE_CASE)
    private val strongTier2 = Regex("\\b(?:opus|max|ultra|hydrogen)\\b", RegexOption.IGNORE_CASE)

    private fun capitalize(word: String): String {
        if (word.isEmpty()) return ""
        if (word == word.uppercase() && word.length <= 3) return word
        return word[0].uppercaseChar() + word.substring(1)
    }

    private fun titleWords(text: String): String =
        text.split(Regex("[\\s_-]+")).filter { it.isNotEmpty() }.joinToString(" ", transform = ::capitalize)

    fun format(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return ""
        val vendor = vendorRegex.matchEntire(text) ?: return text
        val rest = vendor.groupValues[2].trim()
        versionFirstRegex.matchEntire(rest)?.let { m ->
            val version = m.groupValues[1].replace('-', '.')
            val words = titleWords(m.groupValues[2])
            return if (words.isNotEmpty()) "$words $version" else text
        }
        wordsFirstRegex.matchEntire(rest)?.let { m ->
            val words = titleWords(m.groupValues[1])
            val version = m.groupValues[2].replace('-', '.')
            return if (words.isNotEmpty()) "$words $version" else text
        }
        if (versionOnlyRegex.matches(rest)) {
            val prefix = if (vendor.groupValues[1].equals("gpt", true)) "GPT" else capitalize(vendor.groupValues[1])
            return "$prefix ${rest.replace('-', '.')}"
        }
        return titleWords(rest).ifEmpty { text }
    }

    private fun modelTier(text: String): Int {
        var score = 0
        if (weakTier2.containsMatchIn(text)) score -= 2
        else if (weakTier1.containsMatchIn(text)) score -= 1
        if (strongTier2.containsMatchIn(text)) score += 2
        else if (strongTier1.containsMatchIn(text)) score += 1
        return score
    }

    private fun compareNumericStrings(a: String, b: String): Int {
        val pa = a.split('.').mapNotNull { it.toIntOrNull() }
        val pb = b.split('.').mapNotNull { it.toIntOrNull() }
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return a.compareTo(b)
    }

    fun sortModels(models: List<SelectOption>): List<SelectOption> {
        return models.filterNot { entry ->
            entry.id.contains("orchestrator", ignoreCase = true) ||
                entry.label.contains("orchestrator", ignoreCase = true)
        }.mapIndexed { idx, entry ->
            val formatted = format(entry.label.ifBlank { entry.id })
            val source = "$formatted ${entry.id}"
            val ver = versionExtractRegex.find(formatted)?.groupValues?.getOrNull(1)
                ?: versionExtractRegex.find(entry.id.replace('-', '.'))?.groupValues?.getOrNull(1)
                ?: ""
            Triple(entry, Triple(modelTier(source), ver, idx), formatted)
        }.sortedWith { a, b ->
            val tierCmp = b.second.first.compareTo(a.second.first)
            if (tierCmp != 0) tierCmp
            else {
                val verCmp = compareNumericStrings(b.second.second, a.second.second)
                if (verCmp != 0) verCmp else a.second.third.compareTo(b.second.third)
            }
        }.map { it.first }
    }

    fun sortEfforts(efforts: List<SelectOption>): List<SelectOption> {
        return efforts.mapIndexed { idx, entry ->
            Triple(entry, effortOrder.indexOf(entry.id.lowercase()), idx)
        }.sortedWith { a, b ->
            val cmp = b.second.compareTo(a.second)
            if (cmp != 0) cmp else a.third.compareTo(b.third)
        }.map { it.first }
    }
}

/**
 * Unified wide themed modal dialog for mobile settings, confirmations, and detail views.
 */
@Composable
fun UtaruModalDialog(
    title: String,
    onDismiss: () -> Unit,
    closeContentDescription: String = "",
    maxHeight: Dp = 620.dp,
    headerLeading: (@Composable () -> Unit)? = null,
    headerActions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = maxHeight),
            shape = RoundedCornerShape(16.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    headerLeading?.invoke()
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = winInk.fg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    headerActions?.invoke(this)
                    UtaruIconBtn(onClick = onDismiss, size = 38.dp) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = closeContentDescription,
                            tint = winInk.fg,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                UtaruDivider()
                val bodyMod = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                Column(
                    modifier = bodyMod,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
                if (footer != null) {
                    UtaruDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        content = footer,
                    )
                }
            }
        }
    }
}

@Composable
fun UtaruConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    danger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val winInk = LocalUtaruColors.current.windowInk
    UtaruModalDialog(
        title = title,
        onDismiss = onDismiss,
        closeContentDescription = cancelLabel,
        maxHeight = 320.dp,
        footer = {
            UtaruActionButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            ) {
                Text(cancelLabel, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            UtaruActionButton(
                onClick = onConfirm,
                danger = danger,
                accent = !danger,
                modifier = Modifier.weight(1f),
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
    ) {
        Text(message, style = MaterialTheme.typography.bodySmall, color = winInk.muted)
    }
}

/**
 * UI Design 4.12: Pill Switch — solid vivid accent ON, outlined hollow + muted thumb OFF,
 * with liquid stretchy glide animation matching the tab dock.
 */
@Composable
fun UtaruPillSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalUtaruColors.current
    var gliding by remember { mutableStateOf(false) }
    var lastChecked by remember { mutableStateOf(checked) }

    LaunchedEffect(checked) {
        if (checked != lastChecked) {
            lastChecked = checked
            gliding = true
            delay(115)
            gliding = false
        }
    }

    val trackBg by animateColorAsState(
        targetValue = if (checked) p.link else Color.Transparent,
        animationSpec = tween(durationMillis = 360, easing = LiquidSettleEasing),
        label = "swTrackBg",
    )
    val trackBorder by animateColorAsState(
        targetValue = if (checked) p.link else p.border,
        animationSpec = tween(durationMillis = 360, easing = LiquidSettleEasing),
        label = "swTrackBorder",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) p.linkInk.fg else p.windowInk.muted,
        animationSpec = tween(durationMillis = if (gliding) 240 else 360),
        label = "swThumbColor",
    )
    val thumbWidth by animateDpAsState(
        targetValue = when {
            gliding -> 28.dp
            checked -> 20.dp
            else -> 18.dp
        },
        animationSpec = if (gliding) tween(120, easing = LiquidStretchEasing) else tween(360, easing = LiquidSettleEasing),
        label = "swThumbW",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (checked && !gliding) 20.dp else 18.dp,
        animationSpec = tween(durationMillis = if (gliding) 120 else 360),
        label = "swThumbH",
    )
    val thumbScaleY by animateFloatAsState(
        targetValue = if (gliding) 0.91f else 1f,
        animationSpec = if (gliding) tween(120, easing = LiquidStretchEasing) else tween(360, easing = LiquidSettleEasing),
        label = "swThumbSy",
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = when {
            checked && gliding -> 10.dp
            !checked && gliding -> 8.dp
            checked -> 22.dp
            else -> 4.dp
        },
        animationSpec = if (gliding) tween(120, easing = LiquidStretchEasing) else tween(360, easing = LiquidSettleEasing),
        label = "swThumbX",
    )

    val clickMod = if (onCheckedChange != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            enabled = enabled,
            onClick = { onCheckedChange(!checked) },
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(trackBg)
            .border(2.dp, trackBorder, CircleShape)
            .then(clickMod),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffsetX)
                .size(width = thumbWidth, height = thumbHeight)
                .graphicsLayer { scaleY = thumbScaleY }
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

/**
 * UI Design 3.1.1: 26dp filled capsule slider + semi-transparent inner ball that stretches right
 * while dragging right and relaxes to a round circle when dragging left or stopping.
 */
@Composable
fun UtaruPillSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color? = null,
) {
    val p = LocalUtaruColors.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val currentRange by rememberUpdatedState(valueRange)

    var trackWidthPx by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var stretchingRight by remember { mutableStateOf(false) }

    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val fillColor = activeTrackColor ?: p.link
    val ballColor = p.inkFor(fillColor).fg.copy(alpha = 0.7f)

    val trackScaleY by animateFloatAsState(
        targetValue = if (dragging) 1.06f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "slTrackSy",
    )
    val ballWidth by animateDpAsState(
        targetValue = if (stretchingRight) 23.5.dp else 18.dp,
        animationSpec = tween(durationMillis = 200, easing = LiquidSettleEasing),
        label = "slBallW",
    )
    val ballHeight by animateDpAsState(
        targetValue = if (stretchingRight) 16.dp else 18.dp,
        animationSpec = tween(durationMillis = 200, easing = LiquidSettleEasing),
        label = "slBallH",
    )

    Box(
        modifier = modifier
            .height(38.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .onSizeChanged { trackWidthPx = it.width }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var relaxJob: Job? = null
                fun emitFromX(x: Float) {
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val f = (x / w).coerceIn(0f, 1f)
                    val r = currentRange
                    currentOnChange(r.start + (r.endInclusive - r.start) * f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    var lastX = down.position.x
                    emitFromX(lastX)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val x = change.position.x
                        val dx = x - lastX
                        if (dx > 0.5f) {
                            stretchingRight = true
                            relaxJob?.cancel()
                            relaxJob = scope.launch {
                                delay(180)
                                stretchingRight = false
                            }
                        } else if (dx < -0.5f) {
                            relaxJob?.cancel()
                            stretchingRight = false
                        }
                        lastX = x
                        emitFromX(x)
                        change.consume()
                    }
                    relaxJob?.cancel()
                    dragging = false
                    stretchingRight = false
                    currentOnFinished?.invoke()
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val minFillPx = with(density) { 24.dp.toPx() }
        val fillWidthDp = with(density) {
            val totalW = trackWidthPx.toFloat().coerceAtLeast(minFillPx)
            (minFillPx + (totalW - minFillPx) * fraction).toDp()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .graphicsLayer { scaleY = trackScaleY }
                .clip(CircleShape)
                .background(p.buttons)
                .border(1.dp, p.border, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .width(fillWidthDp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(fillColor),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .padding(end = 3.dp)
                        .size(width = ballWidth, height = ballHeight)
                        .clip(CircleShape)
                        .background(ballColor),
                )
            }
        }
    }
}

/**
 * UI Design 6.1: Soft Pill Compact Dropdown Menu (used everywhere except the chat composer).
 * Auto-width pill trigger with rotating chevron; 24dp rounded popup with full-pill items
 * and solid accent selected state (no checkmark).
 */
@Composable
fun <T> UtaruPillDropdown(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillMaxWidth: Boolean = false,
    enabled: Boolean = true,
    dividerBeforeIndex: Int? = null,
    secondaryTriggerTextColor: Color? = null,
) {
    val p = LocalUtaruColors.current
    var expanded by remember { mutableStateOf(false) }

    val triggerBg by animateColorAsState(
        targetValue = if (expanded) p.link.copy(alpha = 0.16f) else p.menu,
        animationSpec = tween(durationMillis = 180),
        label = "menuTriggerBg",
    )
    val triggerBorder by animateColorAsState(
        targetValue = if (expanded) p.link else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "menuTriggerBorder",
    )
    val triggerFg by animateColorAsState(
        targetValue = when {
            !enabled -> p.menuInk.muted
            expanded -> p.link
            secondaryTriggerTextColor != null -> secondaryTriggerTextColor
            else -> p.menuInk.fg
        },
        animationSpec = tween(durationMillis = 180),
        label = "menuTriggerFg",
    )
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "menuChevron",
    )

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .let { if (fillMaxWidth) it.fillMaxWidth() else it }
                .heightIn(min = 40.dp)
                .alpha(if (enabled) 1f else 0.5f)
                .clip(CircleShape)
                .background(triggerBg)
                .border(1.5.dp, triggerBorder, CircleShape)
                .clickable(enabled = enabled) { expanded = !expanded }
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (fillMaxWidth) Arrangement.SpaceBetween else Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = selectedLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = triggerFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (fillMaxWidth) Modifier.weight(1f) else Modifier.weight(1f, fill = false),
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = triggerFg,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRot },
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.submenu,
            border = BorderStroke(1.dp, p.border),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(min = 160.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.forEachIndexed { idx, (value, label) ->
                    if (dividerBeforeIndex != null && idx == dividerBeforeIndex) {
                        UtaruDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    val active = value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(if (active) p.link else Color.Transparent)
                            .clickable {
                                expanded = false
                                onSelect(value)
                            }
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) p.linkInk.fg else p.submenuInk.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * UI Design 7: Arc Floating Dock tabs — compact outer capsule with liquid stretchy gliding accent pill.
 */
@Composable
fun <T> UtaruGlidingTabDock(
    tabs: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalUtaruColors.current
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var rowHeightPx by remember { mutableIntStateOf(0) }
    val selectedIdx = tabs.indexOfFirst { it.first == selected }.coerceAtLeast(0)

    val pillLeft = remember { Animatable(0f) }
    val pillWidth = remember { Animatable(0f) }
    val pillScaleY = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }
    var prevIdx by remember { mutableIntStateOf(selectedIdx) }
    val selectedBounds = bounds[selectedIdx]

    LaunchedEffect(selectedIdx, selectedBounds) {
        val target = selectedBounds ?: return@LaunchedEffect
        val (toL, toW) = target
        if (!initialized) {
            pillLeft.snapTo(toL)
            pillWidth.snapTo(toW)
            pillScaleY.snapTo(1f)
            prevIdx = selectedIdx
            initialized = true
            return@LaunchedEffect
        }
        if (selectedIdx == prevIdx) {
            pillLeft.snapTo(toL)
            pillWidth.snapTo(toW)
            return@LaunchedEffect
        }
        val from = bounds[prevIdx]
        prevIdx = selectedIdx
        if (from == null) {
            pillLeft.snapTo(toL)
            pillWidth.snapTo(toW)
            return@LaunchedEffect
        }
        val (fromL, fromW) = from
        val dist = abs(toL - fromL)
        val maxStretch = with(density) { 34.dp.toPx() }
        val stretch = minOf(dist * 0.45f, maxStretch)
        val midW = maxOf(fromW, toW) + stretch
        val midL = if (toL > fromL) {
            fromL + dist * 0.30f
        } else {
            (fromL + fromW - dist * 0.30f) - midW
        }

        coroutineScope {
            launch { pillLeft.animateTo(midL, tween(115, easing = LiquidStretchEasing)) }
            launch { pillWidth.animateTo(midW, tween(115, easing = LiquidStretchEasing)) }
            launch { pillScaleY.animateTo(0.91f, tween(115, easing = LiquidStretchEasing)) }
        }
        coroutineScope {
            launch { pillLeft.animateTo(toL, tween(360, easing = LiquidSettleEasing)) }
            launch { pillWidth.animateTo(toW, tween(360, easing = LiquidSettleEasing)) }
            launch { pillScaleY.animateTo(1f, tween(360, easing = LiquidSettleEasing)) }
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(p.buttons)
            .border(1.dp, p.border, CircleShape)
            .horizontalScroll(rememberScrollState())
            .padding(4.dp),
    ) {
        Box {
            if (initialized && rowHeightPx > 0 && pillWidth.value > 0f) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillLeft.value.roundToInt(), 0) }
                        .size(
                            width = with(density) { pillWidth.value.toDp() },
                            height = with(density) { rowHeightPx.toDp() },
                        )
                        .graphicsLayer { scaleY = pillScaleY.value }
                        .clip(CircleShape)
                        .background(p.link),
                )
            }
            Row(
                modifier = Modifier.onSizeChanged { rowHeightPx = it.height },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                tabs.forEachIndexed { idx, (id, label) ->
                    val isSelected = id == selected
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) p.linkInk.fg else p.buttonsInk.muted,
                        animationSpec = tween(durationMillis = 180),
                        label = "tabFg_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val x = coords.positionInParent().x
                                val w = coords.size.width.toFloat()
                                if (bounds[idx]?.first != x || bounds[idx]?.second != w) {
                                    bounds[idx] = x to w
                                }
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(id) },
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = textColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UtaruSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    labelColor: Color = LocalUtaruColors.current.windowInk.fg,
    mutedColor: Color = LocalUtaruColors.current.windowInk.muted,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = labelColor,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                )
            }
        }
        UtaruPillSwitch(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled,
        )
    }
}

private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_PREFS = "utaru_permissions"
private const val LOCAL_NETWORK_REQUESTED_KEY = "local_network_requested"

private fun hasLocalNetworkPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 37 ||
        ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) == PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
fun LocalNetworkPermissionRow(
    label: String,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < 37) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) { context.getSharedPreferences(LOCAL_NETWORK_PREFS, Context.MODE_PRIVATE) }
    var granted by remember(context) { mutableStateOf(hasLocalNetworkPermission(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasLocalNetworkPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        granted = isGranted || hasLocalNetworkPermission(context)
    }

    UtaruSwitchRow(
        label = label,
        checked = granted,
        modifier = modifier,
        onCheckedChange = { enable ->
            val current = hasLocalNetworkPermission(context)
            granted = current
            if (!enable) {
                openAppDetailsSettings(context)
                return@UtaruSwitchRow
            }
            if (current) return@UtaruSwitchRow
            val activity = context.findHostActivity()
            val requestedBefore = prefs.getBoolean(LOCAL_NETWORK_REQUESTED_KEY, false)
            val showRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, LOCAL_NETWORK_PERMISSION)
            if (requestedBefore && !showRationale) {
                openAppDetailsSettings(context)
            } else {
                prefs.edit { putBoolean(LOCAL_NETWORK_REQUESTED_KEY, true) }
                launcher.launch(LOCAL_NETWORK_PERMISSION)
            }
        },
    )
}

internal fun providerName(id: String) = when (id) {
    "grok" -> "Grok"
    "antigravity" -> "Antigravity"
    "codex" -> "Codex"
    else -> id
}

internal fun providerAccent(id: String) = when (id) {
    "grok" -> "#8975c9"
    "codex" -> "#10a37f"
    else -> "#3b82f6"
}
