package io.github.yrmuq.utaru.mobile.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.delay
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

private val markdownParser: Parser by lazy {
    Parser.builder()
        .extensions(
            listOf(
                StrikethroughExtension.create(),
                TablesExtension.create(),
                TaskListItemsExtension.create(),
            ),
        )
        .build()
}

private const val RU_ALPHABET = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ"
private const val RU_MARKER_PREFIX = "UTARURUMARKER"
private const val INDENT_MARKER_PREFIX = "UTARUIND"
private const val INLINE_CODE_TAG = "utaru-inline-code"
private val RU_ITEM_REGEX = Regex("^([ \\t]*)([А-ЯЁ])\\.[ \\t]+(.*)$")
private val LIST_HEADER_REGEX = Regex("^[ \\t]*(?:\\d+\\.|[-*+])[ \\t]+")
private val TOP_LIST_REGEX = Regex("^(?:\\d+\\.|[-*+])[ \\t]+")
private val NESTED_LIST_REGEX = Regex("^[ \\t]+(?:\\d+\\.|[-*+]|[А-ЯЁ]\\.)[ \\t]+")
private val LEADING_WS_REGEX = Regex("^([ \\t\\u00A0\\u1680\\u2000-\\u200D\\u202F\\u205F\\u2060\\u3000\\uFEFF]+)(.*)$")
private val LEADING_ASCII_WS_REGEX = Regex("^([ \\t]+)(.*)$")
private val INDENT_TOKEN_REGEX = Regex("UTARUIND((?:[ST]\\d+)+)END")
private val INDENT_PART_REGEX = Regex("([ST])(\\d+)")
private val ZERO_WIDTH_REGEX = Regex("[\\u200B-\\u200D\\u2060\\uFEFF]")
private val UNICODE_SPACE_REGEX = Regex("[\\u00A0\\u1680\\u2000-\\u200A\\u202F\\u205F\\u3000]")
private val FENCE_OPEN_REGEX = Regex("^[ \\t]*(`{3,}|~{3,})")
private val FENCE_CLOSE_ONLY_REGEX = Regex("^[ \\t]*[`~]+[ \\t]*$")
private val INDENTED_CONT_REGEX = Regex("^[ \\t]{2,}\\S")
private val RU_MARKER_REGEX = Regex("^UTARURUMARKER([А-ЯЁ])END\\s?")

private fun encodeIndent(ws: String): String {
    val sb = StringBuilder()
    var i = 0
    while (i < ws.length) {
        val ch = ws[i]
        var j = i + 1
        while (j < ws.length && ws[j] == ch) j++
        sb.append(if (ch == '\t') 'T' else 'S').append(j - i)
        i = j
    }
    return sb.toString()
}

internal fun decodeIndentMarkers(text: String): String {
    if (!text.contains(INDENT_MARKER_PREFIX)) return text
    return INDENT_TOKEN_REGEX.replace(text) { m ->
        INDENT_PART_REGEX.replace(m.groupValues[1]) { part ->
            val unit = if (part.groupValues[1] == "T") "\t" else " "
            val count = part.groupValues[2].toIntOrNull()?.coerceIn(0, 256) ?: 0
            unit.repeat(count)
        }
    }
}

private data class RuRunItem(
    val indent: String,
    val letter: Char,
    var body: String,
    val blankBefore: Boolean,
)

private data class ParsedMarkdown(
    val document: Node,
    val ruLetterMarkers: Map<Node, String>,
)

private fun isNextRuLetter(prev: Char, next: Char): Boolean {
    val i1 = RU_ALPHABET.indexOf(prev)
    val i2 = RU_ALPHABET.indexOf(next)
    if (i1 < 0 || i2 <= i1) return false
    if (i2 == i1 + 1) return true
    if (prev == 'Е' && next == 'Ж') return true
    if (prev == 'И' && next == 'К') return true
    if (prev == 'Щ' && next == 'Э') return true
    return false
}

internal fun preprocessChatMarkdown(source: String, preserveLeadingWhitespace: Boolean = false): String {
    if (source.isEmpty()) return source
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val out = ArrayList<String>(lines.size)
    var fenceChar: Char? = null
    var fenceLen = 0
    var blankRun = 0
    var prevNonBlank = ""
    var inList = false
    var i = 0

    while (i < lines.size) {
        val rawLine = lines[i]
        val fenceMatch = FENCE_OPEN_REGEX.find(rawLine)
        if (fenceMatch != null) {
            val marker = fenceMatch.groupValues[1]
            if (fenceChar == null) {
                fenceChar = marker[0]
                fenceLen = marker.length
            } else if (marker[0] == fenceChar && marker.length >= fenceLen && FENCE_CLOSE_ONLY_REGEX.matches(rawLine)) {
                fenceChar = null
                fenceLen = 0
            }
            blankRun = 0
            inList = false
            out.add(rawLine)
            prevNonBlank = rawLine
            i++
            continue
        }
        if (fenceChar != null) {
            out.add(rawLine)
            i++
            continue
        }
        val line = if (preserveLeadingWhitespace) {
            val wsMatch = LEADING_WS_REGEX.matchEntire(rawLine)
            if (wsMatch != null) {
                val cleanedWs = UNICODE_SPACE_REGEX.replace(ZERO_WIDTH_REGEX.replace(wsMatch.groupValues[1], ""), " ")
                cleanedWs + wsMatch.groupValues[2]
            } else rawLine
        } else rawLine
        if (line.isBlank()) {
            blankRun++
            inList = false
            if (blankRun <= 1) out.add("")
            i++
            continue
        }

        val startMatch = RU_ITEM_REGEX.matchEntire(line)
        if (startMatch != null && (!preserveLeadingWhitespace || startMatch.groupValues[1].isEmpty() || inList)) {
            val startIndent = startMatch.groupValues[1]
            val startLetter = startMatch.groupValues[2][0]
            val run = mutableListOf(RuRunItem(startIndent, startLetter, startMatch.groupValues[3], blankBefore = false))
            var j = i + 1
            while (j < lines.size) {
                var look = j
                var skippedBlank = false
                while (look < lines.size && lines[look].isBlank()) {
                    skippedBlank = true
                    look++
                }
                if (look >= lines.size) break
                val nextLine = lines[look]
                val nextMatch = RU_ITEM_REGEX.matchEntire(nextLine)
                if (nextMatch != null && nextMatch.groupValues[1] == startIndent && isNextRuLetter(run.last().letter, nextMatch.groupValues[2][0])) {
                    run.add(RuRunItem(nextMatch.groupValues[1], nextMatch.groupValues[2][0], nextMatch.groupValues[3], blankBefore = skippedBlank))
                    j = look + 1
                    continue
                }
                if (!skippedBlank && !FENCE_OPEN_REGEX.containsMatchIn(nextLine) && INDENTED_CONT_REGEX.containsMatchIn(nextLine)) {
                    run.last().body += "\n" + nextLine.trim()
                    j = look + 1
                    continue
                }
                break
            }
            if (run.size >= 2) {
                val nestUnderList = LIST_HEADER_REGEX.containsMatchIn(prevNonBlank)
                val itemIndent = if (nestUnderList) "$startIndent   " else startIndent
                val contIndent = "$itemIndent   "
                for (k in run.indices) {
                    val entry = run[k]
                    if (k > 0 && entry.blankBefore) out.add("")
                    val parts = entry.body.split('\n')
                    out.add("$itemIndent${k + 1}. $RU_MARKER_PREFIX${entry.letter}END ${parts[0]}")
                    for (pIdx in 1 until parts.size) {
                        out.add("$contIndent${parts[pIdx]}")
                    }
                }
                blankRun = 0
                inList = true
                prevNonBlank = lines[j - 1]
                i = j
                continue
            }
        }

        blankRun = 0
        if (preserveLeadingWhitespace) {
            val indentMatch = LEADING_ASCII_WS_REGEX.matchEntire(line)
            if (indentMatch != null) {
                if (inList && NESTED_LIST_REGEX.containsMatchIn(line)) {
                    out.add(line)
                } else {
                    inList = false
                    out.add("${INDENT_MARKER_PREFIX}${encodeIndent(indentMatch.groupValues[1])}END${indentMatch.groupValues[2]}")
                }
            } else {
                inList = TOP_LIST_REGEX.containsMatchIn(line)
                out.add(line)
            }
        } else {
            out.add(line)
        }
        prevNonBlank = line
        i++
    }
    return out.joinToString("\n")
}

private fun firstTextNode(node: Node): Text? {
    var cur = node.firstChild
    while (cur != null) {
        if (cur is Text && !cur.literal.isNullOrEmpty()) return cur
        val nested = firstTextNode(cur)
        if (nested != null) return nested
        cur = cur.next
    }
    return null
}

private fun collectRuLetterLists(parent: Node, markers: MutableMap<Node, String>) {
    var child = parent.firstChild
    while (child != null) {
        if (child is OrderedList) {
            val matched = mutableListOf<Triple<ListItem, Text, MatchResult>>()
            var allMatched = true
            var item = child.firstChild
            while (item != null) {
                if (item is ListItem) {
                    val textNode = firstTextNode(item)
                    val match = textNode?.literal?.let { RU_MARKER_REGEX.find(it) }
                    if (textNode == null || match == null) {
                        allMatched = false
                        break
                    }
                    matched.add(Triple(item, textNode, match))
                }
                item = item.next
            }
            if (allMatched && matched.size >= 2) {
                for ((listItem, textNode, match) in matched) {
                    textNode.literal = textNode.literal.substring(match.value.length)
                    markers[listItem] = "${match.groupValues[1]}."
                }
            }
        }
        collectRuLetterLists(child, markers)
        child = child.next
    }
}

private fun parseChatMarkdown(markdown: String, preserveLeadingWhitespace: Boolean = false): ParsedMarkdown {
    val prepared = preprocessChatMarkdown(markdown, preserveLeadingWhitespace)
    val doc = markdownParser.parse(prepared)
    val markers = HashMap<Node, String>()
    collectRuLetterLists(doc, markers)
    return ParsedMarkdown(doc, markers)
}

fun copyTextToClipboard(context: Context, label: String, text: String, copiedToast: String? = null) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    if (!copiedToast.isNullOrBlank()) {
        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
    }
}

private fun resolveLinkDestination(raw: String, projectName: String?): String? {
    val dest = raw.trim()
    if (dest.isEmpty()) return null
    val cleaned = dest.removePrefix("sandbox:").removePrefix("file://")
    return when {
        cleaned.startsWith("/projects/") || cleaned.startsWith("/uploads/") || cleaned.startsWith("/api/uploads/") || cleaned.startsWith("/shared/public/") -> cleaned
        dest.startsWith("https://") || dest.startsWith("http://") || dest.startsWith("mailto:") -> dest
        !projectName.isNullOrBlank() && !dest.contains("://") && !dest.startsWith("#") && !dest.startsWith("javascript:", true) -> {
            val rel = dest.removePrefix("./").trimStart('/')
            if (rel.isNotEmpty() && !rel.contains("..")) "/projects/$projectName/$rel" else null
        }
        else -> null
    }
}

/**
 * Pure Jetpack Compose Markdown renderer matching Utaru web typography & colors.
 * Never executes HTML/JavaScript or uses WebView.
 */
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = LocalUtaruColors.current.agentInk.fg,
    baseStyle: TextStyle = LocalUtaruChatTypography.current.body,
    baseUrl: String? = null,
    projectName: String? = null,
    onLinkClick: (String, String) -> Unit = { _, _ -> },
    onImageClick: ((String) -> Unit)? = null,
    copiedLabel: String = "Copied",
    preserveLeadingWhitespace: Boolean = false,
) {
    val parsed = remember(markdown, preserveLeadingWhitespace) { parseChatMarkdown(markdown, preserveLeadingWhitespace) }
    val blankLineGap = remember(baseStyle.lineHeight, baseStyle.fontSize) {
        val raw = when {
            !baseStyle.lineHeight.isUnspecified -> baseStyle.lineHeight.value * 0.9f
            !baseStyle.fontSize.isUnspecified -> baseStyle.fontSize.value * 1.25f
            else -> 18f
        }
        raw.coerceAtLeast(15f).dp
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(blankLineGap)) {
        RenderBlockChildren(parsed.document, parsed.ruLetterMarkers, blankLineGap, textColor, baseStyle, baseUrl, projectName, onLinkClick, onImageClick, copiedLabel)
    }
}

@Composable
private fun RenderBlockChildren(
    parent: Node,
    ruLetterMarkers: Map<Node, String>,
    blankLineGap: androidx.compose.ui.unit.Dp,
    textColor: Color,
    baseStyle: TextStyle,
    baseUrl: String?,
    projectName: String?,
    onLinkClick: (String, String) -> Unit,
    onImageClick: ((String) -> Unit)?,
    copiedLabel: String,
) {
    val p = LocalUtaruColors.current
    var child = parent.firstChild
    while (child != null) {
        when (child) {
            is Heading -> {
                val scale = when (child.level) {
                    1 -> 1.25f
                    2 -> 1.15f
                    else -> 1.05f
                }
                MarkdownInlineText(
                    text = buildInlineAnnotated(child, baseStyle, projectName, onLinkClick),
                    style = baseStyle.copy(
                        fontSize = (baseStyle.fontSize.value * scale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = textColor,
                )
            }
            is Paragraph -> {
                // Check if paragraph contains only an Image node
                val soleImage = child.firstChild as? Image
                if (soleImage != null && soleImage.next == null) {
                    InlineMarkdownImage(soleImage, baseUrl, projectName, textColor, baseStyle, onImageClick)
                } else {
                    MarkdownInlineText(
                        text = buildInlineAnnotated(child, baseStyle, projectName, onLinkClick),
                        style = baseStyle,
                        color = textColor,
                    )
                }
            }
            is FencedCodeBlock -> CodeBlockView(
                code = child.literal.orEmpty().trimEnd('\n'),
                baseStyle = baseStyle,
                copiedLabel = copiedLabel,
            )
            is IndentedCodeBlock -> CodeBlockView(
                code = child.literal.orEmpty().trimEnd('\n'),
                baseStyle = baseStyle,
                copiedLabel = copiedLabel,
            )
            is BlockQuote -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(p.border, RoundedCornerShape(1.5.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(blankLineGap),
                    ) {
                        RenderBlockChildren(child, ruLetterMarkers, blankLineGap, textColor.copy(alpha = 0.85f), baseStyle, baseUrl, projectName, onLinkClick, onImageClick, copiedLabel)
                    }
                }
            }
            is BulletList -> {
                val itemGap = if (child.isTight) 4.dp else blankLineGap
                Column(verticalArrangement = Arrangement.spacedBy(itemGap)) {
                    var item = child.firstChild
                    while (item != null) {
                        if (item is ListItem) {
                            val marker = item.firstChild as? TaskListItemMarker
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                if (marker != null) {
                                    Icon(
                                        imageVector = if (marker.isChecked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = if (marker.isChecked) p.link else p.bgInk.muted,
                                        modifier = Modifier.padding(top = 2.dp, end = 6.dp).size(16.dp),
                                    )
                                } else {
                                    Text(
                                        "•",
                                        style = baseStyle,
                                        color = textColor.copy(alpha = 0.75f),
                                        modifier = Modifier.padding(end = 7.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    RenderBlockChildren(item, ruLetterMarkers, blankLineGap, textColor, baseStyle, baseUrl, projectName, onLinkClick, onImageClick, copiedLabel)
                                }
                            }
                        }
                        item = item.next
                    }
                }
            }
            is OrderedList -> {
                val isRuList = child.firstChild?.let { ruLetterMarkers.containsKey(it) } == true
                val itemGap = if (child.isTight) 4.dp else blankLineGap
                val listModifier = if (isRuList && parent is ListItem) Modifier.padding(start = 6.dp, top = 2.dp) else Modifier
                Column(modifier = listModifier, verticalArrangement = Arrangement.spacedBy(itemGap)) {
                    var index = child.startNumber
                    var item = child.firstChild
                    while (item != null) {
                        if (item is ListItem) {
                            val markerText = ruLetterMarkers[item] ?: "$index."
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Text(
                                    markerText,
                                    style = baseStyle.copy(fontWeight = FontWeight.Medium),
                                    color = textColor.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(end = 7.dp),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    RenderBlockChildren(item, ruLetterMarkers, blankLineGap, textColor, baseStyle, baseUrl, projectName, onLinkClick, onImageClick, copiedLabel)
                                }
                            }
                            index++
                        }
                        item = item.next
                    }
                }
            }
            is TableBlock -> TableBlockView(child, textColor, baseStyle, projectName, onLinkClick)
            is ThematicBreak -> HorizontalDivider(color = p.border, thickness = 1.dp)
            is HtmlBlock -> {
                val stripped = child.literal.orEmpty()
                    .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                    .replace(Regex("</?[^>]+>"), "")
                    .trim()
                if (stripped.isNotEmpty()) {
                    Text(text = stripped, style = baseStyle, color = textColor.copy(alpha = 0.85f))
                }
            }
            is TaskListItemMarker -> Unit
            else -> {
                val inline = buildInlineAnnotated(child, baseStyle, projectName, onLinkClick)
                if (inline.text.isNotBlank()) {
                    MarkdownInlineText(text = inline, style = baseStyle, color = textColor)
                }
            }
        }
        child = child.next
    }
}

@Composable
private fun InlineMarkdownImage(
    image: Image,
    baseUrl: String?,
    projectName: String?,
    textColor: Color,
    baseStyle: TextStyle,
    onImageClick: ((String) -> Unit)?,
) {
    val p = LocalUtaruColors.current
    val dest = image.destination.orEmpty().trim()
    val alt = collectPlainText(image).ifBlank { dest.substringAfterLast('/') }
    val resolvedUrl = when {
        dest.startsWith("https://") || dest.startsWith("data:image/") -> dest
        !baseUrl.isNullOrBlank() -> {
            val local = resolveLinkDestination(dest, projectName)
            if (local != null && !local.startsWith("http")) UtaruUrls.fileUrl(baseUrl, local) else null
        }
        else -> null
    }
    if (resolvedUrl != null) {
        AsyncImage(
            model = resolvedUrl,
            contentDescription = alt,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = LocalUtaruMetrics.current.chatImageHeight.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(1.dp, p.border, RoundedCornerShape(7.dp))
                .clickable(enabled = onImageClick != null) { onImageClick?.invoke(resolvedUrl) },
        )
    } else {
        Text("[$alt]", style = baseStyle.copy(fontStyle = FontStyle.Italic), color = p.link)
    }
}

@Composable
private fun CodeBlockView(code: String, baseStyle: TextStyle, copiedLabel: String) {
    val p = LocalUtaruColors.current
    val codeInk = p.codeInk
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(p.code),
    ) {
        Text(
            text = code,
            style = baseStyle.copy(
                fontFamily = LocalUtaruChatTypography.current.fontFamily,
                color = codeInk.fg,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 40.dp, top = 10.dp, bottom = 10.dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(p.buttons.copy(alpha = 0.9f))
                .border(1.dp, p.border, RoundedCornerShape(5.dp))
                .clickable {
                    copyTextToClipboard(context, "code", code, copiedLabel)
                    copied = true
                }
                .padding(5.dp),
        ) {
            Icon(
                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = copiedLabel,
                tint = if (copied) p.success else p.buttonsInk.fg,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun TableBlockView(
    table: TableBlock,
    textColor: Color,
    baseStyle: TextStyle,
    projectName: String?,
    onLinkClick: (String, String) -> Unit,
) {
    val p = LocalUtaruColors.current
    val rows = remember(table) {
        val collected = mutableListOf<Pair<Boolean, List<TableCell>>>()
        var section = table.firstChild
        while (section != null) {
            val isHeader = section is TableHead
            if (section is TableHead || section is TableBody) {
                var row = section.firstChild
                while (row != null) {
                    if (row is TableRow) {
                        val cells = mutableListOf<TableCell>()
                        var c = row.firstChild
                        while (c != null) {
                            if (c is TableCell) cells.add(c)
                            c = c.next
                        }
                        collected.add(isHeader to cells)
                    }
                    row = row.next
                }
            }
            section = section.next
        }
        collected
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val columnCount = rows.maxOfOrNull { it.second.size } ?: return
    val widths = IntArray(columnCount)
    val content = rows.map { (isHeader, cells) ->
        val style = baseStyle.copy(
            fontSize = (baseStyle.fontSize.value * 0.92f).sp,
            fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
        )
        val texts = cells.mapIndexed { column, cell ->
            val text = buildInlineAnnotated(cell, baseStyle, projectName, onLinkClick)
            val width = measurer.measure(text, style, softWrap = false).size.width
            widths[column] = maxOf(widths[column], width)
            text
        }
        style to texts
    }
    val columnWidths = widths.map { with(density) { (it.toDp() + 16.dp).coerceIn(84.dp, 260.dp) } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.Start)
            .horizontalScroll(rememberScrollState())
            .width(IntrinsicSize.Max)
            .border(1.dp, p.border),
    ) {
        rows.forEachIndexed { idx, (isHeader, cells) ->
            val (style, texts) = content[idx]
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .background(if (isHeader) p.buttons else Color.Transparent),
            ) {
                columnWidths.forEachIndexed { cIdx, width ->
                    val align = when (cells.getOrNull(cIdx)?.alignment) {
                        TableCell.Alignment.CENTER -> TextAlign.Center
                        TableCell.Alignment.RIGHT -> TextAlign.End
                        else -> TextAlign.Start
                    }
                    MarkdownInlineText(
                        text = texts.getOrNull(cIdx) ?: AnnotatedString(""),
                        style = style.copy(textAlign = align),
                        color = if (isHeader) p.buttonsInk.fg else textColor,
                        modifier = Modifier
                            .width(width)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                    if (cIdx < columnWidths.lastIndex) {
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(p.border))
                    }
                }
            }
            if (idx < rows.lastIndex) HorizontalDivider(color = p.border, thickness = 1.dp)
        }
    }
}

@Composable
private fun MarkdownInlineText(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val codeRanges = remember(text) { text.getStringAnnotations(INLINE_CODE_TAG, 0, text.length) }
    val codeBg = LocalUtaruColors.current.code
    var layoutResult by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = text,
        style = style,
        color = color,
        onTextLayout = { layoutResult = it },
        modifier = modifier.drawBehind {
            if (codeRanges.isEmpty()) return@drawBehind
            val layout = layoutResult ?: return@drawBehind
            val textLen = text.length
            val lineCount = layout.lineCount
            if (textLen == 0 || lineCount <= 0 || layout.layoutInput.text.length != textLen) return@drawBehind
            val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            val padV = 1.dp.toPx()
            runCatching {
                for (range in codeRanges) {
                    if (range.end <= range.start || range.start >= textLen) continue
                    val s = range.start.coerceIn(0, textLen - 1)
                    val e = (range.end - 1).coerceIn(s, textLen - 1)
                    val firstLine = layout.getLineForOffset(s).coerceIn(0, lineCount - 1)
                    val lastLine = layout.getLineForOffset(e).coerceIn(firstLine, lineCount - 1)
                    for (line in firstLine..lastLine) {
                        val segStart = (if (line == firstLine) s else layout.getLineStart(line)).coerceIn(0, textLen - 1)
                        val rawLineEnd = layout.getLineEnd(line, visibleEnd = true) - 1
                        val lineEnd = rawLineEnd.coerceIn(segStart, textLen - 1)
                        val segEnd = (if (line == lastLine) e else lineEnd).coerceIn(segStart, textLen - 1)
                        val startBox = layout.getBoundingBox(segStart)
                        val endBox = layout.getBoundingBox(segEnd)
                        val left = minOf(startBox.left, endBox.left).coerceAtLeast(0f)
                        val right = maxOf(startBox.right, endBox.right).coerceAtMost(size.width)
                        val top = layout.getLineTop(line) + padV
                        val bottom = layout.getLineBottom(line) - padV
                        if (right > left && bottom > top) {
                            drawRoundRect(
                                color = codeBg,
                                topLeft = Offset(left, top),
                                size = Size(right - left, bottom - top),
                                cornerRadius = corner,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun buildInlineAnnotated(
    parent: Node,
    baseStyle: TextStyle,
    projectName: String?,
    onLinkClick: (String, String) -> Unit,
): AnnotatedString {
    val p = LocalUtaruColors.current
    val linkColor = p.link
    val codeBg = p.code
    val codeFg = p.codeInk.fg
    val fontFamily = LocalUtaruChatTypography.current.fontFamily
    return remember(parent, linkColor, codeBg, codeFg, projectName) {
        buildAnnotatedString {
            appendInlineChildren(parent, linkColor, codeBg, codeFg, fontFamily, baseStyle, projectName, onLinkClick)
        }
    }
}

private fun AnnotatedString.Builder.appendInlineChildren(
    parent: Node,
    linkColor: Color,
    codeBg: Color,
    codeFg: Color,
    codeFont: androidx.compose.ui.text.font.FontFamily,
    baseStyle: TextStyle,
    projectName: String?,
    onLinkClick: (String, String) -> Unit,
) {
    var node = parent.firstChild
    while (node != null) {
        when (node) {
            is Text -> append(decodeIndentMarkers(node.literal.orEmpty()))
            is SoftLineBreak -> append("\n")
            is HardLineBreak -> append("\n")
            is Emphasis -> {
                val start = length
                appendInlineChildren(node, linkColor, codeBg, codeFg, codeFont, baseStyle, projectName, onLinkClick)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
            is StrongEmphasis -> {
                val start = length
                appendInlineChildren(node, linkColor, codeBg, codeFg, codeFont, baseStyle, projectName, onLinkClick)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            is Strikethrough -> {
                val start = length
                appendInlineChildren(node, linkColor, codeBg, codeFg, codeFont, baseStyle, projectName, onLinkClick)
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, length)
            }
            is Code -> {
                val start = length
                withStyle(
                    SpanStyle(
                        fontFamily = codeFont,
                        fontSize = baseStyle.fontSize,
                        color = codeFg,
                    ),
                ) {
                    append(" ${node.literal.orEmpty()} ")
                }
                addStringAnnotation(INLINE_CODE_TAG, "", start, length)
            }
            is Link -> {
                val resolved = resolveLinkDestination(node.destination.orEmpty(), projectName)
                val label = collectPlainText(node).ifBlank { node.destination.orEmpty() }
                if (resolved != null) {
                    pushLink(
                        LinkAnnotation.Clickable(
                            tag = "utaru-link",
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                ),
                            ),
                            linkInteractionListener = { onLinkClick(resolved, label) },
                        ),
                    )
                    appendInlineChildren(node, linkColor, codeBg, codeFg, codeFont, baseStyle, projectName, onLinkClick)
                    pop()
                } else {
                    appendInlineChildren(node, linkColor, codeBg, codeFg, codeFont, baseStyle, projectName, onLinkClick)
                }
            }
            is Image -> {
                val alt = collectPlainText(node).ifBlank { node.destination.orEmpty() }
                withStyle(SpanStyle(color = linkColor, fontStyle = FontStyle.Italic)) {
                    append("[$alt]")
                }
            }
            is HtmlInline -> {
                val raw = node.literal.orEmpty()
                if (raw.equals("<br>", true) || raw.equals("<br/>", true) || raw.equals("<br />", true)) {
                    append("\n")
                }
            }
            is TaskListItemMarker -> Unit
            else -> appendInlineChildren(node, linkColor, codeBg, codeFg, codeFont, baseStyle, projectName, onLinkClick)
        }
        node = node.next
    }
}

private fun collectPlainText(node: Node): String {
    val sb = StringBuilder()
    var c = node.firstChild
    while (c != null) {
        when (c) {
            is Text -> sb.append(decodeIndentMarkers(c.literal.orEmpty()))
            is Code -> sb.append(c.literal.orEmpty())
            else -> sb.append(collectPlainText(c))
        }
        c = c.next
    }
    return sb.toString()
}
