package ir.vandad.upgrade.ui.notes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Shortcut buttons of the note editor toolbar. */
enum class MarkupAction {
    HEADING,
    BOLD,
    ITALIC,
    LIST,
    CHECKBOX,
    CODE,
    LINK,
}

/**
 * Applies a toolbar shortcut at the cursor or around the selection and
 * returns the new text with a sensible selection.
 */
fun applyMarkup(value: TextFieldValue, action: MarkupAction): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    return when (action) {
        MarkupAction.HEADING -> prefixCurrentLine(text, start, end, "## ")
        MarkupAction.LIST -> prefixCurrentLine(text, start, end, "- ")
        MarkupAction.CHECKBOX -> prefixCurrentLine(text, start, end, "- [ ] ")
        MarkupAction.BOLD -> wrapSelection(text, start, end, "**", "**", "متن پررنگ")
        MarkupAction.ITALIC -> wrapSelection(text, start, end, "*", "*", "متن")
        MarkupAction.CODE -> wrapSelection(text, start, end, "`", "`", "کد")
        MarkupAction.LINK -> insertLink(text, start, end)
    }
}

private fun prefixCurrentLine(text: String, start: Int, end: Int, prefix: String): TextFieldValue {
    val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (start == 0) 0 else it + 1 }
    val alreadyPrefixed = text.startsWith(prefix, lineStart)
    if (alreadyPrefixed) {
        return TextFieldValue(text, TextRange(start, end))
    }
    val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
    return TextFieldValue(
        text = newText,
        selection = TextRange(start + prefix.length, end + prefix.length),
    )
}

private fun wrapSelection(
    text: String,
    start: Int,
    end: Int,
    prefix: String,
    suffix: String,
    placeholder: String,
): TextFieldValue {
    val selected = text.substring(start, end)
    return if (selected.isEmpty()) {
        val inserted = prefix + placeholder + suffix
        val newText = text.substring(0, start) + inserted + text.substring(end)
        TextFieldValue(
            text = newText,
            selection = TextRange(start + prefix.length, start + prefix.length + placeholder.length),
        )
    } else {
        val newText = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
        TextFieldValue(
            text = newText,
            selection = TextRange(start + prefix.length, end + prefix.length),
        )
    }
}

private fun insertLink(text: String, start: Int, end: Int): TextFieldValue {
    val selected = text.substring(start, end)
    return if (selected.isEmpty()) {
        val inserted = "[متن](آدرس)"
        val newText = text.substring(0, start) + inserted + text.substring(end)
        TextFieldValue(
            text = newText,
            selection = TextRange(start + 1, start + 5),
        )
    } else {
        val inserted = "[$selected](آدرس)"
        val urlStart = start + selected.length + 3
        val newText = text.substring(0, start) + inserted + text.substring(end)
        TextFieldValue(
            text = newText,
            selection = TextRange(urlStart, urlStart + 5),
        )
    }
}
