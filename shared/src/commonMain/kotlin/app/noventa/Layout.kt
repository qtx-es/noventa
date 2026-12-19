package app.noventa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/*
 * Two ways of laying out every screen. Upright, one column no wider than reads
 * well; lying down, two side by side, each scrolling on its own.
 */

private val READING = 680.dp
private val GAP = 12.dp

/** The window, in dp: width, then height. */
@Composable
private fun windowDp(): Pair<Float, Float> {
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current.density
    return size.width / density to size.height / density
}

/** The widest the two-pane pages grow; beyond it (a desktop window) they stay in the middle. */
private val WIDEST = 1400.dp

@Composable
fun isLandscape(): Boolean = windowDp().let { it.first > it.second }

/** A phone lying down: everything has to be lower. */
@Composable
fun isShort(): Boolean = windowDp().second < 500

/** A phone either way up, as opposed to a tablet. */
@Composable
fun isPhone(): Boolean = windowDp().let { minOf(it.first, it.second) < 600 }

@Composable
fun Panes(
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit,
    firstWeight: Float = 1f,
    spacing: Int = 12,
    /** Whether the page may scroll; a page made to fit the screen holds still. */
    scrollable: Boolean = true,
    /** The most the first pane takes of a wide window; what it leaves goes to the second. */
    firstMax: Dp = Dp.Unspecified,
    /** How wide the two panes may grow before they stay together in the middle. */
    widest: Dp = WIDEST,
) {
    val apart = Arrangement.spacedBy(spacing.dp)
    if (isLandscape()) {
        // On a desktop window the two panes would be a metre wide: they stay together, in the middle.
        BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
        val firstWidth = if (firstMax == Dp.Unspecified) Dp.Unspecified
            else minOf(firstMax, (minOf(maxWidth, widest) - GAP * 3) * firstWeight / (1f + firstWeight))
        Row(Modifier.widthIn(max = widest).fillMaxSize().imePadding().padding(horizontal = GAP), horizontalArrangement = Arrangement.spacedBy(GAP)) {
            listOf(firstWeight to first, 1f to second).forEachIndexed { index, (weight, content) ->
                Column(
                    (if (index == 0 && firstWidth != Dp.Unspecified) Modifier.width(firstWidth) else Modifier.weight(weight)).fillMaxHeight().then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(vertical = GAP),
                    verticalArrangement = apart,
                    content = content,
                )
            }
        }
        }
    } else {
        Box(Modifier.fillMaxSize().imePadding().then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = READING).fillMaxWidth().padding(GAP), verticalArrangement = apart) {
                first()
                second()
            }
        }
    }
}

/** The same for long lists. [bottom] leaves room for a button floating over the end. */
@Composable
fun LazyPanes(
    first: LazyListScope.() -> Unit,
    second: LazyListScope.() -> Unit,
    bottom: Int = 12,
    firstWeight: Float = 1f,
    /** As tall as what is in it, leaving the rest of the screen to something else. */
    wrap: Boolean = false,
) {
    val padding = PaddingValues(top = GAP, bottom = bottom.dp)
    val apart = Arrangement.spacedBy(10.dp)
    val whole = if (wrap) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
    val column = if (wrap) Modifier else Modifier.fillMaxHeight()
    if (isLandscape()) {
        Box(whole, Alignment.TopCenter) {
        Row(Modifier.widthIn(max = WIDEST).then(whole).imePadding().padding(horizontal = GAP), horizontalArrangement = Arrangement.spacedBy(GAP)) {
            LazyColumn(column.weight(firstWeight), contentPadding = padding, verticalArrangement = apart, content = first)
            LazyColumn(column.weight(1f), contentPadding = padding, verticalArrangement = apart, content = second)
        }
        }
    } else {
        Box(whole.imePadding(), Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = READING).then(whole).padding(horizontal = GAP),
                contentPadding = padding,
                verticalArrangement = apart,
            ) {
                first()
                second()
            }
        }
    }
}
