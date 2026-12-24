package ir.vandad.upgrade.widget

import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.assertHasText
import androidx.glance.testing.unit.hasTestTag
import androidx.glance.testing.unit.hasText
import ir.vandad.upgrade.data.model.Priority
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Checks the Glance widget content with the Glance unit test API. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpgradeWidgetGlanceTest {

    @Test
    fun showsJalaliDateAndEmptyMessage() = runGlanceAppWidgetUnitTest {
        setContext(RuntimeEnvironment.getApplication())
        provideComposable {
            UpgradeWidgetContent(
                WidgetSnapshot(dateTitle = "پنجشنبه ۳ دی ۱۴۰۵", tasks = emptyList()),
            )
        }
        onNode(hasTestTag("widget_date")).assertExists()
        onNode(hasTestTag("widget_date")).assertHasText("پنجشنبه ۳ دی ۱۴۰۵")
        onNode(hasTestTag("widget_empty")).assertExists()
        onNode(hasTestTag("widget_empty")).assertHasText("امروز تسکی نداری")
        onNode(hasTestTag("widget_add_task")).assertExists()
    }

    @Test
    fun showsTaskTitlesInsteadOfEmptyMessage() = runGlanceAppWidgetUnitTest {
        setContext(RuntimeEnvironment.getApplication())
        provideComposable {
            UpgradeWidgetContent(
                WidgetSnapshot(
                    dateTitle = "پنجشنبه ۳ دی ۱۴۰۵",
                    tasks = listOf(
                        WidgetTask(id = 1, title = "مطالعه مشتق", priority = Priority.URGENT),
                        WidgetTask(id = 2, title = "حل تمرین انتگرال", priority = Priority.MEDIUM),
                    ),
                ),
            )
        }
        onNode(hasTestTag("widget_empty")).assertDoesNotExist()
        onNode(hasTestTag("widget_date")).assertHasText("پنجشنبه ۳ دی ۱۴۰۵")
        onNode(hasText("مطالعه مشتق")).assertExists()
        onNode(hasText("حل تمرین انتگرال")).assertExists()
    }
}
