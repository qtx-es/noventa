package app.noventa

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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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

/** A button that opens a list to choose from. */
@Composable
fun <T> Picker(current: String, options: List<T>, label: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) { Text("$current  ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        open = false
                        onPick(option)
                    },
                )
            }
        }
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
    val start = LocalDate.parse(startText)
    val program = data.programs.firstOrNull { it.id == programId } ?: PROGRAMS.first()
    val clash = data.overlapping(program.id, start)

    draft?.let(::parsePlan)?.let { plan ->
        PlanEditor(model, plan, onChange = { draft = it.toJson() }) { draft = null }
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.plans_title), style = MaterialTheme.typography.headlineSmall)
        SectionTitle(stringResource(R.string.new_block))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            label = { Text(stringResource(R.string.name_optional)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Picker(context.programName(program), data.programs, context::programName) { programId = it.id }
        OutlinedButton(onClick = { picking = true }, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.starts_monday, start.pretty()))
        }
        if (clash != null) {
            Text(stringResource(R.string.overlaps, clash.name), color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
                model.update { all ->
                    all.addCycle(name, program.id, start) { context.getString(R.string.default_block, it) }
                }
                name = ""
            },
            enabled = clash == null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.create)) }

        if (data.cycles.isNotEmpty()) SectionTitle(stringResource(R.string.my_blocks))
        val today = LocalDate.now()
        data.cycles.asReversed().forEach { cycle ->
            val elapsed = cycle.dayIndex(today)?.plus(1) ?: if (today < cycle.first) 0 else cycle.program.days.size
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(cycle.name, style = MaterialTheme.typography.titleLarge)
                    Text(context.programName(cycle.program))
                    Text(
                        "${cycle.first.pretty()} – ${cycle.last.pretty()}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearProgressIndicator(
                        progress = { elapsed.toFloat() / cycle.program.days.size },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp),
                        drawStopIndicator = {},
                    )
                    TextButton(onClick = { deleting = cycle.id }) { Text(stringResource(R.string.delete)) }
                }
            }
        }

        MyPlans(model) { draft = it.toJson() }
    }

    if (picking) {
        MondayPicker(start, onDismiss = { picking = false }) {
            startText = it.toString()
            picking = false
        }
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
    ) { DatePicker(state) }
}
