package app.noventa

import androidx.compose.foundation.layout.FlowRow
import app.noventa.res.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private enum class Range(val label: StringResource) {
    PLAN(Res.string.range_plan), QUARTER(Res.string.range_12w), YEAR(Res.string.range_year), ALL(Res.string.range_all)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(model: TrackViewModel) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    val units = model.data.unitSystem
    // Everything here is only read, so it is worked out in the units chosen.
    val data = model.data.inUnits(units)
    val today = LocalDate.now()
    var range by rememberSaveable {
        mutableStateOf(if (data.cycleOn(today) != null) Range.PLAN else Range.ALL)
    }
    var cycleId by rememberSaveable { mutableStateOf<Int?>(null) }
    var otherId by rememberSaveable { mutableStateOf<Int?>(null) }
    val cycle = data.cycles.firstOrNull { it.id == cycleId } ?: data.defaultCycle(today)
    val other = data.cycles.firstOrNull { it.id == otherId && it.id != cycle?.id }
        ?.takeIf { range == Range.PLAN }

    val periods = when (range) {
        Range.PLAN -> cycle?.let(::cyclePeriods).orEmpty()
        Range.QUARTER -> weekPeriods(today.minusWeeks(11), today)
        Range.YEAR -> monthPeriods(today.minusMonths(11), today)
        Range.ALL -> allPeriods(data, today)
    }
    val otherPeriods = other?.let(::cyclePeriods)
    val values = stats(data, periods, today)
    val compared = otherPeriods?.let { stats(data, it, today) }

    var picked by rememberSaveable(range, cycle?.id) { mutableStateOf<Int?>(null) }
    val current = periods.indexOfLast { it.from <= today }.coerceAtLeast(0)
    val count = maxOf(periods.size, otherPeriods?.size ?: 0)
    val selected = (picked ?: current).coerceIn(0, maxOf(count - 1, 0))

    val side = isLandscape()
    val planless = range == Range.PLAN && cycle == null

    @Composable
    fun Figures() {
        SectionTitle(stringResource(Res.string.sec_figures))
        Table(
            header = listOf("", stringResource(Res.string.weight), stringResource(Res.string.sessions), stringResource(Res.string.food), stringResource(Res.string.th_dry)),
            rows = values.map {
                listOf(
                    it.period.tick,
                    formatNumber(it.weight),
                    it.done?.toString() ?: "—",
                    it.ateWell?.let { n -> "$n/${it.foodDays}" } ?: "—",
                    it.dry?.let { n -> "$n/${it.alcoholDays}" } ?: "—",
                )
            },
            selected = selected,
        ) { picked = it }
    }

    val planned = values.sumOf { it.scheduled }
    val level = if (planless || planned == 0) 0f else values.sumOf { it.scheduledDone }.toFloat() / planned
    Box(Modifier.fillMaxSize()) {
    // The glow at the foot climbs with the share of the plan done.
    RisingEmbersBackdrop(level, Modifier.fillMaxSize())
    Panes(spacing = 14, first = {
        Text(stringResource(Res.string.progress_title), style = MaterialTheme.typography.headlineSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Range.entries.forEach {
                FilterChip(selected = range == it, onClick = { range = it }, label = { Text(stringResource(it.label)) })
            }
        }
        if (planless) {
            Text(stringResource(Res.string.no_blocks_range))
        } else {
            if (range == Range.PLAN && cycle != null) {
                Column {
                    val nothing = stringResource(Res.string.nothing)
                    Picker(cycle.name, data.cycles, { it.name }) { cycleId = it.id }
                    if (data.cycles.size > 1) {
                        Picker(
                            stringResource(Res.string.compare_with, other?.name ?: stringResource(Res.string.nothing)),
                            listOf<Cycle?>(null) + data.cycles.filter { it.id != cycle.id },
                            { it?.name ?: nothing },
                        ) { otherId = it?.id }
                    }
                }
            }
            Summary(data, values, today, units.weight)
            // Lying down, the table stays beside the charts it spells out.
            if (side) Figures()
        }
    }, second = {
        if (!planless) {
            @Composable
            fun chart(title: String, bars: Boolean, of: (Stat) -> Number?) {
                // Charts with nothing to show are left out.
                if ((values + compared.orEmpty()).none { of(it) != null }) return
                val series = listOfNotNull(
                    Series(cycle?.name.orEmpty(), values.map { of(it)?.toDouble() }),
                    compared?.let { list -> Series(other.name, list.map { of(it)?.toDouble() }) },
                )
                PeriodChart(title, periods, series, bars, selected) { picked = it }
            }

            SectionTitle(stringResource(Res.string.sec_body))
            chart(stringResource(Res.string.avg_weight, units.weight.symbol), bars = false) { it.weight }
            chart(stringResource(Res.string.fat_pct), bars = false) { it.fat }
            chart(stringResource(Res.string.muscle_pct), bars = false) { it.muscle }
            chart(stringResource(Res.string.water_pct), bars = false) { it.water }

            SectionTitle(stringResource(Res.string.sec_habits))
            chart(stringResource(Res.string.days_ate_well), bars = true) { it.ateWell }
            chart(stringResource(Res.string.days_no_alcohol), bars = true) { it.dry }

            SectionTitle(stringResource(Res.string.sec_training))
            chart(stringResource(Res.string.sessions_done), bars = true) { it.done }
            chart(stringResource(Res.string.total_reps), bars = true) { it.reps }
            chart(stringResource(Res.string.cardio_minutes), bars = true) { it.minutes }
            // Each activity on its own: metres rowed and kilometres cycled do not add up.
            ACTIVITIES.forEach { activity ->
                chart(
                    "${stringResource(Res.string.distance)} · ${vocab.activityName(activity)} (${units.distance(activity).symbol})",
                    bars = true,
                ) { it.distance[activity] }
            }
            ExerciseCharts(data, periods, otherPeriods, cycle?.name.orEmpty(), other?.name.orEmpty(), selected, units.weight) {
                picked = it
            }

            if (!side) Figures()
        }
    })
    }
}

private fun percent(part: Int, whole: Int) = if (whole == 0) "—" else "${part * 100 / whole} %"

@Composable
private fun Summary(data: AppData, values: List<Stat>, today: LocalDate, unit: Measured) {
    val weights = values.mapNotNull { it.weight }
    val change = if (weights.size < 2) null else weights.last() - weights.first()
    val scheduled = values.sumOf { it.scheduled }
    val scheduledDone = values.sumOf { it.scheduledDone }
    // One wide figure on top, then three pairs: every row is as wide as the one above.
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(percent(scheduledDone, scheduled), style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(Res.string.plan_done), style = MaterialTheme.typography.labelMedium)
                Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(
                        Modifier.fillMaxWidth(if (scheduled == 0) 0f else (scheduledDone.toFloat() / scheduled).coerceIn(0f, 1f)).height(6.dp)
                            .background(Brush.horizontalGradient(listOf(Red, Ember)), CircleShape),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(
                stringResource(Res.string.weight),
                if (change == null) "—" else (if (change > 0) "+" else "") + formatNumber(change) + " " + unit.symbol,
                Modifier.weight(1f),
            )
            Tile(stringResource(Res.string.sessions), "${values.sumOf { it.done ?: 0 }}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(stringResource(Res.string.eating_well), percent(values.sumOf { it.ateWell ?: 0 }, values.sumOf { it.foodDays }), Modifier.weight(1f))
            Tile(stringResource(Res.string.no_alcohol), percent(values.sumOf { it.dry ?: 0 }, values.sumOf { it.alcoholDays }), Modifier.weight(1f))
        }
        // Their labels run to one line or two: the three stand as tall as the tallest.
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(stringResource(Res.string.streak_training), stringResource(Res.string.days_short, trainingStreak(data, today)), Modifier.weight(1f).fillMaxHeight())
            Tile(stringResource(Res.string.streak_food), stringResource(Res.string.days_short, streak(data, today) { it.food }), Modifier.weight(1f).fillMaxHeight())
            Tile(stringResource(Res.string.streak_dry), stringResource(Res.string.days_short, streak(data, today) { it.alcoholFree }), Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun Tile(label: String, value: String, modifier: Modifier) {
    NCard(modifier) {
        Column(Modifier.fillMaxSize().heightIn(min = 72.dp).padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ExerciseCharts(
    data: AppData,
    periods: List<Period>,
    otherPeriods: List<Period>?,
    name: String,
    otherName: String,
    selected: Int,
    unit: Measured,
    onSelect: (Int) -> Unit,
) {
    val exercises = loggedExercises(data, periods)
    if (exercises.isEmpty()) return
    var key by rememberSaveable { mutableStateOf<String?>(null) }
    val exercise = exercises.firstOrNull { it.prefix == key } ?: exercises.first()
    val values = exerciseValues(data, periods, exercise)
    val compared = otherPeriods?.let { exerciseValues(data, it, exercise) }

    fun series(of: (ExerciseValue) -> Number?): List<Series> = listOfNotNull(
        Series(name, values.map { of(it)?.toDouble() }),
        compared?.let { list -> Series(otherName, list.map { of(it)?.toDouble() }) },
    )

    Picker(exercise.label, exercises, { it.label }) { key = it.prefix }
    PeriodChart(stringResource(if (exercise.seconds) Res.string.seconds else Res.string.exercise_reps), periods, series { it.reps }, bars = true, selected, onSelect)
    if (values.any { it.weight != null }) {
        PeriodChart(stringResource(Res.string.max_weight, unit.symbol), periods, series { it.weight }, bars = false, selected, onSelect)
        PeriodChart(stringResource(Res.string.volume, unit.symbol), periods, series { it.volume }, bars = true, selected, onSelect)
    }
}

/** The same figures as the charts, readable without them. Tap a row to select it. */
@Composable
private fun Table(header: List<String>, rows: List<List<String>>, selected: Int, onSelect: (Int) -> Unit) {
    @Composable
    fun Cells(cells: List<String>, modifier: Modifier = Modifier) {
        Row(modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            cells.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center) }
        }
    }
    Card {
        Column(Modifier.padding(horizontal = 8.dp)) {
            Cells(header)
            rows.forEachIndexed { i, cells ->
                var row = Modifier.clickable { onSelect(i) }
                if (i == selected) row = row.background(MaterialTheme.colorScheme.surfaceVariant)
                Cells(cells, row)
            }
        }
    }
}
