package mob.alarm.solupp.features.settings.presentation.components

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabPosition
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import mob.alarm.solupp.core.ui.theme.model.BuiltInThemePresets
import mob.alarm.solupp.core.ui.theme.model.ColorPreset




@Composable
fun ColorPresetsHeaderTab(
    onTabSelected: (String) -> Unit,
    selectedTab: ColorPreset,
    modifier: Modifier = Modifier,
) {

    ScrollableTabRow(
        modifier = modifier,
        edgePadding = 12.dp,
        selectedTabIndex = BuiltInThemePresets.all.indexOf(selectedTab),
        indicator = { tabPositions: List<TabPosition> ->
            Box(
                Modifier
                    .tabIndicatorOffset(tabPositions[BuiltInThemePresets.all.indexOf(selectedTab)])
                    .fillMaxSize()
                    .padding(horizontal = 2.dp)
                    .border(
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        RoundedCornerShape(20.dp)
                    )
            )
        },
        divider = { }
    ) {
        BuiltInThemePresets.all.forEachIndexed { index, colorPreset ->
            val selected = index == BuiltInThemePresets.all.indexOf(selectedTab)


                ColorPresetText(
                    colorPreset = colorPreset,
                    selected = selected,
                    onTabSelected = {
//                    Log.d("Color Preset -> ", BuiltInThemePresets.all.get(index).name)
                        onTabSelected(BuiltInThemePresets.all[index].id)
                    },
//                index = index
                )

        }
    }
}

@Composable
fun ColorPresetText(
    colorPreset: ColorPreset,
    selected: Boolean,
//    index: Int,
    onTabSelected: () -> Unit,
) {

//    var textWidth by remember { mutableStateOf(0) }

    Tab(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp)),
            selected = selected,
            unselectedContentColor = MaterialTheme.colorScheme.onBackground,
            selectedContentColor = MaterialTheme.colorScheme.onBackground,
            onClick = onTabSelected
//                onTabSelected(BuiltInThemePresets.all[index].name)

        ) {


                Text(
                    modifier = Modifier
                        .padding(4.dp)
                        .padding(horizontal = 20.dp, vertical = 5.dp),
//                        .onGloballyPositioned { coordinates ->
//                            textWidth = coordinates.size.width
//                        },
                    text = colorPreset.name,
                    style = MaterialTheme.typography.labelMedium
                )


    }
}