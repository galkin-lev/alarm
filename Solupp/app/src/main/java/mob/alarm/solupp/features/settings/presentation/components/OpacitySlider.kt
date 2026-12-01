package mob.alarm.solupp.features.settings.presentation.components


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun OpacitySlider(
    modifier: Modifier = Modifier,
    currentOpacity: Float,
    onOpacitySave: (Float) -> Unit
) {
    var localOpacity by remember { mutableFloatStateOf(currentOpacity) }

    val colorScheme = MaterialTheme.colorScheme

    val textColor = remember { colorScheme.onBackground.copy(0.7f) }
    val percentColor = remember { colorScheme.onBackground }

    val sliderColor = remember(colorScheme, localOpacity) {  colorScheme.primary.copy(alpha = 0.1f + localOpacity) }

    LaunchedEffect(currentOpacity) {
        if (currentOpacity != localOpacity) {
            localOpacity = currentOpacity
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {


        VerticalDivider(
            modifier = Modifier
                .fillMaxHeight()
                .width(6.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.padding(start = 4.dp),
                    text = "surfAce opAcity",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    modifier = Modifier.padding(end = 4.dp),
                    text = "${(localOpacity*100).toInt().coerceIn(0,100)}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Slider(
                value = localOpacity,
                onValueChange = { newOpacity ->
                    localOpacity = newOpacity
                },
                onValueChangeFinished = {
                    onOpacitySave(localOpacity.roundToAlpha())
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = sliderColor,
                    activeTrackColor = sliderColor,
                    inactiveTrackColor = colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            )
        }


    }

}


const val ALPHA_PRECISION = 2 // 2 decimal places

fun Float.roundToAlpha(): Float {
    return (this * 100).roundToInt() / 100.0f
}