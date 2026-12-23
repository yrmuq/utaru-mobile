package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.data.SelectOption
import io.github.yrmuq.utaru.mobile.data.UtaruUrls

private val LegacyAnimalAvatars = setOf(
    "fox", "deer", "bear", "rabbit", "panda", "otter", "owl", "frog", "dog", "raccoon",
)

val BuiltInBotAvatars = (0..9).toList()

fun providerDefaultAccent(provider: String): Color = when (provider.lowercase()) {
    "codex" -> Color(0xFF10A37F)
    else -> Color(0xFF3B82F6)
}

fun resolveAccountAccent(accent: String?, provider: String): Color =
    accent?.takeIf { IniThemeEngine.hexRegex.matches(it) }?.let { IniThemeEngine.parseHex(it) }
        ?: providerDefaultAccent(provider)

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
    val resolvedPadding = padding ?: PaddingValues(horizontal = 13.dp, vertical = m.uiButtonPadV.dp)
    val bg = when {
        accent -> p.accent
        selected -> p.selected
        else -> p.buttons
    }
    val fg = when {
        danger -> p.error
        accent -> p.accentInk.fg
        selected -> p.selectedInk.fg
        else -> p.buttonsInk.fg
    }
    val borderColor = if (danger) p.error else p.border
    Surface(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(7.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(7.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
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
    content: @Composable () -> Unit,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val resolvedSize = size ?: m.uiIconBtnTouch.dp
    val bg = if (active) p.selected else Color.Transparent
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
        content()
    }
}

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
    shape: Shape = RoundedCornerShape(7.dp),
    horizontalPadding: Dp = 11.dp,
    verticalPadding: Dp = if (singleLine) 10.dp else 9.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalUtaruColors.current
    val ink = p.inputInk
    val textStyle = (if (monospace) UtaruMonoStyle else MaterialTheme.typography.bodyMedium).copy(color = ink.fg)
    Row(
        modifier = modifier
            .clip(shape)
            .background(p.input)
            .border(1.dp, p.border, shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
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
                modifier = Modifier.fillMaxWidth(),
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
    cornerRadius: Dp = 8.dp,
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
    val bg = if (isCodex) p.success else p.accent
    val fg = if (isCodex) p.successInk.fg else p.accentInk.fg
    val letter = if (isCodex) "C" else "A"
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
    portrait: Int,
    size: Dp = 31.dp,
    modifier: Modifier = Modifier,
    circular: Boolean = true,
) {
    val idx = portrait.coerceIn(0, 9)
    if (!circular) {
        AsyncImage(
            model = "file:///android_asset/avatars/bots/$idx.webp",
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
        return
    }
    val (scale, tx, ty) = when (idx) {
        0 -> Triple(1.09f, 0.02f, -0.06f)
        1 -> Triple(1.08f, 0.01f, -0.05f)
        2 -> Triple(1.11f, 0.02f, -0.02f)
        3 -> Triple(1.08f, -0.02f, -0.07f)
        4 -> Triple(1.08f, 0f, -0.06f)
        5 -> Triple(1.13f, 0f, 0f)
        else -> Triple(1.13f, 0.02f, 0f)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = "file:///android_asset/avatars/bots/$idx.webp",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = size.toPx() * tx
                    translationY = size.toPx() * ty
                },
        )
    }
}

@Composable
fun UtaruActivityDot(
    activity: String,
    activeColor: Color = LocalUtaruColors.current.sidebarInk.fg,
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
    private val effortOrder = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max", "ultra")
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
        Switch(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled,
        )
    }
}
