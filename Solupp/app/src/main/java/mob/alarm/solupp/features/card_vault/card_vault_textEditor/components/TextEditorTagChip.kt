package mob.alarm.solupp.features.card_vault.card_vault_textEditor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.card_vault.DEFAULT_TAG_COLOR
import mob.alarm.solupp.features.card_vault.data.Tag

@Composable
fun TextEditorTagChip(
    modifier: Modifier = Modifier,
    tag: Tag,
    colorScheme: ColorScheme,
    textStyle: TextStyle = TextStyle.Default,
    textColor: Color = MaterialTheme.colorScheme.onBackground
    ) {


        /**
         * modifier
         *                 .wrapContentHeight().border(
         *                     width = 0.5.dp,
         *                     color = colorScheme.outline.copy(alpha = 0.58f),
         *                     shape = RoundedCornerShape(7.5.dp)
         *                 )
         *                 .padding(vertical = 1.6.dp, horizontal = 0.7.dp)
         *                 .clip(RoundedCornerShape(5.dp))
         *                 .background(
         *                     color = colorScheme.tertiaryFixedDim.copy(alpha = 0.3f)
         *                 )
         *
         *                 .padding(horizontal = 9.dp, vertical = 1.dp)**/

        Box(
            modifier = modifier
        ) {


            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (tag.color != DEFAULT_TAG_COLOR) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(tag.color).copy(0.88f))
                    )
                }

                // Text with strikethrough
                Text(
                    text = tag.name,
                    fontSize = 12.sp,
//                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    color = textColor,
                    style = textStyle,

                )


            }

        }


    }