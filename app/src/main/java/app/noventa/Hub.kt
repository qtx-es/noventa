package app.noventa

import androidx.annotation.StringRes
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue

/** The places of the app: Home is the hub, and the rest are reached from it. */
enum class Page(@StringRes val label: Int, val icon: Int) {
    HOME(R.string.nav_calendar, R.drawable.ic_calendar),
    BODY(R.string.nav_body, R.drawable.ic_scale),
    PROGRESS(R.string.nav_progress, R.drawable.ic_progress),
    PLANS(R.string.nav_plans, R.drawable.ic_dumbbell),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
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

/** The way back to Home from the places reached from it, the same line as the day screen has. */
@Composable
fun BackToHome(onBack: () -> Unit) {
    TextButton(onClick = onBack, if (isPhone()) Modifier.height(36.dp) else Modifier) {
        Text("‹ " + stringResource(R.string.nav_calendar))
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
