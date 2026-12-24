package ir.vandad.upgrade.ui.theme

import android.content.res.AssetManager
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Loads Vazirmatn from assets/fonts. Falls back to the system font if missing. */
@Composable
fun rememberVazirmatnFontFamily(): FontFamily? {
    val assets: AssetManager = LocalContext.current.assets
    return remember(assets) {
        val available = listOf(
            "fonts/Vazirmatn-Regular.ttf",
            "fonts/Vazirmatn-Medium.ttf",
            "fonts/Vazirmatn-SemiBold.ttf",
            "fonts/Vazirmatn-Bold.ttf",
        ).all { path ->
            runCatching { assets.open(path).close() }.isSuccess
        }
        if (!available) return@remember null

        FontFamily(
            Font("fonts/Vazirmatn-Regular.ttf", assets, FontWeight.Normal),
            Font("fonts/Vazirmatn-Medium.ttf", assets, FontWeight.Medium),
            Font("fonts/Vazirmatn-SemiBold.ttf", assets, FontWeight.SemiBold),
            Font("fonts/Vazirmatn-Bold.ttf", assets, FontWeight.Bold),
        )
    }
}

fun upgradeTypography(family: FontFamily?): Typography {
    val base = Typography()
    if (family == null) return base

    fun TextStyle.withFamily() = copy(fontFamily = family)

    return Typography(
        displayLarge = base.displayLarge.withFamily(),
        displayMedium = base.displayMedium.withFamily(),
        displaySmall = base.displaySmall.withFamily(),
        headlineLarge = base.headlineLarge.withFamily(),
        headlineMedium = base.headlineMedium.withFamily(),
        headlineSmall = base.headlineSmall.withFamily(),
        titleLarge = base.titleLarge.withFamily(),
        titleMedium = base.titleMedium.withFamily(),
        titleSmall = base.titleSmall.withFamily(),
        bodyLarge = base.bodyLarge.withFamily(),
        bodyMedium = base.bodyMedium.withFamily(),
        bodySmall = base.bodySmall.withFamily(),
        labelLarge = base.labelLarge.withFamily(),
        labelMedium = base.labelMedium.withFamily(),
        labelSmall = base.labelSmall.withFamily(),
    )
}
