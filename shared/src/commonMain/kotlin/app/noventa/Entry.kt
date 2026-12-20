package app.noventa

import androidx.compose.ui.unit.LayoutDirection
import app.noventa.res.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/** The figures offered, and where the strip opens when there is nothing to go by. */
class Scale(val values: List<Double>, val usual: Double, val decimal: Boolean = false)

private fun steps(step: Double, to: Double, from: Double = 0.0) =
    List(((to - from) / step).roundToInt() + 1) { from + it * step }

private fun scale(vararg runs: List<Double>) = runs.flatMap { it }.distinct().sorted()

val REPS = Scale(steps(1.0, 100.0), 10.0)
val SECONDS = Scale(steps(5.0, 600.0), 30.0)
val MINUTES = Scale(steps(5.0, 240.0), 30.0)

/** Dumbbells and plates: by ones and by two and a half. */
fun weights(unit: Measured) = if (unit == Measured.LB) {
    Scale(scale(steps(2.5, 50.0), steps(5.0, 250.0)), 20.0, decimal = true)
} else {
    Scale(scale(steps(1.0, 20.0), steps(2.5, 120.0)), 10.0, decimal = true)
}

fun distances(unit: Measured) = when (unit) {
    Measured.M, Measured.YD -> Scale(steps(250.0, 20_000.0), 2000.0, decimal = true)
    Measured.KM -> Scale(steps(0.5, 100.0), 5.0, decimal = true)
    else -> Scale(steps(0.25, 60.0), 3.0, decimal = true)
}

/** A sideways swipe that reaches the end of a strip stays there: it does not turn the page. */
private val KEEP_SWIPES = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = Offset(available.x, 0f)
}

/** Fades out each end of a strip that goes on past it. */
internal fun Modifier.fadeWhereThereIsMore(strip: LazyListState) =
    // Drawn apart, so that the fade erases the strip and not what is behind it.
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val wide = 48.dp.toPx()
        val rtl = layoutDirection == LayoutDirection.Rtl
        val left = if (rtl) strip.canScrollForward else strip.canScrollBackward
        val right = if (rtl) strip.canScrollBackward else strip.canScrollForward
        if (left) {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, wide), size = Size(wide, size.height), blendMode = BlendMode.DstIn)
        }
        if (right) {
            val from = size.width - wide
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), from, size.width),
                topLeft = Offset(from, 0f),
                size = Size(wide, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/**
 * One figure to fill in: a tap on the strip writes it, a tap on the big number
 * types any other. [value] and [last] are written in [unit]; [last], what was done
 * last time, is outlined and is where the strip opens. [note] is what last time
 * asked for ([MORE] or [LESS]) and marks that figure with an arrow; [onNote], when
 * given, shows the buttons that leave the same kind of note for next time, [mark]
 * being the one already left.
 */
@Composable
fun ValuePicker(
    label: String,
    value: String,
    last: String?,
    unit: String?,
    scale: Scale,
    note: String = "",
    mark: String = "",
    onNote: ((String) -> Unit)? = null,
    onPick: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val now = parseNumber(value)
    val before = last?.let(::parseNumber)
    val asked = pendingNote(note, before, now)
    // What was written off the strip has its place in it too.
    val values = remember(scale.values, now, before) { scale(scale.values, listOfNotNull(now, before)) }
    fun place(of: Double) = values.indices.minBy { abs(values[it] - of) }
    val strip = rememberLazyListState((place(now ?: before ?: scale.usual) - 2).coerceAtLeast(0))
    var typing by rememberSaveable { mutableStateOf(false) }

    // Typed or repeated: bring it into sight.
    LaunchedEffect(value) {
        val index = place(now ?: return@LaunchedEffect)
        if (strip.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            strip.animateScrollToItem((index - 2).coerceAtLeast(0))
        }
    }

    val short = isShort()
    Column(Modifier.fillMaxWidth().padding(top = if (short) 0.dp else 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { typing = true },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (onNote != null) {
                    Spacer(Modifier.width(8.dp))
                    NoteButton("▼", mark == LESS, enabled = value.isNotBlank()) { onNote(if (mark == LESS) "" else LESS) }
                    Spacer(Modifier.width(4.dp))
                    NoteButton("▲", mark == MORE, enabled = value.isNotBlank()) { onNote(if (mark == MORE) "" else MORE) }
                }
            }
            Text(
                if (value.isBlank()) "—" else value + (unit?.let { " $it" } ?: ""),
                style = MaterialTheme.typography.run { if (short) titleLarge else headlineMedium },
                color = if (value.isBlank()) colors.onSurfaceVariant else colors.primary,
            )
        }
        LazyRow(
            Modifier.fillMaxWidth().fadeWhereThereIsMore(strip).nestedScroll(KEEP_SWIPES),
            state = strip,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(values.size) { i ->
                val figure = values[i]
                val chosen = figure == now
                Surface(
                    // The chosen one again takes it back.
                    onClick = { onPick(if (chosen) "" else plain(figure)) },
                    modifier = Modifier.width(64.dp).height(if (short) 44.dp else 56.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (chosen) colors.primary else colors.surfaceVariant,
                    contentColor = if (chosen) colors.onPrimary else colors.onSurfaceVariant,
                    border = if (!chosen && figure == before) BorderStroke(2.dp, colors.primary) else null,
                ) {
                    Box {
                        Text(
                            plain(figure),
                            Modifier.fillMaxWidth().padding(top = if (short) 8.dp else 14.dp),
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        if (asked.isNotEmpty() && figure == before) {
                            Text(
                                if (asked == MORE) "▲" else "▼",
                                Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 7.dp),
                                color = if (chosen) colors.onPrimary else colors.primary,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }

    if (typing) {
        TypeValue(label, value, unit, scale.decimal, onDismiss = { typing = false }) {
            typing = false
            onPick(it)
        }
    }
}

private val DONE_GREEN = Color(0xFF2EA84F)

/** The green check that tells an exercise has been written down. */
@Composable
fun DoneCheck(done: Boolean, modifier: Modifier = Modifier) {
    if (done) Text(symbolic("✓"), modifier, color = DONE_GREEN, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun NoteButton(arrow: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(width = 36.dp, height = 28.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (on) colors.primary else colors.surfaceVariant,
        contentColor = if (on) colors.onPrimary else colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.4f),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(arrow, fontSize = 12.sp) }
    }
}

@Composable
private fun TypeValue(
    label: String,
    value: String,
    unit: String?,
    decimal: Boolean,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit,
) {
    // All selected, so that typing replaces it.
    var text by remember { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun done() = onDone(text.text.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.text.length <= 7) text = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true,
                suffix = unit?.let { { Text(it) } },
                textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { done() }),
            )
        },
        confirmButton = { TextButton(onClick = ::done) { Text(stringResource(Res.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
