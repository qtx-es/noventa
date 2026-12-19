package app.noventa

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max

data class Series(val name: String, val values: List<Double?>)

/** Orange and blue, validated for colour blindness on light and dark cards. */
@Composable
private fun seriesColors(): List<Color> =
    if (LocalDark.current) listOf(Color(0xFFE76624), Color(0xFF338CED))
    else listOf(Color(0xFFEB6834), Color(0xFF2A78D6))

fun formatNumber(value: Double?): String =
    if (value == null) "—" else NumberFormat.getInstance(textLocale).apply { maximumFractionDigits = 1 }.format(value)

/**
 * Values per period on a single axis: bars from zero for amounts, a line for levels such as weight.
 * Tapping selects a period, whose values are written above the plot.
 */
@Composable
fun PeriodChart(
    title: String,
    periods: List<Period>,
    series: List<Series>,
    bars: Boolean,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = seriesColors()
    val count = series.maxOf { it.values.size }
    val context = LocalContext.current

    ChartCard(title) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val name = periods.getOrNull(selected)?.let(context::periodTitle) ?: stringResource(R.string.week_n, selected + 1)
            Text("$name:", style = MaterialTheme.typography.bodyMedium)
            series.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (series.size > 1) Box(Modifier.size(10.dp).background(colors[i], CircleShape))
                    val prefix = if (series.size > 1) "${s.name}: " else ""
                    Text(prefix + formatNumber(s.values.getOrNull(selected)), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        val every = (count + 7) / 8
        val ticks = (0 until count step every).map { (it + 0.5f) / count to (periods.getOrNull(it)?.tick ?: "${it + 1}") }
        Plot(
            values = series.flatMap { it.values }.filterNotNull(),
            fromZero = bars,
            ticks = ticks,
            onTap = { onSelect((it * count).toInt().coerceIn(0, count - 1)) },
        ) { left, width, bottom, y, surface, highlight ->
            val slot = width / count
            fun x(i: Int) = left + slot * (i + 0.5f)
            drawRect(highlight, Offset(left + slot * selected, 0f), Size(slot, bottom))
            series.forEachIndexed { i, s ->
                if (bars) {
                    val gap = 2.dp.toPx()
                    val bar = ((slot * 0.7f - gap * (series.size - 1)) / series.size)
                        .coerceIn(1f, 20.dp.toPx())
                    val group = bar * series.size + gap * (series.size - 1)
                    s.values.forEachIndexed { at, value ->
                        if (value != null && value > 0) {
                            val start = x(at) - group / 2 + i * (bar + gap)
                            // Rounded at the data end only.
                            val corner = CornerRadius(4.dp.toPx().coerceAtMost(bar / 2))
                            val shape = RoundRect(Rect(start, y(value), start + bar, bottom), corner, corner)
                            drawPath(Path().apply { addRoundRect(shape) }, colors[i])
                        }
                    }
                } else {
                    line(s.values.mapIndexedNotNull { at, v -> v?.let { Offset(x(at), y(it)) } }, colors[i], surface)
                }
            }
        }
    }
}

/** One measurement over time, with the distance between points proportional to the days. */
@Composable
fun DateChart(
    title: String,
    points: List<Pair<LocalDate, Double>>,
    unit: String,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    val color = seriesColors().first()
    ChartCard(title) {
        if (points.isEmpty()) {
            Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@ChartCard
        }
        val shown = points.firstOrNull { it.first == selected } ?: points.last()
        Text(
            "${shown.first.show("yyMMMd")}: ${formatNumber(shown.second)} $unit",
            style = MaterialTheme.typography.bodyMedium,
        )
        val first = points.first().first
        val span = ChronoUnit.DAYS.between(first, points.last().first)
        fun at(date: LocalDate) =
            if (span == 0L) 0.5f else 0.03f + 0.94f * ChronoUnit.DAYS.between(first, date) / span
        val ticks = if (span == 0L) listOf(0.5f to first.show("yyMMMd")) else listOf(
            0.1f to first.show("yyMMMd"),
            0.9f to points.last().first.show("yyMMMd"),
        )
        Plot(
            values = points.map { it.second },
            fromZero = false,
            ticks = ticks,
            onTap = { tap -> onSelect(points.minBy { abs(at(it.first) - tap) }.first) },
        ) { left, width, bottom, y, surface, _ ->
            val x = left + width * at(shown.first)
            drawLine(color.copy(alpha = 0.4f), Offset(x, 0f), Offset(x, bottom), 1.dp.toPx())
            line(points.map { Offset(left + width * at(it.first), y(it.second)) }, color, surface)
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    NCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

private fun DrawScope.line(points: List<Offset>, color: Color, surface: Color) {
    points.zipWithNext().forEach { (a, b) -> drawLine(color, a, b, 2.dp.toPx(), StrokeCap.Round) }
    points.forEach {
        drawCircle(surface, 6.dp.toPx(), it)
        drawCircle(color, 4.dp.toPx(), it)
    }
}

/**
 * Grid, axis labels and tap handling. Positions in [ticks] and [onTap] are
 * fractions of the plot width.
 */
@Composable
private fun Plot(
    values: List<Double>,
    fromZero: Boolean,
    ticks: List<Pair<Float, String>>,
    onTap: (Float) -> Unit,
    draw: DrawScope.(
        left: Float, width: Float, bottom: Float, y: (Double) -> Float, surface: Color, highlight: Color,
    ) -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelSmall.copy(color = muted)
    val tap by rememberUpdatedState(onTap)

    if (values.isEmpty()) {
        Text(stringResource(R.string.no_data), color = muted)
        return
    }
    var low = if (fromZero) 0.0 else values.min()
    var high = values.max()
    if (!fromZero) {
        val margin = max((high - low) * 0.15, 0.5)
        low -= margin
        high += margin
    }
    if (high <= low) high = low + 1

    val gutter = 44.dp
    Canvas(
        Modifier.fillMaxWidth().height(170.dp).pointerInput(Unit) {
            detectTapGestures {
                val left = gutter.toPx()
                tap(((it.x - left) / (size.width - left)).coerceIn(0f, 1f))
            }
        },
    ) {
        val left = gutter.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 18.dp.toPx()
        val width = size.width - left
        val y: (Double) -> Float = { bottom - ((it - low) / (high - low)).toFloat() * (bottom - top) }

        listOf(low, (low + high) / 2, high).forEach { value ->
            drawLine(grid, Offset(left, y(value)), Offset(size.width, y(value)), 1.dp.toPx())
            val text = measurer.measure(formatNumber(value), label)
            drawText(text, topLeft = Offset(0f, y(value) - text.size.height / 2))
        }
        ticks.forEach { (at, name) ->
            val text = measurer.measure(name, label)
            val x = (left + width * at - text.size.width / 2).coerceIn(0f, size.width - text.size.width)
            drawText(text, topLeft = Offset(x, bottom + 4.dp.toPx()))
        }
        draw(left, width, bottom, y, surface, muted.copy(alpha = 0.10f))
    }
}
