import androidx.compose.runtime.Composable

//package mob.alarm.solupp.features.copy
//
//import androidx.compose.foundation.ScrollState
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.interaction.MutableInteractionSource
//import androidx.compose.foundation.layout.Box
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.padding
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Text
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.LaunchedEffect
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.unit.dp
//import kotlinx.coroutines.launch
//import mob.alarm.solupp.features.common.edit_alarm.EditAlarmEvent
//import mob.alarm.solupp.features.common.edit_alarm.presentation.DeleteConfirmationUI
//

//@Composable
//private fun AnimatedLoadingIndicator() {
//
//
//
//    val textColor = MaterialTheme.colorScheme.surfaceBright
//
//    Box(
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(bottom = 77.dp, top = 4.5.dp),
//        contentAlignment = Alignment.TopCenter
//    ) {
//        Row(
//            verticalAlignment = Alignment.CenterVertically,
//            horizontalArrangement = Arrangement.Center
//        ) {
//            // Thin circular progress indicator
//            CircularProgressIndicator(
//                modifier = Modifier.size(18.dp),
//                strokeWidth = 3.dp,
//                color = textColor.copy(alpha = 0.9f)
//            )
//
//            Spacer(modifier = Modifier.width(11.dp))
//
//            Text(
//                text = "loading",
//                fontSize = 15.sp,
//                fontWeight = FontWeight.SemiBold,
//                color = textColor.copy(alpha = 0.9f)
//            )
//        }
//    }
//}
//
//
//
//@Composable
//private fun DeleteAllSection(
//    onEvent: (EditAlarmEvent) -> Unit,
//    scrollState: ScrollState,
//    coroutineScope: kotlinx.coroutines.CoroutineScope
//) {
//    var deleteAlarm by remember { mutableStateOf(false) }
//    val textColor = MaterialTheme.colorScheme.surfaceBright
//
//    Box(
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(bottom = 77.dp, top = 4.5.dp),
//        contentAlignment = Alignment.TopCenter
//    ) {
//        if (deleteAlarm) {
//            LaunchedEffect(deleteAlarm) {
//                if (deleteAlarm) {
//                    // Scroll to the bottom of the Column
//                    coroutineScope.launch {
//                        scrollState.animateScrollTo(scrollState.maxValue)
//                    }
//                }
//            }
//
//            DeleteConfirmationUI(
//                onConfirm = {
//                    onEvent(EditAlarmEvent.ClearAllSounds)
//                    deleteAlarm = false
//                },
//                onCancel = { deleteAlarm = false },
//                textColor = textColor
//            )
//        } else {
//            Text(
//                text = "delete All sounds",
//                color = textColor.copy(0.8f),
//                modifier = Modifier.clickable(
//                    indication = null,
//                    interactionSource = remember { MutableInteractionSource() }
//                ) {
//                    deleteAlarm = true
//                }
//            )
//        }
//    }
//}
//
