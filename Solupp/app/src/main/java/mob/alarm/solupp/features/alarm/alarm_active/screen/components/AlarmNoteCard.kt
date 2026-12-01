package mob.alarm.solupp.features.alarm.alarm_active.screen.components// Add this import at the top of the file
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.pointer.pointerInput
// Add these imports to the top of your file with the other imports

// For animations
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.with
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore


// For Card and Divider
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue

// For geometry (Offset)
import androidx.compose.ui.geometry.Offset

// For rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveable

// For mutableStateListOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import mob.alarm.solupp.features.common.noteEditor.buildPreviewAnnotatedString

// Add this composable function inside ActiveAlarmScreenContent, right after the time display (around line 350)



// Add this composable function inside ActiveAlarmScreenContent, right after the time display

/**
 * Alarm Note/Label Card - Expands on click with scrollable content
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AlarmNoteCard(
    modifier:Modifier  = Modifier,
    noteText: String,
    colorScheme: ColorScheme
) {
    if (noteText.isEmpty()) return

    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val revealedSpoilers = remember { mutableStateListOf<Int>() }

    val textColor = remember { colorScheme.onSurface.copy(0.83f) }

    val previewContent = buildPreviewAnnotatedString(
        text = noteText,
        revealedSpoilers = revealedSpoilers,
        colorScheme = colorScheme,
        currentTextSize = 16f
    )

    if (isExpanded) {
        Dialog(
            onDismissRequest = { isExpanded = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.7f)
                    ,
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerHigh,
            ) {
                Column(  modifier = Modifier
                    .fillMaxWidth()
                    .padding(19.dp)){
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 30.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "label/note",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.weight(1f))


                            IconButton(
                                onClick = {
                                   isExpanded = false
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.ArrowBack,
                                    contentDescription = "back",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                    }

                    ClickableText(
                        text = previewContent,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).verticalScroll(scrollState),
                        style = TextStyle(
                            fontSize = 18.sp,
                            color = textColor,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 20.5.sp
                        ),
                        onClick = { offset ->
                            val spoilerAnnotations = previewContent.getStringAnnotations(
                                "spoiler",
                                offset,
                                offset
                            )

                            if (spoilerAnnotations.isNotEmpty()) {
                                // Clicked INSIDE a spoiler - toggle it
                                val annotation = spoilerAnnotations.first()
                                val index = annotation.item.toIntOrNull() ?: return@ClickableText
                                if (index in revealedSpoilers) {
                                    revealedSpoilers.remove(index)
                                } else {
                                    revealedSpoilers.add(index)
                                }
                            } else {
                                isExpanded = true
                            }
                        }
                    )
                }



            }
        }
    } else {
        Card(
            modifier = modifier.wrapContentHeight(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
            )
        ) {


            ClickableText(
                text = previewContent,
                modifier = Modifier
                    .clickable { isExpanded = true }
                    .padding(16.dp),
                style = TextStyle(
                    fontSize = 18.sp,
                    color = textColor,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 20.5.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                onClick = { offset ->
                    val spoilerAnnotations = previewContent.getStringAnnotations(
                        "spoiler",
                        offset,
                        offset
                    )

                    if (spoilerAnnotations.isNotEmpty()) {
                        // Clicked INSIDE a spoiler - toggle it
                        val annotation = spoilerAnnotations.first()
                        val index = annotation.item.toIntOrNull() ?: return@ClickableText
                        if (index in revealedSpoilers) {
                            revealedSpoilers.remove(index)
                        } else {
                            revealedSpoilers.add(index)
                        }
                    } else {
                        isExpanded = true
                    }
                }
            )

        }
    }
}