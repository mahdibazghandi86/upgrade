package ir.vandad.upgrade.ui.theme

import androidx.compose.ui.graphics.Color

/** GitHub-style dark palette. */
object UpgradeColors {
    val Background = Color(0xFF0D1117)
    val Surface = Color(0xFF161B22)
    val Border = Color(0xFF30363D)
    val Text = Color(0xFFE6EDF3)
    val TextMuted = Color(0xFF8B949E)
    val Blue = Color(0xFF58A6FF)
    val Green = Color(0xFF3FB950)
    val Red = Color(0xFFF85149)

    // GitHub-style activity grid levels. Empty cells are lighter than the
    // page background and have a border so all 365 cells stay visible.
    val ActivityEmpty = Color(0xFF21262D)
    val ActivityEmptyBorder = Color(0xFF30363D)
    val ActivityLevel1 = Color(0xFF0E4429)
    val ActivityLevel2 = Color(0xFF006D32)
    val ActivityLevel3 = Color(0xFF26A641)
    val ActivityLevel4 = Color(0xFF39D353)
}
