package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {
    val allTasks: Flow<List<TodoTask>> = appDao.getAllTasks()
    val allEvents: Flow<List<CalendarEvent>> = appDao.getAllEvents()
    val allHabits: Flow<List<Habit>> = appDao.getAllHabits()
    val allGoals: Flow<List<Goal>> = appDao.getAllGoals()
    val allAlarms: Flow<List<CustomAlarm>> = appDao.getAllAlarms()
    val allPomodoroSessions: Flow<List<PomodoroSession>> = appDao.getAllPomodoroSessions()

    fun getTasksForDate(date: Long): Flow<List<TodoTask>> = appDao.getTasksForDate(date)

    fun getEventsForDate(date: Long): Flow<List<CalendarEvent>> = appDao.getEventsForDate(date)

    suspend fun insertTask(task: TodoTask) {
        appDao.insertTask(task)
    }

    suspend fun deleteTask(task: TodoTask) {
        appDao.deleteTask(task)
    }

    suspend fun updateTaskStatus(taskId: Int, isCompleted: Boolean) {
        appDao.updateTaskStatus(taskId, isCompleted)
    }

    suspend fun insertEvent(event: CalendarEvent) {
        appDao.insertEvent(event)
    }

    suspend fun deleteEvent(event: CalendarEvent) {
        appDao.deleteEvent(event)
    }

    // Habits
    suspend fun insertHabit(habit: Habit) {
        appDao.insertHabit(habit)
    }

    suspend fun deleteHabit(habit: Habit) {
        appDao.deleteHabit(habit)
    }

    // Goals
    suspend fun insertGoal(goal: Goal) {
        appDao.insertGoal(goal)
    }

    suspend fun deleteGoal(goal: Goal) {
        appDao.deleteGoal(goal)
    }

    // Alarms
    suspend fun insertAlarm(alarm: CustomAlarm) {
        appDao.insertAlarm(alarm)
    }

    suspend fun deleteAlarm(alarm: CustomAlarm) {
        appDao.deleteAlarm(alarm)
    }

    suspend fun updateAlarmStatus(alarmId: Int, isEnabled: Boolean) {
        appDao.updateAlarmStatus(alarmId, isEnabled)
    }

    // Pomodoro Sessions
    suspend fun insertPomodoroSession(session: PomodoroSession) {
        appDao.insertPomodoroSession(session)
    }
}

