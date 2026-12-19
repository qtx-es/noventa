package app.noventa

import androidx.compose.ui.text.style.TextAlign
import app.noventa.res.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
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
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Metric(val label: StringResource, val unit: String, val of: (Measure) -> Double?) {
    // Its unit is the one chosen: see [symbol].
    WEIGHT(Res.string.weight, "", { parseNumber(it.weight) }),
    FAT(Res.string.fat, "%", { parsePercent(it.fat) }),
    MUSCLE(Res.string.muscle, "%", { parsePercent(it.muscle) }),
    WATER(Res.string.water, "%", { parsePercent(it.water) }),
}

private fun Metric.symbol(weight: Measured) = if (this == Metric.WEIGHT) weight.symbol else unit

private fun LocalDate.long() = show("yMMMEd").capitalized()

/** Under the heading of its month, so without the year. */
private fun LocalDate.short() = show("MMMEd").capitalized()

private enum class Span(val label: StringResource, val days: Long?) {
    QUARTER(Res.string.range_12w, 83), YEAR(Res.string.range_year, 364), ALL(Res.string.range_all, null)
}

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
    var span by rememberSaveable { mutableStateOf(Span.ALL) }

    fun points(of: Metric) = entries.mapNotNull { (date, measure) -> of.of(measure)?.let { date to it } }

    val weights = points(Metric.WEIGHT).map { it.second.toFloat() }
    val opening = if (weights.size < 2 || weights.first() <= 0f) 0f else (weights.first() - weights.last()) / weights.first() * 10f
    Box(Modifier.fillMaxSize()) {
        // Contour lines behind the figures, opening out as the weight comes down.
        ContourBackdrop(opening, Modifier.fillMaxSize())
        LazyPanes(bottom = 90, first = {
            item { Text(stringResource(Res.string.nav_body).uppercase(textLocale), style = MaterialTheme.typography.headlineSmall) }
            if (entries.isEmpty()) {
                item { Text(stringResource(Res.string.body_empty)) }
                item { ScoreCard(model) }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Span.entries.forEach {
                            FilterChip(selected = span == it, onClick = { span = it }, label = { Text(stringResource(it.label)) })
                        }
                    }
                }
                item {
                    val since = span.days?.let { LocalDate.now().minusDays(it) }
                    DateChart(
                        if (span == Span.ALL) stringResource(Res.string.full_history, stringResource(metric.label)) else stringResource(metric.label),
                        points(metric).filter { since == null || it.first >= since },
                        metric.symbol(units.weight),
                        selected?.let(LocalDate::parse),
                    ) { selected = it.toString() }
                }
                // The weighing up of it all comes after the figures it is made from.
                item { ScoreCard(model) }
                item { BeforeAfter(entries.filter { it.second.photo != null }, units.weight) }
            }
        }, second = {
            if (entries.isNotEmpty()) {
                item { SectionTitle(stringResource(Res.string.entries)) }
                val weighed = points(Metric.WEIGHT).toMap()
                // The newest first, each month under its own heading.
                entries.asReversed().groupBy { it.first.withDayOfMonth(1) }.forEach { (month, rows) ->
                    item(key = "month-$month") {
                        Text(
                            month.show("yMMMM").capitalized().uppercase(textLocale),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(rows, key = { it.first.toString() }) { (date, measure) ->
                        // How far the weight moved since the weighing before.
                        val before = weighed.entries.lastOrNull { it.key < date }?.value
                        val now = weighed[date]
                        EntryRow(date, measure, units.weight, if (before != null && now != null) now - before else null) { editing = date.toString() }
                    }
                }
            }
        })
        // A round button in the colours of every main button, small enough to cover little of the list.
        val add = stringResource(Res.string.add).replace(Regex("^[+\\s]+"), "")
        Box(
            Modifier.align(Alignment.BottomEnd).padding(16.dp).size(58.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                // A little see-through, so what passes under it still shows.
                .background(Brush.linearGradient(listOf(Red.copy(alpha = 0.88f), Ember.copy(alpha = 0.88f))))
                .clickable(onClickLabel = add) { editing = "new" }
                .semantics { contentDescription = add },
            Alignment.Center,
        ) { Text("+", color = Color.White, style = MaterialTheme.typography.headlineMedium) }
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
    NCard(
        modifier.clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, Ember) else null,
        container = if (selected) colors.surfaceContainerHigh.compositeOver(Red.copy(alpha = 0.10f)) else null,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                stringResource(metric.label),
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
                else stringResource(Res.string.total_change, (if (change > 0) "▲ +" else "▼ ") + formatNumber(change)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EntryRow(date: LocalDate, measure: Measure, unit: Measured, change: Double?, onClick: () -> Unit) {
    val context = LocalContext.current
    val fatLabel = stringResource(Res.string.fat)
    val muscleLabel = stringResource(Res.string.muscle)
    val waterLabel = stringResource(Res.string.water)
    NCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(date.short(), style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(
                        measure.fat.takeIf { it.isNotBlank() }?.let { "$fatLabel ${shown(it)} %" },
                        measure.muscle.takeIf { it.isNotBlank() }?.let { "$muscleLabel ${shown(it)} %" },
                        measure.water.takeIf { it.isNotBlank() }?.let { "$waterLabel ${shown(it)} %" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (measure.weight.isNotBlank()) {
                // The figure in white, and what it moved underneath: the orange is kept for what is chosen or can be pressed.
                Column(horizontalAlignment = Alignment.End) {
                    Text("${shown(measure.weight)} ${unit.symbol}", style = MaterialTheme.typography.headlineSmall)
                    val step = change?.let { Math.round(it * 10) / 10.0 }?.takeIf { it != 0.0 }
                    if (step != null) {
                        Text(
                            (if (step > 0) "▲ +" else "▼ ") + formatNumber(step),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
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
        SectionTitle(stringResource(Res.string.before_after))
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

    val side = isLandscape()
    @Composable
    fun Picture() {
        photo?.let { Photo(it, Modifier.fillMaxWidth().heightIn(max = if (side) 260.dp else 420.dp)) }
        fun choose() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        if (photo == null) {
            // An empty frame, waiting for the picture.
            val line = MaterialTheme.colorScheme.outline
            Box(
                Modifier.fillMaxWidth().height(if (side && !isShort()) 260.dp else 96.dp).clip(RoundedCornerShape(18.dp)).clickable { choose() }.drawBehind {
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
                    drawRoundRect(line, cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = dashes))
                },
                Alignment.Center,
            ) { Text("📷  " + stringResource(Res.string.add_photo), style = MaterialTheme.typography.titleMedium) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = ::choose) { Text(stringResource(Res.string.change_photo)) }
                TextButton(onClick = {
                    dropUnsaved()
                    photo = null
                }) { Text(stringResource(Res.string.remove)) }
            }
        }
        if (model.photoError) Text(stringResource(Res.string.photo_error), color = MaterialTheme.colorScheme.error)
    }

    Panes(spacing = 10, first = {
        TextButton(onClick = ::cancel) { Text("‹ " + stringResource(Res.string.cancel)) }
        Text(stringResource(if (original == null) Res.string.new_entry else Res.string.edit_entry), style = MaterialTheme.typography.headlineSmall)
        SelectField(date.long(), { picking = true }, icon = Res.drawable.ic_calendar)
        if (date != original && date.toString() in model.data.measures) {
            Text(stringResource(Res.string.replace_day), color = MaterialTheme.colorScheme.error)
        }
        // What was last written down before this day, to start from.
        val earlier = model.data.measures.filterKeys { it < dateText && it != original?.toString() }
            .toSortedMap().values
        fun last(of: (Measure) -> String) = earlier.map(of).lastOrNull { it.isNotBlank() }
        Figure(
            stringResource(Res.string.weight), weight, unit.symbol, last { it.weight }?.let(unit::shown),
            MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth(), step = 0.1,
        ) { weight = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Figure(stringResource(Res.string.fat), fat, "%", last { it.fat }, FAT_COLOR, Modifier.weight(1f)) { fat = it }
            Figure(stringResource(Res.string.muscle), muscle, "%", last { it.muscle }, MUSCLE_COLOR, Modifier.weight(1f)) { muscle = it }
            Figure(stringResource(Res.string.water), water, "%", last { it.water }, WATER_COLOR, Modifier.weight(1f)) { water = it }
        }
        if (!side) Picture()
        NButton(
            onClick = {
                model.saveMeasure(date, entry, original)
                onClose()
            },
            enabled = valid && !entry.isEmpty,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text(stringResource(Res.string.save), style = MaterialTheme.typography.titleMedium) }
        if (original != null) {
            TextButton(onClick = { deleting = true }, Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.delete_entry), color = MaterialTheme.colorScheme.error)
            }
        }
    }, second = { if (side) Picture() })

    if (picking) {
        PastDatePicker(date, onDismiss = { picking = false }) {
            dateText = it.toString()
            picking = false
        }
    }
    if (deleting && original != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(Res.string.delete_entry_q, original.long())) },
            text = { Text(stringResource(Res.string.delete_entry_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dropUnsaved()
                    model.removeMeasure(original)
                    onClose()
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

private val FAT_COLOR = Color(0xFFE0A100)
private val MUSCLE_COLOR = Color(0xFFD9368B)
private val WATER_COLOR = Color(0xFF2274D6)

/**
 * One figure, written large. The one of last time can be taken with a touch,
 * and with [step] it can also be nudged up and down.
 */
@Composable
private fun Figure(
    label: String,
    value: String,
    unit: String,
    last: String?,
    color: Color,
    modifier: Modifier,
    step: Double? = null,
    onChange: (String) -> Unit,
) {
    val number = if (unit == "%") parsePercent(value) else parseNumber(value)
    val wrong = value.isNotBlank() && number == null
    val colors = MaterialTheme.colorScheme

    @Composable
    fun Nudge(sign: String, by: Double) {
        FilledTonalButton(
            onClick = {
                val from = parseNumber(value) ?: last?.let(::parseNumber) ?: 0.0
                // From nothing, the first touch brings back the figure of last time.
                onChange(plain((from + if (value.isBlank()) 0.0 else by).coerceAtLeast(0.0), 10))
            },
            modifier = Modifier.size(52.dp),
            contentPadding = PaddingValues(0.dp),
        ) { Text(sign, style = MaterialTheme.typography.headlineSmall) }
    }

    NCard(modifier, border = if (wrong) BorderStroke(2.dp, colors.error) else null) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = color, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step != null) Nudge("−", -step)
                val big = MaterialTheme.typography.headlineLarge.copy(color = colors.onSurface, textAlign = TextAlign.Center)
                BasicTextField(
                    value = value,
                    onValueChange = { onChange(it.take(6)) },
                    modifier = (if (step != null) Modifier.weight(1f) else Modifier.fillMaxWidth())
                        .semantics { contentDescription = label },
                    textStyle = big,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.Center) {
                            if (value.isEmpty()) Text("—", style = big, color = colors.outline)
                            field()
                        }
                    },
                )
                if (step != null) Nudge("+", step)
            }
            Text(unit, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            if (last != null) {
                Text(
                    "↺ ${shown(last)}",
                    Modifier.clip(CircleShape).clickable { onChange(last) }.padding(horizontal = 10.dp, vertical = 4.dp),
                    color = colors.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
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
            }) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    ) { DatePicker(state, Modifier.verticalScroll(rememberScrollState())) }
}

@Composable
fun Photo(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val description = stringResource(Res.string.photo)
    val bitmap by produceState<Bitmap?>(null, name) {
        value = withContext(Dispatchers.IO) { Photos.load(context, name) }
    }
    bitmap?.let { Image(it.asImageBitmap(), description, modifier, contentScale = ContentScale.Fit) }
}
