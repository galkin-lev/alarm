package mob.alarm.solupp.features.common.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Stable
@Composable
fun TopBar(
    goBack: () -> Unit,
    text: String? = null,
    alarmId: Long? = 0,
    rightButtonText: () -> Boolean,
    rightButtonCallBack: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    val textColor = remember(colorScheme) { colorScheme.onBackground.copy(alpha = 0.8f) }
    val backColor = remember(colorScheme) { colorScheme.onSurface.copy(alpha = 0.68f) }
    val buttonTxt = remember { "save" }

    val text = remember {
        when {
            text != null -> { text }

            alarmId == null -> {
                "new alarm"
            }
            alarmId == 0L -> {
                 "default alarm"
            }
            else -> {
               "edit alarm"
            }
        }


    }



    Log.d("TopBar", "Recompose")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(color = MaterialTheme.colorScheme.background)
            .padding(end = 27.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {


        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    goBack()
                },
            verticalAlignment = Alignment.CenterVertically
        ) {


                Icon(
                    modifier = Modifier
                        .padding(start = 14.dp, end = 9.dp)
                        .size(15.5.dp),
                    imageVector = Icons.Default.ArrowBackIosNew,
                    tint = backColor,
                    contentDescription = "go back",
                )


            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = text.toString(),
                color = textColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )


        }


        AnimatedVisibility(
            visible = rightButtonText(),
            enter = fadeIn(
                animationSpec = tween(
                    durationMillis = 400,
                    easing = FastOutSlowInEasing
                )
            ) + scaleIn(
                initialScale = 0.97f,
                animationSpec = tween(
                    durationMillis = 450,
                    easing = FastOutSlowInEasing
                )
            ),
            exit = fadeOut(
                animationSpec = tween(
                    durationMillis = 280,
                    easing = LinearOutSlowInEasing
                )
            ) + scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(
                    durationMillis = 430,
                    easing = LinearOutSlowInEasing
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .wrapContentHeight()
                    .border(
                        width = 1.dp,
                        color = textColor.copy(0.8f),
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clip(RoundedCornerShape(11.dp))
                    .combinedClickable(onClick = { rightButtonCallBack() })
                    .padding(horizontal = 18.5.dp, vertical = 7.dp),
            ) {
                Text(
                    text = buttonTxt,
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .wrapContentSize(),
                    overflow = TextOverflow.Visible,
                    style = MaterialTheme.typography.labelSmall.copy(
                        platformStyle = PlatformTextStyle(
                            includeFontPadding = false
                        )
                    )
                )
            }
        }


    }

}



