package app.noventa

import androidx.compose.ui.Alignment
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.layout.Row
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate

private fun LocalDate.pretty() = show("yMMMd")

/** A field that opens a list to choose from. */
@Composable
fun <T> Picker(current: String, options: List<T>, label: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SelectField(current, { open = true })
    if (open) {
        ChoiceSheet(current, options, label, { label(it) == current }, {
            open = false
            onPick(it)
        }, { open = false })
    }
}

@Composable
fun CyclesScreen(model: TrackViewModel) {
    val context = LocalContext.current
    val data = model.data
    var name by rememberSaveable { mutableStateOf("") }
    var programId by rememberSaveable { mutableStateOf(PROGRAMS.first().id) }
    // The plan being edited, as JSON.
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var startText by rememberSaveable { mutableStateOf(comingMonday(LocalDate.now()).toString()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    var renaming by rememberSaveable { mutableStateOf<Int?>(null) }
    val start = LocalDate.parse(startText)
    val program = data.programs.firstOrNull { it.id == programId } ?: PROGRAMS.first()
    val clash = data.overlapping(program.id, start)

    draft?.let(::parsePlan)?.let { plan ->
        PlanEditor(model, plan, onChange = { draft = it.toJson() }) { draft = null }
        return
    }

    Box(Modifier.fillMaxSize()) {
    // The seven days of the chosen plan, as lanes of light behind the list.
    WeekLanesBackdrop(program.weeks[program.order.first()], Modifier.fillMaxSize())
    Panes(spacing = 8, first = {
        Text(stringResource(R.string.plans_title), style = MaterialTheme.typography.headlineSmall)
        SectionTitle(stringResource(R.string.new_block))
        TextBox(name, { name = it.take(40) }, stringResource(R.string.name_optional), Modifier.fillMaxWidth())
        // Each plan is a card with its name and the days of its first week; the chosen one is lit.
        data.programs.forEach {
            PlanChoice(context.programName(it), it.weeks[it.order.first()], it.id == program.id) { programId = it.id }
        }
        SelectField(stringResource(R.string.starts_monday, start.pretty()), { picking = true }, icon = R.drawable.ic_calendar)
        if (clash != null) {
            Text(stringResource(R.string.overlaps, clash.name), color = MaterialTheme.colorScheme.error)
        }
        NButton(
            onClick = {
                model.update { all ->
                    all.addCycle(name, program.id, start) { context.getString(R.string.default_block, it) }
                }
                name = ""
            },
            enabled = clash == null,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text(stringResource(R.string.create), style = MaterialTheme.typography.titleMedium) }

    }, second = {
        if (data.cycles.isNotEmpty()) SectionTitle(stringResource(R.string.my_blocks))
        val today = LocalDate.now()
        data.cycles.asReversed().forEach { cycle ->
            val elapsed = cycle.dayIndex(today)?.plus(1) ?: if (today < cycle.first) 0 else cycle.program.days.size
            NCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text(cycle.name, style = MaterialTheme.typography.titleLarge)
                        Text(context.programName(cycle.program), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    }
                    DayStrip(cycle.program.weeks[cycle.program.order.first()])
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${cycle.first.pretty()} – ${cycle.last.pretty()}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                        )
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                            Box(
                                Modifier.fillMaxWidth((elapsed.toFloat() / cycle.program.days.size).coerceIn(0f, 1f)).height(6.dp)
                                    .background(Brush.horizontalGradient(listOf(Red, Ember)), CircleShape),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionPill(stringResource(R.string.rename), { renaming = cycle.id })
                        ActionPill(stringResource(R.string.delete), { deleting = cycle.id }, danger = true)
                    }
                }
            }
        }

        MyPlans(model) { draft = it.toJson() }
    })
    }

    if (picking) {
        MondayPicker(start, onDismiss = { picking = false }) {
            startText = it.toString()
            picking = false
        }
    }
    data.cycles.firstOrNull { it.id == renaming }?.let { cycle ->
        var typed by rememberSaveable(cycle.id) { mutableStateOf(cycle.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(stringResource(R.string.rename)) },
            text = {
                TextBox(typed, { typed = it.take(40) }, stringResource(R.string.name_optional).substringBefore(" ("))
            },
            confirmButton = {
                TextButton(
                    enabled = typed.isNotBlank(),
                    onClick = {
                        model.update { it.renameCycle(cycle.id, typed) }
                        renaming = null
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    data.cycles.firstOrNull { it.id == deleting }?.let { cycle ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_block_q, cycle.name)) },
            text = { Text(stringResource(R.string.delete_block_text)) },
            confirmButton = {
                TextButton(onClick = {
                    model.update { it.removeCycle(cycle.id) }
                    deleting = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** A plan to pick: name, length, the seven days of its first week, and a tick when chosen. */
@Composable
private fun PlanChoice(title: String, week: List<List<String>>, on: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    // "P90X Classic (13 weeks)" is told as a name and a small line under it.
    val match = Regex("^(.*?)\\s*\\((.*)\\)$").find(title)
    val name = match?.groupValues?.get(1) ?: title
    val detail = match?.groupValues?.get(2)
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(colors.surfaceContainerHigh)
            .then(if (on) Modifier.background(Brush.verticalGradient(listOf(Red.copy(alpha = 0.16f), Red.copy(alpha = 0.05f)))) else Modifier)
            .border(if (on) 2.dp else 1.dp, if (on) Ember else colors.outlineVariant.copy(alpha = 0.6f), shape)
            .selectable(selected = on, onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    if (detail != null) Text(detail, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .then(if (on) Modifier.background(Brush.linearGradient(listOf(Red, Ember))) else Modifier.border(2.dp, colors.outline, CircleShape)),
                    Alignment.Center,
                ) { if (on) Text("✓", color = Color.White, style = MaterialTheme.typography.labelLarge) }
            }
            DayStrip(week)
        }
    }
}

/** A date picker on which only Mondays can be chosen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MondayPicker(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val dayMillis = 86_400_000L
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * dayMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                LocalDate.ofEpochDay(utcTimeMillis / dayMillis).dayOfWeek == DayOfWeek.MONDAY
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(it / dayMillis)) }
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state, Modifier.verticalScroll(rememberScrollState())) }
}
