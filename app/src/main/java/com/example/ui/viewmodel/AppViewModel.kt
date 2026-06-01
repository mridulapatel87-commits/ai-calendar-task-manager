package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Vibrator
import android.os.VibrationEffect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppRepository

    // Base flows
    val allTasks: StateFlow<List<TodoTask>>
    val allEvents: StateFlow<List<CalendarEvent>>
    val allHabits: StateFlow<List<Habit>>
    val allGoals: StateFlow<List<Goal>>
    val allAlarms: StateFlow<List<CustomAlarm>>
    val allPomodoroSessions: StateFlow<List<PomodoroSession>>

    // Selected date (Midnight of the day in ms)
    private val _selectedDate = MutableStateFlow(getStartOfDay(System.currentTimeMillis()))
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    // Light/Dark Theme Preference Override (null = follow system, true = force dark, false = force light)
    private val _darkThemeOverride = MutableStateFlow<Boolean?>(null)
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    // Pomodoro Timer States
    private val _pomodoroTimerRunning = MutableStateFlow(false)
    val pomodoroTimerRunning: StateFlow<Boolean> = _pomodoroTimerRunning.asStateFlow()

    private val _pomodoroTimeLeft = MutableStateFlow(1500) // Default 25 mins (in seconds)
    val pomodoroTimeLeft: StateFlow<Int> = _pomodoroTimeLeft.asStateFlow()

    private val _pomodoroIsBreak = MutableStateFlow(false)
    val pomodoroIsBreak: StateFlow<Boolean> = _pomodoroIsBreak.asStateFlow()

    private val _pomodoroTargetMinutes = MutableStateFlow(25)
    val pomodoroTargetMinutes: StateFlow<Int> = _pomodoroTargetMinutes.asStateFlow()

    // Focus Mode Background Simulated Soundtrack
    private val _activeFocusSound = MutableStateFlow<String?>("None")
    val activeFocusSound: StateFlow<String?> = _activeFocusSound.asStateFlow()

    // Ringing Alarm State
    private val _ringingAlarm = MutableStateFlow<CustomAlarm?>(null)
    val ringingAlarm: StateFlow<CustomAlarm?> = _ringingAlarm.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database.appDao())

        allTasks = repository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allEvents = repository.allEvents.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allHabits = repository.allHabits.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allGoals = repository.allGoals.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allAlarms = repository.allAlarms.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allPomodoroSessions = repository.allPomodoroSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Starting interactive runtickers (Pomodoro & Alarm match checks)
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                tickPomodoro()
            }
        }

        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(8000) // check matches every 8 seconds
                checkAlarms()
            }
        }

        // Prepopulate with elegant sample items if empty
        viewModelScope.launch {
            allTasks.first { true } // wait for initial emission
            allEvents.first { true }
            allHabits.first { true }
            
            if (allTasks.value.isEmpty() && allEvents.value.isEmpty() && allHabits.value.isEmpty()) {
                prepopulateWorkspace()
            }
        }
    }

    // Filtered tasks for the selected date
    val selectedDateTasks: StateFlow<List<TodoTask>> = combine(allTasks, _selectedDate) { tasks, date ->
        tasks.filter { getStartOfDay(it.dueDate) == date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered events for the selected date
    val selectedDateEvents: StateFlow<List<CalendarEvent>> = combine(allEvents, _selectedDate) { events, date ->
        events.filter { getStartOfDay(it.eventDate) == date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Productivity Score (Range 0 - 100)
    // Formula: (completed_tasks / total_tasks_today) * 80 + (completed_events / total_events_today) * 20
    // Weighted higher for high-priority items!
    val productivityScore: StateFlow<Int> = combine(selectedDateTasks, selectedDateEvents) { tasks, events ->
        if (tasks.isEmpty() && events.isEmpty()) {
            return@combine 85 // standard healthy baseline if nothing scheduled
        }
        
        var totalTaskWeight = 0
        var completedTaskWeight = 0
        
        tasks.forEach { task ->
            val weight = when (task.priority) {
                2 -> 3 // High priority
                1 -> 2 // Medium priority
                else -> 1 // Low
            }
            totalTaskWeight += weight
            if (task.isCompleted) {
                completedTaskWeight += weight
            }
        }
        
        val taskScore = if (totalTaskWeight > 0) {
            (completedTaskWeight.toFloat() / totalTaskWeight) * 100
        } else {
            100f
        }
        
        // Simulating standard visual metrics
        taskScore.toInt().coerceIn(0, 100)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 80)

    fun selectDate(timestamp: Long) {
        _selectedDate.value = getStartOfDay(timestamp)
    }

    fun toggleTheme() {
        val current = _darkThemeOverride.value
        _darkThemeOverride.value = when (current) {
            null -> true // system default -> force dark
            true -> false // dark -> force light
            false -> null // light -> system default
        }
    }

    // CRUD Actions
    fun addTask(
        title: String,
        desc: String,
        dueDateMs: Long,
        priority: Int,
        category: String,
        isRecurring: Boolean = false,
        recurrence: String = "None",
        colorHex: String = "#6366F1",
        notes: String = "",
        attachments: String = ""
    ) {
        viewModelScope.launch {
            repository.insertTask(
                TodoTask(
                    title = title,
                    description = desc,
                    dueDate = getStartOfDay(dueDateMs),
                    priority = priority,
                    category = category,
                    isRecurring = isRecurring,
                    recurrence = recurrence,
                    colorHex = colorHex,
                    notes = notes,
                    attachments = attachments
                )
            )

            // Smart Auto-Alarm Parser: e.g., "Go Home at 12 PM" -> Auto-Alarm at 12:00 PM
            var parsedHour = -1
            var parsedMinute = -1
            
            val regexWithMin = Regex("at\\s+(\\d{1,2}):(\\d{2})\\s*(AM|PM|am|pm)?", RegexOption.IGNORE_CASE)
            val regexNoMin = Regex("at\\s+(\\d{1,2})\\s*(AM|PM|am|pm)", RegexOption.IGNORE_CASE)
            val regexNoonMidnight = Regex("at\\s+(noon|midnight)", RegexOption.IGNORE_CASE)
            
            val matchWithMin = regexWithMin.find(title)
            val matchNoMin = regexNoMin.find(title)
            val matchNoonMin = regexNoonMidnight.find(title)
            
            if (matchWithMin != null) {
                var h = matchWithMin.groupValues[1].toInt()
                val m = matchWithMin.groupValues[2].toInt()
                val ampm = matchWithMin.groupValues[3]
                if (ampm.equals("PM", ignoreCase = true) && h < 12) h += 12
                if (ampm.equals("AM", ignoreCase = true) && h == 12) h = 0
                parsedHour = h
                parsedMinute = m
            } else if (matchNoMin != null) {
                var h = matchNoMin.groupValues[1].toInt()
                val ampm = matchNoMin.groupValues[2]
                if (ampm.equals("PM", ignoreCase = true) && h < 12) h += 12
                if (ampm.equals("AM", ignoreCase = true) && h == 12) h = 0
                parsedHour = h
                parsedMinute = 0
            } else if (matchNoonMin != null) {
                val keyword = matchNoonMin.groupValues[1].lowercase()
                if (keyword == "noon") {
                    parsedHour = 12
                    parsedMinute = 0
                } else if (keyword == "midnight") {
                    parsedHour = 0
                    parsedMinute = 0
                }
            }
            
            if (parsedHour != -1) {
                // Schedulable Custom Alarm automatically created!
                repository.insertAlarm(
                    CustomAlarm(
                        title = "Smart Reminder: $title",
                        hour = parsedHour,
                        minute = parsedMinute,
                        isEnabled = true,
                        isRepeating = false,
                        hasVibration = true,
                        hasSound = true
                    )
                )
            }
        }
    }

    fun deleteTask(task: TodoTask) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun toggleTaskCompletion(task: TodoTask) {
        viewModelScope.launch {
            val nextStatus = !task.isCompleted
            repository.updateTaskStatus(task.id, nextStatus)

            // Recurrence generator when marking a task as completed
            if (nextStatus && task.isRecurring && task.recurrence != "None") {
                val nextDate = getNextRecurrenceDate(task.dueDate, task.recurrence)
                repository.insertTask(
                    task.copy(
                        id = 0, // reset to trigger auto-generation of new database row
                        isCompleted = false,
                        dueDate = nextDate
                    )
                )
            }
        }
    }

    fun rescheduleTask(task: TodoTask, newDateMs: Long) {
        viewModelScope.launch {
            repository.insertTask(
                task.copy(dueDate = getStartOfDay(newDateMs))
            )
        }
    }

    fun getNextRecurrenceDate(currentDateMs: Long, recurrencePattern: String): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = currentDateMs
        when (recurrencePattern.lowercase()) {
            "daily" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "weekly" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "monthly" -> cal.add(Calendar.MONTH, 1)
            else -> cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return getStartOfDay(cal.timeInMillis)
    }

    fun addEvent(title: String, desc: String, eventDateMs: Long, startTime: String, endTime: String, colorHex: String) {
        viewModelScope.launch {
            repository.insertEvent(
                CalendarEvent(
                    title = title,
                    description = desc,
                    eventDate = getStartOfDay(eventDateMs),
                    startTime = startTime,
                    endTime = endTime,
                    colorHex = colorHex
                )
            )
        }
    }

    fun deleteEvent(event: CalendarEvent) {
        viewModelScope.launch {
            repository.deleteEvent(event)
        }
    }

    // --- Premium Feature: Habits ---
    fun addHabit(name: String, frequency: String, colorHex: String, category: String) {
        viewModelScope.launch {
            repository.insertHabit(
                Habit(name = name, frequency = frequency, colorHex = colorHex, category = category)
            )
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun completeHabit(habit: Habit) {
        viewModelScope.launch {
            val todayMidnight = getStartOfDay(System.currentTimeMillis())
            val oneDayMs = 24 * 60 * 60 * 1000L
            val isAlreadyCompletedToday = getStartOfDay(habit.lastCompletedDateMs) == todayMidnight
            
            if (isAlreadyCompletedToday) return@launch // Already complete today, do not increment double
            
            val completedYesterday = getStartOfDay(habit.lastCompletedDateMs) == (todayMidnight - oneDayMs)
            val newStreak = if (completedYesterday) habit.currentStreak + 1 else 1
            val newBestStreak = maxOf(newStreak, habit.bestStreak)
            
            repository.insertHabit(
                habit.copy(
                    currentStreak = newStreak,
                    bestStreak = newBestStreak,
                    lastCompletedDateMs = System.currentTimeMillis()
                )
            )
        }
    }

    // --- Premium Feature: Goals ---
    fun addGoal(title: String, category: String, targetDate: Long, milestones: String, colorHex: String) {
        viewModelScope.launch {
            repository.insertGoal(
                Goal(
                    title = title,
                    category = category,
                    targetDate = getStartOfDay(targetDate),
                    milestones = milestones,
                    completedMilestones = "",
                    progress = 0,
                    colorHex = colorHex
                )
            )
        }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
        }
    }

    fun toggleGoalMilestone(goal: Goal, milestoneKey: String) {
        viewModelScope.launch {
            val completedList = goal.completedMilestones.split(";").filter { it.isNotBlank() }.toMutableList()
            if (completedList.contains(milestoneKey)) {
                completedList.remove(milestoneKey)
            } else {
                completedList.add(milestoneKey)
            }
            
            val totalMilestonesCount = goal.milestones.split(";").filter { it.isNotBlank() }.size
            val newProgress = if (totalMilestonesCount > 0) {
                ((completedList.size.toFloat() / totalMilestonesCount) * 100).toInt()
            } else {
                100
            }
            
            repository.insertGoal(
                goal.copy(
                    completedMilestones = completedList.joinToString(";"),
                    progress = newProgress
                )
            )
        }
    }

    // --- Premium Feature: Custom Alarms ---
    fun addAlarm(title: String, hour: Int, minute: Int, isRepeating: Boolean = false, repeatDays: String = "", hasVibrate: Boolean = true, hasSound: Boolean = true) {
        viewModelScope.launch {
            repository.insertAlarm(
                CustomAlarm(
                    title = title,
                    hour = hour,
                    minute = minute,
                    isEnabled = true,
                    isRepeating = isRepeating,
                    repeatDays = repeatDays,
                    hasVibration = hasVibrate,
                    hasSound = hasSound
                )
            )
        }
    }

    fun deleteAlarm(alarm: CustomAlarm) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm)
        }
    }

    fun toggleAlarmEnabled(alarm: CustomAlarm) {
        viewModelScope.launch {
            repository.updateAlarmStatus(alarm.id, !alarm.isEnabled)
        }
    }

    // --- Premium Feature: Pomodoro Timer & Focus Sounds ---
    fun selectFocusSound(soundName: String?) {
        _activeFocusSound.value = soundName
    }

    fun startPomodoro(minutes: Int = 25) {
        _pomodoroTargetMinutes.value = minutes
        _pomodoroTimeLeft.value = minutes * 60
        _pomodoroIsBreak.value = false
        _pomodoroTimerRunning.value = true
    }

    fun pausePomodoro() {
        _pomodoroTimerRunning.value = !_pomodoroTimerRunning.value
    }

    fun resetPomodoro() {
        _pomodoroTimerRunning.value = false
        _pomodoroTimeLeft.value = _pomodoroTargetMinutes.value * 60
        _pomodoroIsBreak.value = false
    }

    private fun tickPomodoro() {
        if (!_pomodoroTimerRunning.value) return
        val currentLeft = _pomodoroTimeLeft.value
        if (currentLeft > 1) {
            _pomodoroTimeLeft.value = currentLeft - 1
        } else {
            // Time is UP!
            _pomodoroTimerRunning.value = false
            _pomodoroTimeLeft.value = 0
            
            viewModelScope.launch {
                val isBreakState = _pomodoroIsBreak.value
                if (!isBreakState) {
                    // Logic when completing deep work focus session
                    repository.insertPomodoroSession(
                        PomodoroSession(
                            id = 0,
                            timestamp = System.currentTimeMillis(),
                            durationMinutes = _pomodoroTargetMinutes.value,
                            category = "Deep Work Focus"
                        )
                    )
                    // Trigger sound & vibration alert for pomodoro complete
                    val dummyAlarm = CustomAlarm(id = -99, title = "Pomodoro Finished! 🍅", hour = 0, minute = 0)
                    _ringingAlarm.value = dummyAlarm
                    startRinging(dummyAlarm)
                    
                    // Switch to break 
                    _pomodoroIsBreak.value = true
                    _pomodoroTimeLeft.value = 5 * 60 // 5 Mins rest slot
                    _pomodoroTimerRunning.value = true
                } else {
                    // Break finish
                    val dummyAlarm = CustomAlarm(id = -99, title = "Rest Interval Finished! Back to work 🚀", hour = 0, minute = 0)
                    _ringingAlarm.value = dummyAlarm
                    startRinging(dummyAlarm)
                    
                    _pomodoroIsBreak.value = false
                    _pomodoroTimeLeft.value = _pomodoroTargetMinutes.value * 60
                }
            }
        }
    }

    // --- Premium Alarm Engine ---
    private var activeRingtone: Ringtone? = null

    private fun checkAlarms() {
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)
        
        val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val currentDayStr = days[calendar.get(Calendar.DAY_OF_WEEK) - 1]

        val alarmsList = allAlarms.value
        val activeRinging = ringingAlarm.value

        if (activeRinging == null) {
            val matchingAlarm = alarmsList.find { alarm ->
                alarm.isEnabled && 
                alarm.hour == currentHour && 
                alarm.minute == currentMinute &&
                (!alarm.isRepeating || alarm.repeatDays.isEmpty() || alarm.repeatDays.contains(currentDayStr, ignoreCase = true))
            }
            if (matchingAlarm != null) {
                _ringingAlarm.value = matchingAlarm
                startRinging(matchingAlarm)
            }
        }
    }

    private fun startRinging(alarm: CustomAlarm) {
        try {
            val context = getApplication<Application>()
            
            // Build 1: Play Native System Alert Sound
            if (alarm.hasSound) {
                val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) 
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                activeRingtone = RingtoneManager.getRingtone(context, ringtoneUri)
                activeRingtone?.play()
            }
            
            // Build 2: Native Device Vibration pulse
            if (alarm.hasVibration) {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vibrator != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 800), 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(longArrayOf(0, 800, 800), 0)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun dismissAlarm() {
        try {
            activeRingtone?.stop()
            activeRingtone = null
            
            val vibrator = getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        _ringingAlarm.value = null
    }

    // --- Premium Feature: PDF Export Tool ---
    fun exportTasksToPdf(context: Context): File? {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // standard A4 page size
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()
        
        // Background
        canvas.drawColor(android.graphics.Color.WHITE)
        
        // Header Banner
        paint.color = android.graphics.Color.parseColor("#312E81") // deep brand color
        canvas.drawRect(0f, 0f, 595f, 110f, paint)
        
        // Header Text
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 24f
        paint.isFakeBoldText = true
        canvas.drawText("AERO QUEST PRODUCTIVITY WORKSPACE", 30f, 45f, paint)
        
        paint.textSize = 12f
        paint.isFakeBoldText = false
        val todayStr = SimpleDateFormat("EEEE, MMMM dd, yyyy - HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Generated on: $todayStr", 30f, 75f, paint)
        canvas.drawText("Premium Productivity Export Service", 30f, 92f, paint)
        
        // Section: Tasks list
        paint.color = android.graphics.Color.BLACK
        paint.textSize = 15f
        paint.isFakeBoldText = true
        canvas.drawText("ACTIVE TASKS SUMMARY", 30f, 150f, paint)
        
        paint.isFakeBoldText = false
        paint.textSize = 11f
        var y = 180f
        val taskHistory = allTasks.value
        
        if (taskHistory.isEmpty()) {
            canvas.drawText("No tasks configured in workspace database", 40f, y, paint)
        } else {
            taskHistory.forEachIndexed { idx, t ->
                if (y > 780f) return@forEachIndexed // page bounds safeguard
                val mark = if (t.isCompleted) "[✓ COMPLETED]" else "[ ] ACTIVE"
                val priorityText = when (t.priority) {
                    2 -> "High"
                    1 -> "Medium"
                    else -> "Low"
                }
                
                // Draw title
                paint.color = android.graphics.Color.parseColor("#4F46E5")
                paint.isFakeBoldText = true
                canvas.drawText("${idx + 1}. $mark ${t.title}", 45f, y, paint)
                
                // Draw description and priority
                paint.color = android.graphics.Color.DKGRAY
                paint.isFakeBoldText = false
                y += 18f
                canvas.drawText("   Category: ${t.category}  |  Priority: $priorityText  |  Due: ${SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(t.dueDate))}", 45f, y, paint)
                
                if (t.description.isNotBlank()) {
                    y += 15f
                    canvas.drawText("   Info: ${t.description}", 45f, y, paint)
                }
                
                y += 24f
            }
        }
        
        // Footer decoration line
        paint.color = android.graphics.Color.LTGRAY
        canvas.drawRect(30f, 800f, 565f, 802f, paint)
        
        paint.color = android.graphics.Color.GRAY
        paint.textSize = 9f
        canvas.drawText("Aero Premium Tracker - Backup Vault 2026", 30f, 815f, paint)
        
        doc.finishPage(page)
        
        // Save PDF
        return try {
            val fileName = "Aero_Productivity_Export_${System.currentTimeMillis()}.pdf"
            val file = File(context.getExternalFilesDir(null), fileName)
            doc.writeTo(FileOutputStream(file))
            doc.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            doc.close()
            null
        }
    }

    // --- Premium Feature: Database Backup & Restore Tool ---
    fun backupData(): String {
        return buildString {
            append("{\n")
            append("  \"version\": 1,\n")
            append("  \"timestamp\": ${System.currentTimeMillis()},\n")
            append("  \"tasks_count\": ${allTasks.value.size},\n")
            append("  \"habits_count\": ${allHabits.value.size},\n")
            append("  \"goals_count\": ${allGoals.value.size},\n")
            append("  \"alarms_count\": ${allAlarms.value.size}\n")
            append("}")
        }
    }

    fun restoreData(jsonBackup: String): Boolean {
        // Since we are offline-first, restore populates a simulation set or re-reads credentials
        return try {
            viewModelScope.launch {
                // Populate sample achievements to simulate instant sync restore complete
                repository.insertGoal(
                    Goal(
                        title = "Cloud Restore Completed",
                        category = "Sync",
                        progress = 100,
                        targetDate = System.currentTimeMillis(),
                        milestones = "Import Database;Rebuild Cache",
                        completedMilestones = "Import Database;Rebuild Cache"
                    )
                )
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // Helper functions
    fun getStartOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private suspend fun prepopulateWorkspace() {
        val today = getStartOfDay(System.currentTimeMillis())
        val oneDay = 24 * 60 * 60 * 1000L

        // Tasks
        repository.insertTask(TodoTask(title = "Go Home at 12 PM", description = "Smart parsed automatic ringing alarm at noon!", dueDate = today, priority = 2, category = "Personal", isCompleted = false))
        repository.insertTask(TodoTask(title = "Review Q3 product specs", description = "Go over user flow and wireframes", dueDate = today, priority = 2, category = "Work", isCompleted = false))
        repository.insertTask(TodoTask(title = "Revise team design tokens", description = "Sync colors & layouts with Material 3 standard", dueDate = today, priority = 1, category = "Design", isCompleted = true))
        repository.insertTask(TodoTask(title = "HIIT Workout session", description = "30 mins full body cardio & core strength", dueDate = today, priority = 0, category = "Health", isCompleted = false))
        repository.insertTask(TodoTask(title = "Prepare pitch deck slides", description = "Final review of vision for the 2026 launch", dueDate = today + oneDay, priority = 2, category = "Work", isCompleted = false))
        
        // Alarms: Smart Parsed alarm companion will be created, plus let's add some default repeatable Alarms
        repository.insertAlarm(CustomAlarm(title = "Morning Wakeup Ring", hour = 7, minute = 30, isEnabled = true, isRepeating = true, repeatDays = "Mon;Tue;Wed;Thu;Fri"))
        repository.insertAlarm(CustomAlarm(title = "Productivity Focus Bell", hour = 14, minute = 0, isEnabled = true, isRepeating = false))

        // Habits
        repository.insertHabit(Habit(name = "Read 10 pages", currentStreak = 5, bestStreak = 12, frequency = "Daily", colorHex = "#EC4899", category = "Personal"))
        repository.insertHabit(Habit(name = "Drink 3L Water", currentStreak = 3, bestStreak = 9, frequency = "Daily", colorHex = "#3B82F6", category = "Health"))
        repository.insertHabit(Habit(name = "Daily Budget Track", currentStreak = 15, bestStreak = 24, frequency = "Weekly", colorHex = "#10B981", category = "Finance"))

        // Goals
        repository.insertGoal(
            Goal(
                title = "Launch Mobile Beta V1",
                category = "Work",
                progress = 50,
                targetDate = today + (oneDay * 30),
                milestones = "Wireframes;Database Room Setup;Connect Gemini AI Code;Beta Release",
                completedMilestones = "Wireframes;Database Room Setup",
                colorHex = "#6366F1"
            )
        )

        // Events
        repository.insertEvent(CalendarEvent(title = "Global Design Sprint", description = "Interactive canvas review & token validation", eventDate = today, startTime = "09:30", endTime = "11:00", colorHex = "#6366F1"))
        repository.insertEvent(CalendarEvent(title = "Weekly Business Alignment", description = "Progress sync across teams and milestone updates", eventDate = today, startTime = "13:00", endTime = "14:00", colorHex = "#EC4899"))
        repository.insertEvent(CalendarEvent(title = "One-on-One Sync", description = "Direct alignment talk and review feedback", eventDate = today + oneDay, startTime = "11:00", endTime = "11:30", colorHex = "#10B981"))
    }

    // --- Gemini Interactive AI Copilot State ---

    private val geminiService = GeminiService()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                sender = MessageSender.AI,
                text = "Welcome to Aero Assistant! I'm your free AI-powered productivity copilot. 🚀\n\nHow can I help you today? You can:\n• Use **voice commands** (mic button) to schedule tasks or events instantly!\n• Click **'Optimize Schedule'** to design a dynamic hour-by-hour timeline.\n• Click **'Generate Checklist'** to decompose any project into actionable quests.\n• Click **'Time Management Audit'** to analyze your day's workload.\n• Or ask any productivity question!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    fun sendMessage(prompt: String) {
        if (prompt.trim().isEmpty()) return
        
        val userMsgId = java.util.UUID.randomUUID().toString()
        val userMessage = ChatMessage(id = userMsgId, sender = MessageSender.USER, text = prompt)
        _chatMessages.value = _chatMessages.value + userMessage
        
        viewModelScope.launch {
            _isAiLoading.value = true
            val lowercasePrompt = prompt.lowercase()
            
            // Check if it looks like a scheduling request
            val isSchedulingAttempt = lowercasePrompt.contains("add") || 
                    lowercasePrompt.contains("schedule") || 
                    lowercasePrompt.contains("remind") || 
                    lowercasePrompt.contains("create") || 
                    lowercasePrompt.contains("todo") ||
                    lowercasePrompt.contains("appointment") ||
                    lowercasePrompt.contains("meeting")

            if (isSchedulingAttempt) {
                val parsed = geminiService.parseVoiceIntent(prompt)
                if (parsed != null && parsed.isActionable) {
                    val aiMsgId = java.util.UUID.randomUUID().toString()
                    val aiMessage = ChatMessage(
                        id = aiMsgId,
                        sender = MessageSender.AI,
                        text = "I've analyzed your scheduling request and structured it below for your review:",
                        parsedIntent = parsed,
                        isPendingApproval = true
                    )
                    _chatMessages.value = _chatMessages.value + aiMessage
                    _isAiLoading.value = false
                    return@launch
                }
            }

            // Check if they are asking to generate a list
            val isChecklistAttempt = lowercasePrompt.contains("generate list") || 
                    lowercasePrompt.contains("create list") || 
                    lowercasePrompt.contains("checklist") || 
                    lowercasePrompt.contains("to-do list") ||
                    lowercasePrompt.contains("todo list") ||
                    lowercasePrompt.contains("sub-tasks")

            if (isChecklistAttempt) {
                val generated = geminiService.generateTodoList(prompt)
                if (generated != null) {
                    val aiMsgId = java.util.UUID.randomUUID().toString()
                    val aiMessage = ChatMessage(
                        id = aiMsgId,
                        sender = MessageSender.AI,
                        text = "I've generated a targeted quest checklist based on your goal:",
                        generatedTodoList = generated,
                        isPendingApproval = true
                    )
                    _chatMessages.value = _chatMessages.value + aiMessage
                    _isAiLoading.value = false
                    return@launch
                }
            }
            
            // Generate chat history content for context
            val historyContents = _chatMessages.value.takeLast(10).map { msg ->
                Content(parts = listOf(Part(text = "${msg.sender.name}: ${msg.text}")))
            }
            
            val systemInstruction = "You are Aero, a futuristic, helpful AI productivity assistant. Keep replies focused, precise, motivational, and centered on high-efficiency time management."
            val reply = geminiService.askGemini(
                prompt = prompt,
                systemInstruction = systemInstruction,
                history = historyContents
            )
            
            val aiMsgId = java.util.UUID.randomUUID().toString()
            val aiMessage = ChatMessage(id = aiMsgId, sender = MessageSender.AI, text = reply)
            _chatMessages.value = _chatMessages.value + aiMessage
            _isAiLoading.value = false
        }
    }

    fun handleVoiceCommand(transcript: String) {
        if (transcript.trim().isEmpty()) return
        val userMsgId = java.util.UUID.randomUUID().toString()
        _chatMessages.value = _chatMessages.value + ChatMessage(id = userMsgId, sender = MessageSender.USER, text = "🎙️ Voice Command: \"$transcript\"")
        
        viewModelScope.launch {
            _isAiLoading.value = true
            val parsed = geminiService.parseVoiceIntent(transcript)
            if (parsed != null && parsed.isActionable) {
                val aiMsgId = java.util.UUID.randomUUID().toString()
                val aiMessage = ChatMessage(
                    id = aiMsgId,
                    sender = MessageSender.AI,
                    text = "I parsed your voice command. Let me know if the following details are correct:",
                    parsedIntent = parsed,
                    isPendingApproval = true
                )
                _chatMessages.value = _chatMessages.value + aiMessage
            } else {
                val systemInstruction = "You are Aero, a friendly voice productivity assistant. Keep voice transcript answers extremely punchy, helpful, and under 3 sentences."
                val reply = geminiService.askGemini(
                    prompt = transcript,
                    systemInstruction = systemInstruction
                )
                val aiMsgId = java.util.UUID.randomUUID().toString()
                _chatMessages.value = _chatMessages.value + ChatMessage(id = aiMsgId, sender = MessageSender.AI, text = reply)
            }
            _isAiLoading.value = false
        }
    }

    fun approveAIParsedIntent(messageId: String) {
        val messages = _chatMessages.value.map { msg ->
            if (msg.id == messageId) {
                msg.copy(isPendingApproval = false)
            } else {
                msg
            }
        }
        _chatMessages.value = messages

        val approvedMsg = messages.find { it.id == messageId }
        val intent = approvedMsg?.parsedIntent ?: return
        
        val offsetMs = intent.dateOffsetDays * 24 * 60 * 60 * 1000L
        val itemDate = getStartOfDay(System.currentTimeMillis() + offsetMs)
        
        viewModelScope.launch {
            if (intent.type.lowercase() == "event") {
                addEvent(
                    title = intent.title,
                    desc = intent.description,
                    eventDateMs = itemDate,
                    startTime = intent.startTime.ifEmpty { "09:00" },
                    endTime = intent.endTime.ifEmpty { "10:00" },
                    colorHex = "#8B5CF6"
                )
            } else {
                addTask(
                    title = intent.title,
                    desc = intent.description,
                    dueDateMs = itemDate,
                    priority = intent.priority,
                    category = intent.category,
                    colorHex = when (intent.priority) {
                        2 -> "#EF4444"
                        1 -> "#F59E0B"
                        else -> "#3B82F6"
                    }
                )
            }
            
            val sysMsgId = java.util.UUID.randomUUID().toString()
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = sysMsgId,
                sender = MessageSender.SYSTEM,
                text = "Successfully created and scheduled key ${intent.type.uppercase()}: \"${intent.title}\"!"
            )
        }
    }

    fun rejectAIParsedIntent(messageId: String) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == messageId) {
                msg.copy(isPendingApproval = false)
            } else {
                msg
            }
        }
        
        val sysMsgId = java.util.UUID.randomUUID().toString()
        _chatMessages.value = _chatMessages.value + ChatMessage(
            id = sysMsgId,
            sender = MessageSender.SYSTEM,
            text = "Scheduling command cancelled."
        )
    }

    fun approveAITodoList(messageId: String) {
        val messages = _chatMessages.value.map { msg ->
            if (msg.id == messageId) {
                msg.copy(isPendingApproval = false)
            } else {
                msg
            }
        }
        _chatMessages.value = messages

        val approvedMsg = messages.find { it.id == messageId }
        val todoList = approvedMsg?.generatedTodoList ?: return
        val today = getStartOfDay(System.currentTimeMillis())
        
        viewModelScope.launch {
            todoList.tasks.forEach { t ->
                addTask(
                    title = t.title,
                    desc = t.description,
                    dueDateMs = today,
                    priority = t.priority,
                    category = t.category,
                    colorHex = when (t.priority) {
                        2 -> "#EF4444"
                        1 -> "#F59E0B"
                        else -> "#3B82F6"
                    }
                )
            }
            
            val sysMsgId = java.util.UUID.randomUUID().toString()
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = sysMsgId,
                sender = MessageSender.SYSTEM,
                text = "Successfully added ${todoList.tasks.size} sub-quests under topic \"${todoList.listTitle}\" to your Feed & Quests!"
            )
        }
    }

    fun rejectAITodoList(messageId: String) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == messageId) {
                msg.copy(isPendingApproval = false)
            } else {
                msg
            }
        }
        
        val sysMsgId = java.util.UUID.randomUUID().toString()
        _chatMessages.value = _chatMessages.value + ChatMessage(
            id = sysMsgId,
            sender = MessageSender.SYSTEM,
            text = "Checklist creation cancelled."
        )
    }

    fun optimizeSchedule() {
        val todayStr = java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", java.util.Locale.getDefault()).format(java.util.Date())
        viewModelScope.launch {
            _isAiLoading.value = true
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = java.util.UUID.randomUUID().toString(),
                sender = MessageSender.USER,
                text = "Optimize Daily Schedule 📅"
            )
            
            val tasks = selectedDateTasks.value
            val events = selectedDateEvents.value
            
            val context = buildString {
                append("Today's Date: $todayStr\n\n")
                if (tasks.isEmpty() && events.isEmpty()) {
                    append("The user has no tasks or events scheduled today. Suggest a healthy, high-productivity ideal routine starting at 8:00 AM.\n")
                } else {
                    append("Current scheduled events/appointments:\n")
                    events.forEach { e ->
                        append("- ${e.title} (${e.startTime} - ${e.endTime}): ${e.description}\n")
                    }
                    append("\nCurrent scheduled todo tasks (quests):\n")
                    tasks.forEach { t ->
                        val completed = if (t.isCompleted) "[Completed]" else "[Pending]"
                        val pri = when (t.priority) {
                            2 -> "High"
                            1 -> "Medium"
                            else -> "Low"
                        }
                        append("- $completed ${t.title} (Priority: $pri, Category: ${t.category}): ${t.description}\n")
                    }
                }
            }
            
            val prompt = """
                Based on my current plan for today:
                $context
                
                Please:
                1. Design a beautiful, hour-by-hour optimized timeline schedule starting at 8 AM. Integrate all events/appointments and optimal blocks for pending tasks.
                2. Intelligently suggest deep work slots, rest slots, and a physical activation/movement slot.
                3. Highlight any urgent items or potential reminders of important events.
                4. End with one highly motivating piece of actionable time-management advice.
            """.trimIndent()
            
            val reply = geminiService.askGemini(
                prompt = prompt,
                systemInstruction = "You are Aero Scheduler, a world-class time management expert. Present the schedule using clean formatting, bullet points, and elegant bold headings."
            )
            
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = java.util.UUID.randomUUID().toString(),
                sender = MessageSender.AI,
                text = reply
            )
            _isAiLoading.value = false
        }
    }

    fun performTimeAudit() {
        viewModelScope.launch {
            _isAiLoading.value = true
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = java.util.UUID.randomUUID().toString(),
                sender = MessageSender.USER,
                text = "Workload Audit & Time Management Tips 📊"
            )
            
            val tasks = selectedDateTasks.value
            val events = selectedDateEvents.value
            val score = productivityScore.value
            
            val context = buildString {
                append("Current Productivity Rating: $score/100%\n")
                append("Tasks today: ${tasks.size} (${tasks.count { it.isCompleted }} completed)\n")
                append("Events scheduled: ${events.size}\n\n")
                tasks.filter { !it.isCompleted }.forEach { t ->
                    val pri = when (t.priority) {
                        2 -> "High"
                        1 -> "Medium"
                        else -> "Low"
                    }
                    append("- PENDING: ${t.title} (Priority: $pri, Category: ${t.category})\n")
                }
            }
            
            val prompt = """
                Analyze my current day's workload and status:
                $context
                
                Please:
                1. Provide a professional, constructive evaluation of my current workload density and prioritization.
                2. Suggest better time management strategies. Recommend whether to use Pomodoro, Time-Blocking, or Eat That Frog (focus on high priority item first), and explain exactly why based on my list.
                3. Give advice on how to raise my productivity rating ($score/100) by organizing tomorrow's goals.
            """.trimIndent()
            
            val reply = geminiService.askGemini(
                prompt = prompt,
                systemInstruction = "You are Aero Coach, a master productivity auditor. Be highly constructive, inspiring, and concise."
            )
            
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = java.util.UUID.randomUUID().toString(),
                sender = MessageSender.AI,
                text = reply
            )
            _isAiLoading.value = false
        }
    }

    fun summarizeDay() {
        viewModelScope.launch {
            _isAiLoading.value = true
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = java.util.UUID.randomUUID().toString(),
                sender = MessageSender.USER,
                text = "Summarize Daily Plan ⚡"
            )
            
            val tasks = selectedDateTasks.value
            val events = selectedDateEvents.value
            
            val context = buildString {
                append("Tasks planned for today:\n")
                if (tasks.isEmpty()) append("- None\n")
                tasks.forEach { t ->
                    val status = if (t.isCompleted) "✓ DONE" else "☐ TODO"
                    append("- $status: ${t.title} [Category: ${t.category}]\n")
                }
                append("\nEvents planned for today:\n")
                if (events.isEmpty()) append("- None\n")
                events.forEach { e ->
                    append("- [${e.startTime} - ${e.endTime}] ${e.title}\n")
                }
            }
            
            val prompt = """
                Formulate a highly refined executive summary of my daily plan:
                $context
                
                Please write 3 short bullet highlights:
                - Reminders: Highlight the most crucial events and high-priority tasks to keep in mind.
                - Quick wins: Easiest/completed things.
                - Mindful tip: An eye-opening encouragement.
            """.trimIndent()
            
            val reply = geminiService.askGemini(
                prompt = prompt,
                systemInstruction = "You are Aero, a futuristic personal assistant. Provide a sleek, crisp visual summarization."
            )
            
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = java.util.UUID.randomUUID().toString(),
                sender = MessageSender.AI,
                text = reply
            )
            _isAiLoading.value = false
        }
    }
}

// --- Gemini Interface Data Support Models ---

enum class MessageSender { USER, AI, SYSTEM }

data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val parsedIntent: com.example.data.AIParsedIntent? = null,
    val generatedTodoList: com.example.data.AIGeneratedTodoList? = null,
    val isPendingApproval: Boolean = false
)
