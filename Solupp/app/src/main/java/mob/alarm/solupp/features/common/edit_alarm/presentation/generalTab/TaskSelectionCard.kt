package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId


@Composable
fun TaskSelectionCard(
    onClick: () -> Unit,
    title: String = "select tasks",
    selectedTasksBitmap: Int = 0,
) {

    val selectedTasks = TaskId.fromBitmask(selectedTasksBitmap)
    // Helper function - can be placed anywhere (e.g., in a utility file)
    fun getSelectedTaskNames(tasks: Set<TaskId>): String {

        return if (selectedTasks.isEmpty()) {
            "  none "
        } else {
            selectedTasks.joinToString(", ") { taskId ->
                when (taskId) {
                    TaskId.LIGHT_LOCK -> "Light Lock"
                    TaskId.MATH -> "Math"
                    TaskId.CARD_RETYPE -> "Card Retype"
                    TaskId.OPEN_APP -> "Open App"
                }
            }
        }
    }

    var subtitle by remember(selectedTasksBitmap) { mutableStateOf(getSelectedTaskNames(selectedTasks))}

    val colorScheme = MaterialTheme.colorScheme
//    var showTaskSelection by remember { mutableStateOf(false) }
//
//    val context = LocalContext.current
    // This runs on the DEVICE, not your development machine

    Row(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()            .clip(RoundedCornerShape(16.dp))

            .clickable { onClick() }
            .background(colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
    Column(Modifier.weight(1f)) {
        // Top row: title + line + chevron
            Text(
                text = title,
                fontWeight = FontWeight.W500,
                fontSize = 13.sp,
                color = colorScheme.onBackground,
                modifier = Modifier)

        Spacer(modifier = Modifier.height(2.dp))


        Text(
            text = subtitle,
            fontSize = if(selectedTasks.isEmpty()) 12.sp else 11.sp,
//            fontWeight = FontWeight.Normal,
            color = colorScheme.onSurface.copy(alpha = 0.5f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
//            modifier = Modifier.offset( x = 3.dp)
        )


        }




    Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = "Navigate",
        tint = colorScheme.onSurface.copy(alpha = 0.38f),
        modifier = Modifier
            .size(30.dp)
    )
}





//    if (showTaskSelection) {
//        Dialog(
//            onDismissRequest = { showTaskSelection = false },
//            properties = DialogProperties(
//                usePlatformDefaultWidth = false, // Full width
//                dismissOnBackPress = true,
//                dismissOnClickOutside = false
//            )
//        ) {
//            TaskSelectionScreen(
//                selectedTasks = 0,
//                onTasksSelected = { tasks ->
//                    showTaskSelection = false
//                },
//                onDismiss = { showTaskSelection = false },
//                onNavigateToCardVault = onNavigateToCardVault
//            )
//        }
//    }
}



//
//@Composable
//fun TaskSelectionScreen(
//    onNavigateToCardVault: () -> Unit,
//    selectedTasks: Int,
//    onTasksSelected: (Int) -> Unit,
//    onDismiss: () -> Unit
//) {
//    var localSelection by remember { mutableStateOf(selectedTasks) }
//    val colorScheme = MaterialTheme.colorScheme
//
//    Scaffold(
//        topBar = {
//            TopBar(
//                goBack = onDismiss,
//                text =  "task selection" ,
//                rightButtonText = { false },
//                rightButtonCallBack = {}
//            )
//        }
//    ) { padding ->
//        LazyColumn(
//            modifier = Modifier
//                .fillMaxSize()
//                .padding(padding)
//        ) {
//            // Your task list with checkboxes
//
//            item {
//                Button(
//                    onClick = {
//                        onNavigateToCardVault()
//                    },
//                    colors = ButtonDefaults.buttonColors().copy(containerColor = colorScheme.inverseOnSurface),
//                    modifier = Modifier.wrapContentHeight()
//                ) {
//                    Text(" leave ", fontSize = 13.4.sp, color = colorScheme.onSurface, textAlign = TextAlign.Center)
//                }        }
//
//        }
//    }
//}