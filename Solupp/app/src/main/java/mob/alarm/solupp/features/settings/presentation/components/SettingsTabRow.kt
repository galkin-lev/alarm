package mob.alarm.solupp.features.settings.presentation.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp


@Composable
fun SettingsTabRow(
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
) {

    Log.d("TabRow", "Recompose")
    // ✅ Read theme values directly (not in remember)
    val colorScheme = MaterialTheme.colorScheme
    val selectedBackground = colorScheme.onBackground.copy(alpha = 0.1f)
    val unselectedBackground = colorScheme.background
    val selectedContentColor = colorScheme.onBackground.copy(alpha = 0.95f)
    val unselectedContentColor = Color.Gray.copy(alpha = 0.7f)
    val borderColor = colorScheme.outlineVariant

    // ✅ Get current index
    val currentIndex = selectedTabIndex()

    TabRow(
        selectedTabIndex = currentIndex,
        modifier = Modifier
            .wrapContentHeight()
            .fillMaxWidth()
            .padding(start = 13.dp, end = 13.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(39.dp))
            .border(
                width = 0.8.dp,
                color = borderColor,
                shape = RoundedCornerShape(39.dp)
            ),
        containerColor = unselectedBackground,
        divider = { },
        indicator = {}
    ) {
        // ✅ Tab 1 - General
        Tab(
            modifier = Modifier.background(
                if (currentIndex == 0) selectedBackground else unselectedBackground
            ),
            selected = currentIndex == 0,
            onClick = { onTabSelected(0) },
            selectedContentColor = selectedContentColor,
            unselectedContentColor = unselectedContentColor
        ) {
            Text(
                text = "General",
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        // ✅ Tab 2 - Sound
        Tab(
            modifier = Modifier.background(
                if (currentIndex == 1) selectedBackground else unselectedBackground
            ),
            selected = currentIndex == 1,
            onClick = { onTabSelected(1) },
            selectedContentColor = selectedContentColor,
            unselectedContentColor = unselectedContentColor
        ) {
            Text(
                text = "sound",
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}