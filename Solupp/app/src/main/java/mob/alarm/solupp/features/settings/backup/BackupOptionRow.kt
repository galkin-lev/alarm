package mob.alarm.solupp.features.settings.backup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp


@Composable
private fun FeaturedDivider() {

    val colorScheme = MaterialTheme.colorScheme

    Row(modifier = Modifier.fillMaxWidth().clickable{} ,horizontalArrangement = Arrangement.Center){

        Text(
            text = "  backup  ",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.outline.copy(alpha = 0.4f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 2.sp,
            fontSize = 10.sp
        )



    }

}