package app.noventa

import android.net.Uri
import app.noventa.res.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import java.time.format.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_FILE = 100_000

private fun letter(week: Int) = "${'A' + week}"

/** One's own plans: copy one to start, edit, pass it on as a file or bring one in. */
@Composable
fun MyPlans(model: TrackViewModel, onEdit: (Program) -> Unit) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    val scope = rememberCoroutineScope()
    val plans = model.data.plans
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var exporting by rememberSaveable { mutableStateOf<String?>(null) }
    var failed by rememberSaveable { mutableStateOf(false) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val plan = model.data.plans.firstOrNull { it.id == exporting }
        if (uri != null && plan != null) {
            scope.launch(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(plan.toJson().encodeToByteArray()) } }
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val plan = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(MAX_FILE)
                        var size = 0
                        while (size < MAX_FILE) {
                            val read = input.read(buffer, size, MAX_FILE - size)
                            if (read < 0) break
                            size += read
                        }
                        parsePlan(buffer.decodeToString(0, size))
                    }
                }.getOrNull()
            }
            // A file cannot take the place of a plan that comes with the app.
            val own = plan?.takeIf { p -> PROGRAMS.none { it.id == p.id } }
                ?: plan?.copyAs(plan.name, model.data.programs)
            failed = own == null || model.data.planClash(own, LocalDate.now()) != null
            if (own != null && !failed) model.update { it.savePlan(own, LocalDate.now()) }
        }
    }

    SectionTitle(stringResource(Res.string.my_plans))
    Text(stringResource(Res.string.own_plans_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    plans.forEach { plan ->
        NCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(vocab.programName(plan), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(Res.string.plan_size, plan.order.size), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                DayStrip(plan.weeks[plan.order.first()])
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill(stringResource(Res.string.edit), { onEdit(plan.copy(name = vocab.programName(plan))) })
                    ActionPill(stringResource(Res.string.export), {
                        exporting = plan.id
                        export.launch("${vocab.programName(plan).replace(':', ' ')}.plan.json")
                    })
                    ActionPill(stringResource(Res.string.delete), { deleting = plan.id }, danger = true)
                }
            }
        }
    }
    val copy = stringResource(Res.string.copy_plan)
    val copyOf = template(Res.string.copy_of)
    Picker(copy, model.data.programs, vocab::programName) {
        var name = vocab.programName(it)
        // The length in brackets would no longer be true once the copy is edited.
        if (it in PROGRAMS) name = name.substringBefore('(').substringBefore('（').trim()
        onEdit(it.copyAs(copyOf.format(name).take(60), model.data.programs))
    }
    OutlinedButton(onClick = { import.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.import_plan))
    }
    if (failed) Text(stringResource(Res.string.import_error), color = MaterialTheme.colorScheme.error)

    plans.firstOrNull { it.id == deleting }?.let { plan ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.delete_block_q, vocab.programName(plan))) },
            text = { Text(stringResource(Res.string.delete_plan_text)) },
            confirmButton = {
                TextButton(onClick = {
                    model.update { it.removePlan(plan.id) }
                    deleting = null
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

/** A plan is edited as its kinds of week and the order they are done in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanEditor(model: TrackViewModel, plan: Program, onChange: (Program) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    var shown by rememberSaveable { mutableStateOf(0) }
    var editingDay by rememberSaveable { mutableStateOf<Int?>(null) }
    val week = shown.coerceIn(plan.weeks.indices)
    val clash = model.data.planClash(plan, LocalDate.now())
    BackHandler { onClose() }

    Panes(spacing = 8, first = {
        TextButton(onClick = onClose) { Text("‹ " + stringResource(Res.string.cancel)) }
        TextBox(plan.name, { onChange(plan.copy(name = it.take(60))) }, stringResource(Res.string.plan_name), Modifier.fillMaxWidth())

        SectionTitle(stringResource(Res.string.weeks_title))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            plan.weeks.indices.forEach {
                FilterChip(selected = it == week, onClick = { shown = it }, label = { Text(letter(it)) })
            }
        }
        plan.weeks[week].forEachIndexed { day, ids ->
            NCard(Modifier.fillMaxWidth().clickable { editingDay = day }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dayName(day), Modifier.weight(0.3f), style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (ids.isEmpty()) stringResource(Res.string.rest)
                        else ids.joinToString(" + ") { vocab.workoutName(it) },
                        Modifier.weight(0.7f),
                        color = if (ids.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        if (plan.weeks.size < MAX_WEEK_KINDS) {
            OutlinedButton(
                onClick = {
                    onChange(plan.copy(weeks = plan.weeks + listOf(plan.weeks[week])))
                    shown = plan.weeks.size
                },
                Modifier.fillMaxWidth(),
            ) { Text(stringResource(Res.string.add_week, letter(week))) }
        }
        if (plan.weeks.size > 1) {
            TextButton(onClick = { onChange(plan.withoutWeek(week)) }) {
                Text(stringResource(Res.string.delete_week, letter(week)), color = MaterialTheme.colorScheme.error)
            }
        }

    }, second = {
        SectionTitle(stringResource(Res.string.schedule_title))
        plan.order.forEachIndexed { position, kind ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(Res.string.week_n, position + 1), Modifier.weight(1f))
                Column(Modifier.weight(1f)) {
                    Picker(letter(kind), plan.weeks.indices.toList(), ::letter) { picked ->
                        onChange(plan.copy(order = plan.order.mapIndexed { i, old -> if (i == position) picked else old }))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onChange(plan.copy(order = plan.order + week)) },
                enabled = plan.order.size < MAX_PLAN_WEEKS,
            ) { Text("+ " + letter(week)) }
            OutlinedButton(
                onClick = { onChange(plan.copy(order = plan.order.dropLast(1))) },
                enabled = plan.order.size > 1,
            ) { Text(stringResource(Res.string.remove_last)) }
        }

        if (clash != null) {
            Text(stringResource(Res.string.overlaps, clash.name), color = MaterialTheme.colorScheme.error)
        }
        NButton(
            onClick = {
                model.update { it.savePlan(plan.copy(name = plan.name.trim()), LocalDate.now()) }
                onClose()
            },
            enabled = plan.name.isNotBlank() && clash == null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(Res.string.save)) }
    })

    editingDay?.let { day ->
        DayDialog(dayName(day), plan.weeks[week][day], onDismiss = { editingDay = null }) { ids ->
            val days = plan.weeks[week].mapIndexed { i, old -> if (i == day) ids else old }
            onChange(plan.copy(weeks = plan.weeks.mapIndexed { i, old -> if (i == week) days else old }))
        }
    }
}

private fun dayName(index: Int) = dayOfWeekOf(index + 1).localizedName(DayStyle.SHORT).capitalized()

/** The sessions of a day, kept in the order they are ticked. */
@Composable
private fun DayDialog(title: String, ids: List<String>, onDismiss: () -> Unit, onChange: (List<String>) -> Unit) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    ChoiceSheet(
        title,
        WORKOUTS.keys.toList(),
        vocab::workoutName,
        { it in ids },
        { onChange(if (it in ids) ids - it else (ids + it).take(6)) },
        onDismiss,
        color = ::workoutColor,
        several = true,
    )
}
