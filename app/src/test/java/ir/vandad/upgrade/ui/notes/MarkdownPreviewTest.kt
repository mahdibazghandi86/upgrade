package ir.vandad.upgrade.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the markdown preview and checks the main elements exist on screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MarkdownPreviewTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val sample = """
        # تیتر اصلی

        این **متن پررنگ** و *متن کج* و `کد` است.

        - مورد اول
        - [ ] کار باز
        - [x] کار انجام‌شده

        1. اول
        2. دوم

        > یک نقل قول

        ```
        val x = 1
        ```

        ---

        [یک لینک](https://example.com)
    """.trimIndent()

    @Test
    fun previewShowsHeadingBoldListAndCheckbox() {
        composeRule.setContent {
            UpgradeTheme {
                MarkdownPreview(markdown = sample)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("تیتر اصلی").assertIsDisplayed()
        composeRule.onNodeWithText("این متن پررنگ و متن کج و کد است.").assertIsDisplayed()
        composeRule.onNodeWithText("مورد اول").assertIsDisplayed()
        composeRule.onNodeWithText("کار باز").assertIsDisplayed()
        composeRule.onNodeWithText("کار انجام‌شده").assertIsDisplayed()
        composeRule.onNodeWithText("اول").assertIsDisplayed()
        composeRule.onNodeWithText("یک نقل قول").assertIsDisplayed()
        composeRule.onNodeWithText("val x = 1").assertIsDisplayed()
        composeRule.onNodeWithText("یک لینک").assertIsDisplayed()
    }
}
