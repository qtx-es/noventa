package app.noventa

import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.ui.unit.sp
import app.noventa.res.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/* The controls that take data, all of one family: soft, rounded and roomy. */

private val SOFT = RoundedCornerShape(18.dp)

/** A field to type in, without the box and lines of the stock one. */
@Composable
fun TextBox(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    isError: Boolean = false,
    options: KeyboardOptions = KeyboardOptions.Default,
    /** A password: dots instead of letters. */
    secret: Boolean = false,
    icon: DrawableResource? = null,
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(label, maxLines = 1) },
        suffix = suffix?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        keyboardOptions = options,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        leadingIcon = icon?.let { { Icon(painterResource(it), contentDescription = null) } },
        shape = SOFT,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
            errorContainerColor = colors.errorContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

/** Something chosen elsewhere: it shows what, and opens where to change it. */
@Composable
fun SelectField(value: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: DrawableResource? = null) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = SOFT,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * A list rising from the foot of the screen. With [several] it stays open to
 * tick more than one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceSheet(
    title: String,
    options: List<T>,
    label: (T) -> String,
    selected: (T) -> Boolean,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
    color: ((T) -> Color)? = null,
    several: Boolean = false,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
            if (several) TextButton(onClick = onDismiss) { Text(stringResource(Res.string.done)) }
        }
        LazyColumn(Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(options) { option ->
                val on = selected(option)
                val tint = color?.invoke(option) ?: MaterialTheme.colorScheme.primary
                Surface(
                    shape = SOFT,
                    color = if (on) tint.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = if (on) BorderStroke(2.dp, tint) else null,
                ) {
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = on) { onPick(option) }
                            .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        Arrangement.spacedBy(14.dp),
                        Alignment.CenterVertically,
                    ) {
                        if (color != null) Box(Modifier.size(12.dp).background(tint, CircleShape))
                        Text(label(option), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (on) Text(symbolic("✓"), color = tint, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

/** The first week of a plan at a glance: a bar of colour for each day, grey to rest. */
@Composable
fun WeekStrip(week: List<List<String>>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        week.forEach { ids ->
            val color = mainWorkout(ids)?.let(::workoutColor) ?: MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(color))
        }
    }
}

/** The seven days of a week as small coloured tiles with their initials; rest days stay grey. */
@Composable
fun DayStrip(week: List<List<String>>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        week.forEachIndexed { i, ids ->
            val color = mainWorkout(ids)?.let(::workoutColor)
            Box(
                Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(10.dp))
                    .background(color ?: colors.surfaceVariant.copy(alpha = 0.6f)),
                Alignment.Center,
            ) {
                Text(
                    dayOfWeekOf(i % 7 + 1).localizedName(DayStyle.NARROW),
                    color = if (color != null) Color.White else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

/** A small action under a card: an outlined pill, red when it destroys something. */
@Composable
fun ActionPill(label: String, onClick: () -> Unit, danger: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val tint = if (danger) colors.error else colors.onSurface
    Box(
        Modifier.height(38.dp).clip(CircleShape)
            .border(1.dp, if (danger) colors.error.copy(alpha = 0.6f) else colors.outline, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 18.dp),
        Alignment.Center,
    ) { Text(label, color = tint, style = MaterialTheme.typography.titleSmall.copy(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 16.sp)) }
}
