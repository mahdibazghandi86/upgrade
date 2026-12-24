package ir.vandad.upgrade.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Layout tests for the note editor and preview in the right-to-left app.
 * Every line must use its own layout direction and start alignment, so a short
 * English line sits at the left edge of the full-width field, not in the middle
 * or at the right edge.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1000dp-xxhdpi")
class NoteDirectionLayoutTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val sample = "سلام دنیا\nHello world\n\n```kotlin\nfun f(x: Int) = x * x\n```"

    private fun layouts(): List<Pair<String, TextLayoutResult>> {
        rule.waitForIdle()
        return rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult))
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val text = node.config.getOrNull(SemanticsProperties.EditableText)?.text
                    ?: node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
                val results = mutableListOf<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
                val layout = results.firstOrNull()
                if (text != null && layout != null) text to layout else null
            }
    }

    private fun layoutOf(text: String): TextLayoutResult =
        layouts().firstOrNull { it.first == text }?.second
            ?: error("No text layout for <$text> in ${layouts().map { it.first }}")

    @Test
    fun editorLinesUseOwnDirectionAndStartAlignment() {
        rule.setContent {
            UpgradeTheme {
                ObsidianEditor(
                    value = TextFieldValue(sample, TextRange(sample.length)),
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }

        val persian = layoutOf("سلام دنیا")
        assertEquals(LayoutDirection.Rtl, persian.layoutInput.layoutDirection)
        assertEquals(TextDirection.Rtl, persian.layoutInput.style.textDirection)
        assertEquals(TextAlign.Start, persian.layoutInput.style.textAlign)
        assertTrue("Persian line must start at the right", persian.getLineLeft(0) > 0f)
        val persianEnd = persian.getCursorRect(persian.getLineEnd(0))
        assertEquals(persian.getLineLeft(0), persianEnd.left, 1f)

        val english = layoutOf("Hello world")
        assertEquals(LayoutDirection.Ltr, english.layoutInput.layoutDirection)
        assertEquals(TextDirection.Ltr, english.layoutInput.style.textDirection)
        assertEquals(TextAlign.Start, english.layoutInput.style.textAlign)
        assertEquals("English line must start at the left edge", 0f, english.getLineLeft(0), 0.5f)
        val englishEnd = english.getCursorRect(english.getLineEnd(0))
        assertEquals(english.getLineRight(0), englishEnd.left, 1f)
        assertTrue("English cursor at end must be at the right of the text", englishEnd.left > 100f)

        val code = layoutOf("fun f(x: Int) = x * x")
        assertEquals(LayoutDirection.Ltr, code.layoutInput.layoutDirection)
        assertEquals(TextDirection.Ltr, code.layoutInput.style.textDirection)
        assertEquals(0f, code.getLineLeft(0), 0.5f)

        val fence = layoutOf("```kotlin")
        assertEquals(LayoutDirection.Ltr, fence.layoutInput.layoutDirection)
        assertEquals(0f, fence.getLineLeft(0), 0.5f)

        // Every line field must use the same direction for layout and text.
        layouts().forEach { (_, layout) ->
            val expected = when (layout.layoutInput.style.textDirection) {
                TextDirection.Ltr -> LayoutDirection.Ltr
                else -> LayoutDirection.Rtl
            }
            assertEquals(expected, layout.layoutInput.layoutDirection)
        }
    }

    @Test
    fun typingEnglishInNewLineStartsFromLeftAndKeepsCursorAtEnd() {
        var state by mutableStateOf(TextFieldValue("سلام دنیا\n", TextRange(10)))
        rule.setContent {
            UpgradeTheme {
                ObsidianEditor(
                    value = state,
                    onValueChange = { state = it },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }
        rule.waitForIdle()

        val fields = rule.onAllNodes(hasSetTextAction())
        fields[1].performClick()
        rule.waitForIdle()
        fields[1].performTextInput("Hello")
        rule.waitForIdle()

        assertEquals("سلام دنیا\nHello", state.text)
        assertEquals(TextRange(state.text.length), state.selection)

        val english = layoutOf("Hello")
        assertEquals(LayoutDirection.Ltr, english.layoutInput.layoutDirection)
        assertEquals(TextDirection.Ltr, english.layoutInput.style.textDirection)
        assertEquals(TextAlign.Start, english.layoutInput.style.textAlign)
        assertEquals(0f, english.getLineLeft(0), 0.5f)
        val cursor = english.getCursorRect(english.getLineEnd(0))
        assertEquals(english.getLineRight(0), cursor.left, 1f)
        assertTrue(cursor.left > 50f)
    }

    @Test
    fun mixedLineKeepsFirstStrongLetterDirection() {
        val text = "Hello سلام\nKotlin و Compose\nامروز Kotlin"
        rule.setContent {
            UpgradeTheme {
                ObsidianEditor(
                    value = TextFieldValue(text, TextRange(text.length)),
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }

        val englishFirst = layoutOf("Hello سلام")
        assertEquals(LayoutDirection.Ltr, englishFirst.layoutInput.layoutDirection)
        assertEquals(TextDirection.Ltr, englishFirst.layoutInput.style.textDirection)
        assertEquals(0f, englishFirst.getLineLeft(0), 0.5f)

        val arabicFirst = layoutOf("امروز Kotlin")
        assertEquals(LayoutDirection.Rtl, arabicFirst.layoutInput.layoutDirection)
        assertEquals(TextDirection.Rtl, arabicFirst.layoutInput.style.textDirection)
        assertTrue(arabicFirst.getLineLeft(0) > 0f)
    }

    @Test
    fun previewLinesUseOwnDirectionAndStartAlignment() {
        rule.setContent {
            UpgradeTheme {
                MarkdownPreview(
                    markdown = sample,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }

        val persian = layoutOf("سلام دنیا")
        assertEquals(LayoutDirection.Rtl, persian.layoutInput.layoutDirection)
        assertEquals(TextDirection.Rtl, persian.layoutInput.style.textDirection)
        assertEquals(TextAlign.Start, persian.layoutInput.style.textAlign)
        assertTrue("Persian line must start at the right", persian.getLineLeft(0) > 0f)

        val english = layoutOf("Hello world")
        assertEquals(LayoutDirection.Ltr, english.layoutInput.layoutDirection)
        assertEquals(TextDirection.Ltr, english.layoutInput.style.textDirection)
        assertEquals(TextAlign.Start, english.layoutInput.style.textAlign)
        assertEquals("English line must start at the left edge", 0f, english.getLineLeft(0), 0.5f)

        val code = layoutOf("fun f(x: Int) = x * x")
        assertEquals(LayoutDirection.Ltr, code.layoutInput.layoutDirection)
        assertEquals(TextDirection.Ltr, code.layoutInput.style.textDirection)
        assertEquals(0f, code.getLineLeft(0), 0.5f)

        val language = layoutOf("kotlin")
        assertEquals(LayoutDirection.Ltr, language.layoutInput.layoutDirection)
        assertEquals(0f, language.getLineLeft(0), 0.5f)
    }
}
