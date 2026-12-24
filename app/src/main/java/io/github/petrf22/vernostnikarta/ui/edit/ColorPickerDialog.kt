package io.github.petrf22.vernostnikarta.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.petrf22.vernostnikarta.R
import io.github.petrf22.vernostnikarta.ui.contentColorOn

/** All hues at full strength; also marks the custom color dot while no color has been mixed. */
val RAINBOW: List<Color> = (0..360 step 60).map { Color.hsv(it.toFloat(), 1f, 1f) }

/**
 * Mixes a card color. The card stays visible above the sliders, so the color can be judged while
 * dragging; the form behind the dialog changes only after confirming.
 */
@Composable
fun ColorPickerDialog(initial: Int, cardName: String, onApply: (Int) -> Unit, onDismiss: () -> Unit) {
    val initialHsv = remember(initial) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) }
    }
    // Kept outside the dialog window, so that an unfinished color survives rotation.
    var hue by rememberSaveable { mutableFloatStateOf(initialHsv[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initialHsv[1]) }
    var value by rememberSaveable { mutableFloatStateOf(initialHsv[2]) }
    // Converting to HSV and back may be off by one; an untouched color stays exact.
    var touched by rememberSaveable { mutableStateOf(false) }
    val argb = if (touched) android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)) else initial
    val color = Color(argb)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    color = color,
                    contentColor = contentColorOn(color),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = cardName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    )
                }
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    GradientSlider(stringResource(R.string.hue), hue, 0f..360f, RAINBOW, color) {
                        hue = it
                        touched = true
                    }
                    GradientSlider(
                        label = stringResource(R.string.saturation),
                        value = saturation,
                        range = 0f..1f,
                        track = listOf(Color.hsv(hue, 0f, value), Color.hsv(hue, 1f, value)),
                        thumb = color,
                    ) {
                        saturation = it
                        touched = true
                    }
                    GradientSlider(
                        label = stringResource(R.string.brightness),
                        value = value,
                        range = 0f..1f,
                        track = listOf(Color.Black, Color.hsv(hue, saturation, 1f)),
                        thumb = color,
                    ) {
                        value = it
                        touched = true
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(argb) }) { Text(stringResource(R.string.apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A slider whose track shows the colors it leads to. */
@Composable
private fun GradientSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    track: List<Color>,
    thumb: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.semantics { contentDescription = label },
            thumb = {
                Box(
                    Modifier
                        .size(28.dp)
                        .background(thumb, CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .padding(1.dp)
                        .border(3.dp, Color.White, CircleShape),
                )
            },
            track = {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(Brush.horizontalGradient(track), CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                }
            },
        )
    }
}
