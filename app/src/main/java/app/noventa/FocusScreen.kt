package app.noventa

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

internal val Red = Color(0xFFFF4B2B)
internal val Ember = Color(0xFFFF8F3D)
internal val Amber = Color(0xFFFFA23A)
internal val Lime = Color(0xFF9BF05A)
internal val Mint = Color(0xFF2EDC6E)

/** One figure of a set that can be changed. */
private enum class Field { RIGHT, LEFT, WEIGHT }

/**
 * A session one set at a time: a ring that shows how this set compares with the
 * last one, the figures to adjust, and a press that has to be held to write it down.
 */
@Composable
fun FocusScreen(model: TrackViewModel, date: LocalDate, workout: Workout, onClose: () -> Unit) {
    val context = LocalContext.current
    val steps = workout.steps
    val color = workoutColor(workout.id)
    fun filled(i: Int) = model.data.entry(date, setKey(workout, steps[i].exercise, steps[i].round)).isDone
    // The figure moving inside the ring, on or off for every set.
    val prefs = remember { context.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE) }
    var animated by remember { mutableStateOf(prefs.getBoolean("focus_anim", true)) }
    var index by rememberSaveable(date.toString(), workout.id) {
        mutableIntStateOf(steps.indices.firstOrNull { !filled(it) } ?: 0)
    }
    BackHandler(onBack = onClose)

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) {
                Text("‹ " + context.workoutName(workout.id), style = MaterialTheme.typography.titleMedium)
            }
            Box(Modifier.weight(1f))
            Text("${index + 1} / ${steps.size}", style = MaterialTheme.typography.headlineSmall)
        }
        Segments(steps.size, index, ::filled, color)
        AnimatedContent(
            targetState = index,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(260)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(160)))
            },
            label = "step",
        ) { at ->
            StepPage(
                model, date, workout, steps[at], at, steps.size,
                animated = animated,
                onAnimated = { animated = it; prefs.edit().putBoolean("focus_anim", it).apply() },
                onBack = { if (at > 0) index = at - 1 else onClose() },
                onNext = {
                    if (at < steps.size - 1) {
                        index = at + 1
                    } else {
                        model.update { all -> all.withDay(date) { it.copy(done = it.done + workout.id) } }
                        onClose()
                    }
                },
            )
        }
    }
    }
}

@Composable
internal fun Segments(
    count: Int,
    index: Int,
    filled: (Int) -> Boolean,
    color: Color,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val thin = count > 45
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(if (thin) 1.5.dp else 3.dp)) {
        repeat(count) { i ->
            Box(
                Modifier.weight(1f).height(if (thin) 5.dp else 8.dp).clip(CircleShape).background(
                    when {
                        filled(i) -> color
                        i == index -> Amber.copy(alpha = 0.55f)
                        else -> track
                    },
                ),
            )
        }
    }
}

private fun shownDate(date: LocalDate) = date.show("dMMM")

@Composable
private fun StepPage(
    model: TrackViewModel,
    date: LocalDate,
    workout: Workout,
    step: Step,
    index: Int,
    count: Int,
    animated: Boolean,
    onAnimated: (Boolean) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    val (exercise, round) = step
    val key = setKey(workout, exercise, round)
    val entry = model.data.entry(date, key)
    val last = model.data.previous(date, key)
    val before = last?.second
    val weight = model.data.unitSystem.weight
    val counts = if (exercise.seconds) SECONDS else REPS
    val weights = weights(weight)

    // What is shown is a draft: nothing is written until it is held.
    var reps by remember(key) { mutableStateOf(entry.reps.ifBlank { before?.reps?.ifBlank { null } ?: plain(counts.usual) }) }
    var left by remember(key) { mutableStateOf(entry.left.ifBlank { before?.left?.ifBlank { null } ?: reps }) }
    var load by remember(key) {
        mutableStateOf(
            weight.shown(entry.weight).ifBlank { before?.weight?.ifBlank { null }?.let(weight::shown) ?: plain(weights.usual) },
        )
    }
    // What to ask of the next time: more or less, on the reps (both sides) and on the weight.
    var repsNote by remember(key) { mutableStateOf(entry.repsNext) }
    var weightNote by remember(key) { mutableStateOf(entry.weightNext) }
    var sheet by remember(key) { mutableStateOf<Field?>(null) }
    val haptic = LocalHapticFeedback.current

    fun number(text: String) = parseNumber(text) ?: 0.0
    fun total(r: String, l: String) = number(r) + if (exercise.sides) number(l) else 0.0
    val repsNow = total(reps, left)
    val repsBefore = before?.let { total(it.reps, it.left.ifBlank { it.reps }) }
    val loadNow = number(load)
    val loadBefore = before?.weight?.ifBlank { null }?.let { number(weight.shown(it)) }
    val moved = if (exercise.weighted) repsNow * loadNow else repsNow
    val movedBefore = if (before == null) null else if (exercise.weighted) repsBefore!! * (loadBefore ?: 0.0) else repsBefore
    val day = last?.first?.let(::shownDate).orEmpty()

    // Something was changed on this page, so leaving it backwards keeps it.
    val dirty = reps != entry.reps.ifBlank { before?.reps?.ifBlank { null } ?: plain(counts.usual) } ||
        load != weight.shown(entry.weight).ifBlank { before?.weight?.ifBlank { null }?.let(weight::shown) ?: plain(weights.usual) } ||
        repsNote != entry.repsNext || weightNote != entry.weightNext || (exercise.sides && left != entry.left.ifBlank { before?.left?.ifBlank { null } ?: reps })

    /** Writes the draft down; moving on is what logs a set. */
    fun save() {
        val stored = entry.copy(
            reps = reps,
            left = if (exercise.sides) left else entry.left,
            weight = if (exercise.weighted) weight.stored(load) else entry.weight,
            repsNext = repsNote,
            weightNext = if (exercise.weighted) weightNote else entry.weightNext,
        )
        model.update { it.withEntry(date, key, stored) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    fun forward() { save(); onNext() }
    fun backward() { if (dirty) save(); onBack() }

    val countLabel = stringResource(if (exercise.seconds) R.string.seconds else R.string.reps)
    fun fieldLabel(field: Field) = when (field) {
        Field.RIGHT -> if (exercise.sides) "$countLabel · ${context.getString(R.string.side_right)}" else countLabel
        Field.LEFT -> "$countLabel · ${context.getString(R.string.side_left)}"
        Field.WEIGHT -> context.getString(R.string.weight)
    }
    fun text(field: Field) = when (field) { Field.RIGHT -> reps; Field.LEFT -> left; Field.WEIGHT -> load }
    fun put(field: Field, value: String) = when (field) { Field.RIGHT -> reps = value; Field.LEFT -> left = value; Field.WEIGHT -> load = value }
    fun lastText(field: Field) = when (field) {
        Field.RIGHT -> before?.reps?.ifBlank { null }
        Field.LEFT -> before?.left?.ifBlank { null }
        Field.WEIGHT -> before?.weight?.ifBlank { null }?.let(weight::shown)
    }
    fun noteOf(field: Field) = if (field == Field.WEIGHT) weightNote else repsNote
    fun setNote(field: Field, value: String) { if (field == Field.WEIGHT) weightNote = value else repsNote = value }
    // What the last time asked for and has not been done yet.
    fun askedOf(field: Field): String = when (field) {
        Field.WEIGHT -> pendingNote(before?.weightNext.orEmpty(), before?.weight?.let { parseNumber(weight.shown(it)) }, parseNumber(load))
        else -> pendingNote(before?.repsNext.orEmpty(), before?.reps?.let(::parseNumber), parseNumber(reps))
    }
    fun scaleOf(field: Field) = if (field == Field.WEIGHT) weights else counts
    fun unitOf(field: Field) = if (field == Field.WEIGHT) weight.symbol else if (exercise.seconds) "s" else null
    val fields = buildList {
        add(Field.RIGHT)
        if (exercise.sides) add(Field.LEFT)
        if (exercise.weighted) add(Field.WEIGHT)
    }

    val subtitle = listOfNotNull(
        if (workout.rounds(exercise) > 1) "R${round + 1} / ${workout.rounds(exercise)}" else null,
        if (exercise.sides) context.getString(R.string.side_right) + " / " + context.getString(R.string.side_left) else null,
        if (exercise.seconds) countLabel else null,
        if (exercise.optional) context.getString(R.string.optional) else null,
    ).joinToString(" · ")

    val figure: (@Composable (Modifier) -> Unit)? = if (animated && hasFigure(exercise.name)) {
        { m -> if (exercise.name in SCENES) ExerciseFigure3D(exercise.name, workoutColor(workout.id), m) else ExerciseFigure(exercise.name, workoutColor(workout.id), m) }
    } else null

    val ring: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            LoadRing(
                Modifier.fillMaxSize(),
                inner = Arc(repsNow, repsBefore),
                outer = if (exercise.weighted) Arc(loadNow, loadBefore) else null,
                figure = figure,
                overlay = {
                    if (hasFigure(exercise.name)) {
                        AnimationToggle(animated, stringResource(R.string.focus_animation), Modifier.align(Alignment.TopEnd), onAnimated)
                    }
                },
            ) { compact ->
                val shownMoved by animateFloatAsState(moved.toFloat(), tween(450), label = "moved")
                val delta = if (movedBefore == null) null else moved - movedBefore
                val number = plain(shownMoved.toDouble(), 10)
                val unitText = when {
                    exercise.weighted -> stringResource(R.string.moved, weight.symbol)
                    exercise.seconds -> stringResource(R.string.focus_total_seconds)
                    else -> stringResource(R.string.focus_total_reps)
                }
                val deltaText = when {
                    delta == null -> stringResource(R.string.first_time)
                    abs(delta) < 0.001 -> stringResource(R.string.matching, day)
                    else -> (if (delta > 0) "▲ " else "▼ ") + stringResource(R.string.vs_date, plain(abs(delta), 10), day)
                }
                val deltaColor = if (delta != null && delta > 0.001) Mint else MaterialTheme.colorScheme.onSurface
                if (compact) {
                    // Stacked and narrow: the ring is round, so the lower lines have the least room.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(number, style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, lineHeight = 36.sp), maxLines = 1)
                            Text(
                                unitText, Modifier.weight(1f, fill = false).padding(bottom = 3.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            deltaText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 14.sp),
                            color = deltaColor, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(number, style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 64.sp))
                    Text(unitText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        deltaText, Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = deltaColor,
                    )
                }
            }
        }
    }

    val short = isShort()
    val info: @Composable () -> Unit = {
        Text(
            context.exerciseName(exercise.name),
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = if (short) 32.sp else 44.sp, lineHeight = if (short) 34.sp else 46.sp),
            maxLines = 2,
        )
        if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(if (short) 8.dp else 14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            fields.forEach { field ->
                ValueCard(
                    fieldLabel(field), text(field), unitOf(field), lastText(field), noteOf(field),
                    Modifier.weight(1f),
                    onOpen = { sheet = field },
                )
            }
        }
    }

    val buttons: @Composable () -> Unit = {
        val high = if (short) 50.dp else 62.dp
        Row(Modifier.fillMaxWidth().padding(top = if (short) 8.dp else 18.dp, bottom = if (short) 6.dp else 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                onClick = onBack,
                modifier = Modifier.weight(0.7f).height(high),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.back).removePrefix("‹ "), style = MaterialTheme.typography.titleMedium)
                }
            }
            Box(
                Modifier.weight(1.7f).height(high).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Red, Ember)))
                    .clickable(onClick = ::forward),
                Alignment.Center,
            ) {
                Text(
                    stringResource(if (index == count - 1) R.string.finish else R.string.next) + if (index == count - 1) "" else "  ›",
                    style = MaterialTheme.typography.titleMedium, color = Color.White,
                )
            }
        }
    }

    // A swipe moves between sets: left logs this one and goes on (the last one asks for Finish), right goes back.
    Box(
        Modifier.fillMaxSize().pointerInput(index) {
            var drag = 0f
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onHorizontalDrag = { _, amount -> drag += amount },
                onDragEnd = {
                    if (drag < -120.dp.toPx() && index < count - 1) forward()
                    else if (drag > 120.dp.toPx() && index > 0) backward()
                },
            )
        },
    ) {
        if (isLandscape()) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp), Alignment.Center) { ring(Modifier.fillMaxSize()) }
                Column(Modifier.weight(1.2f).fillMaxHeight()) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.Center) { info() }
                    buttons()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), Alignment.Center) { ring(Modifier.fillMaxSize()) }
                info()
                buttons()
            }
        }
    }

    sheet?.let { first ->
        DialSheet(
            fields = fields,
            start = first,
            label = ::fieldLabel,
            value = ::text,
            last = { lastText(it) },
            unit = ::unitOf,
            scale = ::scaleOf,
            note = ::noteOf,
            asked = ::askedOf,
            onNote = ::setNote,
            day = day,
            onValue = ::put,
            onDismiss = { sheet = null },
        )
    }
}

// ───────────────────────────── ring ─────────────────────────────

/** [now] against [last]: how far one figure went compared with the time before. */
private class Arc(val now: Double, val last: Double?)

@Composable
private fun LoadRing(
    modifier: Modifier,
    inner: Arc,
    outer: Arc?,
    figure: (@Composable (Modifier) -> Unit)?,
    overlay: @Composable BoxScope.() -> Unit,
    content: @Composable (compact: Boolean) -> Unit,
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val tick = MaterialTheme.colorScheme.onSurface
    // The reference always fills the same part of the ring, so beating it can be seen.
    fun scale(a: Arc) = max(a.now, a.last ?: 0.0) * 1.14
    fun fraction(a: Arc) = if (scale(a) <= 0.0) 0f else (a.now / scale(a)).toFloat()
    fun mark(a: Arc) = a.last?.let { if (scale(a) <= 0.0) null else (it / scale(a)).toFloat() }
    fun beaten(a: Arc) = a.last != null && a.now > a.last + 0.001

    val innerFill by animateFloatAsState(fraction(inner), tween(500), label = "inner")
    val outerFill by animateFloatAsState(outer?.let(::fraction) ?: 0f, tween(500), label = "outer")
    val innerA by animateColorAsState(if (beaten(inner)) Lime else Red, tween(400), label = "ia")
    val innerB by animateColorAsState(if (beaten(inner)) Mint else Ember, tween(400), label = "ib")
    val outerA by animateColorAsState(if (outer != null && beaten(outer)) Lime else Red, tween(400), label = "oa")
    val outerB by animateColorAsState(if (outer != null && beaten(outer)) Mint else Ember, tween(400), label = "ob")
    val innerMark = mark(inner)
    val outerMark = outer?.let(::mark)

    BoxWithConstraints(modifier, Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        Box(Modifier.size(side), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = size.minDimension * 0.072f
                val gap = stroke * 0.42f
                val outerR = size.minDimension / 2 - stroke * 0.9f
                val innerR = outerR - stroke - gap
                val c = center

                fun ring(r: Float, fill: Float, a: Color, b: Color, at: Float?) {
                    val box = Size(2 * r, 2 * r)
                    val corner = Offset(c.x - r, c.y - r)
                    drawArc(track, -90f, 360f, false, corner, box, style = Stroke(stroke))
                    if (fill > 0.004f) {
                        val brush = Brush.linearGradient(listOf(a, b), Offset(size.width, 0f), Offset(0f, size.height))
                        drawArc(brush, -90f, 360f * fill, false, corner, box, alpha = 0.16f, style = Stroke(stroke * 1.32f, cap = StrokeCap.Round))
                        drawArc(brush, -90f, 360f * fill, false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    if (at != null) {
                        val angle = (-90f + 360f * at) * PI.toFloat() / 180f
                        val from = r - stroke * 0.75f
                        val to = r + stroke * 0.75f
                        drawLine(
                            tick, Offset(c.x + from * cos(angle), c.y + from * sin(angle)),
                            Offset(c.x + to * cos(angle), c.y + to * sin(angle)), 3.dp.toPx(), StrokeCap.Round,
                        )
                    }
                }
                if (outer != null) {
                    ring(outerR, outerFill, outerA, outerB, outerMark)
                    ring(innerR, innerFill, innerA, innerB, innerMark)
                } else {
                    ring(outerR, innerFill, innerA, innerB, innerMark)
                }
            }
            if (figure != null) {
                // The figure moves inside the ring, with the figures squeezed under it.
                val d = side * (if (outer != null) 0.544f else 0.748f)
                Column(Modifier.size(d).clip(CircleShape), Arrangement.Center, Alignment.CenterHorizontally) {
                    figure(Modifier.weight(1f).fillMaxWidth())
                    Box(Modifier.widthIn(max = d * 0.6f).padding(bottom = d * 0.11f)) { content(true) }
                }
            } else {
                Column(Modifier.padding(horizontal = side * 0.22f), Arrangement.Center, Alignment.CenterHorizontally) { content(false) }
            }
            overlay()
        }
    }
}

// ───────────────────────────── cards ─────────────────────────────

@Composable
private fun ValueCard(
    label: String,
    value: String,
    unit: String?,
    last: String?,
    note: String,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val now = parseNumber(value)
    val before = last?.let(::parseNumber)
    val delta = if (now != null && before != null) now - before else null
    Surface(
        onClick = onOpen,
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
    ) {
        val short = isShort()
        Column(Modifier.padding(start = 16.dp, end = 12.dp, top = if (short) 8.dp else 12.dp, bottom = if (short) 8.dp else 12.dp)) {
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
                if (delta != null && abs(delta) > 0.001) {
                    Text(
                        (if (delta > 0) "+" else "−") + plain(abs(delta)),
                        Modifier.clip(CircleShape)
                            .background((if (delta > 0) Mint else Ember).copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 2.dp),
                        color = if (delta > 0) Mint else Ember,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value.ifBlank { "—" },
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = if (short) 38.sp else 52.sp, lineHeight = if (short) 40.sp else 54.sp),
                    maxLines = 1,
                )
                if (unit != null) {
                    Text(
                        unit, Modifier.padding(start = 3.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (last != null) stringResource(R.string.last_short, last + (unit?.let { " $it" } ?: "")) else "",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1,
                )
                if (note.isNotEmpty()) {
                    Text(
                        if (note == MORE) "▲" else "▼",
                        Modifier.clip(CircleShape).background(Red.copy(alpha = 0.18f)).padding(horizontal = 9.dp, vertical = 2.dp),
                        color = Ember, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimationToggle(on: Boolean, description: String, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onChange(!on) },
        modifier = modifier.size(46.dp).semantics { contentDescription = description },
        shape = CircleShape,
        color = if (on) Red else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (on) Red else MaterialTheme.colorScheme.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("3D", style = MaterialTheme.typography.titleMedium, color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ───────────────────────────── the dial ─────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialSheet(
    fields: List<Field>,
    start: Field,
    label: (Field) -> String,
    value: (Field) -> String,
    last: (Field) -> String?,
    unit: (Field) -> String?,
    scale: (Field) -> Scale,
    note: (Field) -> String,
    asked: (Field) -> String,
    onNote: (Field, String) -> Unit,
    day: String,
    onValue: (Field, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var field by remember { mutableStateOf(start) }
    val now = parseNumber(value(field))
    val before = last(field)?.let(::parseNumber)
    val delta = if (now != null && before != null) now - before else null
    val container = colors.surfaceContainerHigh
    val context = LocalContext.current
    fun tab(f: Field) = when (f) {
        Field.RIGHT -> if (Field.LEFT in fields) context.getString(R.string.side_right) else label(f)
        Field.LEFT -> context.getString(R.string.side_left)
        Field.WEIGHT -> label(f)
    }
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // The sheet itself is clear: the card with its shadow is drawn inside, in the margin left above it.
        shape = androidx.compose.ui.graphics.RectangleShape,
        dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        // The wheel runs on under the navigation bar, down to the edge of the screen.
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
    ) {
        val short = isShort()
        val tabs: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(CircleShape).background(colors.surface).padding(4.dp)) {
                    fields.forEach { f ->
                        val on = f == field
                        Text(
                            tab(f),
                            Modifier.clip(CircleShape).background(if (on) Red else Color.Transparent)
                                .clickable { field = f }.padding(horizontal = 18.dp, vertical = 9.dp),
                            color = if (on) Color.White else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                Box(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = Amber, style = MaterialTheme.typography.titleMedium) }
            }
        }
        val figures: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.Center, Alignment.Bottom) {
                Text(
                    value(field).ifBlank { "—" },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (short) 64.sp else 96.sp, lineHeight = if (short) 66.sp else 98.sp,
                        shadow = androidx.compose.ui.graphics.Shadow(Red.copy(alpha = 0.55f), Offset.Zero, 36f),
                    ),
                )
                unit(field)?.let {
                    Text(it, Modifier.padding(start = 6.dp, bottom = if (short) 8.dp else 14.dp), style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant)
                }
            }
            Box(Modifier.fillMaxWidth(), Alignment.Center) {
                val up = delta != null && delta > 0.001
                val down = delta != null && delta < -0.001
                Text(
                    when {
                        delta == null -> stringResource(R.string.first_time)
                        up -> "▲ " + stringResource(R.string.vs_date, plain(delta!!), day)
                        down -> "▼ " + stringResource(R.string.vs_date, plain(-delta!!), day)
                        else -> stringResource(R.string.same_as, day)
                    },
                    Modifier.clip(CircleShape)
                        .background((if (up) Mint else if (down) Ember else colors.onSurfaceVariant).copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    color = if (up) Mint else if (down) Ember else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
        val hint: @Composable () -> Unit = {
            Text(
                stringResource(R.string.spin_hint),
                Modifier.fillMaxWidth().padding(top = if (short) 0.dp else 12.dp), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )
        }
        val notes: @Composable () -> Unit = {
            val buttons: @Composable () -> Unit = {
                listOf(LESS to R.string.next_less, MORE to R.string.next_more).forEach { (kind, label) ->
                    val on = note(field) == kind
                    Text(
                        stringResource(label),
                        Modifier.clip(CircleShape)
                            .background(if (on) Red else Color.Transparent)
                            .border(1.dp, if (on) Red else colors.outlineVariant, CircleShape)
                            .clickable { onNote(field, if (on) "" else kind) }
                            .padding(horizontal = 18.dp, vertical = if (short) 7.dp else 10.dp),
                        color = if (on) Color.White else colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (short) {
                Column(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { buttons() }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { buttons() }
            }
        }
        val legend: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.End, Alignment.CenterVertically) {
                val ask = asked(field)
                if (ask.isNotEmpty()) {
                    Text(
                        (if (ask == MORE) "▲ " else "▼ ") + stringResource(if (ask == MORE) R.string.asked_more else R.string.asked_less),
                        Modifier.weight(1f), color = Ember, style = MaterialTheme.typography.bodySmall,
                    )
                }
                Box(Modifier.size(7.dp).clip(CircleShape).background(Amber))
                Text(
                    stringResource(R.string.last_session), Modifier.padding(start = 6.dp),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                )
            }
        }
        val dial: @Composable () -> Unit = {
            androidx.compose.runtime.key(field) {
                Dial(scale(field).values, now, before, container) { onValue(field, plain(it)) }
            }
        }
        // A close, soft shadow, kept in the margin above the card.
        Column(
            Modifier.fillMaxWidth().padding(top = 14.dp)
                .shadow(10.dp, sheetShape, ambientColor = Color.Black, spotColor = Color.Black)
                .background(container, sheetShape),
        ) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 22.dp).size(32.dp, 4.dp).clip(CircleShape).background(colors.onSurfaceVariant.copy(alpha = 0.4f)))
        Box(
            Modifier.fillMaxWidth(),
        ) {
            if (short) {
                // Lying down there is little height: the figures on one side, the wheel on the other.
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) { tabs(); figures(); notes() }
                    Column(Modifier.weight(1.25f)) { hint(); legend(); dial() }
                }
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    tabs(); figures(); hint(); notes(); legend(); dial()
                }
            }
        }
        }
    }
}

/** A half wheel of figures turned with the thumb; it coasts when flicked and always stops on one. */
@Composable
private fun Dial(values: List<Double>, start: Double?, last: Double?, hole: Color, onValue: (Double) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val all = remember(values, start, last) { (values + listOfNotNull(start, last)).distinct().sorted() }
    fun place(of: Double) = all.indices.minBy { abs(all[it] - of) }
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 74.dp.toPx() }
    val pos = remember { Animatable(place(start ?: all[all.size / 2]).toFloat()).also { it.updateBounds(0f, (all.size - 1).toFloat()) } }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer()
    val lastIndex = last?.let(::place)

    LaunchedEffect(all) {
        var seen = pos.value.roundToInt()
        snapshotFlow { pos.value.roundToInt() }.collect {
            if (it != seen) {
                seen = it
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onValue(all[it.coerceIn(all.indices)])
            }
        }
    }

    // The wheel is dark in every theme, so its figures are light.
    val ink = Color(0xFFF4F2EE)
    val dim = Color(0xFF9EA3B0)
    val short = isShort()
    BoxWithConstraints(
        Modifier.layout { measurable, constraints ->
            // Reaches to the edges of the sheet, past its side padding.
            val extra = if (short) 0 else 20.dp.roundToPx()
            val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + 2 * extra, minWidth = constraints.maxWidth + 2 * extra))
            layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
        },
    ) {
        // The whole wheel is as wide as the sheet allows; the foot of the screen cuts it at its middle, so only the upper half shows.
        val radiusDp = minOf(maxWidth / 2 - 1.dp, if (short) 128.dp else 400.dp)
        val topDp = 44.dp
        Canvas(
            Modifier.fillMaxWidth().height(topDp + radiusDp).clipToBounds()
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { dx -> scope.launch { pos.snapTo((pos.value - dx / stepPx)) } },
                    onDragStarted = { scope.launch { pos.stop() } },
                    onDragStopped = { v ->
                        scope.launch {
                            pos.animateDecay(-v / stepPx, exponentialDecay(frictionMultiplier = 1.5f))
                            pos.animateTo(pos.value.roundToInt().toFloat(), spring(stiffness = Spring.StiffnessMedium))
                        }
                    },
                ),
        ) {
            val top = topDp.toPx()
            val radius = radiusDp.toPx()
            val bandWidth = (if (short) 70.dp else 84.dp).toPx()
            val c = Offset(size.width / 2, top + radius)
            val labelR = radius - bandWidth * 0.5f
            val step = stepPx / labelR
            val hub = radius - bandWidth

            // A close halo of warm light around the rim, with little spread.
            val halo = radius + 20.dp.toPx()
            val edge = radius * 0.985f / halo
            fun along(x: Float) = edge + (1f - edge) * x
            drawCircle(
                Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent, edge to Red.copy(alpha = 0.12f), along(0.3f) to Red.copy(alpha = 0.05f),
                        along(0.6f) to Red.copy(alpha = 0.015f), 1f to Color.Transparent,
                    ),
                    center = c, radius = halo,
                ),
                halo, c,
            )
            // A dark slate wheel, a shade above the sheet, darker towards the sides and the foot.
            drawCircle(
                Brush.verticalGradient(listOf(Color(0xFF30333D), Color(0xFF262830), Color(0xFF1B1D23)), top, top + radius * 1.3f),
                radius, c,
            )
            drawCircle(
                Brush.horizontalGradient(
                    colorStops = arrayOf(0f to Color.Black.copy(alpha = 0.55f), 0.3f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f)),
                    startX = c.x - radius, endX = c.x + radius,
                ),
                radius, c,
            )
            drawCircle(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.02f)), top, top + radius * 0.8f),
                radius - 0.5.dp.toPx(), c, style = Stroke(1.dp.toPx()),
            )
            // The hub: nearly black and flat.
            drawCircle(Color(0xFF0C0D11), hub, c)

            // The place that is read.
            val boxW = 80.dp.toPx()
            val boxH = 58.dp.toPx()
            val boxAt = Offset(c.x - boxW / 2, c.y - labelR - boxH / 2)
            val corner = CornerRadius(14.dp.toPx())
                        drawRoundRect(Color(0xFF181A20), boxAt, Size(boxW, boxH), corner)
            drawRoundRect(Red.copy(alpha = 0.85f), boxAt, Size(boxW, boxH), corner, style = Stroke(1.dp.toPx()))
            val pointer = Path().apply {
                moveTo(c.x - 11.dp.toPx(), top - 34.dp.toPx())
                lineTo(c.x + 11.dp.toPx(), top - 34.dp.toPx())
                lineTo(c.x, top - 20.dp.toPx())
                close()
            }
            drawPath(pointer, Red)

            for (i in all.indices) {
                val d = i - pos.value
                if (abs(d) > 5.2f) continue
                val a = d * step
                val dir = Offset(sin(a), -cos(a))
                val deg = a * 180f / PI.toFloat()
                // Tick on the rim.
                drawLine(
                    (if (abs(d) < 0.5f) Red else dim.copy(alpha = (0.55f - 0.1f * abs(d)).coerceIn(0.06f, 0.55f))),
                    c + dir * (radius - 6.dp.toPx()), c + dir * (radius - (if (abs(d) < 0.5f) 20 else 14).dp.toPx()),
                    (if (abs(d) < 0.5f) 2.5f else 1.5f).dp.toPx(), StrokeCap.Round,
                )
                if (i == lastIndex) drawCircle(Amber, 4.dp.toPx(), c + dir * (radius - 26.dp.toPx()))
                val near = (1f - abs(d)).coerceIn(0f, 1f)
                val text = plain(all[i])
                val layout = measurer.measure(
                    text,
                    TextStyle(
                        fontFamily = Display, fontWeight = if (near > 0.5f) FontWeight.ExtraBold else FontWeight.Bold,
                        fontSize = (20f + 16f * near).sp,
                        color = (if (near > 0.5f) ink else dim).copy(alpha = (1f - 0.19f * abs(d)).coerceIn(0.07f, 1f)),
                    ),
                )
                val at = c + dir * labelR
                rotate(deg, at) {
                    drawText(
                        layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f),
                        shadow = if (near > 0.5f) androidx.compose.ui.graphics.Shadow(Red.copy(alpha = 0.8f * near), Offset.Zero, 22f) else null,
                    )
                }
            }
        }
    }
}
