package mob.alarm.solupp.features.card_vault.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import dev.zt64.compose.pipette.CircularColorPicker
import dev.zt64.compose.pipette.HsvColor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.card_vault.DEFAULT_TAG_COLOR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTagDialog(
    initialName: String = "",
    initialColor: Int = 0xFF9E9E9E.toInt(),
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (name: String, color: Int) -> Unit,
    onDeleteTag: () -> Unit = {}
) {



    val colorScheme = MaterialTheme.colorScheme
    
    var tagName by rememberSaveable { mutableStateOf(initialName) }
    var selectedColor by rememberSaveable() { mutableStateOf(initialColor) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var showFullColorPicker by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val hsvColor = remember(selectedColor) {
        HsvColor(selectedColor)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = colorScheme.surfaceContainerLowest
            ),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ============================================================
                // HEADER
                // ============================================================
                item("header"){
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        Text(
                            text = if (isEditing) "edit tag" else "new tag",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.weight(1.4f))

                        if(isEditing){
                            Text(
                                text =  "delete" ,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.error.copy(alpha = 0.6f),
                                modifier = Modifier.clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },

                                ){ coroutineScope.launch {
                                    onDeleteTag()
                                    delay(50)
                                    onDismiss()
                                } }
                            )

                        }
                        Spacer(Modifier.weight(0.1f))

                    }
                    Spacer(modifier = Modifier.height(16.dp))

                }


                // ============================================================
                // TAG NAME INPUT
                // ============================================================
               item("tag_name") {
                   OutlinedTextField(
                       value = tagName,
                       onValueChange = {
                           tagName = it
                           nameError = if (it.isBlank()) "tag name cannot be empty" else null
                       },
                       modifier = Modifier.fillMaxWidth(),
                       placeholder = {
                           Text(
                               "enter tag name",
                               fontSize = 13.sp,
                               color = colorScheme.onSurface.copy(alpha = 0.4f)
                           )
                       },
                       isError = nameError != null,
                       supportingText = {
                           if (nameError != null) {
                               Text(
                                   text = nameError!!,
                                   color = colorScheme.error,
                                   fontSize = 11.sp
                               )
                           }
                       },
                       singleLine = true,
                       shape = RoundedCornerShape(12.dp),
                       keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                       colors = OutlinedTextFieldDefaults.colors(
                           focusedBorderColor = colorScheme.primary.copy(alpha = 0.5f),
                           unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.2f),
                           focusedPlaceholderColor = colorScheme.onSurface.copy(alpha = 0.4f),
                           unfocusedPlaceholderColor = colorScheme.onSurface.copy(alpha = 0.3f)
                       ),

                       textStyle =  TextStyle(
                           fontFamily = FontFamily.Default,
                           fontSize = 15.sp,
                           fontWeight = FontWeight.Normal,
                           color = colorScheme.onSurface.copy(0.7f)  // ← Same as NEUTRAL
                       )

//                           LocalTextStyle.current.copy(
//                           fontSize = 14.sp,
//                           color = colorScheme.onSurface
//                       )
                   )
                   Spacer(modifier = Modifier.height(12.dp))

               }

                item("color picker"){

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "color",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface.copy(alpha = 0.7f),
                                    modifier = Modifier.clickable(
                                        indication = null,
                                        interactionSource = remember {MutableInteractionSource() }
                                    ) { selectedColor = DEFAULT_TAG_COLOR }
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { showFullColorPicker = !showFullColorPicker }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(selectedColor))
                                            .border(
                                                width = 1.5.dp,
                                                color = colorScheme.outline.copy(alpha = 0.2f),
                                                shape = CircleShape
                                            )
                                    )
                                    Text(
                                        text = String.format("#%06X", 0xFFFFFF and Color(selectedColor).toArgb()),
                                        fontSize = 11.sp,
                                        color = colorScheme.onSurface.copy(alpha = 0.5f),
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = "open color picker",
                                        tint = colorScheme.onSurface.copy(alpha = 0.4f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // ============================================================
                            // EXPANDED COLOR PICKER (Collapsible)
                            // ============================================================
                            if (showFullColorPicker) {
                                Spacer(modifier = Modifier.height(8.dp))
                                CircularColorPicker(
                                    color = hsvColor,
                                    onColorChange = { newHsvColor ->
                                        selectedColor = newHsvColor.toColor().toArgb()
                                    },
                                    modifier = Modifier
                                        .size(180.dp)
                                        .padding(4.dp)
                                        .align(Alignment.CenterHorizontally)
                                )
                                Text(
                                    text = "tap color wheel to select",
                                    fontSize = 10.sp,
                                    color = colorScheme.onSurface.copy(alpha = 0.4f),
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }


                // ============================================================
                // BOTTOM: Cancel + Confirm Buttons
                // ============================================================
                item("confirm_buttons"){
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = "cancel",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        TextButton(
                            onClick = {
                                if (tagName.isNotBlank()) {
                                    onConfirm(tagName.trim(), selectedColor)
                                    onDismiss()
                                } else {
                                    nameError = "tag name cannot be empty"
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            enabled = tagName.isNotBlank()
                        ) {
                            Text(
                                text = if (isEditing) "save" else "create",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (tagName.isNotBlank()) {
                                    colorScheme.tertiary
                                } else {
                                    colorScheme.onSurface.copy(alpha = 0.3f)
                                }
                            )
                        }
                    }

                }
            }
        }
    }
}