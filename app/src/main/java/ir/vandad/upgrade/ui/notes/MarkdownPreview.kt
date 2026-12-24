package ir.vandad.upgrade.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.vandad.upgrade.ui.theme.UpgradeColors

private val CodeBlockColor = Color(0xFF0D1117)
private val QuoteBarColor = Color(0xFF58A6FF)

/**
 * Obsidian-like markdown preview: comfortable typography, larger headings,
 * code blocks with a background, quotes with a side line, real checkboxes and
 * per-line text direction (Persian right-to-left, English left-to-right).
 * [onToggleCheckbox] receives the source line number of a clicked checkbox.
 */
@Composable
fun MarkdownPreview(
    markdown: String,
    modifier: Modifier = Modifier,
    onToggleCheckbox: ((Int) -> Unit)? = null,
) {
    val blocks = parseMarkdownBlocks(markdown)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (blocks.isEmpty()) {
            Text(
                text = "چیزی برای نمایش نیست",
                style = MaterialTheme.typography.bodyMedium,
                color = UpgradeColors.TextMuted,
            )
        }
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> TextStyle(fontSize = 24.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                        2 -> TextStyle(fontSize = 20.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                        3 -> TextStyle(fontSize = 17.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold)
                        else -> TextStyle(fontSize = 15.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
                    }.merge(MaterialTheme.typography.titleMedium)
                    DirectionalLines(
                        text = block.text,
                        style = style,
                        color = UpgradeColors.Text,
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    DirectionalLines(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 27.sp,
                        ),
                        color = UpgradeColors.Text,
                    )
                }

                is MarkdownBlock.ListItem -> {
                    val direction = detectLineDirection(block.text)
                    val layoutDirection = if (direction == LineDirection.RTL) {
                        LayoutDirection.Rtl
                    } else {
                        LayoutDirection.Ltr
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (block.indent * 16).dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            when {
                                block.checked != null -> {
                                    if (onToggleCheckbox != null && block.sourceLine >= 0) {
                                        IconButton(
                                            onClick = { onToggleCheckbox(block.sourceLine) },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            CheckboxIcon(block.checked)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 3.dp, start = 10.dp, end = 10.dp),
                                        ) {
                                            CheckboxIcon(block.checked)
                                        }
                                    }
                                }
                                block.ordered -> {
                                    Text(
                                        text = "${block.number ?: 1}.",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.sp,
                                            lineHeight = 27.sp,
                                        ),
                                        color = UpgradeColors.TextMuted,
                                        modifier = Modifier
                                            .padding(start = 8.dp, end = 8.dp),
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 11.dp, start = 12.dp, end = 12.dp)
                                            .size(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(UpgradeColors.Blue),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                DirectionalLines(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 27.sp,
                                    ),
                                    color = if (block.checked == true) UpgradeColors.TextMuted else UpgradeColors.Text,
                                    textDecoration = if (block.checked == true) TextDecoration.LineThrough else null,
                                )
                            }
                        }
                    }
                }

                is MarkdownBlock.Quote -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        block.text.split('\n').forEach { line ->
                            val direction = detectLineDirection(line)
                            val layoutDirection = if (direction == LineDirection.RTL) {
                                LayoutDirection.Rtl
                            } else {
                                LayoutDirection.Ltr
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(QuoteBarColor.copy(alpha = 0.7f)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = parseInlineMarkdown(line),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.sp,
                                            lineHeight = 27.sp,
                                            textAlign = TextAlign.Start,
                                            textDirection = lineTextDirection(line),
                                        ),
                                        color = UpgradeColors.TextMuted,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CodeBlockColor,
                        border = androidx.compose.foundation.BorderStroke(1.dp, UpgradeColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                if (!block.language.isNullOrBlank()) {
                                    Text(
                                        text = block.language,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textAlign = TextAlign.Start,
                                            textDirection = TextDirection.Ltr,
                                        ),
                                        color = UpgradeColors.TextMuted,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                ) {
                                    Text(
                                        text = block.code,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 13.sp,
                                            lineHeight = 21.sp,
                                            textAlign = TextAlign.Start,
                                            textDirection = TextDirection.Ltr,
                                        ),
                                        color = UpgradeColors.Text,
                                    )
                                }
                            }
                        }
                    }
                }

                MarkdownBlock.HorizontalRule -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .height(1.dp)
                            .background(UpgradeColors.Border),
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckboxIcon(checked: Boolean) {
    Icon(
        imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
        contentDescription = if (checked) "انجام‌شده" else "انجام‌نشده",
        tint = if (checked) UpgradeColors.Green else UpgradeColors.TextMuted,
        modifier = Modifier.size(20.dp),
    )
}

/**
 * Renders a text block line by line; every line gets its own direction so a
 * Persian line and an English line in one paragraph are laid out correctly.
 */
@Composable
private fun DirectionalLines(
    text: String,
    style: TextStyle,
    color: Color,
    textDecoration: TextDecoration? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        text.split('\n').forEach { line ->
            val lineDirection = lineTextDirection(line)
            val layoutDirection = when (lineDirection) {
                TextDirection.Ltr -> LayoutDirection.Ltr
                else -> LayoutDirection.Rtl
            }
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                Text(
                    text = parseInlineMarkdown(line),
                    style = style.copy(
                        color = color,
                        textDecoration = textDecoration,
                        textAlign = TextAlign.Start,
                        textDirection = lineDirection,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
