package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoMusicDetail
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@Composable
internal fun MusicTrend(detail: VideoMusicDetail, accent: Color) {
    val points = remember(detail.heatTrend) { detail.heatTrend.sortedBy { it.date } }
    if (points.isEmpty()) return
    val first = points.first().date
    val last = points.last().date
    val days = ((last - first) / 86400 + 1).coerceAtLeast(1)
    val minimum = points.minOf { it.heat }.toDouble()
    val maximum = points.maxOf { it.heat }.toDouble()
    val padding = if (maximum == minimum) maxOf(1.0, maximum * .05) else 0.0
    val lower = minimum - padding
    val upper = maximum + padding
    val ink = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground
    val labelStyle = TextStyle(fontSize = 11.sp, color = ink.copy(alpha = .64f))
    val grid = ink.copy(alpha = .12f)
    val measurer = rememberTextMeasurer()
    val dates = remember(points) {
        val format = SimpleDateFormat("MM-dd", Locale.getDefault())
        points.map { format.format(Date(it.date * 1000)) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("近${days}日热度趋势", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Canvas(Modifier.fillMaxWidth().height(164.dp).semantics {
            contentDescription = "近${days}日热度趋势，${dates.first()}至${dates.last()}，最低${minimum.roundToLong()}，最高${maximum.roundToLong()}"
        }) {
            val labels = (0..3).map { i ->
                val value = upper - (upper - lower) * i / 3
                val label = if (value >= 10000) String.format(Locale.getDefault(), "%.1f万", value / 10000) else value.roundToLong().toString()
                measurer.measure(label, labelStyle)
            }
            val labelGap = 16.dp.toPx()
            val left = labels.maxOf { it.size.width }.toFloat() + labelGap
            val top = labels.maxOf { it.size.height }.toFloat() / 2
            val bottom = size.height - labels.maxOf { it.size.height } - labelGap
            val width = (size.width - left - 4.dp.toPx()).coerceAtLeast(1f)
            val height = (bottom - top).coerceAtLeast(1f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
            (0..3).forEach { i ->
                val y = top + height * i / 3
                drawText(labels[i], topLeft = Offset(left - labels[i].size.width - labelGap, y - labels[i].size.height / 2))
                drawLine(grid, Offset(left, y), Offset(left + width, y), pathEffect = dash)
            }
            val count = minOf(4, points.size)
            (0 until count).forEach { i ->
                val index = if (count == 1) 0 else i * (points.size - 1) / (count - 1)
                val x = left + if (last == first) 0f else width * ((points[index].date - first).toDouble() / (last - first)).toFloat()
                drawLine(grid, Offset(x, top), Offset(x, bottom), pathEffect = dash)
                val text = measurer.measure(dates[index], labelStyle)
                drawText(text, topLeft = Offset((x - text.size.width / 2).coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f)), bottom + labelGap))
            }
            val line = Path()
            points.forEachIndexed { index, point ->
                val x = left + if (last == first) 0f else width * ((point.date - first).toDouble() / (last - first)).toFloat()
                val y = bottom - ((point.heat - lower) / (upper - lower)).toFloat() * height
                if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
            }
            val area = Path().apply { addPath(line); lineTo(left + if (last == first) 0f else width, bottom); lineTo(left, bottom); close() }
            drawPath(area, Brush.verticalGradient(listOf(accent.copy(alpha = .3f), accent.copy(alpha = .02f)), top, bottom))
            drawPath(line, accent, style = Stroke(2.dp.toPx()))
            if (points.size == 1) drawCircle(accent, 3.dp.toPx(), Offset(left, bottom - ((points.first().heat - lower) / (upper - lower)).toFloat() * height))
        }
    }
}
