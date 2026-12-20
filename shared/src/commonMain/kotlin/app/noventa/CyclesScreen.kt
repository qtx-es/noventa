package app.noventa

import androidx.compose.ui.Alignment
import app.noventa.res.*
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.layout.Row
import org.jetbrains.compose.resources.stringResource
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
import androidx.compose.foundation.layout.width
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
    val vocab = LocalNames.current
    val data = model.data
    var name by rememberSaveable { mutableStateOf("") }
    var programId by rememberSaveable { mutableStateOf(PROGRAMS.first().id) }
    // The plan being edited, as JSON.
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var startText by rememberSaveable { mutableStateOf(comingMonday(maxOf(LocalDate.now(), data.cycles.maxOfOrNull { it.last.plusDays(1) } ?: LocalDate.now())).toString()) }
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
    val today = LocalDate.now()
    val running = data.cycles.filter { it.dayIndex(today) != null }
    val coming = data.cycles.filter { it.first > today }.sortedBy { it.first }
    val finished = data.cycles.filter { it.last < today }.sortedByDescending { it.first }
    // Starting a plan is the rare thing: with something already planned the form stays folded until asked for.
    var asking by rememberSaveable { mutableStateOf(false) }
    val creating = asking || data.cycles.isEmpty()
    Panes(spacing = 12, first = {
        Text(stringResource(Res.string.plans_title), style = MaterialTheme.typography.headlineSmall)
        if (running.isNotEmpty()) {
            SectionTitle(stringResource(Res.string.plans_active))
            running.forEach { BlockCard(it, today, BlockState.RUNNING, { renaming = it.id }, { deleting = it.id }) }
        }
        if (coming.isNotEmpty()) {
            SectionTitle(stringResource(Res.string.plans_next))
            coming.forEach { BlockCard(it, today, BlockState.COMING, { renaming = it.id }, { deleting = it.id }) }
        }
        if (data.cycles.isEmpty()) {
            Text(stringResource(Res.string.plans_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        }
        if (!creating) {
            NButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("+  " + stringResource(Res.string.plans_start), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            SectionTitle(stringResource(Res.string.plans_start))
            Text(stringResource(Res.string.plans_start_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            if (!isPhone()) {
                // On a tablet or a desktop window there is no finger to swipe with: every plan is in view, to pick with a click.
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 560.dp) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        data.programs.chunked(columns).forEach { chunk ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                chunk.forEach { choice ->
                                    val own = data.plans.any { p -> p.id == choice.id }
                                    Box(Modifier.weight(1f)) {
                                        PlanChoice(
                                            vocab.programName(choice), choice.weeks[choice.order.first()], programId == choice.id,
                                            detail = if (own) stringResource(Res.string.plan_size, choice.order.size) else null, own = own,
                                        ) { programId = choice.id }
                                    }
                                }
                                repeat(columns - chunk.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            } else {
                    // The plans go side by side: the one in the middle is the one that will be created, the others peek in from the sides.
                val pager = androidx.compose.foundation.pager.rememberPagerState(
                    initialPage = data.programs.indexOfFirst { it.id == programId }.coerceAtLeast(0),
                ) { data.programs.size }
                val scope = rememberCoroutineScope()
                androidx.compose.runtime.LaunchedEffect(pager) {
                    androidx.compose.runtime.snapshotFlow { pager.currentPage }.collect { i -> data.programs.getOrNull(i)?.let { programId = it.id } }
                }
                androidx.compose.foundation.pager.HorizontalPager(
                    pager, Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp), pageSpacing = 10.dp,
                    verticalAlignment = Alignment.Top,
                ) { i ->
                    val it = data.programs[i]
                    val own = data.plans.any { p -> p.id == it.id }
                    PlanChoice(
                        vocab.programName(it), it.weeks[it.order.first()], pager.currentPage == i,
                        detail = if (own) stringResource(Res.string.plan_size, it.order.size) else null, own = own,
                    ) { scope.launch { pager.animateScrollToPage(i) } }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
                    data.programs.forEachIndexed { i, _ ->
                        val on = pager.currentPage == i
                        Box(
                            Modifier.padding(horizontal = 3.dp).height(7.dp).width(if (on) 20.dp else 7.dp).clip(CircleShape)
                                .background(if (on) Ember else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        )
                    }
                }
            }
            SelectField(stringResource(Res.string.starts_monday, start.pretty()), { picking = true }, icon = Res.drawable.ic_calendar)
            val blockName = template(Res.string.default_block)
            TextBox(name, { name = it.take(40) }, stringResource(Res.string.name_optional), Modifier.fillMaxWidth())
            if (clash != null) {
                Text(stringResource(Res.string.overlaps, clash.name), color = MaterialTheme.colorScheme.error)
            }
            NButton(
                onClick = {
                    model.update { all ->
                        all.addCycle(name, program.id, start) { blockName.format(it) }
                    }
                    name = ""
                    asking = false
                },
                enabled = clash == null,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) { Text(stringResource(Res.string.create), style = MaterialTheme.typography.titleMedium) }
            if (data.cycles.isNotEmpty()) {
                TextButton(onClick = { asking = false }, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.cancel)) }
            }
        }
    }, second = {
        if (finished.isNotEmpty()) {
            SectionTitle(stringResource(Res.string.plans_done))
            finished.forEach { BlockCard(it, today, BlockState.DONE, { renaming = it.id }, { deleting = it.id }) }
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
            title = { Text(stringResource(Res.string.rename)) },
            text = {
                TextBox(typed, { typed = it.take(40) }, stringResource(Res.string.name_optional).substringBefore(" ("))
            },
            confirmButton = {
                TextButton(
                    enabled = typed.isNotBlank(),
                    onClick = {
                        model.update { it.renameCycle(cycle.id, typed) }
                        renaming = null
                    },
                ) { Text(stringResource(Res.string.save)) }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
    data.cycles.firstOrNull { it.id == deleting }?.let { cycle ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.delete_block_q, cycle.name)) },
            text = { Text(stringResource(Res.string.delete_block_text)) },
            confirmButton = {
                TextButton(onClick = {
                    model.update { it.removeCycle(cycle.id) }
                    deleting = null
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

private enum class BlockState { RUNNING, COMING, DONE }

/** A block of the calendar: a plan with its dates. The one running is lit and shows how far along it is; the ones gone by are small. */
@Composable
private fun BlockCard(cycle: Cycle, today: LocalDate, state: BlockState, onRename: () -> Unit, onDelete: () -> Unit) {
    val vocab = LocalNames.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    val planName = vocab.programName(cycle.program).substringBefore('(').substringBefore('（').trim()
    val dates = "${cycle.first.pretty()} – ${cycle.last.pretty()}"
    val weeks = cycle.program.days.size / 7
    val index = cycle.dayIndex(today)
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(colors.surfaceContainerHigh)
            .then(if (state == BlockState.RUNNING) Modifier.background(Brush.verticalGradient(listOf(Red.copy(alpha = 0.16f), Red.copy(alpha = 0.05f)))) else Modifier)
            .border(if (state == BlockState.RUNNING) 2.dp else 1.dp, if (state == BlockState.RUNNING) Ember else colors.outlineVariant.copy(alpha = 0.6f), shape),
    ) {
        if (state == BlockState.DONE) {
            Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(cycle.name, style = MaterialTheme.typography.titleMedium)
                    Text("$planName · $dates", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                ActionPill(stringResource(Res.string.delete), onDelete, danger = true)
            }
        } else {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(cycle.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (index != null) stringResource(Res.string.week_n_of, index / 7 + 1, weeks) + " · " + planName else planName,
                        color = if (index != null) Ember else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium,
                    )
                }
                DayStrip(cycle.program.weeks[cycle.program.order.first()])
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(dates, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    if (index != null) {
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(colors.surfaceVariant)) {
                            Box(
                                Modifier.fillMaxWidth(((index + 1f) / cycle.program.days.size).coerceIn(0f, 1f)).height(6.dp)
                                    .background(Brush.horizontalGradient(listOf(Red, Ember)), CircleShape),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill(stringResource(Res.string.rename), onRename)
                    ActionPill(stringResource(Res.string.delete), onDelete, danger = true)
                }
            }
        }
    }
}

/** A plan to pick: name, length, the seven days of its first week, and a tick when chosen. */
@Composable
private fun PlanChoice(title: String, week: List<List<String>>, on: Boolean, detail: String? = null, own: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    // "P90X Classic (13 weeks)" is told as a name and a small line under it.
    val match = Regex("^(.*?)\\s*\\((.*)\\)$").find(title)
    val name = match?.groupValues?.get(1) ?: title
    val detail = detail ?: match?.groupValues?.get(2)
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(colors.surfaceContainerHigh)
            .then(if (on) Modifier.background(Brush.verticalGradient(listOf(Red.copy(alpha = 0.16f), Red.copy(alpha = 0.05f)))) else Modifier)
            .border(if (on) 2.dp else 1.dp, if (on) Ember else if (own) Ember.copy(alpha = 0.35f) else colors.outlineVariant.copy(alpha = 0.6f), shape)
            .selectable(selected = on, onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    if (detail != null) Text(detail, color = if (own) Ember else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .then(if (on) Modifier.background(Brush.linearGradient(listOf(Red, Ember))) else Modifier.border(2.dp, colors.outline, CircleShape)),
                    Alignment.Center,
                ) { if (on) Text(symbolic("✓"), color = Color.White, style = MaterialTheme.typography.labelLarge) }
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
            }) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    ) { DatePicker(state, Modifier.verticalScroll(rememberScrollState())) }
}
