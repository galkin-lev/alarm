package mob.alarm.solupp.features.common.edit_alarm.presentation.generalTab.components.daySection

import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mob.alarm.solupp.R
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

// ============================================================
// CONVERSION HELPERS (Internal)
// ============================================================

private fun Long.toLocalDate(): LocalDate {
    return Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
}

private fun LocalDate.toTimestamp(): Long {
    return this.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

private fun List<Long>.toLocalDateSet(): Set<LocalDate> {
    return this.map { it.toLocalDate() }.toSet()
}

private fun Set<LocalDate>.toTimestampList(): List<Long> {
    return this.map { it.toTimestamp() }.sorted()
}

// ============================================================
// MULTI-DATE PICKER BOTTOM SHEET
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiDatePickerBottomSheet(
    onDismiss: () -> Unit,
    onDatesSelected: (List<Long>) -> Unit,
    selectedDates: List<Long> = emptyList()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Log.d("selectedDates (inCalendar)", "${selectedDates}")

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        tonalElevation = 15.dp,
    ) {
        val colorScheme = MaterialTheme.colorScheme
        val today = LocalDate.now()
        val now = YearMonth.now()

        val initialSelectedDates = remember(selectedDates) {
            selectedDates.toLocalDateSet()
        }

        var selectedLocalDates by remember { mutableStateOf(initialSelectedDates) }
        Log.d("selectred", "local dates ${selectedLocalDates}")

        var showMonthGrid by remember { mutableStateOf(false) }

        val totalMonths = 48
        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { totalMonths }
        )

        val currentMonth by remember {
            derivedStateOf { now.plusMonths(pagerState.currentPage.toLong()) }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            item("calendar") {
                AnimatedContent(
                    targetState = showMonthGrid,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith
                                fadeOut(animationSpec = tween(300))
                    },
                    label = "pickerMode"
                ) { isMonthMode ->
                    if (isMonthMode) {
                        MonthGrid(
                            pagerState = pagerState,
                            currentMonth = currentMonth,
                            today = today,
                            onBackToCalendar = { showMonthGrid = false },
                            colorScheme = colorScheme
                        )
                    } else {
                        CalendarGrid(
                            currentMonth = currentMonth,
                            selectedDates = selectedLocalDates,
                            today = today,
                            onDateToggle = { date ->
                                // ✅ Can't select today or past dates
                                if (date.isAfter(today)) {
                                    selectedLocalDates = if (date in selectedLocalDates)
                                        selectedLocalDates - date
                                    else
                                        selectedLocalDates + date
                                }
                            },
                            onMonthYearClick = {
                                showMonthGrid = true
                            },
                            pagerState = pagerState,
                            colorScheme = colorScheme
                        )
                    }
                }
            }

            item("confirmation_buttons") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp,),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(0.11f))
                    Text(
                        text = if (showMonthGrid) "back" else "cancel",
                        color = colorScheme.onSurface,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (showMonthGrid) {
                                    showMonthGrid = false
                                } else {
                                    scope.launch {
                                        sheetState.hide()
                                        onDismiss()
                                    }
                                }
                            }
                          ,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.width(28.dp))

                    Text(
                        text = "clear",
                        color = if (selectedLocalDates.isNotEmpty())
                            colorScheme.onSurface
                        else
                            colorScheme.onSurface.copy(alpha = 0.2f),
                        modifier = Modifier
                            .clickable(
                                enabled = selectedLocalDates.isNotEmpty(),
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                selectedLocalDates = emptySet()
                                onDatesSelected(emptyList())
                            }
                           ,
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.weight(0.5f))


                    if(selectedDates.isNotEmpty() && selectedDates.size > selectedLocalDates.size){
                        Button(
                            onClick = {
                                onDatesSelected(selectedLocalDates.toTimestampList())
                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors().copy(containerColor = colorScheme.primary.copy(0.3f)),
                            enabled = true,
                            modifier = Modifier.wrapContentSize()
                        ) {
                            Text(" save ", fontSize = 13.sp, fontWeight = FontWeight.W500, color = colorScheme.onSurfaceVariant.copy(0.9f), modifier = Modifier.padding(horizontal = 5.dp))

                        }
                    }else{

                        Button(
                            onClick = {
                                onDatesSelected(selectedLocalDates.toTimestampList())
                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors().copy(containerColor = colorScheme.primary.copy(0.3f)),
                            enabled = selectedLocalDates.isNotEmpty(),
                            modifier = Modifier.wrapContentSize()
                        ) {
                            Text("  add  ", fontSize = 13.sp, fontWeight = FontWeight.W500, color = if(selectedLocalDates.isNotEmpty())colorScheme.onSurfaceVariant else colorScheme.onSurfaceVariant.copy(0.36f))

                        }
                    }
                    Spacer(Modifier.weight(0.03f))



                }
            }
        }
    }
}

// ============================================================
// CALENDAR GRID
// ============================================================

@Composable
private fun CalendarGrid(
    currentMonth: YearMonth,
    selectedDates: Set<LocalDate>,
    today: LocalDate,
    onDateToggle: (LocalDate) -> Unit,
    onMonthYearClick: () -> Unit,
    pagerState: PagerState,
    colorScheme: ColorScheme
) {
    val scope = rememberCoroutineScope()
    val now = YearMonth.now()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    scope.launch {
                        if (pagerState.currentPage > 0) {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                },
                enabled = pagerState.currentPage > 0
            ) {
                Icon(
                    modifier = Modifier
                        .padding(horizontal = 5.dp)
                        .size(14.dp),
                    painter = painterResource(R.drawable.back2),
                    contentDescription = "Previous month"
                )
            }

            TextButton(onClick = onMonthYearClick) {
                Text(
                    text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.primary.copy(0.7f)
                )
            }

            IconButton(
                onClick = {
                    scope.launch {
                        if (pagerState.currentPage < pagerState.pageCount - 1) {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                enabled = pagerState.currentPage < pagerState.pageCount - 1
            ) {
                Icon(
                    modifier = Modifier
                        .rotate(180f)
                        .padding(horizontal = 5.dp)
                        .size(14.dp),
                    painter = painterResource(R.drawable.back2),
                    contentDescription = "Next month"
                )
            }
        }

        val daysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
            daysOfWeek.forEachIndexed { index, day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == 6) colorScheme.error.copy(alpha = 0.8f)
                    else colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val displayMonth = now.plusMonths(page.toLong())
            val firstDayOfMonth = displayMonth.atDay(1)
            val startOfWeek = firstDayOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

            Column {
                for (week in 0..5) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (dayIndex in 0..6) {
                            val date = startOfWeek.plusDays((week * 7L + dayIndex).toLong())
                            val isCurrentMonth = date.month == displayMonth.month
                            val isSelected = date in selectedDates
                            val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
                            // ✅ Can't select today or past dates
                            val isDisabled = !date.isAfter(today)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.6f),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(0.77f)
                                        .background(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected && isCurrentMonth && !isDisabled)
                                                colorScheme.onSurfaceVariant
                                            else Color.Transparent
                                        )
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = isCurrentMonth && !isDisabled) {
                                            if (isCurrentMonth && !isDisabled) {
                                                onDateToggle(date)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            !isCurrentMonth || isDisabled -> colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                            isSelected && isSunday -> colorScheme.onError
                                            isSelected -> colorScheme.background
                                            isSunday -> colorScheme.error.copy(alpha = 0.8f)
                                            else -> colorScheme.onSurface
                                        },
                                        fontWeight = if (isSelected) FontWeight.Bold
                                        else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// MONTH GRID (Unchanged)
// ============================================================

@Composable
private fun MonthGrid(
    pagerState: PagerState,
    currentMonth: YearMonth,
    today: LocalDate,
    onBackToCalendar: () -> Unit,
    colorScheme: ColorScheme
) {
    val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val scope = rememberCoroutineScope()
    val now = YearMonth.now()
    val maxYear = now.year + 3

    var displayedYear by remember { mutableStateOf(currentMonth.year) }
    val selectedMonthForGrid by remember(currentMonth) {
        mutableStateOf(currentMonth)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (displayedYear > now.year) {
                        displayedYear = displayedYear - 1
                    }
                },
                enabled = displayedYear > now.year
            ) {
                Icon(
                    modifier = Modifier
                        .padding(horizontal = 5.dp)
                        .size(14.dp),
                    painter = painterResource(R.drawable.back2),
                    contentDescription = "Previous year"
                )
            }

            TextButton(onClick = onBackToCalendar) {
                Text(
                    text = displayedYear.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )
            }

            IconButton(
                onClick = {
                    if (displayedYear < maxYear) {
                        displayedYear = displayedYear + 1
                    }
                },
                enabled = displayedYear < maxYear
            ) {
                Icon(
                    modifier = Modifier
                        .rotate(180f)
                        .padding(horizontal = 5.dp)
                        .size(14.dp),
                    painter = painterResource(R.drawable.back2),
                    contentDescription = "Next year"
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(displayedYear) {
                    var dragAccumulator = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccumulator < -100f && displayedYear < maxYear) {
                                displayedYear = displayedYear + 1
                            } else if (dragAccumulator > 100f && displayedYear > now.year) {
                                displayedYear = displayedYear - 1
                            }
                        }
                    )
                }
        ) {
            for (row in 0..3) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0..2) {
                        val monthIndex = row * 3 + col + 1
                        val monthYear = YearMonth.of(displayedYear, monthIndex)
                        val isSelected = monthYear == selectedMonthForGrid
                        val isPast = monthYear.isBefore(now)
                        val isCurrentYearMonth = displayedYear == now.year && monthYear == now

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.7f)
                                    .background(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) colorScheme.onSurfaceVariant
                                        else Color.Transparent
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isPast) {
                                        if (!isPast) {
                                            val page = (monthYear.year - now.year) * 12 + (monthYear.monthValue - now.monthValue)
                                            scope.launch {
                                                pagerState.scrollToPage(page)
                                                onBackToCalendar()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = months[monthIndex - 1],
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        isPast -> colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                        isSelected -> colorScheme.background
                                        isCurrentYearMonth -> colorScheme.primary
                                        else -> colorScheme.onSurface
                                    },
                                    fontWeight = if (isSelected || isCurrentYearMonth) FontWeight.Bold
                                    else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}