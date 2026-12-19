package app.noventa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noventa.res.Res
import app.noventa.res.barlow_condensed_bold
import app.noventa.res.barlow_condensed_extrabold
import app.noventa.res.inter
import org.jetbrains.compose.resources.Font

private val Orange = Color(0xFFFF5A36)
private val Ink = Color(0xFF0E0F13)
private val Card = Color(0xFF191B21)
private val Muted = Color(0xFFA6A9B4)

/**
 * A first look at what already runs in the browser: the exercise figures, drawn by the
 * same code as in the Android app. The screens come next.
 */
@Composable
fun WebPreview() {
    val display = FontFamily(
        Font(Res.font.barlow_condensed_bold, FontWeight.Bold),
        Font(Res.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
    )
    val body = FontFamily(Font(Res.font.inter, FontWeight.Normal))
    val workouts = remember { WORKOUTS.values.filter { w -> w.exercises.any { it.name in SCENES || hasFigure(it.name) } } }
    var selected by remember { mutableStateOf(workouts.first()) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Orange, background = Ink, surface = Ink)) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
                Text("NOVENTA", fontFamily = display, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, color = Color.White, modifier = Modifier.padding(top = 16.dp))
                Text("${workouts.size} sessions with drawn figures · web preview", fontFamily = body, color = Muted, fontSize = 14.sp)
                LazyRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(workouts) { w ->
                        val on = w == selected
                        Text(
                            w.name, fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                            color = if (on) Color.White else Muted,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Orange else Card)
                                .border(1.dp, if (on) Orange else Color(0xFF30333D), RoundedCornerShape(50))
                                .clickable { selected = w }.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                val shown = selected.exercises.filter { it.name in SCENES || hasFigure(it.name) }
                LazyVerticalGrid(GridCells.Adaptive(160.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shown) { exercise ->
                        Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Card).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (SCENES.containsKey(exercise.name)) ExerciseFigure3D(exercise.name, Orange, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)))
                            else ExerciseFigure(exercise.name, Orange, Modifier.fillMaxWidth().height(150.dp))
                            Text(exercise.name, fontFamily = body, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
}
