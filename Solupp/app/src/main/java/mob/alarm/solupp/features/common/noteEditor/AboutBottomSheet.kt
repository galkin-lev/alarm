package mob.alarm.solupp.features.common.noteEditor

import android.annotation.SuppressLint
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.core.ui.theme.LocalSurfaceOpacity
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import java.text.SimpleDateFormat
import java.util.*



@SuppressLint("UnrememberedMutableState")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun AboutBottomSheet(
    card: CardRetypeSentence,
    onDismiss: () -> Unit,
    onUpdateReview: (CardRetypeSentence) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    var showReviews by rememberSaveable { mutableStateOf(false) }
    var isEditingReview by rememberSaveable { mutableStateOf(false) }

    var reviewTextFieldValue by rememberSaveable(
        stateSaver = TextFieldValue.Saver,
        key = "review_text_${card.id}"
    ) {
        mutableStateOf(
            TextFieldValue(
                text = card.review,
                selection = TextRange(card.review.length)
            )
        )
    }


    val textColor = colorScheme.onBackground.copy(alpha = 0.8f)
    val revealedSpoilers = remember { mutableStateListOf<Int>() }

    val reviewText = buildPreviewAnnotatedString(
        text = reviewTextFieldValue.text,
        revealedSpoilers = revealedSpoilers,
        colorScheme = colorScheme,
        currentTextSize = 16f
    )


    val dispatcher = LocalOnBackPressedDispatcherOwner.current


    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
       properties = ModalBottomSheetProperties(
           shouldDismissOnBackPress = false
       ),
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {

        BackHandler() {
            if (isEditingReview) {
                reviewTextFieldValue = TextFieldValue(
                    text = card.review,
                    selection = TextRange(card.review.length)
                )
                isEditingReview = false
            }else if(showReviews) {
                showReviews = false
            }else{
                coroutineScope.launch {

                    sheetState.hide()
                    onDismiss()
                }
            }
        }



        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showReviews) "reviews" else "about this card",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                if (showReviews) {
                    IconButton(
                        onClick = {
                            showReviews = false
                            if (isEditingReview) {
                                reviewTextFieldValue = TextFieldValue(
                                    text = card.review,
                                    selection = TextRange(card.review.length)
                                )
                                isEditingReview = false
                            }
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
            }

            AnimatedContent(
                targetState = showReviews,
                transitionSpec = {
                    fadeIn() with fadeOut() using SizeTransform(clip = false)
                }
            ) { expanded ->
                if (!expanded) {
                    Column {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InfoRow(
                                    label = "card id",
                                    value = "#${card.id}",
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                InfoRow(
                                    label = "created at",
                                    value = formatDate(card.createdAt),
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                InfoRow(
                                    label = "reviews count",
                                    value = "${card.reviewCount}",
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                InfoRow(
                                    label = "last reviewed",
                                    value = if (card.lastReviewed > 0)
                                        formatDate(card.lastReviewed)
                                    else "never",
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    showReviews = true
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "reviews",
                                        fontWeight = FontWeight.W500,
                                        fontSize = 13.sp,
                                        color = colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (card.review.isBlank()) "no review yet" else card.review,
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurface.copy(alpha = 0.5f),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "navigate",
                                    tint = colorScheme.onSurface.copy(alpha = 0.38f),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.inverseOnSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                                .height(40.dp),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "close",
                                fontSize = 12.sp,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isEditingReview) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 16.dp)
                                ) {
                                    BasicTextField(
                                        value = reviewTextFieldValue,
                                        onValueChange = { newValue ->
                                            val oldText = reviewTextFieldValue.text
                                            val newText = newValue.text
                                            val cursorPos = newValue.selection.start

                                            if (newText == oldText) {
                                                reviewTextFieldValue = newValue
                                                return@BasicTextField
                                            }

                                            // Handle bullet list auto-completion
                                            if (newText.length > oldText.length) {
                                                val diff = newText.length - oldText.length
                                                if (diff == 1 && cursorPos > 0) {
                                                    val insertedChar = newText[cursorPos - 1]
                                                    if (insertedChar == '\n') {
                                                        val insertionPoint = cursorPos - 1
                                                        val lineStart = if (insertionPoint > 0) {
                                                            oldText.lastIndexOf('\n', insertionPoint - 1) + 1
                                                        } else 0
                                                        val previousLine = oldText.substring(lineStart, insertionPoint)
                                                        if (isBulletLine(previousLine)) {
                                                            val spaces = extractLeadingSpaces(previousLine)
                                                            val bulletPrefix = "$spaces• "
                                                            val beforeNewline = oldText.substring(0, insertionPoint)
                                                            val afterNewline = oldText.substring(insertionPoint)
                                                            val result = "$beforeNewline\n$bulletPrefix$afterNewline"
                                                            val newCursor = insertionPoint + 1 + bulletPrefix.length
                                                            reviewTextFieldValue = TextFieldValue(result, TextRange(newCursor))
                                                            return@BasicTextField
                                                        }
                                                        val correctCursor = insertionPoint + 1
                                                        reviewTextFieldValue = TextFieldValue(newText, TextRange(correctCursor))
                                                        return@BasicTextField
                                                    }
                                                    if (insertedChar == ' ' && cursorPos == newText.length) {
                                                        reviewTextFieldValue = TextFieldValue(newText, TextRange(cursorPos))
                                                        return@BasicTextField
                                                    }
                                                }
                                            }

                                            // Handle bullet removal
                                            if (newText.length < oldText.length) {
                                                val bulletRemoval = removeBulletPrefix(oldText, cursorPos + 1)
                                                if (bulletRemoval != null) {
                                                    reviewTextFieldValue = TextFieldValue(bulletRemoval.first, TextRange(bulletRemoval.second))
                                                    return@BasicTextField
                                                }

                                                val commonPrefix = oldText.commonPrefixWith(newText).length
                                                val commonSuffix = oldText.commonSuffixWith(newText).length
                                                val start = commonPrefix
                                                val endOld = oldText.length - commonSuffix
                                                if (endOld > start) {
                                                    val deleted = oldText.substring(start, endOld)
                                                    val containsWhitespace = ' ' in deleted || '\n' in deleted
                                                    val isWholeWord = !containsWhitespace && run {
                                                        val before = if (start > 0) oldText[start - 1] else ' '
                                                        val after = if (endOld < oldText.length) oldText[endOld] else ' '
                                                        before.isWhitespace() && after.isWhitespace()
                                                    }
                                                    if (containsWhitespace || isWholeWord) {
                                                        reviewTextFieldValue = TextFieldValue(newText, TextRange(cursorPos))
                                                        return@BasicTextField
                                                    }
                                                }
                                            }

                                            // Handle character replacement blocking
                                            if (newText.length == oldText.length) {
                                                var shouldBlock = false
                                                for (i in oldText.indices) {
                                                    if (oldText[i] != newText[i]) {
                                                        val oldChar = oldText[i]
                                                        val newChar = newText[i]
                                                        if (oldChar == '\n' && newChar.isLetter()) {
                                                            val charBefore = if (i > 0) oldText[i - 1] else ' '
                                                            val charAfter = if (i < oldText.length - 1) oldText[i + 1] else ' '
                                                            if (newChar == charBefore || newChar == charAfter) {
                                                                shouldBlock = true
                                                                break
                                                            }
                                                        }
                                                    }
                                                }
                                                if (shouldBlock) {
                                                    val safeCursor = cursorPos.coerceIn(0, oldText.length)
                                                    reviewTextFieldValue = TextFieldValue(oldText, TextRange(safeCursor))
                                                    return@BasicTextField
                                                }
                                            }

                                            reviewTextFieldValue = newValue
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            autoCorrect = false,
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Default
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                colorScheme.background.copy(alpha = 0.5f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = colorScheme.outline.copy(alpha = 0.3f),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 16.dp, vertical = 16.dp),
                                        textStyle = TextStyle(
                                            fontSize = 14.sp,
                                            color = textColor,
                                            fontWeight = FontWeight.Normal,
                                            lineHeight = 20.sp
                                        ),
                                        cursorBrush = SolidColor(colorScheme.primary),
                                        decorationBox = { innerTextField ->
                                            Box(
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                if (reviewTextFieldValue.text.isEmpty()) {
                                                    Text(
                                                        text = "not reviewed yet",
                                                        fontSize = 14.sp,
                                                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                reviewTextFieldValue = TextFieldValue(
                                                    text = card.review,
                                                    selection = TextRange(card.review.length)
                                                )
                                                isEditingReview = false
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = colorScheme.onSurfaceVariant,
                                                containerColor = Color.Transparent
                                            ),
                                            border = ButtonDefaults.outlinedButtonBorder,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "cancel",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        Spacer(Modifier.width(10.dp))

                                        Button(
                                            onClick = {
                                                onUpdateReview(card.copy(review = reviewTextFieldValue.text))
                                                isEditingReview = false
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colorScheme.inverseOnSurface,
                                                contentColor = colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "save",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp).verticalScroll(rememberScrollState())
                                ) {
                                    if (reviewTextFieldValue.text.isBlank()) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "no review yet",
                                                fontSize = 14.sp,
                                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            )
                                        }
                                    } else {
                                        ClickableText(
                                            text = reviewText,
                                            modifier = Modifier.fillMaxSize(),
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                color = textColor,
                                                fontWeight = FontWeight.Normal,
                                                lineHeight = 20.sp
                                            ),
                                            onClick = { offset ->
                                                reviewText
                                                    .getStringAnnotations(
                                                        "spoiler",
                                                        offset,
                                                        offset
                                                    )
                                                    .firstOrNull()?.let { annotation ->
                                                        val index =
                                                            annotation.item.toIntOrNull()
                                                                ?: return@let
                                                        if (index in revealedSpoilers)
                                                            revealedSpoilers.remove(index)
                                                        else
                                                            revealedSpoilers.add(index)
                                                    }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if(!isEditingReview) {
                            Button(
                                onClick = {
                                    isEditingReview = true
                                },
                                modifier = Modifier
                                    .padding(top = 12.dp, bottom = 24.dp)
                                    .fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.inverseOnSurface,
                                    contentColor = colorScheme.onSurface
                                ),
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "edit",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "edit review",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}




@Composable
private fun InfoRow(
    label: String,
    value: String,
    color: Color
) {
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween){

        Text(
            text = "${label}: ",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
        Text(
            text = value.lowercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color,
//            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun formatDate(timestamp: Long): String {
    if (timestamp == 0L) return "never"
    val date = Date(timestamp)
    val format = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return format.format(date).lowercase()
}