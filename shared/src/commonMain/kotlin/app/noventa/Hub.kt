package app.noventa

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import app.noventa.res.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue

/** The places of the app: Home is the hub, and the rest are reached from it. */
enum class Page(val label: StringResource, val icon: DrawableResource) {
    HOME(Res.string.nav_calendar, Res.drawable.ic_calendar),
    BODY(Res.string.nav_body, Res.drawable.ic_scale),
    PROGRESS(Res.string.nav_progress, Res.drawable.ic_progress),
    PLANS(Res.string.nav_plans, Res.drawable.ic_dumbbell),
    SETTINGS(Res.string.nav_settings, Res.drawable.ic_settings),
}

/** Boxes at the foot of Home, each going to its own place: icon over name, [columns] to a row. */
@Composable
fun Hub(onGo: (Page) -> Unit, columns: Int, modifier: Modifier = Modifier) {
    val pages = listOf(Page.BODY, Page.PROGRESS, Page.PLANS, Page.SETTINGS)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pages.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { page ->
                    NCard(Modifier.weight(1f).clickable { onGo(page) }, container = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
                            Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Red.copy(alpha = 0.16f)),
                                Alignment.Center,
                            ) { Icon(painterResource(page.icon), contentDescription = null, tint = Ember) }
                            FitText(stringResource(page.label))
                        }
                    }
                }
            }
        }
    }
}

/** How tall the bar of places is; the backgrounds run on under it. */
val PAGE_BAR_HEIGHT = 64.dp

/** The height of a bar the screen's background should run on under, besides the navigation bar. */
val LocalUnderBar = androidx.compose.runtime.compositionLocalOf { 0.dp }

/** The places in the order they sit in the bar: Home in the middle, the others spread round it like spokes. */
val PAGE_ORDER = listOf(Page.BODY, Page.PROGRESS, Page.HOME, Page.PLANS, Page.SETTINGS)

/**
 * The bar at the foot of every place: the five places side by side, the one you are in lit, and Home at the hub of it,
 * a raised emblem ringed with the weeks of the block. It is see-through and runs on under the navigation bar.
 * [pending] is a session left to do today, which makes the emblem breathe like an ember.
 */
@Composable
fun PageBar(current: Page, onGo: (Page) -> Unit, weeks: Int = 0, dayIndex: Int = 0, pending: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val foot = WindowInsets.systemBars.getBottom(LocalDensity.current).toFloat()
    val breath by androidx.compose.animation.core.rememberInfiniteTransition(label = "hub").animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "breath",
    )
    fun go(page: Page) {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        onGo(page)
    }
    Row(
        Modifier.fillMaxWidth().height(PAGE_BAR_HEIGHT)
            .drawBehind {
                // See-through, so the background of the place shows behind it.
                drawRect(colors.surfaceContainer.copy(alpha = 0.55f), Offset.Zero, Size(size.width, size.height + foot))
                drawRect(colors.outline.copy(alpha = 0.35f), Offset.Zero, Size(size.width, 1.dp.toPx()))
            }
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        PAGE_ORDER.forEach { page ->
            val on = page == current
            if (page == Page.HOME) {
                Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = !on, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { go(page) }.semantics { selected = on }) {
                    val ring = 62.dp
                    Box(
                        Modifier.align(Alignment.TopCenter).offset(y = (-20).dp).size(ring)
                            .drawBehind {
                                // A halo that breathes while a session is waiting.
                                if (pending || on) drawCircle(Brush.radialGradient(listOf(Ember.copy(alpha = (if (pending) 0.14f + 0.10f * breath else 0.10f)), Color.Transparent), center, size.minDimension * 0.68f), size.minDimension * 0.68f)
                            }
                            .clip(CircleShape)
                            .background(if (on) Brush.linearGradient(listOf(Red, Ember)) else Brush.linearGradient(listOf(colors.surfaceContainerHigh, colors.surfaceContainerHighest)), CircleShape),
                        Alignment.Center,
                    ) {
                        if (weeks > 0) WeeksRing(weeks, dayIndex, Modifier.fillMaxSize().padding(3.dp), off = if (on) Color.White.copy(alpha = 0.28f) else Color(0xFF3A3D47), lit = if (on) Color.White else null)
                        Icon(painterResource(page.icon), contentDescription = null, Modifier.size(24.dp), tint = if (on) Color.White else Ember)
                    }
                    FitText(
                        stringResource(page.label), Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
                        color = if (on) Ember else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, minSize = 8f,
                    )
                }
            } else {
                Column(
                    Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) Red.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable(enabled = !on) { go(page) }
                        .semantics { selected = on }
                        .padding(vertical = 4.dp),
                    Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(page.icon), contentDescription = null, Modifier.size(22.dp), tint = if (on) Ember else colors.onSurfaceVariant)
                    FitText(stringResource(page.label), color = if (on) Ember else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, minSize = 8f)
                }
            }
        }
    }
}

/** One line of text that shrinks until it fits its width, never cut with an ellipsis, whatever the language. */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
    textAlign: androidx.compose.ui.text.style.TextAlign? = null,
    minSize: Float = 9f,
) {
    var size by remember(text, style.fontSize) { mutableStateOf(style.fontSize) }
    Text(
        text, modifier, color = color, textAlign = textAlign,
        maxLines = 1, softWrap = false,
        style = style.copy(fontSize = size),
        onTextLayout = { if (it.hasVisualOverflow && size.value > minSize) size = (size.value - 1f).sp },
    )
}
