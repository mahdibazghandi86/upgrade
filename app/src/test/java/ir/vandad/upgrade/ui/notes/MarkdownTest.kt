package ir.vandad.upgrade.ui.notes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Parser and toolbar logic tests for the markdown note preview. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MarkdownTest {

    @Test
    fun parsesHeadingsParagraphsAndRule() {
        val blocks = parseMarkdownBlocks("# تیتر اصلی\n\nیک پاراگراف\nادامه پاراگراف\n\n---")
        assertEquals(3, blocks.size)
        val heading = blocks[0] as MarkdownBlock.Heading
        assertEquals(1, heading.level)
        assertEquals("تیتر اصلی", heading.text)
        val paragraph = blocks[1] as MarkdownBlock.Paragraph
        assertEquals("یک پاراگراف\nادامه پاراگراف", paragraph.text)
        assertEquals(MarkdownBlock.HorizontalRule, blocks[2])
    }

    @Test
    fun parsesBulletOrderedAndCheckboxLists() {
        val blocks = parseMarkdownBlocks("- مورد اول\n- [ ] کار باز\n- [x] کار انجام‌شده\n1. اول\n2. دوم")
        assertEquals(5, blocks.size)
        val bullet = blocks[0] as MarkdownBlock.ListItem
        assertEquals("مورد اول", bullet.text)
        assertEquals(false, bullet.ordered)
        assertEquals(null, bullet.checked)

        val open = blocks[1] as MarkdownBlock.ListItem
        assertEquals("کار باز", open.text)
        assertEquals(false, open.checked)

        val done = blocks[2] as MarkdownBlock.ListItem
        assertEquals("کار انجام‌شده", done.text)
        assertEquals(true, done.checked)

        val ordered = blocks[3] as MarkdownBlock.ListItem
        assertEquals(true, ordered.ordered)
        assertEquals(1, ordered.number)
        assertEquals("اول", ordered.text)
    }

    @Test
    fun parsesQuoteAndCodeBlock() {
        val blocks = parseMarkdownBlocks("> نقل قول\n\n```kotlin\nval x = 1\n```")
        assertEquals(2, blocks.size)
        assertEquals("نقل قول", (blocks[0] as MarkdownBlock.Quote).text)
        val code = blocks[1] as MarkdownBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertEquals("val x = 1", code.code)
    }

    @Test
    fun inlineBoldItalicCodeAndLinkAreStyled() {
        val text = parseInlineMarkdown("این **پررنگ** و *کج* و `کد` و [لینک](https://example.com) است")
        assertEquals("این پررنگ و کج و کد و لینک است", text.text)
        val bold = text.spanStyles.filter { it.item.fontWeight == FontWeight.Bold }
        assertEquals("پررنگ", bold.single().let { text.text.substring(it.start, it.end) })
        val italic = text.spanStyles.filter { it.item.fontStyle != null }
        assertEquals("کج", italic.single().let { text.text.substring(it.start, it.end) })
        val code = text.spanStyles.filter { it.item.fontFamily != null }
        assertEquals("کد", code.single().let { text.text.substring(it.start, it.end) })
        val link = text.spanStyles.filter { it.item.textDecoration != null }
        assertEquals("لینک", link.single().let { text.text.substring(it.start, it.end) })
        assertTrue(text.text.contains("https://example.com").not())
    }

    @Test
    fun toolbarInsertsAtCursor() {
        val empty = TextFieldValue("متن ", TextRange(5))
        val bold = applyMarkup(empty, MarkupAction.BOLD)
        assertEquals("متن **متن پررنگ**", bold.text)
        assertEquals("متن پررنگ", bold.selection.text(bold.text))

        val selected = TextFieldValue("سلام دنیا", TextRange(0, 4))
        val wrapped = applyMarkup(selected, MarkupAction.BOLD)
        assertEquals("**سلام** دنیا", wrapped.text)

        val code = applyMarkup(TextFieldValue("abc", TextRange(3)), MarkupAction.CODE)
        assertEquals("abc`کد`", code.text)
    }

    @Test
    fun toolbarAddsHeadingListCheckboxAndLinkAtLineStart() {
        val value = TextFieldValue("خط اول\nخط دوم", TextRange(9))
        val heading = applyMarkup(value, MarkupAction.HEADING)
        assertEquals("خط اول\n## خط دوم", heading.text)

        val list = applyMarkup(TextFieldValue("کار", TextRange(3)), MarkupAction.LIST)
        assertEquals("- کار", list.text)

        val checkbox = applyMarkup(TextFieldValue("کار", TextRange(2)), MarkupAction.CHECKBOX)
        assertEquals("- [ ] کار", checkbox.text)
        assertEquals(TextRange(8, 8), checkbox.selection)

        val link = applyMarkup(TextFieldValue("اب", TextRange(0, 2)), MarkupAction.LINK)
        assertEquals("[اب](آدرس)", link.text)
    }

    private fun TextRange.text(text: String): String = text.substring(min, max)
}
