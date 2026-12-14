package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.domain.HourLabels
import io.github.dasomji.impulsemirror.domain.MirrorStats
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType

/**
 * A day's reaches as stacked dots per hour (iOS `DotPlot`): 9am–7pm in ink, before and after folded into
 * muted columns at the edges, at most eight dots per column.
 */
@Composable
fun DotPlot(hourly: List<Int>, modifier: Modifier = Modifier, `when`: String = "today") {
    val range = 9..19
    val maxDots = 8
    val dot = 7.dp
    val gap = 5.dp
    val before = if (hourly.size == 24) hourly.subList(0, range.first).sum() else 0
    val after = if (hourly.size == 24) hourly.subList(range.last + 1, 24).sum() else 0
    val columns = buildList {
        add(before to true)
        range.forEach { add((hourly.getOrElse(it) { 0 }) to false) }
        add(after to true)
    }
    val colors = Im.colors
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = MirrorStats.dotPlotSummary(hourly, `when`) },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(dot * maxDots + gap * (maxDots - 1)), verticalAlignment = Alignment.Bottom) {
            columns.forEach { (count, muted) ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(gap, Alignment.Bottom)
                ) {
                    repeat(minOf(count, maxDots)) {
                        Box(Modifier.size(dot).background(if (muted) colors.chartMuted else colors.chartPrimary, CircleShape))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        Row(Modifier.fillMaxWidth()) {
            Text("", Modifier.weight(1f))
            range.forEach { hour ->
                val labeled = hour == range.first || hour == range.last || hour == (range.first + range.last) / 2
                Text(
                    if (labeled) HourLabels.short(hour) else "",
                    Modifier.weight(1f),
                    style = ImType.caption,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                    softWrap = false,
                    maxLines = 1
                )
            }
            Text("", Modifier.weight(1f))
        }
    }
}

/** Daily bars, this week in ink and the week before muted (the mirror's 14-day chart). */
@Composable
fun DailyBars(values: List<Int>, highlightFrom: Int, modifier: Modifier = Modifier) {
    val colors = Im.colors
    Canvas(modifier.fillMaxWidth().height(120.dp)) {
        if (values.isEmpty()) return@Canvas
        val max = maxOf(values.maxOrNull() ?: 0, 1)
        val slot = size.width / values.size
        val barWidth = slot * 0.62f
        drawLine(colors.divider, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        values.forEachIndexed { i, v ->
            if (v == 0) return@forEachIndexed
            val h = (v.toFloat() / max) * (size.height - 4.dp.toPx())
            drawRoundRect(
                color = if (i >= highlightFrom) colors.chartPrimary else colors.chartMuted,
                topLeft = Offset(i * slot + (slot - barWidth) / 2, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }
    }
}

/** A smooth line over 24 hourly buckets (the mirror's "when you reach" chart). */
@Composable
fun HourLine(hourly: List<Int>, modifier: Modifier = Modifier) {
    val colors = Im.colors
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val max = maxOf(hourly.maxOrNull() ?: 0, 1)
            val stepX = size.width / 23f
            val pts = hourly.mapIndexed { i, v ->
                Offset(
                    i * stepX,
                    size.height - (v.toFloat() / max) * (size.height - 6.dp.toPx()) - 3.dp.toPx()
                )
            }
            listOf(0, 6, 12, 18).forEach { h ->
                drawLine(colors.divider, Offset(h * stepX, 0f), Offset(h * stepX, size.height), strokeWidth = 1.dp.toPx())
            }
            if (pts.size < 2) return@Canvas
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) {
                    val p0 = pts[i - 1]
                    val p1 = pts[i]
                    val mid = (p0.x + p1.x) / 2
                    cubicTo(mid, p0.y, mid, p1.y, p1.x, p1.y)
                }
            }
            drawPath(path, colors.chartPrimary, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(0, 6, 12, 18).forEach { h ->
                Text(HourLabels.short(h), Modifier.weight(1f), style = ImType.caption, color = colors.textTertiary)
            }
        }
    }
}
