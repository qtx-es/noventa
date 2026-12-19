package app.noventa

import androidx.activity.compose.BackHandler
import app.noventa.res.*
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBars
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
import org.jetbrains.compose.resources.stringResource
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.foundation.layout.PaddingValues
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.delay
import kotlin.random.Random
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.drawLayer

internal val Red = Color(0xFFFF4B2B)
internal val Ember = Color(0xFFFF8F3D)
internal val Amber = Color(0xFFFFA23A)
internal val Lime = Color(0xFF9BF05A)
internal val Mint = Color(0xFF2EDC6E)

/** One figure of a set that can be changed. */
private enum class Field { RIGHT, LEFT, WEIGHT }

/** A drag that brings the sheet out: it starts, follows, ends. */
private interface Pull {
    fun begin()
    fun drag(dy: Float)
    fun end()
}

/** The screen behind, kept as a live picture so that a sheet in a window of its own can frost it. */
private val LocalBackdrop = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.ui.graphics.layer.GraphicsLayer?> { null }

/**
 * The dial sheet is a layer of the screen itself, not a window: a finger dragging up from the figures brings it out as it
 * goes, and past a point it comes out whole. The page in the middle hands over what goes in it.
 */
private class SheetPortal(private val scope: kotlinx.coroutines.CoroutineScope) {
    var content by mutableStateOf<(@Composable (Field) -> Unit)?>(null)
    var start by mutableStateOf(Field.RIGHT)
    val reveal = Animatable(0f)
    var height by androidx.compose.runtime.mutableFloatStateOf(1000f)
    var backdropAt by mutableStateOf(Offset.Zero)
    private var shown = 0f
    /** How far out it is, 0 to 1, as the finger last left it. */
    val level get() = shown

    fun open(field: Field = start) {
        start = field
        shown = 1f
        scope.launch { reveal.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 380f)) }
    }
    fun close() {
        shown = 0f
        scope.launch { reveal.animateTo(0f, tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    }
    /** A finger has gone down to pull it out from [field]. */
    fun begin(field: Field) {
        start = field
        shown = reveal.value.coerceAtLeast(0.002f)
        val at = shown
        scope.launch { reveal.snapTo(at) }
    }
    /** Follows the finger: [dy] is how far it moved down, so up brings the sheet out. */
    fun drag(dy: Float) {
        shown = (shown - dy / height).coerceIn(0.002f, 1f)
        val at = shown
        scope.launch { reveal.snapTo(at) }
    }
    /** Let go: out whole past [point], else back in. */
    fun release(point: Float) { if (shown > point) open() else close() }
}

private val LocalSheetPortal = androidx.compose.runtime.staticCompositionLocalOf<SheetPortal?> { null }

/** Fine grain, tiled: a small square of grey specks. */
private val NOISE: androidx.compose.ui.graphics.ShaderBrush by lazy {
    val side = 96
    val random = Random(7)
    val pixels = IntArray(side * side) { val g = random.nextInt(256); (0xFF shl 24) or (g shl 16) or (g shl 8) or g }
    val bitmap = android.graphics.Bitmap.createBitmap(pixels, side, side, android.graphics.Bitmap.Config.ARGB_8888)
    androidx.compose.ui.graphics.ShaderBrush(
        androidx.compose.ui.graphics.ImageShader(
            bitmap.asImageBitmap(), androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated,
        ),
    )
}

/**
 * A session one set at a time: a ring that shows how this set compares with the
 * last one, the figures to adjust, and a press that has to be held to write it down.
 */
@Composable
fun FocusScreen(model: TrackViewModel, date: LocalDate, workout: Workout, onClose: () -> Unit) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    val steps = workout.steps
    val color = workoutColor(workout.id)
    fun filled(i: Int) = model.data.entry(date, setKey(workout, steps[i].exercise, steps[i].round)).isDone
    // The figure moving inside the ring, on or off for every set.
    val prefs = remember { context.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE) }
    var animated by remember { mutableStateOf(prefs.getBoolean("focus_anim", true)) }
    var start by rememberSaveable(date.toString(), workout.id) {
        mutableIntStateOf(steps.indices.firstOrNull { !filled(it) } ?: 0)
    }
    // The sets are leaves of a cover flow: a finger moves between them as it would between the days of a week.
    val pager = rememberPagerState(initialPage = start.coerceIn(0, steps.size - 1)) { steps.size }
    val index = pager.currentPage
    LaunchedEffect(index) { start = index }
    BackHandler(onBack = onClose)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    // What logs the set on show: the page in the middle hands over its way of writing itself down.
    val saver = remember { object { var run: (() -> Unit)? = null } }
    // On logging a set: a burst of confetti from the foot, and the ring lit bright green.
    var burst by remember { mutableIntStateOf(0) }
    val glow = remember { Animatable(0f) }
    val logged = {
        saver.run?.invoke()
        burst++
        scope.launch { glow.snapTo(1f); glow.animateTo(0f, tween(1500)) }
        scope.launch {
            if (index < steps.size - 1) {
                delay(1000)
                pager.animateScrollToPage(index + 1)
            } else {
                // The last set done: the session is done too, once the confetti has had its moment.
                model.update { all -> all.withDay(date) { it.copy(done = it.done + workout.id) } }
                delay(1500)
                onClose()
            }
        }
        Unit
    }

    // A set already written down can be cleared again: the bar says so, and held, it empties the set.
    val currentDone = filled(index)
    val reset = {
        val step = steps[index]
        model.update { all ->
            all.withEntry(date, setKey(workout, step.exercise, step.round), SetEntry())
                .withDay(date) { it.copy(done = it.done - workout.id) }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        Unit
    }

    val backdrop = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val portal = remember { SheetPortal(scope) }
    androidx.compose.runtime.CompositionLocalProvider(LocalBackdrop provides backdrop, LocalSheetPortal provides portal) {
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().onGloballyPositioned { portal.backdropAt = it.positionInWindow() }.drawWithContent {
            backdrop.record(androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())) { this@drawWithContent.drawContent() }
            drawLayer(backdrop)
        },
    ) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) {
                Text("‹ " + vocab.workoutName(workout.id), style = MaterialTheme.typography.titleMedium)
            }
            Box(Modifier.weight(1f))
            Text("${index + 1} / ${steps.size}", style = MaterialTheme.typography.headlineSmall)
        }
        Box(Modifier.padding(horizontal = 20.dp)) { Segments(steps.size, index, ::filled, color) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        HorizontalPager(
            pager,
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 28.dp),
            beyondViewportPageCount = 1,
        ) { page ->
            val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
            val near = 1f - offset.absoluteValue.coerceIn(0f, 1f)
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    // The same turn as the leaves of the week: those away from the middle are smaller, dimmer and turned.
                    val scale = 0.86f + 0.14f * near
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.3f + 0.7f * near
                    // Each drawing is dimmed on its own, so nothing is cut to the size of the page: the halo spills over.
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                    rotationY = (offset * -30f).coerceIn(-45f, 45f)
                    cameraDistance = 14f * density.density
                },
            ) {
                StepPage(
                    model, date, workout, steps[page], page, steps.size,
                    current = page == pager.currentPage,
                    glow = { glow.value },
                    register = { saver.run = it },
                    animated = animated,
                    onAnimated = { animated = it; prefs.edit().putBoolean("focus_anim", it).apply() },
                )
            }
        }
        // One long bar at the foot: held for a second, it logs the set.
        val high = if (isShort()) 50.dp else 62.dp
        HoldButton(
            stringResource(if (currentDone) Res.string.reset_set else Res.string.done),
            Modifier.padding(start = 20.dp, end = 20.dp, top = if (isShort()) 8.dp else 12.dp, bottom = if (isShort()) 6.dp else 14.dp).fillMaxWidth().height(high),
            onHold = if (currentDone) reset else logged,
        )
    }
    ConfettiBurst(burst, Modifier.fillMaxSize())
    SheetLayer(portal)
    }
    }
}

/** The sheet, over everything: dimming the screen as it comes out, taken back by a tap outside, by back, or by dragging it down. */
@Composable
private fun SheetLayer(portal: SheetPortal) {
    val reveal = portal.reveal.value
    val content = portal.content
    if (reveal <= 0.001f || content == null) return
    BackHandler { portal.close() }
    // The wheel runs on to the edge of the screen, under the navigation bar, so the layer is made that much taller.
    val bar = androidx.compose.foundation.layout.WindowInsets.navigationBars.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    val bartop = androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(androidx.compose.ui.platform.LocalDensity.current)
    Box(
        Modifier.fillMaxSize().layout { measurable, constraints ->
            val taller = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(constraints.maxWidth, constraints.maxHeight + bar + bartop))
            layout(constraints.maxWidth, constraints.maxHeight) { taller.place(0, -bartop) }
        },
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f * reveal))
                .pointerInput(Unit) { detectTapGestures { portal.close() } },
        )
        Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
            Box(
                Modifier.onSizeChanged { portal.height = it.height.toFloat() }
                    .graphicsLayer { translationY = (1f - portal.reveal.value) * size.height },
            ) { content(portal.start) }
        }
    }
}

/** A button that has to be held for [seconds] (one) to count: it fills as it is held, and lets go if it is let go. */
@Composable
private fun HoldButton(label: String, modifier: Modifier, seconds: Float = 1f, onHold: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val current by androidx.compose.runtime.rememberUpdatedState(onHold)
    Box(
        modifier.clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(Red.copy(alpha = 0.32f), Ember.copy(alpha = 0.32f))))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val run = scope.launch {
                        progress.animateTo(1f, tween((seconds * 1000).toInt(), easing = LinearEasing))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        current()
                        progress.animateTo(0f, tween(500))
                    }
                    tryAwaitRelease()
                    // Let go too soon and it empties again.
                    if (progress.value < 1f && run.isActive) {
                        run.cancel()
                        scope.launch { progress.animateTo(0f, tween(250)) }
                    }
                })
            },
        Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(progress.value).align(Alignment.CenterStart)
                .background(Brush.horizontalGradient(listOf(Red, Ember))),
        )
        FitText(label, Modifier.padding(horizontal = 8.dp), color = Color.White)
    }
}

/** Confetti thrown up from the foot of the screen each time [trigger] goes up, falling back under its own weight. */
@Composable
private fun ConfettiBurst(trigger: Int, modifier: Modifier) {
    val t = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) { t.snapTo(0f); t.animateTo(1f, tween(2200, easing = LinearEasing)) }
    }
    Canvas(modifier) {
        if (t.value >= 1f) return@Canvas
        val palette = listOf(Color(0xFF39FF6A), Color(0xFFE2AE2B), Color(0xFFFF7A45), Color(0xFF5B9BFF), Color(0xFFE5539F), Color(0xFFFFF0B3), Color(0xFF3DDC84))
        val seconds = t.value * 2.2f
        val gravity = 1500.dp.toPx()
        val origin = Offset(size.width / 2f, size.height - 60.dp.toPx())
        for (i in 0 until 110) {
            fun n(salt: Int): Float {
                var x = i * 374761393 + salt * 668265263
                x = (x xor (x ushr 13)) * 1274126177
                x = x xor (x ushr 16)
                return (x and 0xFFFFFF) / 16777216f
            }
            // Thrown up in a fan, fast ones and slow ones.
            val angle = (-90f + (n(1) - 0.5f) * 150f) * PI.toFloat() / 180f
            val speed = (500f + 1000f * n(2)).dp.toPx()
            val x = origin.x + cos(angle) * speed * seconds * 0.8f
            val y = origin.y + sin(angle) * speed * seconds + 0.5f * gravity * seconds * seconds
            val alpha = (1f - ((t.value - 0.55f) / 0.45f).coerceIn(0f, 1f))
            if (alpha <= 0f || y > size.height + 20.dp.toPx()) continue
            rotate(360f * (seconds * (1f + 2f * n(3))) + n(4) * 360f, Offset(x, y)) {
                drawRect(
                    palette[i % palette.size].copy(alpha = alpha),
                    Offset(x - 3.dp.toPx(), y - 5.dp.toPx()),
                    Size((4f + 3f * n(5)).dp.toPx(), (7f + 5f * n(6)).dp.toPx()),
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
    current: Boolean,
    glow: () -> Float,
    register: (() -> Unit) -> Unit,
    animated: Boolean,
    onAnimated: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    val (exercise, round) = step
    val key = setKey(workout, exercise, round)
    val entry = model.data.entry(date, key)
    val last = model.data.previous(date, key)
    val before = last?.second
    val weight = model.data.unitSystem.weight
    val counts = if (exercise.seconds) SECONDS else REPS
    val weights = weights(weight)

    // What is shown is a draft: nothing is written until it is held.
    var reps by remember(key, entry.isDone) { mutableStateOf(entry.reps.ifBlank { before?.reps?.ifBlank { null } ?: plain(counts.usual) }) }
    var left by remember(key, entry.isDone) { mutableStateOf(entry.left.ifBlank { before?.left?.ifBlank { null } ?: reps }) }
    var load by remember(key, entry.isDone) {
        mutableStateOf(
            weight.shown(entry.weight).ifBlank { before?.weight?.ifBlank { null }?.let(weight::shown) ?: plain(weights.usual) },
        )
    }
    // What to ask of the next time: more or less, on the reps (both sides) and on the weight.
    var repsNote by remember(key, entry.isDone) { mutableStateOf(entry.repsNext) }
    var weightNote by remember(key, entry.isDone) { mutableStateOf(entry.weightNext) }
    val portal = LocalSheetPortal.current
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
    // The page in the middle is the one the bar at the foot writes down; leaving one with changes keeps them.
    androidx.compose.runtime.SideEffect { if (current) register(::save) }
    val dirtyNow by androidx.compose.runtime.rememberUpdatedState(dirty)
    val saveNow by androidx.compose.runtime.rememberUpdatedState(::save)
    LaunchedEffect(current) { if (!current && dirtyNow) saveNow() }

    val countLabel = stringResource(if (exercise.seconds) Res.string.seconds else Res.string.reps)
    val sideRight = stringResource(Res.string.side_right)
    val sideLeft = stringResource(Res.string.side_left)
    val weightLabel = stringResource(Res.string.weight)
    val optionalLabel = stringResource(Res.string.optional)
    fun fieldLabel(field: Field) = when (field) {
        Field.RIGHT -> if (exercise.sides) "$countLabel · $sideRight" else countLabel
        Field.LEFT -> "$countLabel · $sideLeft"
        Field.WEIGHT -> weightLabel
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
        if (exercise.sides) "$sideRight / $sideLeft" else null,
        if (exercise.seconds) countLabel else null,
        if (exercise.optional) optionalLabel else null,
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
                glow = if (current) glow else ({ 0f }),
                done = entry.isDone,
                overlay = {
                    if (hasFigure(exercise.name)) {
                        AnimationToggle(animated, stringResource(Res.string.focus_animation), Modifier.align(Alignment.TopEnd), onAnimated)
                    }
                },
            ) { compact ->
                val shownMoved by animateFloatAsState(moved.toFloat(), tween(450), label = "moved")
                val delta = if (movedBefore == null) null else moved - movedBefore
                val number = plain(shownMoved.toDouble(), 10)
                val unitText = when {
                    exercise.weighted -> stringResource(Res.string.moved, weight.symbol)
                    exercise.seconds -> stringResource(Res.string.focus_total_seconds)
                    else -> stringResource(Res.string.focus_total_reps)
                }
                val deltaText = when {
                    delta == null -> stringResource(Res.string.first_time)
                    abs(delta) < 0.001 -> stringResource(Res.string.matching, day)
                    else -> (if (delta > 0) "▲ " else "▼ ") + stringResource(Res.string.vs_date, plain(abs(delta), 10), day)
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
            vocab.exerciseName(exercise.name),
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
                    enabled = !entry.isDone,
                    onPull = if (portal == null) null else object : Pull {
                        override fun begin() = portal.begin(field)
                        override fun drag(dy: Float) = portal.drag(dy)
                        override fun end() = portal.release(0.25f)
                    },
                    onOpen = { portal?.open(field) },
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (isLandscape()) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp), Alignment.Center) { ring(Modifier.fillMaxSize()) }
                Column(Modifier.weight(1.2f).fillMaxHeight()) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.Center) { info() }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), Alignment.Center) { ring(Modifier.fillMaxSize()) }
                info()
            }
        }
    }

    // The page in the middle hands the portal its dial: the sheet shows it, out of any window.
    androidx.compose.runtime.SideEffect {
        if (current && portal != null) {
            portal.content = { first ->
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
                    onDismiss = { portal.close() },
                )
            }
        }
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
    glow: () -> Float,
    done: Boolean,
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
    // A set that is written down keeps its ring bright green.
    val settled by animateFloatAsState(if (done) 1f else 0f, tween(500), label = "settled")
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
                    // A set just written down lights the ring bright green.
                    // The burst when it is written down is the strongest; once done it settles to a quieter halo.
                    val burst = glow()
                    val lit = max(burst, settled)
                    val halo = max(burst, 0.6f * settled)
                    if (lit > 0.01f) {
                        val green = Color(0xFF39FF6A)
                        for (k in 1..5) drawArc(green, -90f, 360f, false, Offset(c.x - r, c.y - r), box, alpha = 0.42f * halo * (1f - (k - 1) / 5f) * (1f - (k - 1) / 5f), style = Stroke(stroke * (1f + 0.36f * k)))
                        drawArc(green, -90f, 360f, false, Offset(c.x - r, c.y - r), box, alpha = 0.95f * lit, style = Stroke(stroke))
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
    enabled: Boolean = true,
    onPull: Pull? = null,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // A set that is written down is left as it is: the card dims and does not open.
    val shade by animateFloatAsState(if (enabled) 1f else 0.4f, tween(300), label = "card")
    val now = parseNumber(value)
    val before = last?.let(::parseNumber)
    val delta = if (now != null && before != null) now - before else null
    Surface(
        onClick = onOpen,
        enabled = enabled,
        modifier = modifier.graphicsLayer { alpha = shade }
            // Dragging up from the card brings the dial out as the finger goes.
            .pointerInput(enabled, onPull) {
                if (enabled && onPull != null) detectVerticalDragGestures(
                    onDragStart = { onPull.begin() },
                    onVerticalDrag = { change, dy -> change.consume(); onPull.drag(dy) },
                    onDragEnd = { onPull.end() },
                    onDragCancel = { onPull.end() },
                )
            },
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
                    if (last != null) stringResource(Res.string.last_short, last + (unit?.let { " $it" } ?: "")) else "",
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
    val vocab = LocalNames.current
    val rightName = stringResource(Res.string.side_right)
    val leftName = stringResource(Res.string.side_left)
    fun tab(f: Field) = when (f) {
        Field.RIGHT -> if (Field.LEFT in fields) rightName else label(f)
        Field.LEFT -> leftName
        Field.WEIGHT -> label(f)
    }
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val backdrop = LocalBackdrop.current
    val portal = LocalSheetPortal.current
    val frosted = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val ground = colors.background
    var at by remember { mutableStateOf(Offset.Zero) }
    // Where the wheel is: a drag that starts on it, or near it, turns it and does not take the sheet down.
    var taking by remember { mutableStateOf(false) }
    var dialBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    // The wheel runs on under the navigation bar, down to the edge of the screen; the card's shadow sits in the margin above it.
    run {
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
                        delta == null -> stringResource(Res.string.first_time)
                        up -> "▲ " + stringResource(Res.string.vs_date, plain(delta!!), day)
                        down -> "▼ " + stringResource(Res.string.vs_date, plain(-delta!!), day)
                        else -> stringResource(Res.string.same_as, day)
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
                stringResource(Res.string.spin_hint),
                Modifier.fillMaxWidth().padding(top = if (short) 0.dp else 12.dp), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )
        }
        val notes: @Composable () -> Unit = {
            val buttons: @Composable (Modifier) -> Unit = { fill ->
                listOf(LESS to Res.string.next_less, MORE to Res.string.next_more).forEach { (kind, label) ->
                    val on = note(field) == kind
                    FitText(
                        stringResource(label),
                        fill.clip(CircleShape)
                            .background(if (on) Red else Color.Transparent)
                            .border(1.dp, if (on) Red else colors.outlineVariant, CircleShape)
                            .clickable { onNote(field, if (on) "" else kind) }
                            .padding(horizontal = 8.dp, vertical = if (short) 7.dp else 10.dp),
                        color = if (on) Color.White else colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (short) {
                Column(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { buttons(Modifier.fillMaxWidth()) }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { buttons(Modifier.weight(1f)) }
            }
        }
        val legend: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.End, Alignment.CenterVertically) {
                val ask = asked(field)
                if (ask.isNotEmpty()) {
                    Text(
                        (if (ask == MORE) "▲ " else "▼ ") + stringResource(if (ask == MORE) Res.string.asked_more else Res.string.asked_less),
                        Modifier.weight(1f), color = Ember, style = MaterialTheme.typography.bodySmall,
                    )
                }
                Box(Modifier.size(7.dp).clip(CircleShape).background(Amber))
                Text(
                    stringResource(Res.string.last_session), Modifier.padding(start = 6.dp),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                )
            }
        }
        val dial: @Composable () -> Unit = {
            Box(Modifier.onGloballyPositioned { dialBounds = it.boundsInWindow() }) {
                androidx.compose.runtime.key(field) {
                    Dial(scale(field).values, now, before, container) { onValue(field, plain(it)) }
                }
            }
        }
        // A close, soft shadow, kept in the margin above the card.
        Column(
            Modifier.fillMaxWidth().padding(top = 14.dp)
                .shadow(10.dp, sheetShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(sheetShape)
                .onGloballyPositioned { at = it.positionInWindow() }
                // Dragged down from anywhere but the wheel, the sheet follows the finger and goes. What the scrolling inside
                // leaves over (it is already at its top) is what takes the sheet down.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                            if (down != null) taking = !dialBounds.inflate(margin).contains(at + down.position)
                        }
                    }
                }
                .nestedScroll(remember(portal) {
                    object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                        private var pulling = false
                        override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                            // Already pulling it down: going back up gives it back before anything scrolls.
                            if (pulling && portal != null && available.y < 0f && portal.level < 1f) { portal.drag(available.y); return Offset(0f, available.y) }
                            return Offset.Zero
                        }
                        override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                            if (portal == null || !taking || source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) return Offset.Zero
                            if (available.y > 0f || pulling) {
                                if (!pulling) { pulling = true; portal.begin(portal.start) }
                                portal.drag(available.y)
                                return Offset(0f, available.y)
                            }
                            return Offset.Zero
                        }
                        override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                            if (!pulling) return androidx.compose.ui.unit.Velocity.Zero
                            pulling = false
                            portal?.release(0.75f)
                            return available
                        }
                    }
                }, null)
                .drawBehind {
                    // Frosted glass: the screen behind, blurred, then a tint of the card's colour, then fine grain.
                    val behind = backdrop
                    // The window is clear, so what is really behind would show through beside the blurred copy and double it:
                    // a base of the screen's own colour hides it first.
                    if (behind != null) drawRect(ground)
                    if (behind != null) {
                        frosted.renderEffect = if (android.os.Build.VERSION.SDK_INT >= 31) {
                            androidx.compose.ui.graphics.BlurEffect(48f, 48f, androidx.compose.ui.graphics.TileMode.Clamp)
                        } else null
                        frosted.record(androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())) {
                            val shift = at - (portal?.backdropAt ?: Offset.Zero)
                            translate(-shift.x, -shift.y) { drawLayer(behind) }
                        }
                        drawLayer(frosted)
                    }
                    drawRect(container.copy(alpha = if (behind != null) 0.8f else 0.965f))
                    drawRect(NOISE, alpha = 0.07f)
                    // A bright line along the top edge, where the glass catches the light.
                    drawRect(Color.White.copy(alpha = 0.10f), size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
                },
        ) {
        Box(
            Modifier.fillMaxWidth().height(48.dp),
            Alignment.Center,
        ) {
            Box(Modifier.size(32.dp, 4.dp).clip(CircleShape).background(colors.onSurfaceVariant.copy(alpha = 0.4f)))
        }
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
        val dialFont = Display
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
                        fontFamily = dialFont, fontWeight = if (near > 0.5f) FontWeight.ExtraBold else FontWeight.Bold,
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
