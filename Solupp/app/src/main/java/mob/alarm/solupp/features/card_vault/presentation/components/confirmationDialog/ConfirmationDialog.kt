package mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmationDialog(
    sheetState: SheetState,
    confirmationState: ConfirmationState,
    coroutineScope: CoroutineScope,
    colorScheme: ColorScheme
){

    ModalBottomSheet(
        onDismissRequest = {
            confirmationState.dismiss()
        },
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, top = 29.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item("text") {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = confirmationState.confirmationMessage,
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onBackground.copy(alpha = 0.63f),
                    letterSpacing = 0.5.sp,
                )
            }

            item("spacer") {
                Spacer(modifier = Modifier.height(22.dp))
            }

            item("buttons") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel button
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                sheetState.hide()
                                confirmationState.dismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentHeight(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent
                        )
                    ) {
                        Text(
                            "cancel",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    // Confirm button
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                sheetState.hide()
                                confirmationState.confirm()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentHeight(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary.copy(0.7f)
                        )
                    ) {
                        Text(
                            "confirm",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onPrimary
                        )
                    }
                }
            }

        }
    }
}