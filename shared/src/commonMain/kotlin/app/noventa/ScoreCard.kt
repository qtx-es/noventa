package app.noventa

import androidx.compose.foundation.text.KeyboardOptions
import app.noventa.res.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private const val CM_PER_INCH = 2.54

private fun colorOf(mark: Double) = when {
    mark >= 8 -> GOOD
    mark >= 5 -> Color(0xFFE0A100)
    else -> BAD
}

/** The mark, what it is made of, and the two facts about oneself it needs. */
@Composable
fun ScoreCard(model: TrackViewModel) {
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) ProfileDialog(model) { editing = false }
    val data = model.data
    val (readings, mark) = score(data)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    NCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.score_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (mark != null) {
                    Text("${formatNumber(mark)} / 10", color = colorOf(mark), style = MaterialTheme.typography.headlineMedium)
                }
            }
            readings.forEach {
                val name = stringResource(
                    when (it.sign) {
                        Sign.BMI -> Res.string.bmi
                        Sign.FAT -> Res.string.fat
                        Sign.MUSCLE -> Res.string.muscle
                        Sign.WATER -> Res.string.water
                    },
                )
                val level = stringResource(
                    when (it.level) {
                        Level.LOW -> Res.string.level_low
                        Level.GOOD -> Res.string.level_good
                        Level.HIGH -> Res.string.level_high
                    },
                )
                val unit = if (it.sign == Sign.BMI) "" else " %"
                val range = if (it.sign == Sign.MUSCLE) {
                    "≥ ${formatNumber(it.range.start)}"
                } else {
                    "${formatNumber(it.range.start)}–${formatNumber(it.range.endInclusive)}"
                }
                Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("$name  ${formatNumber(it.value)}$unit")
                        Text(range + unit, style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                    // Grey for what does not count; green only inside the range.
                    val color = when {
                        it.sign == Sign.BMI && readings.any { other -> other.sign == Sign.FAT } -> muted
                        it.level == Level.GOOD -> GOOD
                        else -> colorOf(minOf(it.mark, 7.0))
                    }
                    Text(level, color = color, style = MaterialTheme.typography.titleMedium)
                }
            }
            when {
                data.height.isBlank() || data.sex == null -> Text(stringResource(Res.string.score_needs), color = muted)
                mark == null -> Text(stringResource(Res.string.score_no_data), color = muted)
                else -> Text(stringResource(Res.string.score_note), style = MaterialTheme.typography.bodySmall, color = muted)
            }
            // Without padding of its own, so it lines up with the text above it.
            TextButton(onClick = { editing = true }, contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)) { Text(stringResource(Res.string.profile)) }
        }
    }
}

@Composable
private fun ProfileDialog(model: TrackViewModel, onClose: () -> Unit) {
    // Kept in centimetres, written in inches by those who count in pounds.
    val inches = model.data.unitSystem == Units.US
    val stored = parseNumber(model.data.height)
    val before = stored?.let { plain(if (inches) it / CM_PER_INCH else it, 10) }.orEmpty()
    var height by rememberSaveable { mutableStateOf(before) }
    var sex by rememberSaveable { mutableStateOf(model.data.sex) }
    val typed = parseNumber(height)?.let { if (inches) it * CM_PER_INCH else it }
    val valid = height.isBlank() || typed != null && typed in 100.0..250.0

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.profile)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextBox(
                    height, { height = it.take(6) }, stringResource(Res.string.height), Modifier.fillMaxWidth(),
                    suffix = if (inches) "in" else "cm", isError = !valid, options = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Sex.entries.forEach {
                        FilterChip(
                            selected = sex == it,
                            onClick = { sex = it },
                            label = { Text(stringResource(if (it == Sex.MALE) Res.string.male else Res.string.female)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    // Left alone, the stored figure stays exactly as it was.
                    val cm = if (height == before) model.data.height else typed?.let { plain(it, 10) }.orEmpty()
                    model.update { it.copy(height = cm, sex = sex) }
                    onClose()
                },
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.cancel)) } },
    )
}
