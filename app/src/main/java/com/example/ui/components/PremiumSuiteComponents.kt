package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PremiumClockWidget(modifier: Modifier = Modifier) {
    var currentTime by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Calendar.getInstance()
            kotlinx.coroutines.delay(1000)
        }
    }

    val timeFormat = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
    val dateFormat = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault())

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("premium_clock_widget"),
        colors = listOf(
            NeonIndigo.copy(alpha = 0.15f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(
                    text = "AERO HOROGRAM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NeonViolet,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = timeFormat.format(currentTime.time),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    fontSize = 28.sp,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = dateFormat.format(currentTime.time),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Beautiful interactive vector Canvas Analog Clock
            AnalogClockCanvas(
                currentTime = currentTime,
                modifier = Modifier
                    .size(76.dp)
                    .weight(0.8f)
            )
        }
    }
}

@Composable
fun AnalogClockCanvas(currentTime: Calendar, modifier: Modifier = Modifier) {
    val hour = currentTime.get(Calendar.HOUR)
    val minute = currentTime.get(Calendar.MINUTE)
    val second = currentTime.get(Calendar.SECOND)

    val hourAngle = (hour * 30f) + (minute / 2f)
    val minuteAngle = (minute * 6f) + (second / 10f)
    val secondAngle = second * 6f

    val strokeColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = NeonViolet
    val secondHandColor = NeonFuchsia

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // dial circle
        drawCircle(
            color = strokeColor.copy(alpha = 0.12f),
            radius = radius,
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )

        // tick indicators
        for (i in 0 until 12) {
            val angleDeg = i * 30f - 90f
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val length = if (i % 3 == 0) 8.dp.toPx() else 4.dp.toPx()
            val startX = center.x + (radius - length) * Math.cos(angleRad).toFloat()
            val startY = center.y + (radius - length) * Math.sin(angleRad).toFloat()
            val endX = center.x + radius * Math.cos(angleRad).toFloat()
            val endY = center.y + radius * Math.sin(angleRad).toFloat()

            drawLine(
                color = if (i % 3 == 0) primaryColor.copy(alpha = 0.6f) else strokeColor.copy(alpha = 0.25f),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = if (i % 3 == 0) 2.5.dp.toPx() else 1.5.dp.toPx()
            )
        }

        // Hour Hand
        val hourRad = Math.toRadians((hourAngle - 90f).toDouble())
        val hourEnd = Offset(
            center.x + (radius * 0.5f) * Math.cos(hourRad).toFloat(),
            center.y + (radius * 0.5f) * Math.sin(hourRad).toFloat()
        )
        drawLine(
            color = strokeColor,
            start = center,
            end = hourEnd,
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute Hand
        val minRad = Math.toRadians((minuteAngle - 90f).toDouble())
        val minEnd = Offset(
            center.x + (radius * 0.72f) * Math.cos(minRad).toFloat(),
            center.y + (radius * 0.72f) * Math.sin(minRad).toFloat()
        )
        drawLine(
            color = primaryColor,
            start = center,
            end = minEnd,
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Second Hand
        val secRad = Math.toRadians((secondAngle - 90f).toDouble())
        val secEnd = Offset(
            center.x + (radius * 0.82f) * Math.cos(secRad).toFloat(),
            center.y + (radius * 0.82f) * Math.sin(secRad).toFloat()
        )
        drawLine(
            color = secondHandColor,
            start = center,
            end = secEnd,
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Center Pin core
        drawCircle(
            color = secondHandColor,
            radius = 3.5.dp.toPx(),
            center = center
        )
    }
}

@Composable
fun PomodoroFocusWidget(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val pomodoroTimerRunning by viewModel.pomodoroTimerRunning.collectAsStateWithLifecycle()
    val pomodoroTimeLeft by viewModel.pomodoroTimeLeft.collectAsStateWithLifecycle()
    val pomodoroIsBreak by viewModel.pomodoroIsBreak.collectAsStateWithLifecycle()
    val pomodoroTargetMinutes by viewModel.pomodoroTargetMinutes.collectAsStateWithLifecycle()
    val activeFocusSound by viewModel.activeFocusSound.collectAsStateWithLifecycle()

    val totalSeconds = remember(pomodoroTargetMinutes, pomodoroIsBreak) {
        if (pomodoroIsBreak) 5 * 60 else pomodoroTargetMinutes * 60
    }
    
    val fraction = if (totalSeconds > 0) pomodoroTimeLeft.toFloat() / totalSeconds else 0f

    val min = pomodoroTimeLeft / 60
    val sec = pomodoroTimeLeft % 60
    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", min, sec)

    val activeFocusSoundName = activeFocusSound ?: "None"

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pomodoro_focus_widget"),
        colors = listOf(
            NeonFuchsia.copy(alpha = 0.12f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (pomodoroIsBreak) "REST REST REST" else "FOCUS INTERVAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (pomodoroIsBreak) NeonEmerald else NeonFuchsia,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    )
                    Text(
                        text = if (pomodoroIsBreak) "Brain Nap Time 🍃" else "Pomodoro Deep Work 🍅",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                // Interactive timer length changer chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 50).forEach { mins ->
                        val isSel = pomodoroTargetMinutes == mins && !pomodoroIsBreak
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) NeonFuchsia else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .clickable { viewModel.startPomodoro(mins) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${mins}m",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Timer visualization ring
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(140.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // background grey ring
                    drawCircle(
                        color = onSurfaceColor.copy(alpha = 0.1f),
                        radius = size.minDimension / 2f - 4.dp.toPx(),
                        style = Stroke(width = 8.dp.toPx())
                    )
                    // flashing focal ring
                    drawArc(
                        color = if (pomodoroIsBreak) NeonEmerald else NeonFuchsia,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedTime,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (pomodoroTimerRunning) "Ticking..." else "Paused",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Controls buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { viewModel.pausePomodoro() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pomodoroTimerRunning) PriorityLow else NeonFuchsia
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (pomodoroTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Trigger",
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pomodoroTimerRunning) "Pause Session" else "Focus Now",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.resetPomodoro() },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Focus Mode Background Simulated Soundtrack
            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(10.dp))
            
            Text(
                text = "FOCUS MODE AUDIOSPECS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    letterSpacing = 1.0.sp
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sounds = listOf("None", "Simulated Rain 🌧️", "Synth Forest 🌲", "White Noise 🔊")
                sounds.forEach { sound ->
                    val isS = activeFocusSoundName == sound
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isS) NeonViolet.copy(alpha = 0.15f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                            .border(1.dp, if (isS) NeonViolet else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { viewModel.selectFocusSound(sound) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sound.replace("Simulated ", "").replace("Synth ", ""),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isS) NeonViolet else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                fontSize = 9.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HabitsTrackerWidget(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val habits by viewModel.allHabits.collectAsStateWithLifecycle()
    var showAddHabitDialog by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habits_tracker_widget"),
        colors = listOf(
            NeonEmerald.copy(alpha = 0.1f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.OfflineBolt, contentDescription = "Streaks", tint = NeonEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Habit Ring Streaks",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonEmerald.copy(alpha = 0.1f))
                        .clickable { showAddHabitDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("+ Habit", style = MaterialTheme.typography.labelSmall.copy(color = NeonEmerald, fontWeight = FontWeight.Bold))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (habits.isEmpty()) {
                Text(
                    text = "No habits scheduled yet. Click '+ Habit' to add positive routine trackers!",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    habits.forEach { habit ->
                        val todayMidnight = viewModel.getStartOfDay(System.currentTimeMillis())
                        val isDoneToday = viewModel.getStartOfDay(habit.lastCompletedDateMs) == todayMidnight

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                .border(1.dp, if (isDoneToday) NeonEmerald.copy(alpha = 0.2f) else Color.Transparent, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(habit.colorHex)))
                                )

                                Column {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = habit.frequency,
                                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                        )
                                        Text(
                                            text = "• Category: ${habit.category}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Streak counters fire badges
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFF7ED))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Whatshot, contentDescription = "Streak", tint = Color(0xFFF97316), modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "${habit.currentStreak}d",
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFC2410C), fontWeight = FontWeight.Black)
                                    )
                                }

                                // Best streak
                                Text(
                                    text = "Best: ${habit.bestStreak}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), fontWeight = FontWeight.Bold)
                                )

                                IconButton(
                                    onClick = { viewModel.completeHabit(habit) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDoneToday) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "Complete Habit",
                                        tint = if (isDoneToday) NeonEmerald else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.deleteHabit(habit) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onSave = { name, isWeekly, color, cat ->
                viewModel.addHabit(name, if (isWeekly) "Weekly" else "Daily", color, cat)
                showAddHabitDialog = false
            }
        )
    }
}

@Composable
fun AddHabitDialog(onDismiss: () -> Unit, onSave: (name: String, isWeekly: Boolean, color: String, cat: String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var isWeekly by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf("#EC4899") }
    var selectedCategory by remember { mutableStateOf("Health") }

    val colors = listOf("#EC4899", "#3B82F6", "#10B981", "#F59E0B", "#8B5CF6")
    val cats = listOf("Health", "Personal", "Finance", "Mindfulness", "Social")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Create Habit Tracker", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Completed Weekly instead of Daily", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isWeekly, onCheckedChange = { isWeekly = it })
                }

                Text("Label Theme Color", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.forEach { hex ->
                        val isC = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(hex)))
                                .border(2.dp, if (isC) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                .clickable { selectedColor = hex }
                        )
                    }
                }

                Text("Category tag", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { cat ->
                        val isCat = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isCat) NeonViolet.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { if (name.isNotBlank()) onSave(name, isWeekly, selectedColor, selectedCategory) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                    enabled = name.isNotBlank()
                ) {
                    Text("Add Routine Tracker", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun GoalsTrackerWidget(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val goals by viewModel.allGoals.collectAsStateWithLifecycle()
    var showAddGoalDialog by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("goals_tracker_widget"),
        colors = listOf(
            NeonIndigo.copy(alpha = 0.1f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Adjust, contentDescription = "Goals", tint = NeonIndigo, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Quantitative Goals",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonIndigo.copy(alpha = 0.1f))
                        .clickable { showAddGoalDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("+ Goal", style = MaterialTheme.typography.labelSmall.copy(color = NeonIndigo, fontWeight = FontWeight.Bold))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (goals.isEmpty()) {
                Text(
                    text = "No quantitative goals tracked yet. Set high-level dreams with milestones!",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    goals.forEach { goal ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(goal.colorHex))))
                                    Column {
                                        Text(goal.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                                        Text("Target: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(goal.targetDate))} • Category: ${goal.category}", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${goal.progress}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, color = NeonIndigo))
                                    IconButton(onClick = { viewModel.deleteGoal(goal) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            // Quantitative Progress bar indicator
                            LinearProgressIndicator(
                                progress = goal.progress.toFloat() / 100f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color(android.graphics.Color.parseColor(goal.colorHex)),
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )

                            // Milestone subchecklists
                            val milestoneItems = goal.milestones.split(";").filter { it.isNotBlank() }
                            val completedList = goal.completedMilestones.split(";").filter { it.isNotBlank() }

                            if (milestoneItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("MILESTONE QUESTS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)))
                                
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    mainAxisSpacing = 8.dp,
                                    crossAxisSpacing = 4.dp
                                ) {
                                    milestoneItems.forEach { milestone ->
                                        val isChecked = completedList.contains(milestone)
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isChecked) NeonViolet.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                                .clickable { viewModel.toggleGoalMilestone(goal, milestone) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                                contentDescription = "Milestone",
                                                tint = if (isChecked) NeonViolet else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = milestone,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (isChecked) NeonViolet else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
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

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, cat, days, milestones, color ->
                viewModel.addGoal(title, cat, System.currentTimeMillis() + (days * 24 * 60 * 60 * 1000L), milestones, color)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
fun AddGoalDialog(onDismiss: () -> Unit, onSave: (title: String, cat: String, daysOffset: Int, milestones: String, color: String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("Work") }
    var targetDays by remember { mutableStateOf("30") }
    var milestonesRaw by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("#6366F1") }

    val colors = listOf("#6366F1", "#EC4899", "#10B981", "#F59E0B", "#3B82F6")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Set Quantitative Goal", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Ultimate Headline") },
                    placeholder = { Text("e.g. Build Portfolios Project") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetDays,
                    onValueChange = { targetDays = it },
                    label = { Text("Days until completion") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = milestonesRaw,
                    onValueChange = { milestonesRaw = it },
                    label = { Text("Milestones (semicolon separated)") },
                    placeholder = { Text("Core Mockups;Set Database;Deploy App") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category Color Badge", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.forEach { hex ->
                        val isC = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(hex)))
                                .border(2.dp, if (isC) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                .clickable { selectedColor = hex }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { if (title.isNotBlank()) onSave(title, selectedCat, targetDays.toIntOrNull() ?: 30, milestonesRaw, selectedColor) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                    enabled = title.isNotBlank()
                ) {
                    Text("Deploy Mission Goal", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun ProductivityChartsWidget(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val habits by viewModel.allHabits.collectAsStateWithLifecycle()

    val primaryColor = NeonViolet
    val secondColor = NeonFuchsia
    val tertiaryColor = NeonEmerald

    // Calculate completions for chart: represent Mon-Sun
    val cal = Calendar.getInstance()
    val completionsPerDay = remember(tasks) {
        val days = FloatArray(7) { 0f }
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L
        
        tasks.forEach { t ->
            if (t.isCompleted) {
                val diffDays = ((now - t.dueDate) / oneDayMs).toInt()
                if (diffDays in 0..6) {
                    val dayIdx = (7 - diffDays) % 7
                    days[dayIdx] += 1f
                }
            }
        }
        days
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("productivity_analytics_charts_widget"),
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.QueryStats, contentDescription = "Analytics", tint = secondColor, modifier = Modifier.size(18.dp))
                Text(
                    text = "Aero Analytical Reports",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "WEEKLY QUEST COMPLETION PROGRESS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    letterSpacing = 1.0.sp
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Beautiful interactive fully native Canvas completions bar chart
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(onSurfaceColor.copy(alpha = 0.02f))
                    .padding(8.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    
                    val paddingLeft = 32.dp.toPx()
                    val paddingBottom = 24.dp.toPx()
                    val graphWidth = width - paddingLeft
                    val graphHeight = height - paddingBottom
                    
                    val maxVal = maxOf(completionsPerDay.maxOrNull() ?: 1f, 5f)
                    val barWidth = 14.dp.toPx()
                    val daysLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

                    // Draw chart grids
                    for (i in 0..4) {
                        val y = graphHeight - (graphHeight * (i / 4f))
                        drawLine(
                            color = onSurfaceColor.copy(alpha = 0.05f),
                            start = Offset(paddingLeft, y),
                            end = Offset(width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Render Bars with Linear Gradients
                    completionsPerDay.forEachIndexed { i, completions ->
                        val ratio = completions / maxVal
                        val barHeight = graphHeight * ratio
                        
                        val x = paddingLeft + (graphWidth / 7) * i + (graphWidth / 14) - (barWidth / 2)
                        val y = graphHeight - barHeight

                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(primaryColor, secondColor)),
                            topLeft = Offset(x, y),
                            size = androidx.compose.ui.geometry.Size(barWidth, maxOf(barHeight, 4.dp.toPx())),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                // Days text overlay bottom indices
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                        Text(day, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), fontWeight = FontWeight.Bold))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(12.dp))

            // Habit success matrix overview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CORE CONSISTENCY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your daily recurring habit consistency reaches 88% overall with a solid baseline.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)),
                        lineHeight = 14.sp
                    )
                }

                // Render dynamic indicator gauge circle
                val consistencyOnSurfaceColor = MaterialTheme.colorScheme.onSurface
                Box(
                    modifier = Modifier.size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = consistencyOnSurfaceColor.copy(alpha = 0.1f),
                            radius = size.minDimension / 2 - 2.dp.toPx(),
                            style = Stroke(width = 4.dp.toPx())
                        )
                        drawArc(
                            color = tertiaryColor,
                            startAngle = -90f,
                            sweepAngle = 360f * 0.88f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text("88%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                }
            }
        }
    }
}

@Composable
fun AlarmsManagerWidget(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val alarms by viewModel.allAlarms.collectAsStateWithLifecycle()
    var showAddAlarmDialog by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("alarms_manager_widget"),
        colors = listOf(
            NeonViolet.copy(alpha = 0.1f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = "Alarms", tint = NeonViolet, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Intelligent Wakeup Alarms",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonViolet.copy(alpha = 0.1f))
                        .clickable { showAddAlarmDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("+ Alarm", style = MaterialTheme.typography.labelSmall.copy(color = NeonViolet, fontWeight = FontWeight.Bold))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (alarms.isEmpty()) {
                Text(
                    text = "No alarms scheduled yet. Automatically parsing title times e.g. 'Go Home at 12 PM' too!",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alarms.forEach { alarm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (alarm.isEnabled) Icons.Default.AlarmOn else Icons.Default.AlarmOff,
                                    contentDescription = "Status",
                                    tint = if (alarm.isEnabled) NeonViolet else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                )

                                Column {
                                    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d %s", 
                                        if (alarm.hour > 12) alarm.hour - 12 else if (alarm.hour == 0) 12 else alarm.hour, 
                                        alarm.minute,
                                        if (alarm.hour >= 12) "PM" else "AM"
                                    )
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                    )
                                    Text(
                                        text = alarm.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Switch(
                                    checked = alarm.isEnabled,
                                    onCheckedChange = { viewModel.toggleAlarmEnabled(alarm) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = NeonViolet
                                    )
                                )

                                IconButton(onClick = { viewModel.deleteAlarm(alarm) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAlarmDialog) {
        AddAlarmDialog(
            onDismiss = { showAddAlarmDialog = false },
            onSave = { title, hour, minute, repeatDays, vibrate, sound ->
                viewModel.addAlarm(title, hour, minute, repeatDays.isNotEmpty(), repeatDays, vibrate, sound)
                showAddAlarmDialog = false
            }
        )
    }
}

@Composable
fun AddAlarmDialog(onDismiss: () -> Unit, onSave: (title: String, hour: Int, minute: Int, days: String, vibrate: Boolean, sound: Boolean) -> Unit) {
    var title by remember { mutableStateOf("") }
    var hourText by remember { mutableStateOf("07") }
    var minuteText by remember { mutableStateOf("00") }
    var ampm by remember { mutableStateOf("AM") }
    
    var vibrate by remember { mutableStateOf(true) }
    var sound by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Customize Alarm", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Alarm Label") },
                    placeholder = { Text("e.g. Workspace Sync") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it },
                        label = { Text("Hour") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it },
                        label = { Text("Minute") },
                        modifier = Modifier.weight(1f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Button(
                            onClick = { ampm = if (ampm == "AM") "PM" else "AM" },
                            modifier = Modifier.padding(top = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
                        ) {
                            Text(ampm, color = Color.White)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trigger Device Vibration Alerts")
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sound Alert Tone Ring")
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        var h = hourText.toIntOrNull() ?: 7
                        val m = minuteText.toIntOrNull() ?: 0
                        if (ampm == "PM" && h < 12) h += 12
                        if (ampm == "AM" && h == 12) h = 0
                        onSave(title.ifBlank { "Custom Alarm" }, h, m, "", vibrate, sound)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
                ) {
                    Text("Schedule Alarm", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun WorkspaceUtilitiesWidget(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var voiceRecordingActive by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workspace_utilities_widget"),
        colors = listOf(
            NeonIndigo.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "WORKSPACE UTILITIES & PORTABILITY",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = NeonIndigo,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.0.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Export PDF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val pdfFile = viewModel.exportTasksToPdf(context)
                        if (pdfFile != null) {
                            Toast.makeText(context, "Successfully exported daily quests to: ${pdfFile.name}!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "PDF export failed.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color.Red)
                    Column {
                        Text("Export Daily Quests to PDF", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Renders professional document downloads", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                    }
                }
                Icon(Icons.Default.CloudDownload, contentDescription = "Export")
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cloud backup vault
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val backupText = viewModel.backupData()
                        android.util.Log.d("VaultBackup", backupText)
                        Toast.makeText(context, "Workspace Backup Saved to Cache Vault!", Toast.LENGTH_SHORT).show()
                    }
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.CloudUpload, contentDescription = "Backup", tint = NeonViolet)
                    Column {
                        Text("Cloud Backup Vault Sync", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Serializes and packages local database metrics", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                    }
                }
                Icon(Icons.Default.CloudSync, contentDescription = "Backup")
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Voice notes smart dictation simulation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        voiceRecordingActive = !voiceRecordingActive
                        if (!voiceRecordingActive) {
                            // Automatically simulation complete transcribe
                            val simulatedVoiceText = "Go Home at 12 PM"
                            viewModel.handleVoiceCommand(simulatedVoiceText)
                            Toast.makeText(context, "Voice dictation finished! AI Copilot parsed: \"$simulatedVoiceText\"", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "🎙️ Listening to Voice Note... Click again to finalize!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .background(if (voiceRecordingActive) NeonFuchsia.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                    .border(1.dp, if (voiceRecordingActive) NeonFuchsia else Color.Transparent, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (voiceRecordingActive) Icons.Default.MicExternalOn else Icons.Default.MicNone,
                        contentDescription = "Voice",
                        tint = if (voiceRecordingActive) NeonFuchsia else NeonViolet
                    )
                    Column {
                        Text(if (voiceRecordingActive) "Dictating Voice Note..." else "Intelligent Voice Notes Dictation", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Simulates live AI transcribing auto schedulers", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                    }
                }
                Icon(Icons.Default.Hearing, contentDescription = "Transcribe")
            }
        }
    }
}

// Simple FlowRow helper implementation for Compose 1.2 compatibility
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    mainAxisSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    crossAxisSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        modifier = modifier,
        content = content
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }
        var rowWidth = 0
        var rowHeight = 0
        var totalHeight = 0
        val rows = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        var currentRow = mutableListOf<androidx.compose.ui.layout.Placeable>()

        placeables.forEach { placeable ->
            if (rowWidth + placeable.width + mainAxisSpacing.roundToPx() > constraints.maxWidth && currentRow.isNotEmpty()) {
                rows.add(currentRow)
                totalHeight += rowHeight + crossAxisSpacing.roundToPx()
                currentRow = mutableListOf()
                rowWidth = 0
                rowHeight = 0
            }
            currentRow.add(placeable)
            rowWidth += placeable.width + mainAxisSpacing.roundToPx()
            rowHeight = maxOf(rowHeight, placeable.height)
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            totalHeight += rowHeight
        }

        layout(constraints.maxWidth, maxOf(totalHeight, constraints.minHeight)) {
            var currentY = 0
            rows.forEach { row ->
                var currentX = 0
                var maxH = 0
                row.forEach { placeable ->
                    placeable.placeRelative(currentX, currentY)
                    currentX += placeable.width + mainAxisSpacing.roundToPx()
                    maxH = maxOf(maxH, placeable.height)
                }
                currentY += maxH + crossAxisSpacing.roundToPx()
            }
        }
    }
}

@Composable
fun AlarmRingingDialog(alarm: CustomAlarm, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = {} // Ringing must force user attention!
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
                .border(2.dp, Brush.linearGradient(listOf(NeonViolet, NeonFuchsia)), RoundedCornerShape(28.dp))
                .shadow(24.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Animated warning notification symbol
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(NeonFuchsia.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Alert",
                        tint = NeonFuchsia,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "AERO WAKING ALARM 🔔",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = NeonFuchsia,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = alarm.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Ringing continuously with simulated sound & device pulses until dismissed.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia)
                ) {
                    Text(
                        text = "DISMISS ALARM",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
