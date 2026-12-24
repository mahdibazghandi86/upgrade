package ir.vandad.upgrade.ui.notes

import androidx.compose.ui.text.style.TextDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Direction detection and checkbox toggling for mixed Persian/English note text. */
class TextDirectionTest {

    @Test
    fun persianLineIsRightToLeft() {
        assertEquals(LineDirection.RTL, detectLineDirection("امروز مشتق را مرور کردم."))
        assertEquals(TextDirection.Rtl, lineTextDirection("سلام دنیا"))
        assertTrue(hasPersianLetters("سلام"))
    }

    @Test
    fun englishLineIsLeftToRight() {
        assertEquals(LineDirection.LTR, detectLineDirection("Review chapter one"))
        assertEquals(TextDirection.Ltr, lineTextDirection("fun main() = println(1)"))
        assertFalse(hasPersianLetters("Kotlin Compose 123"))
    }

    @Test
    fun firstStrongLetterDecidesTheDirectionOfMixedLines() {
        assertEquals(LineDirection.RTL, detectLineDirection("امروز Kotlin کار کردم"))
        assertEquals(LineDirection.LTR, detectLineDirection("Kotlin و Compose"))
        assertEquals(TextDirection.Rtl, lineTextDirection("سلام Hello"))
        assertEquals(TextDirection.Ltr, lineTextDirection("Hello سلام"))
    }

    @Test
    fun neutralLinesUseTheFallbackDirection() {
        assertEquals(LineDirection.RTL, detectLineDirection("123 456"))
        assertEquals(LineDirection.LTR, detectLineDirection("123 456", fallback = LineDirection.LTR))
        assertEquals(TextDirection.Rtl, lineTextDirection("---"))
        assertEquals(TextDirection.Ltr, lineTextDirection("---", fallback = LineDirection.LTR))
    }

    @Test
    fun eachLineOfABlockGetsItsOwnDirection() {
        val lines = blockLineDirections("امروز مشتق\nReview chapter one\nسلام Kotlin")
        assertEquals(3, lines.size)
        assertEquals(LineDirection.RTL, lines[0].second)
        assertEquals(LineDirection.LTR, lines[1].second)
        assertEquals("Review chapter one", lines[1].first)
        assertEquals(LineDirection.RTL, lines[2].second)
    }

    @Test
    fun checkboxLineTogglesBothWaysAndIgnoresOtherLines() {
        val markdown = "- [ ] حل تمرین\n- [x] مرور"
        val checked = toggleCheckboxLine(markdown, 0)
        assertEquals("- [x] حل تمرین\n- [x] مرور", checked)
        val unchecked = toggleCheckboxLine(checked!!, 1)
        assertEquals("- [x] حل تمرین\n- [ ] مرور", unchecked)
        assertNull(toggleCheckboxLine(markdown, 5))
        assertNull(toggleCheckboxLine("متن ساده", 0))
    }

    @Test
    fun editorLineParserSplitsMarkersFromContent() {
        val heading = parseEditorLine("## تیتر اصلی", inCode = false)
        assertEquals(EditorLineKind.HEADING, heading.kind)
        assertEquals("## ", heading.prefix)
        assertEquals("تیتر اصلی", heading.content)
        assertEquals(2, heading.headingLevel)

        val checkbox = parseEditorLine("- [x] کار انجام‌شده", inCode = false)
        assertEquals(EditorLineKind.CHECKBOX, checkbox.kind)
        assertTrue(checkbox.checked)
        assertEquals("کار انجام‌شده", checkbox.content)

        val bullet = parseEditorLine("- مورد اول", inCode = false)
        assertEquals(EditorLineKind.BULLET, bullet.kind)
        assertEquals("مورد اول", bullet.content)

        val ordered = parseEditorLine("2. دوم", inCode = false)
        assertEquals(EditorLineKind.ORDERED, ordered.kind)
        assertEquals("2.", ordered.marker)
        assertEquals("دوم", ordered.content)

        val quote = parseEditorLine("> نقل قول", inCode = false)
        assertEquals(EditorLineKind.QUOTE, quote.kind)
        assertEquals("نقل قول", quote.content)

        val code = parseEditorLine("val x = 1", inCode = true)
        assertEquals(EditorLineKind.CODE, code.kind)
        assertEquals("val x = 1", code.content)

        val plain = parseEditorLine("متن ساده", inCode = false)
        assertEquals(EditorLineKind.TEXT, plain.kind)
        assertEquals("متن ساده", plain.content)
    }

    @Test
    fun codeFenceFlagsMarkOnlyInnerLinesAsCode() {
        val lines = listOf("متن", "```kotlin", "val x = 1", "```", "پایان")
        assertEquals(listOf(false, false, true, false, false), codeLineFlags(lines))
    }
}
