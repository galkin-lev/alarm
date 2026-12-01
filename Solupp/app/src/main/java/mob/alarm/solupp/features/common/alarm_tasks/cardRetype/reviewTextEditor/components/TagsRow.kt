package mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.components


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.text.*

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.card_vault.card_vault_textEditor.TextEditorTagChip


// ✅ Tags Row Composable (extracted for reuse)
@Composable
fun TagsRow(
    modifier: Modifier = Modifier,
            selectedTags: List<Tag>,
    tagChipModifier: Modifier,
    tagChipColor: Color,
    textColor: Color,
    onOpenTagManagementDialog: () -> Unit,
    colorScheme: ColorScheme,
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(9.dp))
            .background(colorScheme.onSecondary.copy(0.24f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onOpenTagManagementDialog() }
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier
                .padding(start = 5.dp, end = 2.dp)
                .align(Alignment.CenterVertically),
            style = MaterialTheme.typography.labelSmall.copy(
                platformStyle = PlatformTextStyle(
                    includeFontPadding = false
                ),
                lineHeight = 12.sp
            ),
            text = "tags:",
            fontSize = 12.sp,
            color = textColor
        )

        if(selectedTags.size < 3){
            TextEditorTagChip(
                tag = Tag(name = "All"),
                colorScheme = colorScheme,
                modifier = tagChipModifier,
                textColor = tagChipColor
            )
        }


        selectedTags.forEach { tag ->
            TextEditorTagChip(
                tag = tag,
                colorScheme = colorScheme,
                modifier = tagChipModifier,
                textColor = tagChipColor
            )
        }
    }
}