package mob.alarm.solupp.features.settings.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp


import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.drawPreMadeGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getDarkGradient
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.getLightGradient

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsToggleGrid(
    toggles: List<ToggleItem>
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .heightIn(max = 400.dp)
    ) {
        items(toggles) { toggle ->
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsToggleCard(
                    title = toggle.title,
                    checked = toggle.checked,
                    onCheckedChange = toggle.onChange
                )

                Text(
                    text = "▲ " + toggle.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(start = 6.dp, end = 4.dp).align(Alignment.CenterHorizontally),
//                    textAlign = TextAlign.Justify
                )
            }
        }
    }
}

data class ToggleItem(
    val title: String,
    val subtitle: String,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit
)

@Composable
fun SettingsToggleCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val gradient = LocalGradient.current
    val isDark = LocalIsDark.current
    val colorScheme = MaterialTheme.colorScheme

    // Create shape once and reuse everywhere
    val shape = remember { RoundedCornerShape(12.dp) }

    val settingsToggleCardBackgroundModifier = remember(colorScheme, shape) {
        modifier.height(50.dp)
            .fillMaxWidth()
            .drawWithCache {
                val cornerRadius = CornerRadius(12.dp.toPx())
                val offset1 = 2.dp.toPx()
                val offset2 = 4.dp.toPx()

                val shadowBase = colorScheme.tertiary.copy(alpha = 0.25f)
                val shadowSoft = colorScheme.onBackground.copy(alpha = 0.13f)

                onDrawBehind {
                    drawRoundRect(
                        color = shadowSoft,
                        topLeft = Offset(offset1, offset1),
                        size = size,
                        cornerRadius = cornerRadius
                    )

                    drawRoundRect(
                        color = shadowBase,
                        topLeft = Offset(offset2, offset2),
                        size = size,
                        cornerRadius = cornerRadius
                    )
                }
            }
            .clip(shape)  // ← Reusing shape
            .background(colorScheme.surface, shape)  // ← Reusing shape
            .border(
                width = 0.5.dp,
                color = colorScheme.outline.copy(alpha = 0.4f),
                shape = shape  // ← Reusing shape
            )
    }

    val settingsToggleCardModifier = remember(gradient, isDark) {
        if (gradient) {
            settingsToggleCardBackgroundModifier
                .drawBehind {
                    drawPreMadeGradient(
                        size = size,
                        colorScheme = colorScheme,
                        gradient = if (isDark) {
                            getDarkGradient((0..29).random())
                        } else {
                            getLightGradient((0..29).random())
                        }
                    )
                }
        } else {
            settingsToggleCardBackgroundModifier
        }
    }

    Card(
        modifier = settingsToggleCardModifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        ),
        shape = shape,  // ← Reusing shape
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(0.8f).offset(y = (-3).dp),
                text = title,
                style = MaterialTheme.typography.displayMedium,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.8f),
            )

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}