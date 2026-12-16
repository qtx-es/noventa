package app.noventa

import java.time.format.TextStyle
import java.time.DayOfWeek
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    model: TrackViewModel,
    onOpen: (LocalDate) -> Unit,
    onNewCycle: () -> Unit,
    onServer: () -> Unit,
) {
    val data = model.data
    val today = LocalDate.now()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(monthText)
    var reminders by rememberSaveable { mutableStateOf(false) }
    if (reminders) ReminderDialog { reminders = false }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("NOVENTA", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            IconButton(onClick = { reminders = true }) {
                Icon(painterResource(R.drawable.ic_bell), stringResource(R.string.reminders))
            }
            IconButton(onClick = onServer) { Icon(painterResource(R.drawable.ic_cloud), stringResource(R.string.server)) }
            UnitsMenu(data.unitSystem) { units -> model.update { it.copy(units = units.name) } }
            ThemeMenu(data.themeMode) { mode -> model.update { it.copy(theme = mode.name) } }
        }
        TodayBanner(data, today, { onOpen(today) }, onNewCycle)
        HabitsCard(model, today)

        Card {
            Column(Modifier.padding(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { monthText = month.minusMonths(1).toString() }) { Text("‹", fontSize = 30.sp) }
                    Text(
                        month.atDay(1).show("yLLLL").uppercase(textLocale),
                        Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(onClick = { monthText = month.plusMonths(1).toString() }) { Text("›", fontSize = 30.sp) }
                }
                Row(Modifier.fillMaxWidth()) {
                    DayOfWeek.entries.forEach {
                        Text(
                            it.getDisplayName(TextStyle.NARROW_STANDALONE, textLocale),
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                val blanks = month.atDay(1).dayOfWeek.value - 1
                val cells = List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        (week + List(7 - week.size) { null }).forEach { date ->
                            Box(Modifier.weight(1f).padding(2.dp)) {
                                if (date != null) DayCell(data, date, date == today) { onOpen(date) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayBanner(data: AppData, today: LocalDate, onOpen: () -> Unit, onNewCycle: () -> Unit) {
    val cycle = data.cycleOn(today)
    val ids = data.workoutsOn(today)
    val color = mainWorkout(ids)?.let(::workoutColor) ?: MaterialTheme.colorScheme.primary

    val context = LocalContext.current

    Hero(color) {
        if (cycle != null) {
            val day = cycle.dayIndex(today)!!
            Text(stringResource(R.string.block_week, cycle.name, day / 7 + 1, cycle.weeks), style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(
                progress = { (day + 1f) / cycle.program.days.size },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(6.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
                drawStopIndicator = {},
            )
        }
        Text(
            when {
                ids.isNotEmpty() -> ids.joinToString(" + ") { context.workoutName(it) }
                cycle != null -> stringResource(R.string.rest_today)
                data.cycles.isEmpty() -> stringResource(R.string.first_block)
                else -> stringResource(R.string.nothing_today)
            },
            style = MaterialTheme.typography.headlineMedium,
        )
        Button(
            onClick = if (data.cycles.isEmpty()) onNewCycle else onOpen,
            modifier = Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF17181C)),
        ) {
            Text(
                when {
                    data.cycles.isEmpty() -> stringResource(R.string.create_block)
                    ids.isEmpty() -> stringResource(R.string.see_today)
                    else -> stringResource(R.string.lets_go)
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Kilograms or pounds, and the distances that go with each. */
@Composable
private fun UnitsMenu(current: Units, onPick: (Units) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) {
            Text(current.weight.symbol, style = MaterialTheme.typography.titleMedium)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Units.entries.forEach { units ->
                val names = listOf(units.weight, units.long, units.short).joinToString(" · ") { it.symbol }
                DropdownMenuItem(
                    text = { Text((if (units == current) "✓  " else "     ") + names) },
                    onClick = {
                        open = false
                        onPick(units)
                    },
                )
            }
        }
    }
}

@Composable
private fun ThemeMenu(current: ThemeMode, onPick: (ThemeMode) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(painterResource(R.drawable.ic_theme), stringResource(R.string.theme)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text((if (mode == current) "✓  " else "     ") + stringResource(mode.label)) },
                    onClick = {
                        open = false
                        onPick(mode)
                    },
                )
            }
        }
    }
}

/** Solid when everything is done, outlined when partly done, tinted while pending. */
@Composable
private fun DayCell(data: AppData, date: LocalDate, isToday: Boolean, onClick: () -> Unit) {
    val ids = data.workoutsOn(date)
    val day = data.day(date)
    val done = day.done
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val color = mainWorkout(ids)?.let(::workoutColor) ?: Color.Transparent
    val complete = ids.isNotEmpty() && done.containsAll(ids)
    val partial = !complete && ids.any { it in done }
    val shape = RoundedCornerShape(10.dp)

    var modifier = Modifier.fillMaxWidth().height(70.dp).clip(shape)
        .background(if (complete) color else color.copy(alpha = if (ids.isEmpty()) 0f else 0.18f))
        .clickable(onClick = onClick)
    if (partial) modifier = modifier.border(2.dp, color, shape)
    if (isToday) modifier = modifier.border(2.5.dp, colors.onSurface, shape)

    val text = if (complete) Color.White else colors.onSurface
    Column(modifier.padding(top = 2.dp), Arrangement.Top, Alignment.CenterHorizontally) {
        Text(
            date.dayOfMonth.toString() + if (complete) " ✓" else "",
            color = text,
            style = MaterialTheme.typography.titleMedium,
        )
        ids.take(3).forEach {
            Text(
                context.workoutShort(it),
                color = if (complete) Color.White else colors.onSurfaceVariant,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
        if (day.food != null || day.alcoholFree != null) {
            Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HabitDot(day.food)
                HabitDot(day.alcoholFree)
            }
        }
    }
}

/** Filled when good, a ring when not, and an empty slot when unanswered. */
@Composable
private fun HabitDot(value: Boolean?) {
    val base = Modifier.size(8.dp)
    Box(
        when (value) {
            true -> base.background(GOOD, CircleShape).border(1.dp, Color.White, CircleShape)
            false -> base.background(Color.White, CircleShape).border(2.dp, BAD, CircleShape)
            null -> base
        },
    )
}
