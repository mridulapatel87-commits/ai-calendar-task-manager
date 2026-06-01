package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun CalendarScreen(
    viewModel: AppViewModel,
    onAddEventClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val events by viewModel.allEvents.collectAsStateWithLifecycle()

    val selectedTasks by viewModel.selectedDateTasks.collectAsStateWithLifecycle()
    val selectedEvents by viewModel.selectedDateEvents.collectAsStateWithLifecycle()

    // Manage looking at different month/years
    var currentMonthCalendar by remember {
        mutableStateOf(Calendar.getInstance().apply { timeInMillis = selectedDate })
    }

    var activeSubTab by remember { mutableStateOf("Monthly") } // Daily, Weekly, Monthly

    // Help extract midnights of the week starting Sunday
    val weeklyDays = remember(selectedDate) {
        val result = mutableListOf<Long>()
        val cal = Calendar.getInstance()
        cal.timeInMillis = selectedDate
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        for (i in 0..6) {
            val tempCal = Calendar.getInstance().apply {
                timeInMillis = cal.timeInMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            result.add(tempCal.timeInMillis)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        result
    }

    val monthYearLabel = remember(currentMonthCalendar) {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        sdf.format(currentMonthCalendar.time)
    }

    val daysInMonth = remember(currentMonthCalendar) {
        currentMonthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Offset represent the empty grids before day 1 (Sunday = 1, Monday = 2, ...)
    val firstDayOffset = remember(currentMonthCalendar) {
        val tempCal = currentMonthCalendar.clone() as Calendar
        tempCal.set(Calendar.DAY_OF_MONTH, 1)
        tempCal.get(Calendar.DAY_OF_WEEK) - 1 // 0-indexed offset (0 for Sunday, 1 for Monday...)
    }

    val totalGridCells = remember(daysInMonth, firstDayOffset) {
        daysInMonth + firstDayOffset
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(bottom = 100.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Futuristic Subtab Selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val viewTabs = listOf("Daily", "Weekly", "Monthly")
                viewTabs.forEach { tab ->
                    val isActive = activeSubTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isActive) {
                                    Brush.horizontalGradient(listOf(NeonViolet, NeonIndigo))
                                } else {
                                    Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f), MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)))
                                }
                            )
                            .clickable { activeSubTab = tab }
                            .padding(vertical = 10.dp)
                            .testTag("calendar_sub_tab_$tab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Calendar Grid / Timeline Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                )
            ) {
                Crossfade(targetState = activeSubTab, label = "CalendarViewSwitcher") { currentMode ->
                    when (currentMode) {
                        "Monthly" -> {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Month selector row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = monthYearLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        fontSize = 18.sp
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        // Prev Month
                                        IconButton(
                                            onClick = {
                                                val newCal = currentMonthCalendar.clone() as Calendar
                                                newCal.add(Calendar.MONTH, -1)
                                                currentMonthCalendar = newCal
                                            },
                                            modifier = Modifier.testTag("calendar_prev_month")
                                        ) {
                                            Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Month", tint = MaterialTheme.colorScheme.onSurface)
                                        }

                                        // Next Month
                                        IconButton(
                                            onClick = {
                                                val newCal = currentMonthCalendar.clone() as Calendar
                                                newCal.add(Calendar.MONTH, 1)
                                                currentMonthCalendar = newCal
                                            },
                                            modifier = Modifier.testTag("calendar_next_month")
                                        ) {
                                            Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }

                                // Weekday headers: S M T W T F S
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    val daysOfWeek = listOf("S", "M", "T", "W", "T", "F", "S")
                                    daysOfWeek.forEach { dayName ->
                                        Text(
                                            text = dayName,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                            )
                                        )
                                    }
                                }

                                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                                // Month Grid Cells (7 columns)
                                val chunkedCells = (0 until totalGridCells).chunked(7)
                                chunkedCells.forEach { weekRow ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (cellIndex in 0..6) {
                                            if (cellIndex < weekRow.size) {
                                                val globalIndex = weekRow[cellIndex]
                                                val isDayInMonth = globalIndex >= firstDayOffset

                                                if (isDayInMonth) {
                                                    val dayNum = globalIndex - firstDayOffset + 1
                                                    val queryCal = currentMonthCalendar.clone() as Calendar
                                                    queryCal.set(Calendar.DAY_OF_MONTH, dayNum)

                                                    // Form midnight filter timestamp
                                                    val formattedDayStart = Calendar.getInstance().apply {
                                                        time = queryCal.time
                                                        set(Calendar.HOUR_OF_DAY, 0)
                                                        set(Calendar.MINUTE, 0)
                                                        set(Calendar.SECOND, 0)
                                                        set(Calendar.MILLISECOND, 0)
                                                    }.timeInMillis

                                                    val isSelected = formattedDayStart == selectedDate
                                                    val isToday = formattedDayStart == Calendar.getInstance().apply {
                                                        set(Calendar.HOUR_OF_DAY, 0)
                                                        set(Calendar.MINUTE, 0)
                                                        set(Calendar.SECOND, 0)
                                                        set(Calendar.MILLISECOND, 0)
                                                    }.timeInMillis

                                                    // Look if has tasks or events for indicator dots
                                                    val hasTasks = tasks.any {
                                                        val cal = Calendar.getInstance().apply { timeInMillis = it.dueDate }
                                                        cal.get(Calendar.YEAR) == queryCal.get(Calendar.YEAR) &&
                                                                cal.get(Calendar.DAY_OF_YEAR) == queryCal.get(Calendar.DAY_OF_YEAR)
                                                    }

                                                    val hasEvents = events.any {
                                                        val cal = Calendar.getInstance().apply { timeInMillis = it.eventDate }
                                                        cal.get(Calendar.YEAR) == queryCal.get(Calendar.YEAR) &&
                                                                cal.get(Calendar.DAY_OF_YEAR) == queryCal.get(Calendar.DAY_OF_YEAR)
                                                    }

                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .aspectRatio(1f)
                                                            .padding(2.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) {
                                                                    Brush.linearGradient(listOf(NeonViolet, NeonIndigo))
                                                                } else if (isToday) {
                                                                    Brush.linearGradient(listOf(NeonFuchsia.copy(alpha = 0.15f), NeonFuchsia.copy(alpha = 0.05f)))
                                                                } else {
                                                                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                                                }
                                                            )
                                                            .border(
                                                                width = if (isToday && !isSelected) 1.dp else 0.dp,
                                                                color = if (isToday && !isSelected) NeonFuchsia else Color.Transparent,
                                                                shape = CircleShape
                                                            )
                                                            .clickable {
                                                                viewModel.selectDate(formattedDayStart)
                                                            }
                                                            .testTag("month_cell_$dayNum"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text(
                                                                text = "$dayNum",
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    color = if (isSelected) Color.White else if (isToday) NeonFuchsia else MaterialTheme.colorScheme.onSurface,
                                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                                                )
                                                            )

                                                            // Dynamic Dot indicators
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                                modifier = Modifier.padding(top = 2.dp)
                                                            ) {
                                                                if (hasTasks) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(3.6.dp)
                                                                            .clip(CircleShape)
                                                                            .background(if (isSelected) Color.White else NeonFuchsia)
                                                                    )
                                                                }
                                                                if (hasEvents) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(3.6.dp)
                                                                            .clip(CircleShape)
                                                                            .background(if (isSelected) Color.White else NeonEmerald)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "Weekly" -> {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Weekly Range Sub-Heading
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
                                    val startWeekStr = sdf.format(Date(weeklyDays.first()))
                                    val endWeekStr = sdf.format(Date(weeklyDays.last()))
                                    Text(
                                        text = "Weekly Track ($startWeekStr - $endWeekStr)",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }

                                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                                // Display 7 days inline card-set
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    weeklyDays.forEach { dayMs ->
                                        val dayCal = Calendar.getInstance().apply { timeInMillis = dayMs }
                                        val dayOfWeek = dayCal.get(Calendar.DAY_OF_WEEK)
                                        val dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH)
                                        val isSel = dayMs == selectedDate
                                        val isToday = dayMs == viewModel.getStartOfDay(System.currentTimeMillis())

                                        val shortName = when (dayOfWeek) {
                                            Calendar.SUNDAY -> "Sun"
                                            Calendar.MONDAY -> "Mon"
                                            Calendar.TUESDAY -> "Tue"
                                            Calendar.WEDNESDAY -> "Wed"
                                            Calendar.THURSDAY -> "Thu"
                                            Calendar.FRIDAY -> "Fri"
                                            Calendar.SATURDAY -> "Sat"
                                            else -> ""
                                        }

                                        val dayTasksCount = tasks.filter { viewModel.getStartOfDay(it.dueDate) == dayMs }.size
                                        val dayEventsCount = events.filter { viewModel.getStartOfDay(it.eventDate) == dayMs }.size

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 2.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (isSel) {
                                                        Brush.verticalGradient(listOf(NeonViolet, NeonIndigo))
                                                    } else if (isToday) {
                                                        Brush.verticalGradient(listOf(NeonFuchsia.copy(alpha = 0.12f), NeonFuchsia.copy(alpha = 0.03f)))
                                                    } else {
                                                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                                    }
                                                )
                                                .border(
                                                    width = if (isToday && !isSel) 1.dp else 0.dp,
                                                    color = if (isToday && !isSel) NeonFuchsia else Color.Transparent,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                                .clickable { viewModel.selectDate(dayMs) }
                                                .padding(vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = shortName,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSel) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                )
                                            )

                                            Text(
                                                text = "$dayOfMonth",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Black,
                                                    color = if (isSel) Color.White else if (isToday) NeonFuchsia else MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 17.sp
                                                )
                                            )

                                            // Task and Event metrics summary capsule
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (isSel) Color.White.copy(alpha = 0.3f) else NeonViolet.copy(alpha = 0.08f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${dayTasksCount + dayEventsCount}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Black,
                                                        color = if (isSel) Color.White else NeonViolet,
                                                        fontSize = 9.sp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "Daily" -> {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val sdfStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
                                val formattedDate = sdfStr.format(Date(selectedDate))

                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = NeonViolet,
                                        fontWeight = FontWeight.Black
                                    )
                                )

                                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                                // 24 Hours Sequence View (display waking hours: 8am - 9pm)
                                val dayHours = (8..21).map { String.format("%02d:00", it) }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    dayHours.forEach { hr ->
                                        val hrEvents = selectedEvents.filter { it.startTime.startsWith(hr.substring(0, 2)) }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = hr,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                                ),
                                                modifier = Modifier.width(44.dp)
                                            )

                                            if (hrEvents.isNotEmpty()) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    hrEvents.forEach { ev ->
                                                        val themeCol = try {
                                                            Color(android.graphics.Color.parseColor(ev.colorHex))
                                                        } catch (e: Exception) {
                                                            NeonIndigo
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(themeCol.copy(alpha = 0.12f))
                                                                .border(0.5.dp, themeCol.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                                                .padding(10.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column {
                                                                    Text(
                                                                        text = ev.title,
                                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            fontWeight = FontWeight.Bold
                                                                        )
                                                                    )
                                                                    Text(
                                                                        text = "${ev.startTime} - ${ev.endTime} | ${ev.description}",
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                                        ),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(themeCol)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                // Empty slot alignment helpers
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { onAddEventClick() }
                                                        .padding(vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(1.dp)
                                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                                    )
                                                    Text(
                                                        text = "+ Align Core",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 8.dp)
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
            }
        }

        // Agenda Title Divider
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Agenda",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonViolet.copy(alpha = 0.08f))
                        .clickable { onAddEventClick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ New Schedule",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NeonViolet
                        )
                    )
                }
            }
        }

        // Combined Event or Task Lists for Selected Date
        if (selectedEvents.isEmpty() && selectedTasks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Agenda is perfectly clear.",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                    Text(
                        text = "Everything scheduled is fully completed or empty today.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        } else {
            // Render events first
            if (selectedEvents.isNotEmpty()) {
                item {
                    Text(
                        text = "SCHEDULED HOURS (${selectedEvents.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
                    )
                }

                items(selectedEvents, key = { "cal_event_${it.id}" }) { event ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        EventScheduleCard(
                            event = event,
                            onDelete = { viewModel.deleteEvent(event) }
                        )
                    }
                }
            }

            // Render tasks second
            if (selectedTasks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "DAILY QUESTS (${selectedTasks.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
                    )
                }

                items(selectedTasks, key = { "cal_task_${it.id}" }) { task ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        TaskItem(
                            task = task,
                            onCheckedChange = { viewModel.toggleTaskCompletion(task) },
                            onDelete = { viewModel.deleteTask(task) },
                            onReschedule = { newTime -> viewModel.rescheduleTask(task, newTime) }
                        )
                    }
                }
            }
        }
    }
}
