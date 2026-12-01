package mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import mob.alarm.solupp.R
import mob.alarm.solupp.features.common.data.launchToken
import java.io.File


private val dd = listOf(
    R.drawable.d9,
    R.drawable.d15,
    R.drawable.dc4,
    R.drawable.dc5,
    R.drawable.d8,
    R.drawable.d10,
    R.drawable.dc7
)
private val rdd = dd.random()

@Composable
fun StableImage(
    albumArtPath: String?,
//    albumSeed: Int
) {


    AsyncImage(
        model = albumArtPath?.let { File(it) } ?:  rdd,

        contentDescription = "Album Art",
        modifier = Modifier.fillMaxSize(),

    )
}



