package app.noventa

import androidx.compose.ui.unit.Dp
import app.noventa.res.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.derivedStateOf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.asin
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.TextUnit
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CoroutineScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.BoxWithConstraints
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.Canvas
import androidx.compose.animation.Crossfade
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em

private const val MONTH_MID = 1200
private val HUB_ROOM = 76.dp

private fun monthCells(month: YearMonth): List<LocalDate?> =
    List(month.atDay(1).dayOfWeek.value - 1) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }

@Composable
fun CalendarScreen(
    model: TrackViewModel,
    onOpen: (LocalDate) -> Unit,
    /** The way in on today's leaf: straight to the session when only one is left to do. */
    onStart: (LocalDate) -> Unit,
    onNewCycle: () -> Unit,
    onGo: (Page) -> Unit,
) {
    val data = model.data
    val today = LocalDate.now()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(monthText)
    // Only the week is shown at first; the month opens from the heading.
    var expanded by rememberSaveable { mutableStateOf(false) }
    var weekText by rememberSaveable { mutableStateOf(today.with(DayOfWeek.MONDAY).toString()) }
    val weekStart = LocalDate.parse(weekText)

    val cells = monthCells(month)
    // The month is a pager of its own: dragging it goes to the previous or next month.
    val thisMonth = YearMonth.from(today)
    val monthPager = rememberPagerState(initialPage = MONTH_MID + ChronoUnit.MONTHS.between(thisMonth, month).toInt()) { MONTH_MID * 2 }
    val monthScope = rememberCoroutineScope()
    // Past the last day of a week, the week turns: the leaves slide away and the next ones slide in.
    val slide = remember { Animatable(0f) }
    // How far the pull has got towards turning the week: 0 at rest, 1 when letting go would turn it.
    val reach = remember { Animatable(0f) }
    var arrive by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    // The turn itself: 0 while the leaves are held by the finger, 1 once the new week's leaves have settled in.
    val turn = remember { Animatable(0f) }
    val monthClock = rememberClock(true)
    var toToday by remember { mutableIntStateOf(0) }
    // The day in the middle of the cover flow, whose weather also shows, faintly, behind Home.
    var centre by remember { mutableStateOf(today) }
    var turnDir by remember { mutableIntStateOf(0) }
    // When the turn is a run back to today rather than a step to the next week, the day it is heading for.
    var goal by remember { mutableStateOf<LocalDate?>(null) }
    val turnWeek: (Int, Float) -> Unit = { dir, _ ->
        monthScope.launch {
            turnDir = dir
            if (goal != null) reach.snapTo(1f)
            launch { slide.animateTo(0f, tween(560, easing = FastOutSlowInEasing)) }
            turn.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
            // The leaves that came in are exactly where the new week's pager starts, so the swap cannot be seen.
            arrive = if (dir < 0) 6 else 0
            weekText = (goal?.with(DayOfWeek.MONDAY) ?: LocalDate.parse(weekText).plusWeeks(dir.toLong())).toString()
            goal = null
            turn.snapTo(0f)
            reach.snapTo(0f)
            turnDir = 0
        }
    }
    // The heading follows the month as it turns past the middle, not when it has stopped.
    LaunchedEffect(monthPager.currentPage) {
        val m = thisMonth.plusMonths((monthPager.currentPage - MONTH_MID).toLong())
        if (m.toString() != monthText) monthText = m.toString()
    }
    LaunchedEffect(monthText, expanded) {
        val page = MONTH_MID + ChronoUnit.MONTHS.between(thisMonth, YearMonth.parse(monthText)).toInt()
        if (expanded && page != monthPager.currentPage) monthPager.scrollToPage(page)
    }
    val landscape = isLandscape()
    val density = LocalDensity.current
    // What is over the month when upright.
    var above by remember { mutableStateOf(0.dp) }

    // Which way the cube turns between week and month: true when the content goes down (a drag down opens the month).
    var cubeDown by remember { mutableStateOf(true) }
    val toggle = {
        cubeDown = !expanded
        if (expanded) {
            // Back to a week: this one if it is in the month, else the first.
            val inMonth = today.takeIf { YearMonth.from(it) == month } ?: month.atDay(1)
            weekText = inMonth.with(DayOfWeek.MONDAY).toString()
        } else {
            monthText = YearMonth.from(weekStart.plusDays(3)).toString()
        }
        expanded = !expanded
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        // The weather of the day in the middle, a haze behind everything else, changing as the leaves turn.
        val haze = if (expanded) today else centre
        // The fade holds its layers to their bounds, so the bounds themselves reach under the bars.
        val bars = WindowInsets.systemBars
        val top = bars.getTop(density)
        val foot = bars.getBottom(density)
        Crossfade(
            haze,
            Modifier.fillMaxSize().layout { measurable, constraints ->
                val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(constraints.maxWidth, constraints.maxHeight + top + foot))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, -top) }
            },
            animationSpec = tween(700), label = "haze",
        ) { day ->
            val kind = weatherOf(data, day, today)
            Canvas(
                // The sea of a day off is meant to stay far behind.
                Modifier.fillMaxSize().graphicsLayer { alpha = when (kind) { Weather.SKY -> 0.15f; Weather.CONFETTI, Weather.CONFETTI_SILVER -> 0.55f; Weather.NIGHT -> 0.7f; else -> 0.3f } },
            ) { drawWeather(kind, monthClock.value, wide = true) }
        }
        // Today's session still to do: flames rise from the foot of the screen, under the boxes, up to the leaf.
        val burning = !expanded && !landscape && centre == today && weatherOf(data, today, today) == Weather.FIRE
        val flames = animateFloatAsState(if (burning) 1f else 0f, tween(600), label = "bed").value
        if (flames > 0.01f) {
            val bars = WindowInsets.systemBars
            val foot = bars.getBottom(density)
            Canvas(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(200.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(constraints.maxWidth, constraints.maxHeight + foot))
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                    }
                    .graphicsLayer { alpha = flames; compositingStrategy = CompositingStrategy.ModulateAlpha },
            ) { drawFlameBed(monthClock.value, (200.dp + 0.dp).toPx()) }
        }
        // The month reaches the foot of the screen: its weeks share what is left, after
        // margins and the two heading rows. Too little, and it scrolls.
        val room = maxHeight - (if (isPhone()) 60.dp else 72.dp) - if (landscape) 0.dp else above + 12.dp + 76.dp + 22.dp
        // Each month is fitted to the room by its own number of weeks, so nothing is refitted when one comes to rest.
        val tallFor = { weeks: Int -> (room / weeks - 4.dp).coerceAtLeast(if (landscape) 44.dp else 52.dp) }

        // Home is made to fit the screen, week or month, so it never scrolls.
        Panes(firstWeight = if (isShort()) 0.75f else 0.33f, spacing = if (isShort()) 6 else 12, scrollable = false, first = {
            Column(
                Modifier.onSizeChanged { above = with(density) { it.height.toDp() } },
                verticalArrangement = Arrangement.spacedBy(if (isShort()) 6.dp else 12.dp),
            ) {
                // The name leads, large, at the left, on the line where the way back to Home is on other pages;
                // the week or month it is showing sits at the right of the block line, just under it.
                Column(
                    Modifier.layout { measurable, constraints ->
                        val up = 16.dp.roundToPx()
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height - up) { placeable.place(0, -up) }
                    },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Touching the name brings you back to today.
                    Text(
                        "NOVENTA",
                        Modifier.clip(RoundedCornerShape(8.dp)).clickable(
                            interactionSource = remember { MutableInteractionSource() }, indication = null,
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (expanded) {
                                // From the month, back to the cover flow of this week.
                                monthText = YearMonth.from(today).toString()
                                weekText = today.with(DayOfWeek.MONDAY).toString()
                                expanded = false
                            } else {
                                val thisWeek = today.with(DayOfWeek.MONDAY)
                                if (thisWeek == weekStart) toToday++
                                else {
                                    goal = today
                                    turnWeek(if (thisWeek.isBefore(weekStart)) -1 else 1, 0f)
                                }
                            }
                        },
                        maxLines = 1, softWrap = false, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 40.sp, lineHeight = 40.sp),
                    )
                    Box(Modifier.weight(1f))
                    // Which week or month is shown, at the far right of the name's line; touching it opens or closes the month.
                    Row(
                        Modifier.heightIn(min = 44.dp).clip(CircleShape).clickable(onClick = toggle).padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FitText(
                            (if (expanded) month.atDay(1).show("yLLLL") else weekStart.show("dMMM") + " – " + weekStart.plusDays(6).show("dMMM"))
                                .upper(),
                        )
                        // Drawn, not written: the heading font has no triangle, and a missing glyph shows as a box on the web.
                        val tint = MaterialTheme.colorScheme.primary
                        androidx.compose.foundation.Canvas(Modifier.padding(start = 8.dp).size(width = 11.dp, height = 7.dp)) {
                            val triangle = androidx.compose.ui.graphics.Path().apply {
                                if (expanded) { moveTo(0f, size.height); lineTo(size.width, size.height); lineTo(size.width / 2, 0f) }
                                else { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height) }
                                close()
                            }
                            drawPath(triangle, tint)
                        }
                    }
                    }
                BlockProgress(data, today, onNewCycle)
                }
                // Lying down, the left column has the room: the way to the other places goes there.
                if (landscape) Hub(onGo, columns = 2, modifier = Modifier.padding(top = 12.dp))
            }
        }, second = {
            // Week and month both float on the background, as leaves, and are not clipped: the leaves run on past the margins.
            Box {
                Column(Modifier.padding(if (expanded) 8.dp else 0.dp)) {
                    // Week and month swap with a turn of scale and fade, like the leaves of the cover flow.
                    AnimatedContent(
                        expanded,
                        // No fade of its own: each side turns in and out by itself, below.
                        transitionSpec = { (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false) },
                        label = "week-month",
                    ) { isMonth ->
                    // 0 while it is the one in view, 1 once it has gone.
                    val away by transition.animateFloat(transitionSpec = { tween(520, easing = FastOutSlowInEasing) }, label = "away") { st -> if (st == EnterExitState.Visible) 0f else 1f }
                    // Week and month are two faces of a cube that turns about a horizontal axis, up or down with the drag.
                    // The face going away leaves one way and the one coming in arrives from the other.
                    val leaving = isMonth != expanded
                    val way = if (cubeDown) 1f else -1f
                    Box(
                        Modifier.graphicsLayer {
                            val angle = away * (PI.toFloat() / 2f)
                            val r = size.height / 2f
                            val sign = if (leaving) 1f else -1f
                            // Each face's centre runs round a circle about the cube's axis, so the edges stay joined.
                            translationY = way * sign * r * sin(angle)
                            rotationX = way * sign * away * 90f
                            val depth = cos(angle)
                            scaleX = 0.82f + 0.18f * depth
                            scaleY = scaleX
                            alpha = 1f - 0.55f * away
                            cameraDistance = 16f * density.density
                        },
                    ) {
                    if (isMonth) {
                      Column(
                        // Dragging the month up or down folds it back to the week.
                        Modifier.pointerInput(Unit) {
                            var pulled = 0f
                            detectVerticalDragGestures(
                                onDragStart = { pulled = 0f },
                                onVerticalDrag = { _, dy ->
                                    pulled += dy
                                    if (pulled.absoluteValue > 56.dp.toPx()) { val down = pulled > 0f; pulled = Float.NaN; toggle(); cubeDown = down }
                                },
                            )
                        },
                      ) {
                        Row(Modifier.fillMaxWidth()) {
                            DayOfWeek.entries.forEach {
                                Text(
                                    it.localizedName(DayStyle.NARROW),
                                    Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        val density = LocalDensity.current
                        HorizontalPager(monthPager, Modifier.fillMaxWidth(), beyondViewportPageCount = 1, verticalAlignment = Alignment.Top) { page ->
                            val pageMonth = thisMonth.plusMonths((page - MONTH_MID).toLong())
                            // The same turn as the cover flow, but only felt while dragging: at rest it is flat.
                            val offset = (monthPager.currentPage - page) + monthPager.currentPageOffsetFraction
                            Column(
                                Modifier.graphicsLayer {
                                    val near = 1f - offset.absoluteValue.coerceIn(0f, 1f)
                                    val scale = 0.86f + 0.14f * near
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = 0.4f + 0.6f * near
                                    rotationY = (offset * -38f).coerceIn(-50f, 50f)
                                    cameraDistance = 14f * density.density
                                },
                            ) {
                                val tall = tallFor((monthCells(pageMonth).size + 6) / 7)
                                monthCells(pageMonth).chunked(7).forEach { week ->
                                    // The week we are in is set in a soft band.
                                    val here = week.contains(today)
                                    val band = RoundedCornerShape(16.dp)
                                    Row(
                                        Modifier.fillMaxWidth().then(
                                            if (here) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), band)
                                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), band)
                                            else Modifier,
                                        ),
                                    ) {
                                        (week + List(7 - week.size) { null }).forEach { date ->
                                            Box(Modifier.weight(1f).padding(3.dp)) {
                                                if (date != null) DayCell(data, date, date == today, tall, monthClock) { onOpen(date) }
                                            }
                                        }
                                    }
                                }
                                HabitLegend()
                            }
                        }
                      }
                    } else {
                      Column {
                        // Cover flow: the days of the week pass under a fixed centre, and the one in it is the chosen one.
                        val days = (0..6).map { weekStart.plusDays(it.toLong()) }
                        // Today if it is in the week; else the end the leaves were pulled in from.
                        val start = days.indexOf(today).takeIf { it >= 0 } ?: arrive
                        key(weekText) {
                            val pager = rememberPagerState(initialPage = start) { 7 }
                            val scope = rememberCoroutineScope()
                            LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { centre = days[it] } }
                            LaunchedEffect(toToday) { if (toToday > 0) pager.animateScrollToPage(start) }
                            BoxWithConstraints(
                                Modifier.fillMaxWidth().padding(top = 4.dp)
                                    // Reaches to the edges of the screen, past the margins of the page.
                                    .layout { measurable, constraints ->
                                        val extra = if (landscape) 0 else 12.dp.roundToPx()
                                        val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra))
                                        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
                                    }
                                    .graphicsLayer {
                                        translationX = slide.value
                                        alpha = 1f - (slide.value.absoluteValue / (120.dp.toPx())).coerceIn(0f, 0.8f)
                                    }
                                    // Dragging the leaves up or down brings the month out.
                                    .pointerInput(weekText) {
                                        var pulled = 0f
                                        detectVerticalDragGestures(
                                            onDragStart = { pulled = 0f },
                                            onVerticalDrag = { _, dy ->
                                                pulled += dy
                                                if (pulled.absoluteValue > 56.dp.toPx()) { val down = pulled > 0f; pulled = Float.NaN; toggle(); cubeDown = down }
                                            },
                                        )
                                    },
                            ) {
                                val side = (maxWidth * 0.70f).coerceAtMost(if (isShort()) 170.dp else if (landscape) 320.dp else 300.dp)
                                val density = LocalDensity.current
                                // As tall as the room allows, down to the boxes at the foot, with air above and below.
                                val leafHeight = (if (landscape) fullHeight - 88.dp else fullHeight - above - 170.dp).coerceAtLeast(side * 1.3f)
                                val sidePx = with(density) { side.toPx() }
                                HorizontalPager(
                                    pager,
                                    Modifier.fillMaxWidth()
                                    // The finger moves the leaves faster than itself, so a day passes with a short drag.
                                    .draggable(
                                        orientation = Orientation.Horizontal,
                                        state = rememberDraggableState { dx -> pager.dispatchRawDelta(-dx * 2.6f) },
                                        onDragStopped = { v ->
                                            val at = pager.currentPage + pager.currentPageOffsetFraction
                                            val target = (at - v * 2.6f / sidePx * 0.28f).roundToInt().coerceIn(0, 6)
                                            scope.launch { pager.animateScrollToPage(target, animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f)) }
                                        },
                                    )
                                    .graphicsLayer {
                                        // The week being left slides off the way the pull came from, and fades.
                                        val t = turn.value
                                        translationX = -turnDir * t * side.toPx() * 0.9f
                                        alpha = (1f - 1.4f * t).coerceAtLeast(0f)
                                    },
                                    contentPadding = PaddingValues(horizontal = (maxWidth - side) / 2),
                                    pageSize = PageSize.Fixed(side),
                                    // The leaves are tucked in towards the middle, so those two or three away must exist too.
                                    beyondViewportPageCount = 3,
                                    verticalAlignment = Alignment.CenterVertically,
                                    // The drag above moves it; the week ends at its first and last day.
                                    userScrollEnabled = false,
                                ) { page ->
                                    val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                                    val near = 1f - offset.absoluteValue.coerceIn(0f, 1f)
                                    val night = MaterialTheme.colorScheme.background
                                    Box(
                                        Modifier.padding(top = 20.dp, bottom = 20.dp).zIndex(near)
                                            .graphicsLayer {
                                                val scale = 0.74f + 0.26f * near
                                                scaleX = scale
                                                scaleY = scale
                                                // The sides turn away a little and tuck in behind the centre.
                                                rotationY = (offset * -34f).coerceIn(-50f, 50f)
                                                translationX = offset * side.toPx() * 0.40f
                                                cameraDistance = 14f * density.density
                                            }
                                            // The leaves away from the middle are dimmed, not made see-through, so the
                                            // one behind never shows through the one in front.
                                            .drawWithContent {
                                                drawContent()
                                                drawRoundRect(night.copy(alpha = 0.5f * (1f - near)), cornerRadius = CornerRadius(18.dp.toPx()))
                                            },
                                    ) {
                                        WeekPage(data, days[page], days[page] == today, side, leafHeight, onGo = { onStart(days[page]) }) {
                                            if (page == pager.currentPage) onOpen(days[page])
                                            else scope.launch { pager.animateScrollToPage(page) }
                                        }
                                    }
                                }

                                // Stretching past the end shows the leaves of the week it would go to; on letting go
                                // they carry on into place as the old week's leaves slide away.
                                val going by remember { derivedStateOf { reach.value > 0.01f || turnDir != 0 } }
                                val towards by remember { derivedStateOf { if (turnDir != 0) -turnDir else if (slide.value >= 0f) 1 else -1 } }
                                if (going) {
                                    (1..2).forEach { k ->
                                        // Pulling right goes back: the last days of the week before sit on the left.
                                        // The first leaf lands in the middle, the second beside it; going home, around today.
                                        val centre = goal ?: if (towards > 0) weekStart.minusDays(1) else weekStart.plusDays(7)
                                        val date = if (towards > 0) centre.minusDays(k - 1L) else centre.plusDays(k - 1L)
                                        // The further away, the longer the run in.
                                        val far = goal?.let { kotlin.math.abs(ChronoUnit.WEEKS.between(weekStart, it.with(DayOfWeek.MONDAY))).toInt().coerceIn(1, 4) } ?: 1
                                        Box(
                                            Modifier.align(Alignment.CenterStart)
                                                .offset { IntOffset((((maxWidth - side) / 2).toPx() - side.toPx() * towards * (k - turn.value)).roundToInt(), 0) }
                                                .padding(top = 20.dp, bottom = 20.dp)
                                                .zIndex(3f - k)
                                                .graphicsLayer {
                                                    val r = reach.value.coerceIn(0f, 1f)
                                                    val e = towards * (k - turn.value)
                                                    val near = 1f - e.absoluteValue.coerceIn(0f, 1f)
                                                    val sc = 0.74f + 0.26f * near
                                                    scaleX = sc
                                                    scaleY = sc
                                                    val coming = (r * 3f).coerceAtMost(1f) * (if (k == 1) 1f else 0.9f)
                                                    alpha = coming + (0.5f + 0.5f * near - coming) * turn.value
                                                    rotationY = (e * -34f).coerceIn(-50f, 50f)
                                                    // They come in from beyond the edge as the pull grows.
                                                    // Held back at the edge while pulling; on letting go they travel the whole way in.
                                                    translationX = e * side.toPx() * 0.40f - towards * side.toPx() * 0.9f * (1f + 0.6f * (far - 1)) * (1f - 0.5f * r) * (1f - turn.value)
                                                    cameraDistance = 14f * density.density
                                                },
                                        ) { WeekPage(data, date, date == today, side, leafHeight, onGo = {}) {} }
                                    }
                                }
                            }
                        }
                      }
                    }
                    }
                    }
                }
            }
            // Upright, the boxes to the other places are fixed to the foot; this leaves them room at the end.
            if (!landscape) Spacer(Modifier.height(HUB_ROOM))
        })
        if (!landscape) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), Alignment.BottomCenter) {
                val block = data.cycleOn(today)
                PageBar(Page.HOME, onGo, block?.weeks ?: 0, block?.dayIndex(today) ?: 0, data.todayPending(today))
            }
        }
    }
}

/** Where the block stands: its name and week, and how far in. Without a block, the way to make one. */
/** A session left to do today. */
internal fun AppData.todayPending(today: LocalDate): Boolean = workoutsOn(today).let { it.isNotEmpty() && !day(today).done.containsAll(it) }

/** The ring of the app's icon: [weeks] segments, those gone lit, the current one filling with the days of it. */
@Composable
internal fun WeeksRing(weeks: Int, dayIndex: Int, modifier: Modifier = Modifier, off: Color = Color(0xFF3A3D47), lit: Color? = null) {
    val litColor = lit
    val current = dayIndex / 7
    val inWeek = (dayIndex % 7 + 1) / 7f
    Canvas(modifier) {
        val w = 3.5.dp.toPx()
        val box = Size(size.width - w, size.height - w)
        val gap = 360f / weeks * 0.36f
        val sweep = 360f / weeks - gap
        for (i in 0 until weeks) {
            val start = -90f + i * 360f / weeks + gap / 2f
            drawArc(off, start, sweep, false, Offset(w / 2f, w / 2f), box, style = Stroke(w, cap = StrokeCap.Round))
            val part = if (i < current) 1f else if (i == current) inWeek else 0f
            if (part > 0f) drawArc(if (litColor != null) androidx.compose.ui.graphics.SolidColor(litColor) else Brush.linearGradient(listOf(Ember, Red)), start, sweep * part, false, Offset(w / 2f, w / 2f), box, style = Stroke(w, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun BlockProgress(data: AppData, today: LocalDate, onNewCycle: () -> Unit, trailing: @Composable () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    val cycle = data.cycleOn(today)
    if (cycle != null) {
        val day = cycle.dayIndex(today)!!
        // The ring of the icon, one segment to a week: the weeks gone are lit, the week in hand fills day by day.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WeeksRing(cycle.weeks, day, Modifier.size(36.dp))
            Text(
                stringResource(Res.string.block_week, cycle.name, day / 7 + 1, cycle.weeks),
                Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )
            trailing()
        }
    } else if (data.cycles.isEmpty()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { trailing() }
        Box(
            Modifier.fillMaxWidth().height(46.dp).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Red, Ember))).clickable(onClick = onNewCycle),
            Alignment.Center,
        ) { Text(stringResource(Res.string.create_block), style = MaterialTheme.typography.titleMedium, color = Color.White) }
    }
}

/** A fixed moment of the twenty-second loop, for what is not to move. */
private const val STILL = 3f

@Composable
private fun DayCell(data: AppData, date: LocalDate, isToday: Boolean, tall: Dp, clock: State<Float>, onClick: () -> Unit) {
    val ids = data.workoutsOn(date)
    val day = data.day(date)
    val done = day.done
    val vocab = LocalNames.current
    val colors = MaterialTheme.colorScheme
    val color = mainWorkout(ids)?.let(::workoutColor) ?: colors.outline
    val complete = ids.isNotEmpty() && done.containsAll(ids)
    val partial = !complete && ids.any { it in done }
    val shape = RoundedCornerShape(12.dp)
    // The same weather and gold as the leaves of the week.
    val planned = data.cycleOn(date) != null
    val past = date.isBefore(LocalDate.now())
    val rest = ids.isEmpty() && planned
    val golden = (complete || rest) && day.food == true && day.alcoholFree == true

    // A small leaf of the same tear-off calendar as the week: a coloured head, a lit edge for today.
    var modifier = Modifier.fillMaxWidth().height(tall)
                .clip(shape)
        .background(colors.surface)
        .background(if (complete) Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.12f))) else Brush.verticalGradient(listOf(color.copy(alpha = if (ids.isEmpty()) 0f else 0.20f), color.copy(alpha = if (ids.isEmpty()) 0f else 0.08f))))
        .drawBehind {
            // Only today and the perfect days keep moving; the rest of the month rests, so the eye has somewhere to go.
            val t = if (isToday || golden) clock.value else STILL
            when {
                ids.isEmpty() -> if (planned) drawSky(t) else drawNight(t)
                complete -> drawConfetti(t, silver = !golden)
                past -> drawSleep(t)
                isToday -> drawFire(t)
                else -> drawEmbers(t)
            }
        }
        // A perfect day is gold all through in the calendar, where the leaf is small.
        .then(if (golden) Modifier.background(Brush.verticalGradient(listOf(Gold.copy(alpha = 0.5f), Gold.copy(alpha = 0.2f)))) else Modifier)
        .clickable(onClick = onClick)
        .drawWithContent {
            drawContent()
            if (golden) { drawGoldSheen(clock.value); drawGoldSheen(clock.value) }
            if (complete || golden) drawGoldEdge(if (golden) clock.value * 90f else 40f, 12.dp.toPx(), (if (golden) 2.5.dp else 1.5.dp).toPx(), silver = !golden)
        }
    if (partial) modifier = modifier.border(2.dp, color, shape)
    // Today still to do burns like hot metal, as in the week, so it is never mistaken for a silver finished day.
    if (isToday && ids.isNotEmpty() && !complete) modifier = modifier.border(2.5.dp, Brush.verticalGradient(listOf(Color(0xFF9E1E0A), Color(0xFFE5481A), Color(0xFFFF9A2E), Color(0xFFFFD36B))), shape)
    else if (isToday) modifier = modifier.border(2.5.dp, colors.onSurface, shape)

    // How much a cell says depends on its size.
    val short = tall < 62.dp
    // Under this, the two dots go down the corner instead of taking a line.
    val tight = tall < 78.dp
    val roomy = tall >= 96.dp && LocalWindowInfo.current.containerSize.let { minOf(it.width, it.height) } / LocalDensity.current.density >= 600
    val text = colors.onSurface
    val size = if (roomy) 13.sp else if (tight) 9.5.sp else 11.sp
    val head = if (roomy) 14.dp else if (tight) 7.dp else 9.dp
    Box(modifier) {
        Box(
            Modifier.fillMaxWidth().height(head)
                .background(if (golden) Gold.copy(alpha = 0.9f) else if (complete) color.copy(alpha = 0.55f) else if (ids.isEmpty()) colors.surfaceVariant else color),
        )
        Column(
            Modifier.fillMaxWidth().padding(top = head + if (roomy) 4.dp else 1.dp, start = 2.dp, end = 2.dp),
            Arrangement.Top,
            Alignment.CenterHorizontally,
        ) {
            Text(
                date.dayOfMonth.toString(),
                color = text,
                style = MaterialTheme.typography.run {
                    if (roomy) titleLarge else if (tight) titleMedium.copy(fontSize = 15.sp, lineHeight = 18.sp) else titleMedium
                },
            )
            // Whole names where they fit; short ones, two to a line, where height is scarce.
            val names = if (roomy) ids.map { vocab.workoutName(it) } else ids.map { vocab.workoutShort(it) }
            val lines = if (short || tight && names.size > 2) names.chunked(2).map { it.joinToString(" ") } else names
            lines.take(3).forEach {
                Text(
                    it,
                    color = text,
                    fontSize = size,
                    lineHeight = size * if (tight) 1.15f else 1.2f,
                    textAlign = TextAlign.Center,
                    maxLines = if (roomy) 2 else 1,
                    overflow = if (roomy) TextOverflow.Ellipsis else TextOverflow.Clip,
                )
            }
        }
        // The two habit dots sit at the foot of every cell, at the same height.
        if (day.food != null || day.alcoholFree != null) {
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = if (roomy) 9.dp else 6.dp), horizontalArrangement = Arrangement.spacedBy(if (tight) 4.dp else 5.dp)) {
                HabitDot(day.food, if (roomy) 12 else if (tight) 7 else 8)
                HabitDot(day.alcoholFree, if (roomy) 12 else if (tight) 7 else 8)
            }
        }
    }
}

/** What the two dots at the foot of a cell mean: the first is food, the second alcohol. */
@Composable
private fun HabitLegend() {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(true to Res.string.ate_well, false to Res.string.ate_badly, true to Res.string.no_alcohol, false to Res.string.drank).forEach { (good, label) ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                HabitDot(good, 8)
                FitText(stringResource(label), Modifier.weight(1f), color = quiet, style = MaterialTheme.typography.labelSmall, minSize = 7f)
            }
        }
    }
}

/** One day as a leaf of a tear-off calendar: a coloured head with the weekday, the date big, the sessions below. */
@Composable
/** A leaf of the cover flow: the whole day on it, each session with its progress and the habits. */
private fun WeekPage(data: AppData, date: LocalDate, isToday: Boolean, side: Dp, height: Dp, onGo: () -> Unit, onClick: () -> Unit) {
    val ids = data.workoutsOn(date)
    val day = data.day(date)
    val vocab = LocalNames.current
    val colors = MaterialTheme.colorScheme
    val color = mainWorkout(ids)?.let(::workoutColor) ?: colors.outline
    val complete = ids.isNotEmpty() && day.done.containsAll(ids)
    val partial = !complete && ids.any { it in day.done }
    val shape = RoundedCornerShape(18.dp)
    val deep = Color(color.red * 0.7f, color.green * 0.65f, color.blue * 0.75f)
    val ink = colors.onSurface
    val quiet = colors.onSurfaceVariant
    val roomy = side >= 130.dp
    // On the leaf of a cover flow, with room to spare, everything grows.
    val big = side >= 170.dp
    // Beyond the size it was drawn for, the contents grow with the leaf.
    // A taller leaf lets everything on it grow a little.
    val grow = ((height / side) / 1.5f).coerceIn(1f, 1.3f)
    val k = (if (big) (side.value / 204f).coerceIn(1f, 1.3f) else 1f) * 0.78f * grow

    // How far the day is: the sets done over the sets it has, or the sessions when it has none to count.
    val progress = ids.mapNotNull { WORKOUTS[it] }.map { setProgress(data, date, it) }
    val sets = progress.sumOf { it.second }
    val shown = if (sets > 0) progress.sumOf { it.first } else ids.count { it in day.done }
    val of = if (sets > 0) sets else ids.size
    val fraction = if (complete) 1f else if (of == 0) 0f else shown.toFloat() / of
    // Today's leaf breathes until it is done: it swells and glows, then eases back.
    val beating = isToday && ids.isNotEmpty() && !complete
    val beat = rememberBreath(beating)
    val glint = rememberSpin(complete || (ids.isEmpty() && data.cycleOn(date) != null && day.food == true && day.alcoholFree == true))
    // A day off inside a round gets a bright sky; a day outside any round, a street lamp in the rain.
    val planned = data.cycleOn(date) != null
    // Every leaf has its own quiet weather: confetti for a finished day, rain for a missed one, embers for the days
    // to come and embers with a low fire for today.
    val past = date.isBefore(LocalDate.now())
    val clock = rememberClock(true)
    // A finished day that was also eaten well and alcohol-free is lit all over in gold.
    val golden = (complete || (ids.isEmpty() && planned)) && day.food == true && day.alcoholFree == true

    var modifier = Modifier.width(side).height(height)
        .then(
            if (beating) Modifier
                .graphicsLayer {
                    val b = beat.value
                    scaleX = 1f + 0.025f * b
                    scaleY = 1f + 0.025f * b
                }
                .drawBehind {
                    // The rim gives off a warm halo that swells with the breath: faint and red at the top, where the card is
                    // cool, hot orange at the foot, where the flames lick up from.
                    val glow = 0.4f + 0.6f * beat.value
                    // Many thin rings, each fainter than the last, so it fades out rather than stepping.
                    val steps = 16
                    for (i in 0 until steps) {
                        val t = i / (steps - 1f)
                        val grow = (1f + 15f * t).dp.toPx()
                        val fade = (1f - t) * (1f - t)
                        drawRoundRect(
                            Brush.verticalGradient(
                                listOf(Color(0xFFB3200A).copy(alpha = 0.10f * fade * glow), Color(0xFFFF6A1A).copy(alpha = 0.22f * fade * glow), Color(0xFFFFB030).copy(alpha = 0.34f * fade * glow)),
                                -grow, size.height + grow,
                            ),
                            Offset(-grow, -grow), Size(size.width + 2 * grow, size.height + 2 * grow),
                            CornerRadius(18.dp.toPx() + grow), style = Stroke(2.4.dp.toPx()),
                        )
                    }
                }
            // No elevation shadows: on a turned leaf they come out as dark slabs beside it.
            else Modifier,
        )
        .clip(shape)
        .background(colors.surface)
        .background(
            // Done: the day's colour warmed toward bronze at the head, deepening to a dark gold at the foot.
            if (complete && !golden) Brush.verticalGradient(listOf(Color(0xFFB8C0CC).copy(alpha = 0.30f), Color(0xFF8A93A3).copy(alpha = 0.12f), Color(0xFF3F4652).copy(alpha = 0.30f)))
            else if (complete) Brush.verticalGradient(listOf(Color(0xFFD9A021).copy(alpha = 0.32f), Color(0xFFB07A10).copy(alpha = 0.12f), Color(0xFF6B4A08).copy(alpha = 0.30f)))
            else Brush.verticalGradient(listOf(color.copy(alpha = if (ids.isEmpty()) 0f else 0.20f), color.copy(alpha = if (ids.isEmpty()) 0f else 0.08f))),
        )
        .then(
            Modifier.drawBehind {
                val t = clock.value
                when {
                    ids.isEmpty() -> if (planned) drawSky(t) else drawNight(t)
                    complete -> {
                        // A warm light behind the date, breathing slowly, then the confetti.
                        val breath = 0.5f + 0.5f * sin(2f * PI.toFloat() * t / 7f)
                        drawRect(Brush.radialGradient(listOf((if (golden) Color(0xFFFFC83D) else Color(0xFFD5DCE8)).copy(alpha = 0.20f + 0.08f * breath), Color.Transparent), Offset(size.width / 2f, size.height * 0.27f), size.width * 0.8f))
                        drawConfetti(t, silver = !golden)
                    }
                    past -> drawSleep(t)
                    isToday -> drawFire(t)
                    else -> drawEmbers(t)
                }
            },
        )
        .clickable(onClick = onClick)
        .drawWithContent {
            drawContent()
            if (golden) drawGoldSheen(clock.value)
            if (complete || golden) drawGoldEdge(glint.value, 18.dp.toPx(), 2.dp.toPx(), silver = !golden)
        }
    if (partial) modifier = modifier.border(2.dp, color, shape)
    if (beating) {
        // A day still to do burns: the rim is hot metal, dark red at the head and glowing yellow-orange at the foot.
        modifier = modifier.border(2.dp, Brush.verticalGradient(listOf(Color(0xFF9E1E0A), Color(0xFFE5481A), Color(0xFFFF9A2E), Color(0xFFFFD36B))), shape)
    } else if (isToday) modifier = modifier.border(2.5.dp, colors.onSurface, shape)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // The head of the leaf, with two binding holes.
        Box(
            Modifier.fillMaxWidth().height(if (big) 38.dp else if (roomy) 30.dp else 24.dp)
                .background(
                    if (complete) (if (golden) Color(0xFFC9962A) else Color(0xFF7D8696))
                    else if (ids.isEmpty()) colors.surfaceVariant
                    // A day gone by with nothing done is cooled toward the night of its scene.
                    else if (past) lerp(color, Color(0xFF3B4A66), 0.4f)
                    else color,
                ),
            Alignment.Center,
        ) {
            Text(
                date.dayOfWeek.localizedName(DayStyle.SHORT_FORMAT).upper(),
                color = if (ids.isEmpty() && !complete) colors.onSurfaceVariant else Color.White,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.SpaceBetween) {
                repeat(2) { Box(Modifier.size(5.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape)) }
            }
        }
        // The date sits in a ring that fills as the day gets done.
        val ring = if (big) 126.dp * k else if (roomy) 80.dp else 64.dp
        Box(
            Modifier.padding(top = if (big) 14.dp * grow else 4.dp).size(ring).drawBehind {
                if (ids.isNotEmpty()) {
                    val w = 4.dp.toPx()
                    val inset = w / 2 + 2.dp.toPx()
                    val box = Size(size.width - 2 * inset, size.height - 2 * inset)
                    if (isToday && !complete) {
                        // Today's ring is lit like hot metal, with a halo that breathes.
                        val breath = 0.5f + 0.5f * sin(2f * PI.toFloat() * clock.value / 3f)
                        for (i in 5 downTo 1) drawArc(Color(0xFFFF8A2E).copy(alpha = (0.05f + 0.03f * breath) * (6 - i) / 2f), -90f, 360f, false, Offset(inset, inset), box, style = Stroke(w + i * 3.dp.toPx()))
                        drawArc(Color(0xFFFFB347).copy(alpha = 0.75f + 0.2f * breath), -90f, 360f, false, Offset(inset, inset), box, style = Stroke(w))
                    } else drawArc(color.copy(alpha = 0.22f), -90f, 360f, false, Offset(inset, inset), box, style = Stroke(w))
                    if (fraction > 0f) drawArc(if (complete) (if (golden) Color(0xFFFFC83D) else Mint) else color, -90f, 360f * fraction, false, Offset(inset, inset), box, style = Stroke(w, cap = StrokeCap.Round))
                }
            },
            Alignment.Center,
        ) {
        Text(
                date.dayOfMonth.toString(),
                color = ink,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (big) (if (isToday) 98.sp * k else 80.sp * k) else if (roomy) (if (isToday) 60.sp else 46.sp) else (if (isToday) 45.sp else 38.sp),
                    lineHeight = if (big) (if (isToday) 102.sp * k else 84.sp * k) else if (roomy) (if (isToday) 64.sp else 50.sp) else (if (isToday) 46.sp else 40.sp),
                    // Today's number glows.
                    shadow = if (isToday) Shadow(Color.White.copy(alpha = 0.9f), Offset.Zero, 28f) else if (complete) Shadow(Color(0xFFFFD36B).copy(alpha = 0.55f), Offset.Zero, 22f) else null,
                ),
            )
        }
        // The day's sessions and habits, kept quiet: small type, hairline bars, nothing boxed.
        Column(
            // Centred between the number and what is below: the banner of a finished day, or where today's "bring it" goes
            // (kept free on the other days of the round too, so the titles sit at the same height).
            Modifier.fillMaxWidth().weight(1f).padding(
                start = 22.dp, end = 22.dp, top = 12.dp,
                bottom = if (ids.isNotEmpty() && !complete && !beating && roomy) 28.dp + (if (big) 38.dp * k else 28.dp) + 14.dp else 0.dp,
            ),
            verticalArrangement = if (ids.isNotEmpty()) Arrangement.spacedBy(12.dp, Alignment.CenterVertically) else Arrangement.spacedBy(12.dp),
        ) {
            if (ids.isEmpty() && planned) {
                Text(stringResource(Res.string.week_rest), Modifier.fillMaxWidth(), color = quiet, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            }
            ids.mapNotNull { WORKOUTS[it] }.forEach { workout ->
                val tint = workoutColor(workout.id)
                val (filled, total) = setProgress(data, date, workout)
                val finished = workout.id in day.done
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Not started: the title stands alone, centred and larger.
                    val bare = total == 0 && !finished
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            vocab.workoutName(workout.id), Modifier.weight(1f),
                            color = ink.copy(alpha = 0.92f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                            textAlign = if (bare) TextAlign.Center else TextAlign.Start,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (bare) (if (big) 26.sp else 22.sp) else 17.sp,
                                lineHeight = if (bare) (if (big) 29.sp else 25.sp) else 19.sp,
                            ),
                        )
                        if (finished) Text("✓", Modifier.padding(start = 8.dp), color = GOOD, style = MaterialTheme.typography.labelLarge)
                        else if (total > 0) Text("$filled/$total", Modifier.padding(start = 8.dp), color = quiet, style = MaterialTheme.typography.labelMedium)
                    }
                    if (total > 0) {
                        Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(tint.copy(alpha = 0.18f))) {
                            Box(Modifier.fillMaxWidth(if (finished) 1f else filled.toFloat() / total).height(2.dp).background(if (finished) GOOD else tint, CircleShape))
                        }
                    }
                }
            }
            if (day.food != null || day.alcoholFree != null) {
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    day.food?.let { HabitNote(stringResource(if (it) Res.string.ate_well else Res.string.ate_badly), it) }
                    day.alcoholFree?.let { HabitNote(stringResource(if (it) Res.string.no_alcohol else Res.string.drank), it) }
                }
            }
        }
        // A finished day says so at the foot, where today's way in would be.
        if (complete) GoldBanner(stringResource(Res.string.completed).upper(), golden, Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp))
        // Today: the exercises of all its sessions, mixed, drifting past between what is to do and the way in.
        if (isToday && ids.isNotEmpty()) ExerciseDrift(ids)
        // Today's way in, on the leaf itself: just silver lettering, no button.
        if (beating && roomy) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().clickable(onClick = onGo).padding(bottom = 14.dp, top = 6.dp), Alignment.Center) {
                SilverText(stringResource(Res.string.bring_it), if (big) 38.sp * k else 28.sp)
            }
        }
    }
}

/**
 * A bed of flames licking up from the foot of the screen: three layers of tongues, the big red ones behind and the small
 * yellow ones in front, with sparks rising from them. [reach] is how high the tallest tongues go.
 */
private fun DrawScope.drawFlameBed(t: Float, reach: Float) {
    val tau = 2f * PI.toFloat()
    val w = size.width
    val base = size.height
    val layers = listOf(Triple(14, Color(0xFFE5260B), 1.0f), Triple(18, Color(0xFFFF7A1A), 0.72f), Triple(12, Color(0xFFFFD04A), 0.42f))
    layers.forEachIndexed { li, (count, tint, scale) ->
        for (i in 0 until count) {
            val x = w * (i + 0.5f) / count + reach * 0.07f * sin(tau * (t / 4f * (1f + 0.4f * li) + noise(i, li)))
            val rise = reach * scale * (0.6f + 0.4f * noise(i, 20 + li)) * (0.75f + 0.25f * sin(tau * (t / 2f + noise(i, 30 + li))))
            val half = w / count * (0.75f + 0.25f * noise(i, 40 + li))
            val lean = reach * 0.12f * sin(tau * (t / 3f + noise(i, 50 + li)))
            val path = Path().apply {
                moveTo(x - half, base)
                cubicTo(x - half * 0.6f, base - rise * 0.5f, x + lean * 0.4f, base - rise * 0.7f, x + lean, base - rise)
                cubicTo(x + half * 0.5f, base - rise * 0.6f, x + half * 0.9f, base - rise * 0.3f, x + half, base)
                close()
            }
            drawPath(
                path,
                Brush.verticalGradient(0f to tint.copy(alpha = 0f), 0.5f to tint.copy(alpha = 0.55f), 1f to tint.copy(alpha = 0.5f), startY = base - rise, endY = base),
                blendMode = BlendMode.Plus,
            )
        }
    }
    // Embers: many, of every size, rising at their own pace from the tips of the flames, swaying and going out as they climb.
    for (i in 0 until 130) {
        val life = 3f + 4f * noise(i, 60)
        val u = (t / life + noise(i, 61)) % 1f
        val x = w * noise(i, 62) + reach * (0.1f + 0.25f * noise(i, 65)) * sin(tau * (u * (1f + noise(i, 66)) + noise(i, 63)))
        val y = base - reach * 0.25f - u * reach * (1.4f + 1.0f * noise(i, 67))
        val size = (1.4f + 2.6f * noise(i, 64) * noise(i, 64)) * (1f - 0.7f * u) * density
        val tw = 0.7f + 0.3f * sin(tau * (t * (2f + noise(i, 68)) + noise(i, 69)))
        val tint = if (noise(i, 70) < 0.35f) Color(0xFFFFE08A) else Color(0xFFFF9A2E)
        val a = (1f - u * u) * 1.2f * tw
        drawCircle(tint.copy(alpha = (a * 0.25f).coerceIn(0f, 1f)), size * 2.8f, Offset(x, y))
        drawCircle(tint.copy(alpha = a.coerceIn(0f, 1f)), size, Offset(x, y))
    }
}

/** Brushed silver lettering with a glint that sweeps across it, then rests a moment. */
@Composable
private fun SilverText(text: String, fontSize: TextUnit, gold: Boolean = false) {
    val sweep = rememberInfiniteTransition(label = "glint").animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 2800
            0f at 0
            1f at 1500 using FastOutSlowInEasing
            1f at 2800
        }),
        label = "sweep",
    )
    val silver = Brush.verticalGradient(
        if (gold) listOf(Color(0xFFFFF3B8), Color(0xFFF0C040), Color(0xFFB07A10), Color(0xFFFFE08A))
        else listOf(Color(0xFFF7F9FC), Color(0xFFC5CBD4), Color(0xFF8A93A1), Color(0xFFDDE2E9)),
    )
    // A soft pool of light behind the letters, drawn outside the layer that holds the glint.
    Box(
        Modifier.drawBehind {
            drawOval(
                Brush.radialGradient(listOf((if (gold) Color(0xFFFFD060) else Color(0xFFB8C8E8)).copy(alpha = 0.22f), Color.Transparent)),
                Offset(-size.width * 0.25f, -size.height * 0.9f), Size(size.width * 1.5f, size.height * 2.8f),
            )
        },
    ) {
        Text(
            text,
            Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // The glint only lands on the letters.
                    val w = size.width
                    val x = (-0.3f + 1.6f * sweep.value) * w
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.95f), Color.Transparent),
                            Offset(x - 0.18f * w, 0f), Offset(x + 0.18f * w, size.height * 0.5f),
                        ),
                        blendMode = BlendMode.SrcAtop,
                    )
                },
            textAlign = TextAlign.Center,
            maxLines = 1, softWrap = false,
            style = MaterialTheme.typography.headlineSmall.copy(
                brush = silver,
                fontSize = fontSize,
                letterSpacing = 0.05.em,
            ),
        )
    }
}

/**
 * A slow breath: in over one second and straight into out over one, with no pause at either end. Gives how
 * far in the leaf is, from 0 to 1. Still when animations are off.
 */
/** Gold lettering sized to fill the width it is given, whatever the language. */
@Composable
private fun GoldBanner(text: String, gold: Boolean, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val base = MaterialTheme.typography.headlineSmall.copy(fontSize = 100.sp, letterSpacing = 0.05.em)
    val wide = remember(text, base) { measurer.measure(text, base, maxLines = 1, softWrap = false).size.width }
    BoxWithConstraints(modifier, Alignment.Center) {
        val fit = with(LocalDensity.current) { maxWidth.toPx() } / wide.coerceAtLeast(1) * 100f * 0.97f
        SilverText(text, fit.coerceIn(10f, 60f).sp, gold = gold)
    }
}

/** The angle, 0 to 360 and round again, of the glint on the gold edge of a finished day. */
@Composable
private fun rememberSpin(active: Boolean): State<Float> {
    if (!active || animationsOff()) {
        return remember { mutableFloatStateOf(0f) }
    }
    return rememberInfiniteTransition(label = "glint").animateFloat(
        0f, 360f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "angle",
    )
}

private val GoldDeep = Color(0xFF9A6B0B)
private val Gold = Color(0xFFE2AE2B)
private val GoldGlint = Color(0xFFFFF0B3)
private val SilverDeep = Color(0xFF6E7684)
private val Silver = Color(0xFFB8C0CC)
private val SilverGlint = Color(0xFFF2F5FA)

@Composable
private fun rememberBreath(active: Boolean): State<Float> {
    if (!active || animationsOff()) {
        return remember { mutableFloatStateOf(0f) }
    }
    val phase = rememberInfiniteTransition(label = "breath").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "phase",
    )
    // A rounded triangle wave: it keeps moving through the top and the bottom, where a cosine would dwell.
    return remember(phase) {
        derivedStateOf {
            val k = 0.93f
            0.5f + 0.5f * asin(k * sin(2f * PI.toFloat() * phase.value - PI.toFloat() / 2f)) / asin(k)
        }
    }
}


/** Filled when good, a ring when not, and an empty slot when unanswered. */
@Composable
private fun HabitDot(value: Boolean?, size: Int = 8) {
    val base = Modifier.size(size.dp)
    Box(
        when (value) {
            true -> base.background(GOOD, CircleShape).border(1.dp, Color.White, CircleShape)
            false -> base.background(Color.White, CircleShape).border(2.dp, BAD, CircleShape)
            null -> base
        },
    )
}

/** A small tile for an exercise: its figure moving on the background, and its name. */
@Composable
internal fun ExerciseTile(name: String, color: Color, label: String) {
    Column(Modifier.width(104.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.background),
            Alignment.Center,
        ) {
            when {
                name in SCENES -> ExerciseFigure3D(name, color, Modifier.fillMaxSize(), turnable = false)
                hasFigure(name) -> ExerciseFigure(name, color, Modifier.fillMaxSize().padding(6.dp))
                else -> Icon(painterResource(Res.drawable.ic_dumbbell), contentDescription = null, tint = color.copy(alpha = 0.7f), modifier = Modifier.size(30.dp))
            }
        }
        Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
    }
}

/**
 * The exercises of the day's sessions, one of each and taken in turns so the sessions are mixed, in a strip that
 * drifts by itself. It does not take touches, so a swipe over it still turns the leaves.
 */
@Composable
private fun ExerciseDrift(ids: List<String>) {
    val vocab = LocalNames.current
    val mixed = remember(ids) {
        val lists = ids.mapNotNull { WORKOUTS[it] }.map { w -> w.exercises.map { it.name to workoutColor(w.id) } }
        val turns = mutableListOf<Pair<String, Color>>()
        for (i in 0 until (lists.maxOfOrNull { it.size } ?: 0)) lists.forEach { l -> l.getOrNull(i)?.let(turns::add) }
        turns.distinctBy { it.first }
    }
    if (mixed.isEmpty()) return
    val state = rememberLazyListState()
    val still = animationsOff()
    val speed = with(LocalDensity.current) { 26.dp.toPx() }
    LaunchedEffect(mixed, still) {
        if (still) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) state.dispatchRawDelta(speed * (now - last) / 1_000_000_000f)
                last = now
            }
        }
    }
    LazyRow(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            // The ends fade out, so the tiles come and go softly.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.horizontalGradient(0f to Color.Transparent, 0.1f to Color.Black, 0.9f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            },
        state = state,
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(Int.MAX_VALUE) { i ->
            val (name, tint) = mixed[i % mixed.size]
            ExerciseTile(name, tint, vocab.exerciseName(name))
        }
    }
}

/** A habit as a quiet note: a small dot, green or red, and its words. */
@Composable
private fun HabitNote(text: String, good: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(6.dp).background(if (good) GOOD else BAD, CircleShape))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    }
}


/** Seconds into a twenty-second loop; every motion below repeats a whole number of times in it. */
@Composable
private fun rememberClock(active: Boolean): State<Float> {
    if (!active || animationsOff()) {
        return remember { mutableFloatStateOf(0f) }
    }
    return rememberInfiniteTransition(label = "clock").animateFloat(
        0f, 20f, infiniteRepeatable(tween(20000, easing = LinearEasing)), label = "seconds",
    )
}

/** Sparks and slivers of burning wood falling slowly behind today's session. */
@Composable
internal fun FireFallBackdrop(modifier: Modifier = Modifier) {
    val clock = rememberClock(true)
    Canvas(modifier) { drawFireFall(clock.value) }
}

/** As tall as asked, but drawn on under the navigation bar to the very edge of the screen. */
@Composable
private fun Modifier.beneathBars(): Modifier {
    // Under the navigation bar, and under the bar of places if there is one.
    val foot = WindowInsets.systemBars.getBottom(LocalDensity.current) + with(LocalDensity.current) { LocalUnderBar.current.roundToPx() }
    return layout { measurable, constraints ->
        val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(constraints.maxWidth, constraints.maxHeight + foot))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
    }
}

/** Seven lanes of faint light, one for each day of [week] in the colour of its workout, with a pulse sliding down each. */
@Composable
internal fun WeekLanesBackdrop(week: List<List<String>>, modifier: Modifier = Modifier) {
    val clock = rememberClock(true)
    val night = MaterialTheme.colorScheme.background
    val colors = (0 until 7).map { d ->
        val c = week.getOrNull(d)?.let(::mainWorkout)?.let(::workoutColor)
        androidx.compose.animation.animateColorAsState(c ?: Color.Transparent, tween(700), label = "lane$d").value
    }
    Canvas(modifier.beneathBars()) {
        val t = clock.value
        val tau = 2f * PI.toFloat()
        val lane = size.width / 7f
        val band = size.height * 0.35f
        for (d in 0 until 7) {
            val c = colors[d]
            if (c.alpha == 0f) continue
            val x = d * lane
            drawRect(Brush.verticalGradient(listOf(c.copy(alpha = 0.06f), c.copy(alpha = 0.16f))), Offset(x, 0f), Size(lane, size.height))
            // A thin line at the edge of each lane.
            drawRect(c.copy(alpha = 0.18f), Offset(x, 0f), Size(1.dp.toPx(), size.height))
            val p = (t / 20f * (if (d % 2 == 0) 1f else 2f) + noise(d, 71)) % 1f
            val y = p * (size.height + band) - band
            val breath = 0.6f + 0.4f * sin(tau * t / 5f + d)
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, c.copy(alpha = 0.26f * breath), Color.Transparent), y, y + band), Offset(x, y), Size(lane, band))
        }
        val head = 64.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(night, Color.Transparent), 0f, head), Offset.Zero, Size(size.width, head))
    }
}

/**
 * Fine contour lines drifting like a topographic map, bunched into a soft hill on the right, as if round a body.
 * [opening], -1 to 1, spreads the lines further apart the more weight has been lost and draws them closer when it has gone up.
 */
@Composable
internal fun ContourBackdrop(opening: Float, modifier: Modifier = Modifier) {
    val clock = rememberClock(true)
    val night = MaterialTheme.colorScheme.background
    val spread by androidx.compose.animation.core.animateFloatAsState(opening.coerceIn(-1f, 1f), tween(900), label = "spread")
    Canvas(modifier.beneathBars()) {
        val t = clock.value
        val tau = 2f * PI.toFloat()
        val w = size.width
        val h = size.height
        val teal = Color(0xFF3DD6C8)
        val lines = 26
        val gap = h / lines * (1f + 0.35f * spread)
        val hillX = w * 0.8f
        val hillY = h * 0.42f
        val sigma = w * 0.34f
        // The slow wave of light climbing through the lines.
        val lit = (t / 20f * 2f) % 1f
        for (k in -4 until lines + 4) {
            val base = k * gap
            val path = Path()
            val steps = 36
            for (s in 0..steps) {
                val x = w * s / steps
                val dx = (x - hillX) / sigma
                val dy = (base - hillY) / (h * 0.3f)
                // The hill pushes the lines up and out round the middle of it.
                val push = -h * 0.11f * kotlin.math.exp(-(dx * dx + dy * dy) * 0.9f)
                val drift = 5.dp.toPx() * sin(tau * (t / 20f * 2f + x / w * 1.3f + k * 0.07f))
                val y = base + push + drift
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val pos = (1f - (base / h)).let { it - lit }
            val glow = kotlin.math.exp(-(pos * pos) * 60f) + kotlin.math.exp(-((pos + 1f) * (pos + 1f)) * 60f) + kotlin.math.exp(-((pos - 1f) * (pos - 1f)) * 60f)
            drawPath(path, teal.copy(alpha = 0.13f + 0.27f * glow.coerceAtMost(1f)), style = Stroke(1.2f * density))
        }
        val head = 64.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(night, Color.Transparent), 0f, head), Offset.Zero, Size(w, head))
    }
}

/** Large gears turning very slowly in opposite directions at the foot of the screen, one tooth lighting up now and then. */
@Composable
internal fun GearsBackdrop(modifier: Modifier = Modifier) {
    val clock = rememberClock(true)
    val night = MaterialTheme.colorScheme.background
    Canvas(modifier.beneathBars()) {
        val t = clock.value
        val tau = 2f * PI.toFloat()
        val w = size.width
        val h = size.height
        val slate = Color(0xFF8C9AB8)
        val warm = Color(0xFFFF9A52)
        fun gear(c: Offset, r: Float, teeth: Int, angle: Float, tooth: Int) {
            val depth = r * 0.16f
            val path = Path()
            val step = tau / teeth
            for (i in 0 until teeth) {
                val a0 = angle + i * step
                val pts = listOf(a0 to r - depth, a0 + step * 0.18f to r - depth, a0 + step * 0.3f to r, a0 + step * 0.62f to r, a0 + step * 0.74f to r - depth)
                pts.forEachIndexed { j, (a, rr) ->
                    val p = Offset(c.x + rr * kotlin.math.cos(a), c.y + rr * sin(a))
                    if (i == 0 && j == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
            }
            path.close()
            drawPath(path, slate.copy(alpha = 0.05f))
            drawPath(path, slate.copy(alpha = 0.16f), style = Stroke(1.4f * density))
            drawCircle(slate.copy(alpha = 0.14f), r * 0.28f, c, style = Stroke(1.4f * density))
            drawCircle(slate.copy(alpha = 0.10f), r * 0.55f, c, style = Stroke(1f * density))
            // The tooth that is lit.
            val glow = (0.5f + 0.5f * sin(tau * t / 5f)).let { it * it }
            val a0 = angle + tooth * step
            val tp = Path()
            listOf(a0 + step * 0.18f to r - depth, a0 + step * 0.3f to r, a0 + step * 0.62f to r, a0 + step * 0.74f to r - depth).forEachIndexed { j, (a, rr) ->
                val p = Offset(c.x + rr * kotlin.math.cos(a), c.y + rr * sin(a))
                if (j == 0) tp.moveTo(p.x, p.y) else tp.lineTo(p.x, p.y)
            }
            drawPath(tp, warm.copy(alpha = 0.55f * glow), style = Stroke(2f * density))
        }
        val turn = tau * t / 20f
        val ra = 150.dp.toPx()
        val rb = 98.dp.toPx()
        val rc = 126.dp.toPx()
        val a = Offset(w * 0.22f, h * 0.80f)
        val b = Offset(a.x + (ra + rb) * 0.93f * kotlin.math.cos(-0.75f), a.y + (ra + rb) * 0.93f * sin(-0.75f))
        val c = Offset(a.x + (ra + rc) * 0.93f * kotlin.math.cos(0.35f), a.y + (ra + rc) * 0.93f * sin(0.35f))
        gear(a, ra, 16, turn, 3)
        gear(b, rb, 10, -turn * 16f / 10f + tau / 20f, 6)
        gear(c, rc, 13, -turn * 16f / 13f + tau / 26f, 9)
        // Fading out upward, so it never competes with the cards at the head of the screen.
        drawRect(Brush.verticalGradient(listOf(night, Color.Transparent), h * 0.15f, h * 0.7f), Offset.Zero, Size(w, h * 0.7f))
    }
}

/** A faint grid with softly lit zones, and embers rising from the foot of the screen; [level], 0 to 1, is how high the glow reaches. */
@Composable
internal fun RisingEmbersBackdrop(level: Float, modifier: Modifier = Modifier) {
    val clock = rememberClock(true)
    val reach by androidx.compose.animation.core.animateFloatAsState(level.coerceIn(0f, 1f), tween(900), label = "reach")
    val night = MaterialTheme.colorScheme.background
    Canvas(modifier.beneathBars()) {
        drawRisingEmbers(clock.value, reach)
        // The head of the area fades into the plain screen above it instead of ending in a line.
        val head = 64.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(night, Color.Transparent), 0f, head), Offset.Zero, Size(size.width, head))
    }
}

private fun DrawScope.drawRisingEmbers(t: Float, level: Float) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    val top = h * (1f - (0.18f + 0.42f * level))
    // A faint grid, and here and there a zone where its lines light up and die down again, very softly.
    val cell = 36.dp.toPx()
    val grid = Path().apply {
        var x = 0f
        while (x <= w) { moveTo(x, 0f); lineTo(x, h); x += cell }
        var y = 0f
        while (y <= h) { moveTo(0f, y); lineTo(w, y); y += cell }
    }
    val line = Stroke(1f * density)
    drawPath(grid, Color(0xFFFFB27A).copy(alpha = 0.035f), style = line)
    for (z in 0 until 6) {
        val lit = sin(tau * (t / (6f + 2f * noise(z, 61)) * (if (z % 2 == 0) 3f else 2f) / 3f + noise(z, 62))).let { (it * 0.5f + 0.5f) }.let { it * it }
        val c = Offset(
            w * (0.1f + 0.8f * noise(z, 63)) + sin(tau * t / 20f + noise(z, 64) * tau) * 30.dp.toPx(),
            h * (0.08f + 0.84f * noise(z, 65)) + sin(tau * t / 20f * 2f + noise(z, 66) * tau) * 30.dp.toPx(),
        )
        val r = (120f + 80f * noise(z, 67)).dp.toPx()
        drawPath(grid, Brush.radialGradient(listOf(Color(0xFFFF9A52).copy(alpha = 0.20f * lit), Color.Transparent), c, r), style = line)
    }
    val breath = 0.5f + 0.5f * sin(tau * t / 5f)
    // The glow at the foot, reaching higher the more of the plan is done.
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF4A1C).copy(alpha = 0.10f + 0.05f * breath), Color(0xFFFF7A2E).copy(alpha = 0.24f + 0.06f * breath)), top, h))
    val n = crowd(10 + (26 * level).roundToInt())
    for (i in 0 until n) {
        val cycles = if (i % 2 == 0) 2f else 1f
        val p = (t / 20f * cycles + noise(i, 51)) % 1f
        val x = noise(i, 52) * w + sin(tau * t / 10f * cycles + noise(i, 53) * tau) * 10.dp.toPx()
        val y = h - p * (h - top) * (0.9f + 0.4f * noise(i, 54))
        // Lit at the foot, cooling and fading as it climbs.
        val a = (sin(PI.toFloat() * p)).coerceAtLeast(0f)
        val heat = 1f - p
        val glow = Color(1f, 0.25f + 0.5f * heat, 0.06f + 0.2f * heat * heat)
        val r = (1.2f + 1.6f * noise(i, 55)).dp.toPx() * fine()
        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.4f * a), Color.Transparent), Offset(x, y), r * 5f), r * 5f, Offset(x, y))
        drawCircle(glow.copy(alpha = 0.7f * a), r, Offset(x, y))
    }
}

private fun noise(i: Int, salt: Int = 0): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    x = (x xor (x ushr 11)) * -1640531535
    x = x xor (x ushr 15)
    return (x and 0xFFFFFF) / 16777216f
}

/**
 * A day off: a calm sea at the end of the day. The sun sits low on the horizon with a halo that slowly breathes, its
 * path glitters on the water, long swells roll in, a few gulls glide by and clouds drift across a warm sky.
 */
private fun DrawScope.drawSky(t: Float) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    val horizon = h * 0.8f
    val sun = Offset(w * 0.5f, horizon - w * 0.02f)
    val r = w * 0.16f
    // Sky: deep blue at the top warming to peach at the horizon.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2C4A78).copy(alpha = 0.9f), Color(0xFF8E5A86).copy(alpha = 0.75f), Color(0xFFFFA866).copy(alpha = 0.8f)), 0f, horizon))
    // Halo and sun, breathing slowly.
    val breath = 0.5f + 0.5f * sin(tau * t / 8f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD79A).copy(alpha = 0.45f + 0.2f * breath), Color.Transparent), sun, r * (3.2f + 0.5f * breath)), r * (3.2f + 0.5f * breath), sun)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D8), Color(0xFFFFC46B)), sun, r), r, sun)
    // The sea.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3B5C86), Color(0xFF14243E)), horizon, h), Offset(0f, horizon), Size(w, h - horizon))
    // The sun's path: short bright dashes that glitter, narrower toward the foot.
    for (i in 0 until 26) {
        val u = (i + 0.5f) / 26f
        val y = horizon + (h - horizon) * u * u
        val spread = r * (0.5f + 1.6f * u)
        val x = sun.x + (noise(i, 7) - 0.5f) * 2f * spread + 5f * sin(tau * (t / 4f + noise(i, 2)))
        val len = w * (0.03f + 0.07f * noise(i, 4)) * (0.6f + u)
        val tw = 0.5f + 0.5f * sin(tau * (t / (2f + 2f * noise(i, 5)) + noise(i, 6)))
        drawRoundRect(Color(0xFFFFE4A8).copy(alpha = (0.15f + 0.6f * tw) * (1f - 0.5f * u)), Offset(x - len / 2f, y), Size(len, 1.6.dp.toPx()), CornerRadius(2f))
    }
    // Long swells rolling in toward the shore.
    for (i in 0 until 6) {
        val u = ((t / (14f + 2f * i) + i / 6f) % 1f)
        val y = horizon + (h - horizon) * u * u
        val path = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x <= w) { lineTo(x, y + 3f * u * sin(x / w * tau * 2f + tau * t / 6f + i)); x += w / 24f }
        }
        drawPath(path, Color.White.copy(alpha = 0.16f * (1f - u * 0.6f) * minOf(1f, u * 6f)), style = Stroke(1.dp.toPx() * (0.6f + u)))
    }
    // Clouds, lit from below by the sun.
    for (i in 0 until 3) {
        val cw = w * (0.42f + 0.1f * noise(i, 3))
        val x = (((t / (if (i % 2 == 0) 40f else 24f)) + noise(i, 1)) % 1f) * (w + cw) - cw
        val y = h * (0.08f + 0.075f * i)
        val cr = cw * 0.2f
        val tint = Color(0xFFFFE2D0)
        val layer = androidx.compose.ui.graphics.Paint().apply { alpha = 0.3f + 0.07f * i }
        drawContext.canvas.saveLayer(androidx.compose.ui.geometry.Rect(x - 4f, y - cr * 2f, x + cw + 4f, y + cr * 1.5f), layer)
        drawCircle(tint, cr, Offset(x + cw * 0.28f, y))
        drawCircle(tint, cr * 1.35f, Offset(x + cw * 0.5f, y - cr * 0.35f))
        drawCircle(tint, cr * 1.05f, Offset(x + cw * 0.74f, y))
        drawRoundRect(tint, Offset(x + cw * 0.1f, y), Size(cw * 0.8f, cr), CornerRadius(cr / 2f))
        drawContext.canvas.restore()
    }
    // Gulls: two small wings, beating slowly as they glide across.
    for (i in 0 until 3) {
        val u = ((t / (26f + 6f * i) + noise(i, 9)) % 1f)
        val x = (if (i % 2 == 0) u else 1f - u) * (w + 40f) - 20f
        val y = h * (0.3f + 0.09f * i) + 7f * sin(tau * (t / 9f + i))
        val s = w * (0.022f + 0.008f * noise(i, 11))
        val flap = sin(tau * (t / 1.6f + noise(i, 12))) * s * 0.45f
        val wing = Path().apply {
            moveTo(x - s * 1.6f, y - flap); quadraticTo(x - s * 0.7f, y - s * 0.7f - flap, x, y)
            quadraticTo(x + s * 0.7f, y - s * 0.7f - flap, x + s * 1.6f, y - flap)
        }
        drawPath(wing, Color(0xFF1E2438).copy(alpha = 0.75f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

/**
 * No round that day: the gym at night, closed. A crescent moon with its halo, stars that twinkle, dust hanging in the
 * moonlight, now and then a shooting star, and a dumbbell left on the floor, lit only along its top.
 */
private fun DrawScope.drawNight(t: Float, wide: Boolean = false) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    drawRect(Brush.verticalGradient(listOf(Color(0xFF05070F), Color(0xFF111A2B))))
    // Stars, each twinkling at its own pace.
    for (i in 0 until crowd(30)) {
        val x = noise(i, 21) * w
        val y = noise(i, 22) * h * 0.8f
        val tw = 0.5f + 0.5f * sin(tau * (t / (4f + 6f * noise(i, 23))) + noise(i, 24) * tau)
        drawCircle(Color(0xFFDCE6FF).copy(alpha = 0.18f + 0.6f * tw), (0.6f + 1.1f * noise(i, 25)).dp.toPx() * fine(), Offset(x, y))
    }
    // The moon: a halo, and a crescent cut from a full disc.
    val moon = Offset(w * 0.64f, h * 0.6f)
    val mr = (w * 0.16f).coerceAtMost(30.dp.toPx())
    drawCircle(Brush.radialGradient(listOf(Color(0xFFBFD0FF).copy(alpha = 0.22f), Color.Transparent), moon, mr * 4.5f), mr * 4.5f, moon)
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(moon, mr)) }
    val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(moon.x + mr * 0.5f, moon.y - mr * 0.2f), mr * 0.92f)) }
    drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, disc, bite), Color(0xFFF1F5FF))
    // Dust hanging in the moonlight, drifting down and sideways very slowly.
    for (i in 0 until crowd(14)) {
        val fall = (t / 20f + noise(i, 31)) % 1f
        val x = noise(i, 32) * w * 0.8f + w * 0.1f + sin(tau * (t / 10f + noise(i, 33))) * 5.dp.toPx()
        val y = fall * h * 0.9f
        drawCircle(Color(0xFFBFD0FF).copy(alpha = 0.3f * sin(PI.toFloat() * fall)), (0.7f + 0.9f * noise(i, 34)).dp.toPx() * fine(), Offset(x, y))
    }
    // A shooting star, once in a while.
    val q = (t % 10f) / 10f
    if (q < 0.05f) {
        val k = q / 0.05f
        val from = Offset(w * (0.05f + 0.5f * k), h * (0.05f + 0.16f * k))
        val tail = Offset(from.x - w * 0.22f, from.y - h * 0.06f)
        drawLine(
            Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.8f * (1f - k))), tail, from),
            tail, from, 1.4.dp.toPx(), StrokeCap.Round,
        )
    }
    // The floor, and a dumbbell on it: dark steel, with the moon on its upper edges.
    // Page-wide, the floor is lifted clear of the navigation bar.
    val floor = h * (if (wide) 0.895f else 0.93f)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1B2638), Color(0xFF0A0F1A)), floor, h), Offset(0f, floor), Size(w, h - floor))
    // Behind the whole page the leaf hides the middle, so there the bar is wider than the leaf and the big plates stand
    // clear of it, one on each side; inside the leaf itself it is the small one it always was.
    val steel = Color(0xFF3A4D74)
    val dark = Color(0xFF1B2640)
    val lit = Color(0xFFC4D6FF)
    val cx = w * 0.5f
    val bar = if (wide) w * 0.9f else w * 0.72f
    val grip = if (wide) w * 0.045f else w * 0.05f
    val big = if (wide) Size(w * 0.095f, w * 0.4f) else Size(w * 0.085f, w * 0.34f)
    val small = if (wide) Size(w * 0.06f, w * 0.28f) else Size(w * 0.055f, w * 0.24f)
    val barTop = floor - grip - w * 0.004f
    // The moon on the floor round it, and the shadow under it.
    drawOval(Brush.radialGradient(listOf(Color(0xFF8FA8E0).copy(alpha = 0.16f), Color.Transparent), Offset(cx, floor), bar * 0.55f), Offset(cx - bar * 0.55f, floor - w * 0.02f), Size(bar * 1.1f, w * 0.05f))
    drawRoundRect(Brush.verticalGradient(listOf(steel, dark), barTop, barTop + grip), Offset(cx - bar / 2f, barTop), Size(bar, grip), CornerRadius(grip / 2f))
    // Knurling on the grip: short bright ticks across it.
    val ticks = 14
    for (k in 0 until ticks) {
        val x = cx - bar * 0.16f + bar * 0.32f * k / (ticks - 1)
        drawLine(lit.copy(alpha = 0.22f), Offset(x, barTop + grip * 0.2f), Offset(x, barTop + grip * 0.8f), 0.8.dp.toPx())
    }
    fun plate(x: Float, size: Size, radius: Float, glow: Float) {
        val top = floor - size.height
        drawRoundRect(Brush.horizontalGradient(listOf(dark, steel, dark), x, x + size.width), Offset(x, top), size, CornerRadius(radius))
        drawRoundRect(lit.copy(alpha = 0.35f * glow), Offset(x, top), size, CornerRadius(radius), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        drawLine(lit.copy(alpha = glow), Offset(x + radius, top + 0.5.dp.toPx()), Offset(x + size.width - radius, top + 0.5.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round)
        // The face of the plate catching the moon, down its inner side.
        drawLine(lit.copy(alpha = 0.4f * glow), Offset(x + size.width * 0.18f, top + size.height * 0.12f), Offset(x + size.width * 0.18f, top + size.height * 0.88f), 1.dp.toPx(), StrokeCap.Round)
    }
    for (side in listOf(-1f, 1f)) {
        val edge = cx + side * bar / 2f
        // The big plate sits at the end of the bar, the small one just inside it.
        val bx = if (side < 0f) edge - big.width * 0.1f else edge - big.width * 0.9f
        plate(bx, big, w * 0.012f, 0.9f)
        val sx = if (side < 0f) bx + big.width + w * 0.012f else bx - w * 0.012f - small.width
        plate(sx, small, w * 0.01f, 0.7f)
    }
    drawLine(lit.copy(alpha = 0.6f), Offset(cx - bar * 0.2f, barTop + 0.5.dp.toPx()), Offset(cx + bar * 0.2f, barTop + 0.5.dp.toPx()), 1.dp.toPx(), StrokeCap.Round)
}

/** A finished day: a few scraps of confetti, falling very slowly and turning as they go. */
/** The screen behind a finished day: a warm pool of gold that breathes slowly, and a few glints twinkling in it. */
private fun DrawScope.drawGoldHaze(t: Float, silver: Boolean = false) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    val breath = 0.5f + 0.5f * sin(tau * t / 7f)
    drawRect(Brush.radialGradient(listOf((if (silver) Color(0xFFC4CCD8) else Color(0xFFFFC83D)).copy(alpha = (if (silver) 0.6f else 0.85f) + 0.15f * breath), (if (silver) Color(0xFF6E7684) else Color(0xFFB8801A)).copy(alpha = 0.45f), Color.Transparent), Offset(w * 0.5f, h * 0.42f), h * (0.62f + 0.06f * breath)))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, (if (silver) Color(0xFF9AA3B2) else Color(0xFFE2AE2B)).copy(alpha = 0.35f)), h * 0.6f, h))
    for (i in 0 until 16) {
        val tw = (0.5f + 0.5f * sin(tau * (t / (2.5f + 2f * noise(i, 80)) + noise(i, 81)))).let { it * it }
        val c = Offset(w * (0.1f + 0.8f * noise(i, 82)), h * (0.08f + 0.8f * noise(i, 83)))
        val r = (3f + 5f * noise(i, 84)) * density * tw
        val gold = (if (silver) Color(0xFFF2F5FA) else Color(0xFFFFF0B3)).copy(alpha = 0.9f * tw)
        drawLine(gold, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.2f * density)
        drawLine(gold, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.2f * density)
        drawCircle(gold, r * 0.25f, c)
    }
}

private fun DrawScope.drawConfetti(t: Float, silver: Boolean = false) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    val palette = if (silver) listOf(Color(0xFFB8C0CC), Color(0xFFFF7A45), Color(0xFF3DDC84), Color(0xFF5B9BFF), Color(0xFFE5539F), Color(0xFFF2F5FA)) else listOf(Color(0xFFE2AE2B), Color(0xFFFF7A45), Color(0xFF3DDC84), Color(0xFF5B9BFF), Color(0xFFE5539F), Color(0xFFFFF0B3))
    for (i in 0 until crowd(26)) {
        val fall = (t / 20f + noise(i, 4)) % 1f
        val y = fall * (h + 20.dp.toPx()) - 10.dp.toPx()
        val x = noise(i, 6) * w + sin(tau * t / 10f + i * 2.1f) * 9.dp.toPx()
        // Each piece fades in at the top and out at the bottom.
        val edge = minOf(fall, 1f - fall).coerceAtMost(0.12f) / 0.12f
        val c = palette[i % palette.size].copy(alpha = 0.62f * edge)
        rotate(360f * (t / 20f) * (1 + i % 3) + noise(i, 8) * 360f, Offset(x, y)) {
            drawRoundRect(c, Offset(x - 2.5.dp.toPx(), y - 4.dp.toPx()), Size(5.dp.toPx() * fine(), 8.dp.toPx() * fine()), CornerRadius(1.dp.toPx()))
        }
    }
}

/** A day without training: a few sleeping Zs drifting up and fading, and dust settling slowly over a cold, grey light. */
private fun DrawScope.drawSleep(t: Float) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3B4A66).copy(alpha = 0.42f), Color.Transparent), 0f, h * 0.6f))
    // Dust, falling so slowly it seems to hang.
    for (i in 0 until crowd(18)) {
        val fall = (t / 20f + noise(i, 5)) % 1f
        val y = fall * (h + 10.dp.toPx()) - 5.dp.toPx()
        val x = noise(i, 7) * w + sin(tau * (t / 10f + noise(i, 3))) * 6.dp.toPx()
        drawCircle(Color(0xFFB4C6E6).copy(alpha = 0.32f), (0.8f + 1.2f * noise(i, 2)).dp.toPx() * fine(), Offset(x, y))
    }
    // Zs: each one rises from low on the leaf, sways, grows a little and goes out before it reaches the top.
    val count = crowd(5).coerceIn(3, 6)
    for (i in 0 until count) {
        val p = (t / 10f + i / count.toFloat() + 0.07f * noise(i, 9)) % 1f
        val grow = 0.7f + 0.6f * p
        val half = w * (0.034f + 0.03f * noise(i, 4)) * grow
        // They keep to the margins, left and right in turn, so they never cross the date or the titles.
        val cx = w * (if (i % 2 == 0) 0.08f + 0.1f * noise(i, 6) else 0.82f + 0.1f * noise(i, 6)) + sin(tau * (p * 1.5f + noise(i, 8))) * 5.dp.toPx()
        val cy = h * (0.9f - 0.8f * p)
        val a = (sin(PI.toFloat() * p)).coerceAtLeast(0f) * 0.5f
        val ink = Color(0xFFD6E4FF).copy(alpha = a)
        rotate(-12f + 24f * noise(i, 11), Offset(cx, cy)) {
            val z = Path().apply {
                moveTo(cx - half, cy - half); lineTo(cx + half, cy - half)
                lineTo(cx - half, cy + half); lineTo(cx + half, cy + half)
            }
            drawPath(z, ink, style = Stroke((1f + 1.2f * fine()).dp.toPx() * grow, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

/** A day to come: embers lighting up and dying down in the dark, with no flame. */
private fun DrawScope.drawEmbers(t: Float) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF4A1C).copy(alpha = 0.17f)), h * 0.45f, h))
    for (i in 0 until crowd(30)) {
        val cycles = if (i % 2 == 0) 2f else 3f
        val p = (t / 20f * cycles + noise(i, 3)) % 1f
        val lit = sin(PI.toFloat() * p).let { it * it }
        val x = noise(i, 11) * w
        val y = h * (0.4f + 0.58f * noise(i, 12)) - p * h * 0.06f
        val r = (1.2f + 1.6f * noise(i, 13)).dp.toPx() * fine()
        // Dull red when it starts, orange at its brightest.
        val glow = Color(1f, 0.28f + 0.4f * lit, 0.08f + 0.1f * lit)
        // A halo of two soft discs: no gradient is built per spark and frame.
        drawCircle(glow.copy(alpha = 0.10f * lit), r * 5f, Offset(x, y))
        drawCircle(glow.copy(alpha = 0.22f * lit), r * 2.6f, Offset(x, y))
        drawCircle(glow.copy(alpha = 0.25f + 0.65f * lit), r, Offset(x, y))
    }
}

/** Today: a low fire all round the edge of the leaf, each tongue three flames deep that lean and leap at their own pace. */
private fun DrawScope.drawFire(t: Float) {
    val w = size.width
    val h = size.height
    // One row of flames per edge, each drawn growing "up" from its own baseline and turned to face inwards.
    val unit = h.coerceIn(150.dp.toPx(), 560.dp.toPx())
    // The heat of the flames below rises through the leaf: warm at the foot, gone by the middle.
    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color(0xFFFF5A1A).copy(alpha = 0.22f)))
    // The foot is where it burns; the sides only lick up low, and the head stays cool.
    withTransform({ translate(0f, h) }) { drawFlameRow(t, w, unit * 1.7f, 0) }
    withTransform({ translate(w, h); rotate(-90f, Offset.Zero) }) { drawFlameRow(t, h, unit * 0.32f, 2) }
    withTransform({ rotate(90f, Offset.Zero) }) { drawFlameRow(t, h, unit * 0.32f, 3) }
}

/** One path and three brushes serve every flame of every frame: nothing is allocated while the fire burns. */
private val scratchPath = Path()
private val FLAME_BRUSHES = listOf(
    Brush.verticalGradient(listOf(Color(0xFF8A1204).copy(alpha = 0f), Color(0xFFD42A0C).copy(alpha = 0.4f)), -1f, 0f),
    Brush.verticalGradient(listOf(Color(0xFFFF4A10).copy(alpha = 0f), Color(0xFFFF8A1F).copy(alpha = 0.5f)), -1f, 0f),
    Brush.verticalGradient(listOf(Color(0xFFFFB030).copy(alpha = 0f), Color(0xFFFFE08A).copy(alpha = 0.55f)), -1f, 0f),
)

/** Flames along the line y = 0 from x = 0 to [len], growing towards negative y; [unit] sets their size. */
private fun DrawScope.drawFlameRow(t: Float, len: Float, unit: Float, edge: Int) {
    val tau = 2f * PI.toFloat()
    // The heat above it.
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF5A1A).copy(alpha = 0.08f), Color(0xFFFF3A10).copy(alpha = 0.2f)), -unit * 0.1f, 0f), Offset(0f, -unit * 0.1f), Size(len, unit * 0.1f))
    val n = (len / (size.width / 12f)).roundToInt().coerceAtLeast(6)
    // Back to front: wide dark-red tongues first, the bright cores on top.
    for (layer in 0 until 3) {
        for (i in 0 until n) {
            // Every tongue has its own speeds, in whole cycles of the twenty-second loop, and its own phase.
            val a = 1f + 0.05f * (noise(i, 31 + edge * 101) * 60f).toInt()
            val b = 1.5f + 0.05f * (noise(i, 32 + edge * 101) * 70f).toInt()
            val ph = noise(i, 21 + edge * 101) * tau
            val leap = 1f + 0.26f * sin(tau * t * a + ph) + 0.12f * sin(tau * t * b + ph * 2f)
            val base = (0.022f + 0.016f * noise(i, 22 + edge * 101)) * unit * leap
            val cx = len * (i + 0.5f + 0.5f * (noise(i, 23 + edge * 101) - 0.5f)) / n
            val half = len / n * (0.78f + 0.3f * noise(i, 24 + edge * 101))
            val lean = sin(tau * t * (0.8f + 0.05f * (noise(i, 33 + edge * 101) * 30f).toInt()) + ph * 1.7f) * half * 0.7f
            val scaleH = floatArrayOf(1f, 0.68f, 0.38f)[layer]
            val scaleW = floatArrayOf(1f, 0.66f, 0.38f)[layer]
            val fh = base * scaleH
            val bw = half * scaleW
            val tip = lean * (0.5f + 0.5f * scaleH)
            // Drawn in units of its own height, so that one gradient serves every flame and nothing is made per frame.
            val flame = scratchPath.apply {
                reset()
                moveTo(cx - bw, 0f)
                cubicTo(cx - bw * 1.05f, -0.42f, cx - bw * 0.25f + tip * 0.4f, -0.72f, cx + tip, -1f)
                cubicTo(cx + bw * 0.3f + tip * 0.4f, -0.66f, cx + bw * 1.05f, -0.38f, cx + bw, 0f)
                close()
            }
            val canvas = drawContext.canvas
            canvas.save()
            canvas.scale(1f, fh)
            drawPath(flame, FLAME_BRUSHES[layer], blendMode = if (layer == 0) androidx.compose.ui.graphics.BlendMode.SrcOver else androidx.compose.ui.graphics.BlendMode.Plus)
            canvas.restore()
        }
    }
}

/** A soft gold lustre over the whole card, and every few seconds a broad highlight that glides across it and is gone. */
private fun DrawScope.drawGoldSheen(t: Float) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    // The light the card is always in: warmer towards the top left, like a polished plate.
    val breath = 0.5f + 0.5f * sin(tau * t / 10f)
    drawRect(Brush.linearGradient(
        listOf(Color(0xFFFFE08A).copy(alpha = 0.15f + 0.05f * breath), Color(0xFFE2AE2B).copy(alpha = 0.04f), Color(0xFFB07A10).copy(alpha = 0.09f)),
        Offset.Zero, Offset(w, h),
    ))
    // Every five seconds the highlight takes two and a half to cross, then the card rests.
    val p = (t % 5f) / 5f
    if (p >= 0.5f) return
    val x = p / 0.5f
    val eased = x * x * (3f - 2f * x)
    val c = -0.3f + 1.6f * eased
    val fade = sin(PI.toFloat() * x).coerceAtLeast(0f)
    fun at(d: Float) = d.coerceIn(0f, 1f)
    drawRect(
        Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                at(c - 0.28f) to Color.Transparent,
                at(c - 0.1f) to Color(0xFFE29A18).copy(alpha = 0.12f * fade),
                at(c) to Color(0xFFFFCB4A).copy(alpha = 0.28f * fade),
                at(c + 0.1f) to Color(0xFFE29A18).copy(alpha = 0.12f * fade),
                at(c + 0.28f) to Color.Transparent,
                1f to Color.Transparent,
            ),
            start = Offset.Zero, end = Offset(w, h),
        ),
        blendMode = androidx.compose.ui.graphics.BlendMode.Plus,
    )
}

/** A thin gold edge with a glint running round it, [angle] degrees along. */
private fun DrawScope.drawGoldEdge(angle: Float, corner: Float, edge: Float, silver: Boolean = false) {
    val ring = Path().apply {
        fillType = PathFillType.EvenOdd
        addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(corner)))
        addRoundRect(RoundRect(edge, edge, size.width - edge, size.height - edge, CornerRadius(corner - edge)))
    }
    clipPath(ring) {
        rotate(angle, Offset(size.width / 2f, size.height / 2f)) {
            drawRect(
                Brush.sweepGradient(
                    0f to (if (silver) SilverDeep else GoldDeep), 0.5f to (if (silver) SilverDeep else GoldDeep), 0.75f to (if (silver) Silver else Gold), 0.88f to (if (silver) SilverGlint else GoldGlint), 0.96f to (if (silver) Silver else Gold), 1f to (if (silver) SilverDeep else GoldDeep),
                    center = Offset(size.width / 2f, size.height / 2f),
                ),
                Offset(-size.width, -size.height), Size(size.width * 3f, size.height * 3f),
            )
        }
    }
}

/** How much to shrink the particles on a small leaf. */
private fun DrawScope.fine(): Float =
    kotlin.math.sqrt(size.width * size.height / (200.dp.toPx() * 380.dp.toPx())).coerceIn(0.4f, 1f)

/** Fewer particles on a small leaf. */
private fun DrawScope.crowd(count: Int): Int =
    (count * (size.width * size.height / (300.dp.toPx() * 560.dp.toPx())).coerceIn(0.12f, 2.5f)).roundToInt().coerceAtLeast(4)

/** The weather of a day, as drawn behind its leaf and, very faintly, behind the whole of Home. */
private enum class Weather { SKY, NIGHT, CONFETTI, CONFETTI_SILVER, SLEEP, FIRE, EMBERS }

private fun weatherOf(data: AppData, date: LocalDate, today: LocalDate): Weather {
    val ids = data.workoutsOn(date)
    return when {
        ids.isEmpty() -> if (data.cycleOn(date) != null) Weather.SKY else Weather.NIGHT
        data.day(date).done.containsAll(ids) -> if (data.day(date).food == true && data.day(date).alcoholFree == true) Weather.CONFETTI else Weather.CONFETTI_SILVER
        date.isBefore(today) -> Weather.SLEEP
        date == today -> Weather.FIRE
        else -> Weather.EMBERS
    }
}

private fun DrawScope.drawWeather(weather: Weather, t: Float, wide: Boolean = false) = when (weather) {
    Weather.SKY -> drawSky(t)
    Weather.NIGHT -> drawNight(t, wide)
    Weather.CONFETTI -> { if (wide) drawGoldHaze(t); drawConfetti(t) }
    Weather.CONFETTI_SILVER -> { if (wide) drawGoldHaze(t, silver = true); drawConfetti(t, silver = true) }
    Weather.SLEEP -> drawSleep(t)
    Weather.FIRE -> if (wide) drawFireFall(t) else drawFire(t)
    Weather.EMBERS -> drawEmbers(t)
}

/**
 * Behind the whole page, today's fire is a slow fall of burning flecks, like snow that glows and gives way:
 * each one catches yellow, cools to red as it drops and goes out before it lands.
 */
private fun DrawScope.drawFireFall(t: Float) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    for (i in 0 until crowd(46)) {
        val cycles = if (i % 3 == 0) 2f else 1f
        val p = (t / 20f * cycles + noise(i, 41)) % 1f
        val x = noise(i, 42) * w + sin(tau * t / 10f * cycles + noise(i, 43) * tau) * 14.dp.toPx() * (0.5f + noise(i, 44))
        val y = p * (h + 40.dp.toPx()) - 20.dp.toPx()
        // Caught at the top, a quick rise of light, then a long cooling.
        val life = (p * 10f).coerceAtMost(1f)
        val heat = (1f - p).coerceIn(0f, 1f)
        val flicker = 0.8f + 0.2f * sin(tau * t * (1f + (noise(i, 45) * 30f).toInt() * 0.05f) + noise(i, 46) * tau)
        val a = (life * (1f - p) * flicker).coerceIn(0f, 1f)
        val glow = Color(1f, 0.22f + 0.55f * heat, 0.05f + 0.2f * heat * heat)
        val r = (1.4f + 1.8f * noise(i, 47)).dp.toPx()
        drawCircle(glow.copy(alpha = 0.07f * a), r * 5f, Offset(x, y))
        drawCircle(glow.copy(alpha = 0.14f * a), r * 2.6f, Offset(x, y))
        if (i % 3 == 0) {
            // A sliver of wood, turning slowly as it burns.
            val len = (4f + 5f * noise(i, 48)).dp.toPx()
            rotate(360f * noise(i, 49) + 40f * sin(tau * t / 10f + i), Offset(x, y)) {
                drawRoundRect(glow.copy(alpha = 0.55f * a), Offset(x - len / 2f, y - r * 0.45f), Size(len, r * 0.9f), CornerRadius(r * 0.45f))
            }
        } else {
            drawCircle(glow.copy(alpha = 0.3f + 0.6f * a), r * (1f - 0.4f * p), Offset(x, y))
        }
    }
}
