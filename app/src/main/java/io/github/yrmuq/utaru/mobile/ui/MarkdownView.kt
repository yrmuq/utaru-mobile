package io.github.yrmuq.utaru.mobile.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

fun copyTextToClipboard(context: Context, label: String, text: String, copiedToast: String = "Copied") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
}

/**
 * Pure Jetpack Compose Markdown renderer. Treats all input as untrusted text;
 * never renders HTML, executes scripts, or embeds a WebView.
 */
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onLinkClick: (String, String) -> Unit = { _, _ -> },
    copiedLabel: String = "Copied",
) {
    val document = remember(markdown) { markdownParser.parse(markdown) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RenderBlockChildren(document, textColor, onLinkClick, copiedLabel)
    }
}

@Composable
private fun RenderBlockChildren(
    parent: Node,
    textColor: Color,
    onLinkClick: (String, String) -> Unit,
    copiedLabel: String,
) {
    var child = parent.firstChild
    while (child != null) {
        when (child) {
            is Heading -> {
                val style = when (child.level) {
                    1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = buildInlineAnnotated(child, onLinkClick),
                    style = style,
                    color = textColor,
                )
            }
            is Paragraph -> {
                Text(
                    text = buildInlineAnnotated(child, onLinkClick),
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor,
                )
            }
            is FencedCodeBlock -> CodeBlockView(
                language = child.info.orEmpty().trim(),
                code = child.literal.orEmpty().trimEnd('\n'),
                copiedLabel = copiedLabel,
            )
            is IndentedCodeBlock -> CodeBlockView(
                language = "",
                code = child.literal.orEmpty().trimEnd('\n'),
                copiedLabel = copiedLabel,
            )
            is BlockQuote -> {
                val extra = LocalUtaruColors.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(extra.codeBackground.copy(alpha = 0.5f))
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                ) {
                    Spacer(
                        modifier = Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RenderBlockChildren(child, extra.subtleText, onLinkClick, copiedLabel)
                    }
                }
            }
            is BulletList -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    var item = child.firstChild
                    while (item != null) {
                        if (item is ListItem) {
                            val marker = item.firstChild as? TaskListItemMarker
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (marker != null) {
                                    Icon(
                                        imageVector = if (marker.isChecked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = if (marker.isChecked) MaterialTheme.colorScheme.primary else LocalUtaruColors.current.subtleText,
                                        modifier = Modifier.padding(top = 2.dp, end = 6.dp).size(18.dp),
                                    )
                                } else {
                                    Text(
                                        "•",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    RenderBlockChildren(item, textColor, onLinkClick, copiedLabel)
                                }
                            }
                        }
                        item = item.next
                    }
                }
            }
            is OrderedList -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    var index = child.startNumber
                    var item = child.firstChild
                    while (item != null) {
                        if (item is ListItem) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    "$index.",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    RenderBlockChildren(item, textColor, onLinkClick, copiedLabel)
                                }
                            }
                            index++
                        }
                        item = item.next
                    }
                }
            }
            is TableBlock -> TableBlockView(child, textColor, onLinkClick)
            is ThematicBreak -> HorizontalDivider(color = LocalUtaruColors.current.border, thickness = 1.dp)
            is HtmlBlock -> {
                val raw = child.literal.orEmpty().trim()
                if (raw.isNotEmpty()) {
                    Text(
                        text = raw,
                        style = UtaruMonoStyle,
                        color = LocalUtaruColors.current.subtleText,
                    )
                }
            }
            is TaskListItemMarker -> Unit
            else -> {
                val inline = buildInlineAnnotated(child, onLinkClick)
                if (inline.text.isNotBlank()) {
                    Text(text = inline, style = MaterialTheme.typography.bodyLarge, color = textColor)
                }
            }
        }
        child = child.next
    }
}

@Composable
private fun CodeBlockView(language: String, code: String, copiedLabel: String) {
    val extra = LocalUtaruColors.current
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(extra.codeBackground)
            .border(1.dp, extra.border, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = language.ifBlank { "code" },
                style = MaterialTheme.typography.labelSmall,
                color = extra.subtleText,
            )
            IconButton(
                onClick = { copyTextToClipboard(context, "code", code, copiedLabel) },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Copy",
                    tint = extra.subtleText,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))
        Text(
            text = code,
            style = UtaruMonoStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
        )
    }
}

@Composable
private fun TableBlockView(table: TableBlock, textColor: Color, onLinkClick: (String, String) -> Unit) {
    val extra = LocalUtaruColors.current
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, extra.border, RoundedCornerShape(8.dp)),
    ) {
        rows.forEachIndexed { idx, (isHeader, cells) ->
            Row(
                modifier = Modifier.background(if (isHeader) extra.codeBackground else Color.Transparent),
            ) {
                cells.forEach { cell ->
                    Text(
                        text = buildInlineAnnotated(cell, onLinkClick),
                        style = if (isHeader) {
                            MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = textColor,
                        modifier = Modifier
                            .width(128.dp)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
            if (idx < rows.lastIndex) HorizontalDivider(color = extra.border.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun buildInlineAnnotated(
    parent: Node,
    onLinkClick: (String, String) -> Unit,
): AnnotatedString {
    val primary = MaterialTheme.colorScheme.primary
    val codeBg = LocalUtaruColors.current.codeBackground
    return remember(parent, primary, codeBg) {
        buildAnnotatedString {
            appendInlineChildren(parent, primary, codeBg, onLinkClick)
        }
    }
}

private fun AnnotatedString.Builder.appendInlineChildren(
    parent: Node,
    linkColor: Color,
    codeBg: Color,
    onLinkClick: (String, String) -> Unit,
) {
    var node = parent.firstChild
    while (node != null) {
        when (node) {
            is Text -> append(node.literal.orEmpty())
            is SoftLineBreak -> append(" ")
            is HardLineBreak -> append("\n")
            is Emphasis -> {
                val start = length
                appendInlineChildren(node, linkColor, codeBg, onLinkClick)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
            is StrongEmphasis -> {
                val start = length
                appendInlineChildren(node, linkColor, codeBg, onLinkClick)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            is Strikethrough -> {
                val start = length
                appendInlineChildren(node, linkColor, codeBg, onLinkClick)
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, length)
            }
            is Code -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        background = codeBg,
                    ),
                ) {
                    append(" ${node.literal.orEmpty()} ")
                }
            }
            is Link -> {
                val dest = node.destination.orEmpty()
                val label = collectPlainText(node).ifBlank { dest }
                val allowed = dest.startsWith("/projects/") ||
                    dest.startsWith("/uploads/") ||
                    dest.startsWith("/shared/public/") ||
                    dest.startsWith("https://") ||
                    dest.startsWith("http://")
                if (allowed) {
                    pushLink(
                        LinkAnnotation.Clickable(
                            tag = "utaru-link",
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium,
                                ),
                            ),
                            linkInteractionListener = { onLinkClick(dest, label) },
                        ),
                    )
                    appendInlineChildren(node, linkColor, codeBg, onLinkClick)
                    pop()
                } else {
                    appendInlineChildren(node, linkColor, codeBg, onLinkClick)
                }
            }
            is Image -> {
                val alt = collectPlainText(node).ifBlank { node.destination.orEmpty() }
                withStyle(SpanStyle(color = linkColor, fontStyle = FontStyle.Italic)) {
                    append("[$alt]")
                }
            }
            is HtmlInline -> append(node.literal.orEmpty())
            is TaskListItemMarker -> Unit
            else -> appendInlineChildren(node, linkColor, codeBg, onLinkClick)
        }
        node = node.next
    }
}

private fun collectPlainText(node: Node): String {
    val sb = StringBuilder()
    var c = node.firstChild
    while (c != null) {
        if (c is Text) sb.append(c.literal.orEmpty())
        else if (c is Code) sb.append(c.literal.orEmpty())
        else sb.append(collectPlainText(c))
        c = c.next
    }
    return sb.toString()
}
