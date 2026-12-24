package ir.vandad.upgrade.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.vandad.upgrade.ui.theme.UpgradeColors

/** Renders the simple markdown preview in the app's dark theme. */
@Composable
fun MarkdownPreview(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = parseMarkdownBlocks(markdown)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (blocks.isEmpty()) {
            Text(
                text = "چیزی برای نمایش نیست",
                style = MaterialTheme.typography.bodySmall,
                color = UpgradeColors.TextMuted,
            )
        }
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = parseInlineMarkdown(block.text),
                        style = style.copy(fontWeight = FontWeight.Bold),
                        color = UpgradeColors.Text,
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = UpgradeColors.Text,
                    )
                }

                is MarkdownBlock.ListItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indent * 16).dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        when {
                            block.checked != null -> {
                                Icon(
                                    imageVector = if (block.checked) {
                                        Icons.Rounded.CheckBox
                                    } else {
                                        Icons.Rounded.CheckBoxOutlineBlank
                                    },
                                    contentDescription = if (block.checked) "انجام‌شده" else "انجام‌نشده",
                                    tint = if (block.checked) UpgradeColors.Green else UpgradeColors.TextMuted,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            block.ordered -> {
                                Text(
                                    text = "${block.number ?: 1}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UpgradeColors.TextMuted,
                                    modifier = Modifier.width(22.dp),
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 9.dp)
                                        .width(6.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(UpgradeColors.Blue),
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                        }
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (block.checked == true) UpgradeColors.TextMuted else UpgradeColors.Text,
                        )
                    }
                }

                is MarkdownBlock.Quote -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(UpgradeColors.Blue),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = UpgradeColors.TextMuted,
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = UpgradeColors.Background,
                        border = androidx.compose.foundation.BorderStroke(1.dp, UpgradeColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 20.sp,
                            ),
                            color = UpgradeColors.Text,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                MarkdownBlock.HorizontalRule -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(UpgradeColors.Border),
                    )
                }
            }
        }
    }
}
