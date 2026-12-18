package app.noventa

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalConfiguration
import java.time.format.TextStyle
import java.time.DayOfWeek
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
) {
    val data = model.data
    val today = LocalDate.now()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(monthText)
    // Only the week is shown at first; the month opens from the heading.
    var expanded by rememberSaveable { mutableStateOf(false) }
    var weekText by rememberSaveable { mutableStateOf(today.with(DayOfWeek.MONDAY).toString()) }
    val weekStart = LocalDate.parse(weekText)

    val blanks = month.atDay(1).dayOfWeek.value - 1
    val cells = List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val landscape = isLandscape()
    val density = LocalDensity.current
    // What is over the month when upright.
    var above by remember { mutableStateOf(0.dp) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The month reaches the foot of the screen: its weeks share what is left, after
        // margins and the two heading rows. Too little, and it scrolls.
        val room = maxHeight - (if (isPhone()) 96.dp else 108.dp) - if (landscape) 0.dp else above + 12.dp
        val tall = (room / ((cells.size + 6) / 7) - 4.dp).coerceAtLeast(if (landscape) 44.dp else 52.dp)

        Panes(firstWeight = if (isShort()) 0.75f else 0.33f, spacing = if (isShort()) 6 else 12, first = {
            Column(
                Modifier.onSizeChanged { above = with(density) { it.height.toDp() } },
                verticalArrangement = Arrangement.spacedBy(if (isShort()) 6.dp else 12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("NOVENTA", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                Streaks(data, today)
            }
                TodayBanner(data, today, { onOpen(today) }, onNewCycle)
            }
        }, second = {
            Surface(
                shape = RoundedCornerShape(26.dp),
                // The week floats on the background; only the month sits on a card.
                color = if (expanded) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                border = if (expanded) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)) else null,
            ) {
                Column(Modifier.padding(if (expanded) 8.dp else 0.dp)) {
                    // The arrows set the height of this line: lower on a phone.
                    val line = if (isPhone()) Modifier.height(36.dp) else Modifier
                    val toggle = { 
                        if (expanded) {
                            // Back to a week: this one if it is in the month, else the first.
                            val inMonth = today.takeIf { YearMonth.from(it) == month } ?: month.atDay(1)
                            weekText = inMonth.with(DayOfWeek.MONDAY).toString()
                        } else {
                            monthText = YearMonth.from(weekStart.plusDays(3)).toString()
                        }
                        expanded = !expanded
                    }
                    Row(line.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            if (expanded) monthText = month.minusMonths(1).toString() else weekText = weekStart.minusWeeks(1).toString()
                        }) { Text("‹", fontSize = if (isPhone()) 24.sp else 30.sp) }
                        Row(
                            Modifier.weight(1f).clip(CircleShape).clickable(onClick = toggle),
                            Arrangement.Center, Alignment.CenterVertically,
                        ) {
                            Text(
                                (if (expanded) month.atDay(1).show("yLLLL") else weekStart.show("dMMM") + " – " + weekStart.plusDays(6).show("dMMM"))
                                    .uppercase(textLocale),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                if (expanded) "  ▴" else "  ▾", color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        TextButton(onClick = {
                            if (expanded) monthText = month.plusMonths(1).toString() else weekText = weekStart.plusWeeks(1).toString()
                        }) { Text("›", fontSize = if (isPhone()) 24.sp else 30.sp) }
                    }
                    if (expanded) {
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
                        cells.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth()) {
                                (week + List(7 - week.size) { null }).forEach { date ->
                                    Box(Modifier.weight(1f).padding(2.dp)) {
                                        if (date != null) DayCell(data, date, date == today, tall) { onOpen(date) }
                                    }
                                }
                            }
                        }
                    } else {
                        // Cover flow: the days of the week pass under a fixed centre, and the one in it is the chosen one.
                        val days = (0..6).map { weekStart.plusDays(it.toLong()) }
                        val start = days.indexOf(today).coerceAtLeast(0)
                        key(weekText) {
                            val pager = rememberPagerState(initialPage = start) { 7 }
                            val scope = rememberCoroutineScope()
                            val picked = days[pager.currentPage]
                            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                val side = (maxWidth * 0.52f).coerceAtMost(if (isShort()) 150.dp else 220.dp)
                                val density = LocalDensity.current
                                HorizontalPager(
                                    pager,
                                    Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = (maxWidth - side) / 2),
                                    pageSize = PageSize.Fixed(side),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) { page ->
                                    val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                                    val near = 1f - offset.absoluteValue.coerceIn(0f, 1f)
                                    Box(
                                        Modifier.padding(vertical = 12.dp).zIndex(near)
                                            .graphicsLayer {
                                                val scale = 0.74f + 0.26f * near
                                                scaleX = scale
                                                scaleY = scale
                                                alpha = 0.5f + 0.5f * near
                                                // The sides turn away a little and tuck in behind the centre.
                                                rotationY = (offset * -34f).coerceIn(-50f, 50f)
                                                translationX = offset * side.toPx() * 0.40f
                                                cameraDistance = 14f * density.density
                                            },
                                    ) {
                                        WeekPage(data, days[page], days[page] == today, side) {
                                            if (page == pager.currentPage) onOpen(days[page])
                                            else scope.launch { pager.animateScrollToPage(page) }
                                        }
                                    }
                                }
                            }
                            // Which one it is, in words; tapping the centre opens it.
                            Text(
                                picked.show("EEEEdMMMM").capitalized(),
                                Modifier.fillMaxWidth().padding(top = 2.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            DaySummary(data, picked) { onOpen(picked) }
                        }
                    }
                }
            }
        })
    }
}

@Composable
private fun TodayBanner(data: AppData, today: LocalDate, onOpen: () -> Unit, onNewCycle: () -> Unit) {
    val cycle = data.cycleOn(today)
    val ids = data.workoutsOn(today)
    val color = mainWorkout(ids)?.let(::workoutColor) ?: MaterialTheme.colorScheme.primary
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val log = data.day(today)
    val progress = ids.mapNotNull { WORKOUTS[it] }.map { setProgress(data, today, it) }
    val sets = progress.sumOf { it.second }
    val bySets = sets > 0
    val shown = if (bySets) progress.sumOf { it.first } else ids.count { it in log.done }
    val of = if (bySets) sets else ids.size
    val complete = ids.isNotEmpty() && ids.all { it in log.done }
    // On a phone the month needs the height more than the banner does.
    val low = isPhone()

    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, (if (complete) Mint else color).copy(alpha = 0.45f)),
    ) {
        Column(
            Modifier.background(Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent)))
                .padding(horizontal = 12.dp, vertical = if (low) 10.dp else 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DayRing(if (of == 0) 0f else shown.toFloat() / of, color, complete, Modifier.size(if (low) 76.dp else 96.dp)) {
                    if (ids.isEmpty()) {
                        Text("—", style = MaterialTheme.typography.headlineSmall)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "$shown", style = MaterialTheme.typography.displayLarge.copy(fontSize = 26.sp, lineHeight = 26.sp),
                                color = if (complete) Mint else colors.onSurface,
                            )
                            Text("/ $of", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = colors.onSurfaceVariant)
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    if (cycle != null) {
                        val day = cycle.dayIndex(today)!!
                        Text(
                            stringResource(R.string.block_week, cycle.name, day / 7 + 1, cycle.weeks),
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        )
                        // How far into the block.
                        Box(Modifier.fillMaxWidth().padding(vertical = 5.dp).height(5.dp).clip(CircleShape).background(colors.surface)) {
                            Box(
                                Modifier.fillMaxWidth((day + 1f) / cycle.program.days.size).height(5.dp)
                                    .background(Brush.horizontalGradient(listOf(Red, Ember)), CircleShape),
                            )
                        }
                    }
                    Text(
                        when {
                            ids.isNotEmpty() -> ids.joinToString(" + ") { context.workoutName(it) }
                            cycle != null -> stringResource(R.string.rest_today)
                            data.cycles.isEmpty() -> stringResource(R.string.first_block)
                            else -> stringResource(R.string.nothing_today)
                        },
                        style = MaterialTheme.typography.run { if (low) titleLarge else headlineSmall },
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                Modifier.padding(top = if (low) 8.dp else 12.dp).fillMaxWidth().height(if (low) 46.dp else 54.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Red, Ember)))
                    .clickable(onClick = if (data.cycles.isEmpty()) onNewCycle else onOpen),
                Alignment.Center,
            ) {
                Text(
                    when {
                        data.cycles.isEmpty() -> stringResource(R.string.create_block)
                        ids.isEmpty() -> stringResource(R.string.see_today)
                        else -> stringResource(R.string.lets_go)
                    },
                    style = MaterialTheme.typography.titleMedium, color = Color.White,
                )
            }
        }
    }
}

/** Solid when everything is done, outlined when partly done, tinted while pending. */
@Composable
private fun DayCell(data: AppData, date: LocalDate, isToday: Boolean, tall: Dp, onClick: () -> Unit) {
    val ids = data.workoutsOn(date)
    val day = data.day(date)
    val done = day.done
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val color = mainWorkout(ids)?.let(::workoutColor) ?: Color.Transparent
    val complete = ids.isNotEmpty() && done.containsAll(ids)
    val partial = !complete && ids.any { it in done }
    val shape = RoundedCornerShape(14.dp)
    val deep = Color(color.red * 0.7f, color.green * 0.65f, color.blue * 0.75f)

    var modifier = Modifier.fillMaxWidth().height(tall).clip(shape)
        .background(if (complete) Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.12f))) else Brush.verticalGradient(listOf(color.copy(alpha = if (ids.isEmpty()) 0f else 0.26f), color.copy(alpha = if (ids.isEmpty()) 0f else 0.12f))))
        .clickable(onClick = onClick)
        .drawWithContent {
            drawContent()
            if (complete) {
                // The same pen stroke as the week leaves, fading at both ends.
                val from = Offset(size.width * 0.12f, size.height * 0.88f)
                val to = Offset(size.width * 0.88f, size.height * 0.12f)
                drawLine(
                    Brush.linearGradient(listOf(Color.Transparent, color.copy(alpha = 0.95f), Color.White.copy(alpha = 0.9f), color.copy(alpha = 0.95f), Color.Transparent), from, to),
                    from, to, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round,
                )
            }
        }
    if (partial) modifier = modifier.border(2.dp, color, shape)
    if (isToday) modifier = modifier.border(2.5.dp, colors.onSurface, shape)

    // How much a cell says depends on its size.
    val short = tall < 62.dp
    // Under this, the two dots go down the corner instead of taking a line.
    val tight = tall < 78.dp
    val roomy = tall >= 96.dp && LocalConfiguration.current.smallestScreenWidthDp >= 600
    val text = if (complete) colors.onSurface.copy(alpha = 0.55f) else colors.onSurface
    val size = if (roomy) 13.sp else if (tight) 9.5.sp else 11.sp
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(top = if (roomy) 6.dp else 2.dp, start = 2.dp, end = 2.dp),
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
            val names = if (roomy) ids.map { context.workoutName(it) } else ids.map { context.workoutShort(it) }
            val lines = if (short || tight && names.size > 2) names.chunked(2).map { it.joinToString(" ") } else names
            lines.take(3).forEach {
                Text(
                    it,
                    color = text,
                    fontSize = size,
                    lineHeight = size * if (tight) 1.15f else 1.2f,
                    textAlign = TextAlign.Center,
                    textDecoration = if (complete) TextDecoration.LineThrough else null,
                    maxLines = if (roomy) 2 else 1,
                    overflow = if (roomy) TextOverflow.Ellipsis else TextOverflow.Clip,
                )
            }
            if (!tight && (day.food != null || day.alcoholFree != null)) {
                Row(Modifier.padding(top = if (roomy) 6.dp else 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HabitDot(day.food, if (roomy) 12 else 8)
                    HabitDot(day.alcoholFree, if (roomy) 12 else 8)
                }
            }
        }
        if (tight) {
            Column(Modifier.align(Alignment.TopEnd).padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HabitDot(day.food, 6)
                HabitDot(day.alcoholFree, 6)
            }
        }
    }
}

/** One day as a leaf of a tear-off calendar: a coloured head with the weekday, the date big, the sessions below. */
@Composable
private fun WeekPage(data: AppData, date: LocalDate, isToday: Boolean, side: Dp, onClick: () -> Unit) {
    val ids = data.workoutsOn(date)
    val day = data.day(date)
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val color = mainWorkout(ids)?.let(::workoutColor) ?: colors.outline
    val complete = ids.isNotEmpty() && day.done.containsAll(ids)
    val partial = !complete && ids.any { it in day.done }
    val shape = RoundedCornerShape(18.dp)
    val deep = Color(color.red * 0.7f, color.green * 0.65f, color.blue * 0.75f)
    val ink = if (complete) colors.onSurface.copy(alpha = 0.55f) else colors.onSurface
    val quiet = if (complete) colors.onSurfaceVariant.copy(alpha = 0.7f) else colors.onSurfaceVariant
    val roomy = side >= 130.dp
    // On the leaf of a cover flow, with room to spare, everything grows.
    val big = side >= 170.dp

    var modifier = Modifier.size(side).then(if (isToday) Modifier.shadow(14.dp, shape, ambientColor = color, spotColor = color) else Modifier.shadow(3.dp, shape)).clip(shape)
        .background(colors.surface)
        .background(
            if (complete) Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.12f)))
            else Brush.verticalGradient(listOf(color.copy(alpha = if (ids.isEmpty()) 0f else 0.20f), color.copy(alpha = if (ids.isEmpty()) 0f else 0.08f))),
        )
        .clickable(onClick = onClick)
        .drawWithContent {
            drawContent()
            if (complete) {
                // A single bold stroke across the leaf, fading at both ends, like a pen.
                val from = Offset(size.width * 0.14f, size.height * 0.86f)
                val to = Offset(size.width * 0.86f, size.height * 0.30f)
                drawLine(
                    Brush.linearGradient(listOf(Color.Transparent, color.copy(alpha = 0.95f), Color.White.copy(alpha = 0.9f), color.copy(alpha = 0.95f), Color.Transparent), from, to),
                    from, to, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round,
                )
            }
        }
    if (partial) modifier = modifier.border(2.dp, color, shape)
    if (isToday) modifier = modifier.border(2.5.dp, colors.onSurface, shape)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // The head of the leaf, with two binding holes.
        Box(
            Modifier.fillMaxWidth().height(if (big) 38.dp else if (roomy) 30.dp else 24.dp)
                .background(if (complete) color.copy(alpha = 0.55f) else if (ids.isEmpty()) colors.surfaceVariant else color),
            Alignment.Center,
        ) {
            Text(
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, textLocale).uppercase(textLocale) + if (complete) "  ✓" else "",
                color = if (ids.isEmpty() && !complete) colors.onSurfaceVariant else Color.White,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.SpaceBetween) {
                repeat(2) { Box(Modifier.size(5.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape)) }
            }
        }
        Text(
            date.dayOfMonth.toString(),
            color = ink,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = if (big) (if (isToday) 84.sp else 68.sp) else if (roomy) (if (isToday) 60.sp else 46.sp) else (if (isToday) 45.sp else 38.sp),
                lineHeight = if (big) (if (isToday) 88.sp else 72.sp) else if (roomy) (if (isToday) 64.sp else 50.sp) else (if (isToday) 46.sp else 40.sp),
                // Today's number glows.
                shadow = if (isToday) Shadow(Color.White.copy(alpha = 0.9f), Offset.Zero, 28f) else null,
            ),
        )
        val names = if (ids.isEmpty()) listOf(stringResource(R.string.week_rest)) else if (roomy) ids.map { context.workoutName(it) } else ids.map { context.workoutShort(it) }
        Text(
            names.joinToString("\n"),
            Modifier.padding(horizontal = 6.dp),
            color = quiet, textAlign = TextAlign.Center,
            textDecoration = if (complete) TextDecoration.LineThrough else null,
            fontSize = if (big) 16.sp else if (roomy) 12.sp else 10.5.sp, lineHeight = if (big) 19.sp else if (roomy) 14.sp else 12.sp,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        if (day.food != null || day.alcoholFree != null) {
            Row(Modifier.padding(top = 1.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                HabitDot(day.food, 8)
                HabitDot(day.alcoholFree, 8)
            }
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

/** What the chosen day holds: each session with its sets and, in a strip to scroll, its exercises moving. */
@Composable
private fun DaySummary(data: AppData, date: LocalDate, onOpen: () -> Unit) {
    val ids = data.workoutsOn(date)
    val day = data.day(date)
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (ids.isEmpty()) {
            Text(stringResource(R.string.day_rest), Modifier.fillMaxWidth(), color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        ids.mapNotNull { WORKOUTS[it] }.forEach { workout ->
            val color = workoutColor(workout.id)
            val (filled, total) = setProgress(data, date, workout)
            val done = workout.id in day.done
            NCard(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
                Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(color, CircleShape))
                        Text(context.workoutName(workout.id), Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (total > 0) Text(
                            if (done) "✓" else "$filled / $total",
                            color = if (done) GOOD else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (total > 0) {
                        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(colors.surfaceVariant)) {
                            Box(
                                Modifier.fillMaxWidth(if (done) 1f else filled.toFloat() / total).height(5.dp)
                                    .background(if (done) GOOD else color, CircleShape),
                            )
                        }
                    }
                    if (workout.exercises.isNotEmpty()) {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(workout.exercises, key = { it.name }) { exercise ->
                                ExerciseTile(exercise.name, color, context.exerciseName(exercise.name))
                            }
                        }
                    }
                }
            }
        }
        // The habits of the day.
        if (day.food != null || day.alcoholFree != null) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                day.food?.let { HabitPill(stringResource(if (it) R.string.ate_well else R.string.ate_badly), it) }
                day.alcoholFree?.let { HabitPill(stringResource(if (it) R.string.no_alcohol else R.string.drank), it) }
            }
        }
        NOutlinedButton(onClick = onOpen, Modifier.fillMaxWidth()) { Text(stringResource(R.string.open_day)) }
    }
}

/** A small tile for an exercise: its figure moving on the background, and its name. */
@Composable
private fun ExerciseTile(name: String, color: Color, label: String) {
    Column(Modifier.width(104.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.background),
            Alignment.Center,
        ) {
            when {
                name in SCENES -> ExerciseFigure3D(name, color, Modifier.fillMaxSize(), turnable = false)
                hasFigure(name) -> ExerciseFigure(name, color, Modifier.fillMaxSize().padding(6.dp))
                else -> Icon(painterResource(R.drawable.ic_dumbbell), contentDescription = null, tint = color.copy(alpha = 0.7f), modifier = Modifier.size(30.dp))
            }
        }
        Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
    }
}

@Composable
private fun HabitPill(text: String, good: Boolean) {
    val tint = if (good) GOOD else BAD
    Box(Modifier.clip(CircleShape).background(tint.copy(alpha = 0.18f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(text, color = tint, style = MaterialTheme.typography.titleSmall)
    }
}
