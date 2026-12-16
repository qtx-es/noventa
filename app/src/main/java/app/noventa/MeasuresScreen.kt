package app.noventa

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Metric(@StringRes val label: Int, val unit: String, val of: (Measure) -> Double?) {
    // Its unit is the one chosen: see [symbol].
    WEIGHT(R.string.weight, "", { parseNumber(it.weight) }),
    FAT(R.string.fat, "%", { parsePercent(it.fat) }),
    MUSCLE(R.string.muscle, "%", { parsePercent(it.muscle) }),
    WATER(R.string.water, "%", { parsePercent(it.water) }),
}

private fun Metric.symbol(weight: Measured) = if (this == Metric.WEIGHT) weight.symbol else unit

private fun LocalDate.long() = show("yMMMEd").capitalized()

/** A stored figure written the way of the language; kept as typed if it is not a number. */
private fun shown(text: String): String = parseNumber(text)?.let(::formatNumber) ?: text

/** Every measurement ever taken: latest figures, evolution, photos and the list itself. */
@Composable
fun MeasuresScreen(model: TrackViewModel) {
    // "new" while adding an entry, or the date of the one being edited.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    editing?.let { key ->
        MeasureEditor(model, if (key == "new") null else LocalDate.parse(key)) { editing = null }
        return
    }

    val units = model.data.unitSystem
    // Read in the units chosen.
    val entries = model.data.inUnits(units).measures.entries.sortedBy { it.key }.map { LocalDate.parse(it.key) to it.value }
    var metric by rememberSaveable { mutableStateOf(Metric.WEIGHT) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    fun points(of: Metric) = entries.mapNotNull { (date, measure) -> of.of(measure)?.let { date to it } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text(stringResource(R.string.body_title), style = MaterialTheme.typography.headlineSmall) }
            if (entries.isEmpty()) {
                item { Text(stringResource(R.string.body_empty)) }
            } else {
                // Each tile shows the latest value and picks what the chart draws.
                items(Metric.entries.chunked(2), key = { it.first().name }) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { m ->
                            MetricTile(m, points(m), m.symbol(units.weight), metric == m, Modifier.weight(1f)) { metric = m }
                        }
                    }
                }
                item {
                    DateChart(
                        stringResource(R.string.full_history, stringResource(metric.label)),
                        points(metric),
                        metric.symbol(units.weight),
                        selected?.let(LocalDate::parse),
                    ) { selected = it.toString() }
                }
                item { BeforeAfter(entries.filter { it.second.photo != null }, units.weight) }
                item { SectionTitle(stringResource(R.string.entries)) }
                items(entries.asReversed(), key = { it.first.toString() }) { (date, measure) ->
                    EntryRow(date, measure, units.weight) { editing = date.toString() }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { editing = "new" },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) { Text(stringResource(R.string.add), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun MetricTile(
    metric: Metric,
    points: List<Pair<LocalDate, Double>>,
    unit: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(modifier.clickable(onClick = onClick)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                (if (selected) "● " else "") + stringResource(metric.label),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.primary else colors.onSurfaceVariant,
            )
            val latest = points.lastOrNull()?.second
            Text(
                formatNumber(latest) + if (latest == null) "" else " $unit",
                style = MaterialTheme.typography.headlineSmall,
            )
            val change = if (points.size < 2) null else points.last().second - points.first().second
            Text(
                if (change == null) "—"
                else stringResource(R.string.total_change, (if (change > 0) "▲ +" else "▼ ") + formatNumber(change)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EntryRow(date: LocalDate, measure: Measure, unit: Measured, onClick: () -> Unit) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(date.long(), style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(
                        measure.fat.takeIf { it.isNotBlank() }?.let { "${context.getString(R.string.fat)} ${shown(it)} %" },
                        measure.muscle.takeIf { it.isNotBlank() }?.let { "${context.getString(R.string.muscle)} ${shown(it)} %" },
                        measure.water.takeIf { it.isNotBlank() }?.let { "${context.getString(R.string.water)} ${shown(it)} %" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (measure.weight.isNotBlank()) {
                Text(
                    "${shown(measure.weight)} ${unit.symbol}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            measure.photo?.let { Photo(it, Modifier.padding(start = 10.dp).size(52.dp)) }
        }
    }
}

/** Two photos side by side; by default the oldest and the newest. */
@Composable
private fun BeforeAfter(photos: List<Pair<LocalDate, Measure>>, unit: Measured) {
    if (photos.size < 2) return
    var before by rememberSaveable { mutableStateOf<String?>(null) }
    var after by rememberSaveable { mutableStateOf<String?>(null) }
    val left = photos.firstOrNull { it.first.toString() == before } ?: photos.first()
    val right = photos.firstOrNull { it.first.toString() == after } ?: photos.last()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle(stringResource(R.string.before_after))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf<Pair<Pair<LocalDate, Measure>, (String) -> Unit>>(
                left to { before = it },
                right to { after = it },
            ).forEach { (shown, choose) ->
                val (date, measure) = shown
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Picker(
                        date.show("yyMMMd"),
                        photos,
                        { it.first.long() },
                    ) { choose(it.first.toString()) }
                    Photo(measure.photo!!, Modifier.fillMaxWidth().heightIn(max = 320.dp))
                    if (measure.weight.isNotBlank()) Text("${shown(measure.weight)} ${unit.symbol}")
                }
            }
        }
    }
}

@Composable
private fun MeasureEditor(model: TrackViewModel, original: LocalDate?, onClose: () -> Unit) {
    val old = original?.let { model.data.measures[it.toString()] } ?: Measure()
    var dateText by rememberSaveable { mutableStateOf((original ?: LocalDate.now()).toString()) }
    val unit = model.data.unitSystem.weight
    // As typed, in the unit chosen.
    var weight by rememberSaveable { mutableStateOf(unit.shown(old.weight)) }
    var fat by rememberSaveable { mutableStateOf(old.fat) }
    var water by rememberSaveable { mutableStateOf(old.water) }
    var muscle by rememberSaveable { mutableStateOf(old.muscle) }
    var photo by rememberSaveable { mutableStateOf(old.photo) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(dateText)
    // Left alone, the stored figure stays exactly as it was.
    val stored = if (weight == unit.shown(old.weight)) old.weight else unit.stored(weight.trim())
    val entry = Measure(stored, photo, fat.trim(), water.trim(), muscle.trim())
    val valid = listOf(fat, water, muscle).all { it.isBlank() || parsePercent(it) != null } &&
        (weight.isBlank() || parseNumber(weight) != null)

    // A photo imported and then discarded must not stay on disk.
    fun dropUnsaved() = photo?.takeIf { it != old.photo }?.let(model::deletePhoto)
    fun cancel() {
        dropUnsaved()
        onClose()
    }
    BackHandler { cancel() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            model.importPhoto(date, it) { name ->
                dropUnsaved()
                photo = name
            }
        }
    }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = ::cancel) { Text("‹ " + stringResource(R.string.cancel)) }
        Text(stringResource(if (original == null) R.string.new_entry else R.string.edit_entry), style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = { picking = true }, Modifier.fillMaxWidth()) { Text("📅  ${date.long()}") }
        if (date != original && date.toString() in model.data.measures) {
            Text(stringResource(R.string.replace_day), color = MaterialTheme.colorScheme.error)
        }
        Field(stringResource(R.string.weight), weight, unit.symbol, Modifier.fillMaxWidth()) { weight = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(stringResource(R.string.fat), fat, "%", Modifier.weight(1f)) { fat = it }
            Field(stringResource(R.string.muscle), muscle, "%", Modifier.weight(1f)) { muscle = it }
            Field(stringResource(R.string.water), water, "%", Modifier.weight(1f)) { water = it }
        }
        photo?.let { Photo(it, Modifier.fillMaxWidth().heightIn(max = 420.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text(stringResource(if (photo == null) R.string.add_photo else R.string.change_photo)) }
            if (photo != null) {
                TextButton(onClick = {
                    dropUnsaved()
                    photo = null
                }) { Text(stringResource(R.string.remove)) }
            }
        }
        if (model.photoError) Text(stringResource(R.string.photo_error), color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                model.saveMeasure(date, entry, original)
                onClose()
            },
            enabled = valid && !entry.isEmpty,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium) }
        if (original != null) {
            TextButton(onClick = { deleting = true }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.delete_entry), color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (picking) {
        PastDatePicker(date, onDismiss = { picking = false }) {
            dateText = it.toString()
            picking = false
        }
    }
    if (deleting && original != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.delete_entry_q, original.long())) },
            text = { Text(stringResource(R.string.delete_entry_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dropUnsaved()
                    model.removeMeasure(original)
                    onClose()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Field(label: String, value: String, unit: String, modifier: Modifier, onChange: (String) -> Unit) {
    val number = if (unit == "%") parsePercent(value) else parseNumber(value)
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(6)) },
        label = { Text(label, maxLines = 1) },
        suffix = { Text(unit) },
        isError = value.isNotBlank() && number == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

/** Measurements are of today or before. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastDatePicker(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val dayMillis = 86_400_000L
    val today = LocalDate.now().toEpochDay() * dayMillis
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * dayMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today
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

@Composable
fun Photo(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, name) {
        value = withContext(Dispatchers.IO) { Photos.load(context, name) }
    }
    bitmap?.let { Image(it.asImageBitmap(), context.getString(R.string.photo), modifier, contentScale = ContentScale.Fit) }
}
