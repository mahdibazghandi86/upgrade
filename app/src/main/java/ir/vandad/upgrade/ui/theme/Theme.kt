package ir.vandad.upgrade.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val UpgradeDarkColorScheme = darkColorScheme(
    primary = UpgradeColors.Blue,
    onPrimary = UpgradeColors.Background,
    primaryContainer = UpgradeColors.Blue.copy(alpha = 0.16f),
    onPrimaryContainer = UpgradeColors.Blue,
    secondary = UpgradeColors.Green,
    onSecondary = UpgradeColors.Background,
    secondaryContainer = UpgradeColors.Green.copy(alpha = 0.16f),
    onSecondaryContainer = UpgradeColors.Green,
    tertiary = UpgradeColors.Blue,
    onTertiary = UpgradeColors.Background,
    background = UpgradeColors.Background,
    onBackground = UpgradeColors.Text,
    surface = UpgradeColors.Surface,
    onSurface = UpgradeColors.Text,
    surfaceVariant = UpgradeColors.Surface,
    onSurfaceVariant = UpgradeColors.TextMuted,
    surfaceContainer = UpgradeColors.Surface,
    surfaceContainerLow = UpgradeColors.Background,
    surfaceContainerHigh = UpgradeColors.Surface,
    surfaceContainerHighest = UpgradeColors.Surface,
    outline = UpgradeColors.Border,
    outlineVariant = UpgradeColors.Border,
    error = UpgradeColors.Red,
    onError = UpgradeColors.Background,
    scrim = UpgradeColors.Background,
)

@Composable
fun UpgradeTheme(content: @Composable () -> Unit) {
    val fontFamily = rememberVazirmatnFontFamily()
    val typography = upgradeTypography(fontFamily)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = UpgradeDarkColorScheme,
            typography = typography,
            content = content,
        )
    }
}
