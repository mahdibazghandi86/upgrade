package ir.vandad.upgrade.ui.notes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** Block elements of the simple Obsidian-like markdown preview. */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class ListItem(
        val text: String,
        val ordered: Boolean,
        val number: Int?,
        val indent: Int,
        /** null when the item is not a checkbox; true/false for a checkbox item. */
        val checked: Boolean?,
        /** Zero-based line number of the item in the markdown source, for checkbox toggling. */
        val sourceLine: Int = -1,
    ) : MarkdownBlock

    data class Quote(val text: String) : MarkdownBlock
    data class CodeBlock(val code: String, val language: String?) : MarkdownBlock
    data object HorizontalRule : MarkdownBlock
}

private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.*)$")
private val HR_REGEX = Regex("^\\s*([-*_])(\\s*\\1){2,}\\s*$")
private val LIST_REGEX = Regex("^(\\s*)([-*+]|\\d+[.)])\\s+(.*)$")
private val CHECKBOX_REGEX = Regex("^\\[([ xX])]\\s+(.*)$")

/** Splits markdown text into headings, paragraphs, lists, quotes, code blocks and rules. */
fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val lines = markdown.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0

    fun isBlockStart(line: String): Boolean {
        val trimmed = line.trimStart()
        return trimmed.startsWith("```") ||
            HEADING_REGEX.matches(line) ||
            HR_REGEX.matches(line) ||
            trimmed.startsWith(">") ||
            LIST_REGEX.matches(line)
    }

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trimStart()

        if (trimmed.isBlank()) {
            i++
            continue
        }

        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim().takeIf { it.isNotEmpty() }
            val code = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                code.add(lines[i])
                i++
            }
            if (i < lines.size) i++ // closing fence
            blocks.add(MarkdownBlock.CodeBlock(code.joinToString("\n"), language))
            continue
        }

        val heading = HEADING_REGEX.matchEntire(line)
        if (heading != null) {
            blocks.add(MarkdownBlock.Heading(heading.groupValues[1].length, heading.groupValues[2].trim()))
            i++
            continue
        }

        if (HR_REGEX.matches(line)) {
            blocks.add(MarkdownBlock.HorizontalRule)
            i++
            continue
        }

        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trimStart().startsWith(">")) {
                quoteLines.add(lines[i].trimStart().removePrefix(">").trimStart())
                i++
            }
            blocks.add(MarkdownBlock.Quote(quoteLines.joinToString("\n")))
            continue
        }

        val list = LIST_REGEX.matchEntire(line)
        if (list != null) {
            val indentSpaces = list.groupValues[1].replace("\t", "  ").length
            val marker = list.groupValues[2]
            var content = list.groupValues[3]
            val ordered = marker.first().isDigit()
            val number = if (ordered) marker.dropLast(1).toIntOrNull() else null
            var checked: Boolean? = null
            val checkbox = CHECKBOX_REGEX.matchEntire(content)
            if (!ordered && checkbox != null) {
                checked = checkbox.groupValues[1] != " "
                content = checkbox.groupValues[2]
            }
            blocks.add(
                MarkdownBlock.ListItem(
                    text = content,
                    ordered = ordered,
                    number = number,
                    indent = indentSpaces / 2,
                    checked = checked,
                    sourceLine = i,
                ),
            )
            i++
            continue
        }

        val paragraphLines = mutableListOf<String>()
        while (i < lines.size && lines[i].trim().isNotEmpty() && (paragraphLines.isEmpty() || !isBlockStart(lines[i]))) {
            paragraphLines.add(lines[i].trimEnd())
            i++
        }
        blocks.add(MarkdownBlock.Paragraph(paragraphLines.joinToString("\n")))
    }
    return blocks
}

/**
 * Toggles the checkbox of one source line ("- [ ] " <-> "- [x] ").
 * Returns the new markdown text, or null when the line is not a checkbox line.
 */
fun toggleCheckboxLine(markdown: String, lineIndex: Int): String? {
    val lines = markdown.replace("\r\n", "\n").split("\n").toMutableList()
    val line = lines.getOrNull(lineIndex) ?: return null
    val match = CHECKBOX_LINE_REGEX.matchEntire(line) ?: return null
    val next = if (match.groupValues[2] == " ") "x" else " "
    lines[lineIndex] = match.groupValues[1] + next + match.groupValues[3]
    return lines.joinToString("\n")
}

private val CHECKBOX_LINE_REGEX = Regex("^(\\s*[-*+]\\s+\\[)([ xX])(].*)$")

private val INLINE_REGEX = Regex(
    "`([^`]+)`" +
        "|\\*\\*([^*]+)\\*\\*" +
        "|__([^_]+)__" +
        "|\\*([^*]+)\\*" +
        "|_([^_]+)_" +
        "|\\[([^\\]]+)]\\(([^)]+)\\)",
)

private val CodeBackground = Color(0xFF2D333B)
private val LinkColor = Color(0xFF58A6FF)

/**
 * Inline markdown: bold, italic, inline code and links.
 * The link URL is hidden in the preview; only the label is shown.
 */
fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    for (match in INLINE_REGEX.findAll(text)) {
        if (match.range.first > index) append(text.substring(index, match.range.first))
        val groups = match.groups
        when {
            groups[1] != null -> withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, background = CodeBackground),
            ) {
                append(groups[1]!!.value)
            }
            groups[2] != null || groups[3] != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append((groups[2] ?: groups[3])!!.value)
            }
            groups[4] != null || groups[5] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append((groups[4] ?: groups[5])!!.value)
            }
            groups[6] != null -> withStyle(
                SpanStyle(color = LinkColor, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
            ) {
                append(groups[6]!!.value)
            }
        }
        index = match.range.last + 1
    }
    if (index < text.length) append(text.substring(index))
}
