package app.noventa

import androidx.compose.foundation.border
import app.noventa.res.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The app is dark only; charts read this to pick their colours. */
internal val Red = Color(0xFFFF4B2B)
internal val Lime = Color(0xFF9BF05A)
internal val Mint = Color(0xFF2EDC6E)
internal val Ember = Color(0xFFFF8F3D)

val LocalDark = staticCompositionLocalOf { true }

private val Orange = Color(0xFFFF5A36)

private val DarkColors = darkColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2117),
    onPrimaryContainer = Color(0xFFFFD9CF),
    secondaryContainer = Color(0xFF3A2520),
    onSecondaryContainer = Color(0xFFFFD9CF),
    background = Color(0xFF0E0F13),
    onBackground = Color(0xFFF2F2F5),
    surface = Color(0xFF0E0F13),
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF23262E),
    onSurfaceVariant = Color(0xFFA6A9B4),
    surfaceContainer = Color(0xFF191B21),
    surfaceContainerLow = Color(0xFF191B21),
    surfaceContainerHigh = Color(0xFF21242C),
    surfaceContainerHighest = Color(0xFF191B21),
    outline = Color(0xFF4A4E5A),
    outlineVariant = Color(0xFF30333D),
)

/** Barlow Condensed for figures and headings, Inter for the rest (both SIL Open Font License). */
val Display: FontFamily
    @Composable get() = scriptFont(stringResource(Res.string.locale_tag), heading = true) ?: FontFamily(
        Font(Res.font.barlow_condensed_bold, FontWeight.Bold),
        Font(Res.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
    )

val InterFamily: FontFamily
    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    @Composable get() = scriptFont(stringResource(Res.string.locale_tag), heading = false) ?: FontFamily(
        Font(Res.font.inter, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(Res.font.inter, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(Res.font.inter, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(Res.font.inter, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

@Composable
private fun headlines(): Typography {
    val base = Typography()
    val inter = InterFamily
    val display = Display
    fun TextStyle.body() = copy(fontFamily = inter)
    fun TextStyle.sporty(weight: FontWeight = FontWeight.ExtraBold) = copy(fontFamily = display, fontWeight = weight)
    return base.copy(
        displayLarge = base.displayLarge.sporty(),
        displayMedium = base.displayMedium.sporty(),
        displaySmall = base.displaySmall.sporty(),
        headlineLarge = base.headlineLarge.sporty().copy(fontSize = 38.sp),
        headlineMedium = base.headlineMedium.sporty().copy(fontSize = 32.sp),
        headlineSmall = base.headlineSmall.sporty().copy(fontSize = 28.sp),
        titleLarge = base.titleLarge.sporty().copy(fontSize = 24.sp),
        titleMedium = base.titleMedium.sporty(FontWeight.Bold).copy(fontSize = 21.sp),
        titleSmall = base.titleSmall.body(),
        bodyLarge = base.bodyLarge.body(),
        bodyMedium = base.bodyMedium.body(),
        bodySmall = base.bodySmall.body(),
        labelLarge = base.labelLarge.sporty(FontWeight.Bold).copy(fontSize = 17.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
        labelMedium = base.labelMedium.body(),
        labelSmall = base.labelSmall.body(),
    )
}

@Composable
fun NoventaTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDark provides true) {
        MaterialTheme(
            colorScheme = DarkColors,
            typography = headlines(),
            shapes = Shapes(
                extraSmall = RoundedCornerShape(12.dp),
                small = RoundedCornerShape(18.dp),
                medium = RoundedCornerShape(26.dp),
                large = RoundedCornerShape(28.dp),
            ),
        ) { Surface(content = content) }
    }
}

/** The session that gives a day its colour: the added cardio of Doubles does not hide the rest. */
fun mainWorkout(ids: List<String>): String? = ids.firstOrNull { it != "cardiox" } ?: ids.firstOrNull()

/** Each kind of session has its own colour; it always comes with the name too. */
fun workoutColor(id: String): Color = when (id) {
    "cb", "cst" -> Color(0xFFE5431C)
    "bb" -> Color(0xFF7B52D9)
    "sa" -> Color(0xFFD9368B)
    "lb" -> Color(0xFF1F9D55)
    "arx", "core" -> Color(0xFF8FB339)
    "plyo", "kenpo", "cardiox" -> Color(0xFF2274D6)
    "hiit", "liss", "x2bp", "x2pl", "x2pu" -> Color(0xFF0E94A8)
    "x2core", "x2ar" -> Color(0xFF8FB339)
    "x2cbb", "x2cst" -> Color(0xFFE5431C)
    "x2base", "x2vs" -> Color(0xFF7B52D9)
    "x2sa" -> Color(0xFFD9368B)
    "x2total" -> Color(0xFF1F9D55)
    "plyocide" -> Color(0xFF2274D6)
    "x3ts" -> Color(0xFF1F9D55)
    "x3agility", "x3accel", "x3decel" -> Color(0xFF2274D6)
    "x3challenge", "x3eu", "x3el" -> Color(0xFFE5431C)
    "x3cvx", "x3inc", "x3mmx" -> Color(0xFF0E94A8)
    "x3warrior", "x3trio" -> Color(0xFFD9368B)
    "x3iso" -> Color(0xFF7B52D9)
    "x3pilates", "x3dynamix" -> Color(0xFF8FB339)
    else -> Color(0xFF5B6CCF)
}

/** The coloured banner that heads a screen. */
@Composable
fun Hero(color: Color, low: Boolean = isShort(), content: @Composable ColumnScope.() -> Unit) {
    val deep = Color(color.red * 0.55f, color.green * 0.45f, color.blue * 0.6f)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(color, deep)))
            .padding(horizontal = 18.dp, vertical = if (low) 10.dp else 18.dp),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides Color.White,
            content = { content() },
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text.upper(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

/** The card of every screen: dark, rounded and with a fine edge, like the ones of the focus screen. */
@Composable
fun NCard(
    modifier: Modifier = Modifier,
    border: androidx.compose.foundation.BorderStroke? = null,
    container: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.material3.Card(
        modifier,
        shape = RoundedCornerShape(26.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = container ?: colors.surfaceContainerHigh),
        border = border ?: androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
        content = content,
    )
}

/** The main button: a pill with the orange gradient, grey while it cannot be pressed. */
@Composable
fun NButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.heightIn(min = 52.dp).clip(CircleShape)
            .background(if (enabled) Brush.horizontalGradient(listOf(Red, Ember)) else Brush.horizontalGradient(listOf(colors.surfaceVariant, colors.surfaceVariant)))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        Arrangement.Center,
        Alignment.CenterVertically,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (enabled) Color.White else colors.onSurfaceVariant.copy(alpha = 0.6f),
        ) {
            androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.titleMedium) { content() }
        }
    }
}

/** The second button: a pill with an outline, red when it destroys something. */
@Composable
fun NOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.5f)
        danger -> colors.error
        else -> colors.onSurface
    }
    Row(
        modifier.heightIn(min = 52.dp).clip(CircleShape)
            .border(1.dp, if (danger && enabled) colors.error.copy(alpha = 0.6f) else colors.outline.copy(alpha = if (enabled) 1f else 0.5f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        Arrangement.Center,
        Alignment.CenterVertically,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides tint) {
            androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.titleMedium) { content() }
        }
    }
}

/**
 * Arrows, ticks and the like come from Inter: the heading font has none of them, and on the web a missing glyph is drawn as a
 * box (Android falls back to a system font by itself).
 */
@Composable
fun symbolic(text: String): androidx.compose.ui.text.AnnotatedString {
    val inter = InterFamily
    return androidx.compose.ui.text.buildAnnotatedString {
        for (c in text) {
            if (c in "\u2713\u25B6\u26A0\u2191\u2193\u25BC\u25B2") {
                pushStyle(androidx.compose.ui.text.SpanStyle(fontFamily = inter)); append(c); pop()
            } else append(c)
        }
    }
}
