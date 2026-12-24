package ir.vandad.upgrade.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.vandad.upgrade.ui.theme.UpgradeColors

/** GitHub contribution colors: empty, then four green levels. */
fun activityColors(): List<Color> = listOf(
    UpgradeColors.ActivityEmpty,
    UpgradeColors.ActivityLevel1,
    UpgradeColors.ActivityLevel2,
    UpgradeColors.ActivityLevel3,
    UpgradeColors.ActivityLevel4,
)

private val CellSize: Dp = 11.dp
private val CellGap: Dp = 3.dp
private val LabelHeight: Dp = 16.dp
private val LabelGap: Dp = 4.dp

/**
 * GitHub-style activity grid: 53 week columns, 7 day rows (Saturday at top).
 * Columns go from oldest (left) to newest (right), so the latest week is on the right in RTL.
 * The grid scrolls horizontally.
 */
@Composable
fun ActivityGrid(
    grid: ActivityGrid,
    selectedEpochDay: Long?,
    onDayClick: (ActivityDay) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = activityColors()
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = UpgradeColors.TextMuted,
        fontSize = 9.sp,
    )
    val density = LocalDensity.current
    val cellPx = with(density) { CellSize.toPx() }
    val gapPx = with(density) { CellGap.toPx() }
    val strokePx = with(density) { 1.5.dp.toPx() }
    val cellBorderPx = with(density) { 0.75.dp.toPx() }
    val gridHeight: Dp = CellSize * 7 + CellGap * 6
    val gridWidth: Dp = CellSize * grid.weeks.size + CellGap * (grid.weeks.size - 1)
    val totalHeight: Dp = gridHeight + LabelGap + LabelHeight
    val scrollState = rememberScrollState()
    val corner = with(density) { CornerRadius(2.dp.toPx(), 2.dp.toPx()) }

    Box(modifier = modifier.horizontalScroll(scrollState)) {
        Canvas(
            modifier = Modifier
                .size(width = gridWidth, height = totalHeight)
                .pointerInput(grid) {
                    detectTapGestures { offset ->
                        val step = cellPx + gapPx
                        val column = (offset.x / step).toInt()
                        val row = (offset.y / step).toInt()
                        val inGrid = offset.y <= gridHeight.toPx() &&
                            offset.x <= gridWidth.toPx() &&
                            column in grid.weeks.indices &&
                            row in 0..6
                        if (inGrid) grid.dayAt(column, row)?.let(onDayClick)
                    }
                },
        ) {
            val step = cellPx + gapPx
            val gridHeightPx = gridHeight.toPx()

            grid.weeks.forEachIndexed { weekIndex, week ->
                week.days.forEachIndexed { dayIndex, day ->
                    if (day == null) return@forEachIndexed
                    val topLeft = Offset(weekIndex * step, dayIndex * step)
                    val size = Size(cellPx, cellPx)
                    drawRoundRect(
                        color = colors[day.level],
                        topLeft = topLeft,
                        size = size,
                        cornerRadius = corner,
                    )
                    // A soft border keeps every cell visible on the dark card.
                    drawRoundRect(
                        color = if (day.level == 0) {
                            UpgradeColors.ActivityEmptyBorder
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        topLeft = topLeft,
                        size = size,
                        cornerRadius = corner,
                        style = Stroke(width = cellBorderPx),
                    )
                    if (day.date.toEpochDay() == selectedEpochDay) {
                        drawRoundRect(
                            color = UpgradeColors.Blue,
                            topLeft = topLeft,
                            size = size,
                            cornerRadius = corner,
                            style = Stroke(width = strokePx),
                        )
                    }
                }
            }

            val labelTop = gridHeightPx + LabelGap.toPx()
            grid.labels.forEach { label ->
                val layout = textMeasurer.measure(label.title, style = labelStyle, maxLines = 1)
                drawText(layout, topLeft = Offset(label.weekIndex * step, labelTop))
            }
        }
    }
}

/** "کمتر [][][][][] بیشتر" guide under the grid. */
@Composable
fun ActivityLegend(modifier: Modifier = Modifier) {
    val colors = activityColors()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "کمتر",
            style = MaterialTheme.typography.labelSmall,
            color = UpgradeColors.TextMuted,
        )
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(CellSize)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
                    .border(0.75.dp, UpgradeColors.ActivityEmptyBorder, RoundedCornerShape(2.dp)),
            )
        }
        Text(
            text = "بیشتر",
            style = MaterialTheme.typography.labelSmall,
            color = UpgradeColors.TextMuted,
        )
    }
}
