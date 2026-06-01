package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TodoTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val dueDate: Long, // timestamp for day
    val isCompleted: Boolean = false,
    val priority: Int = 1, // 0 = Low, 1 = Medium, 2 = High
    val category: String = "Personal", // Work, Personal, Health, Finance, etc.
    val isRecurring: Boolean = false,
    val recurrence: String = "None", // None, Daily, Weekly, Monthly
    val colorHex: String = "#6366F1", // Custom label color
    val notes: String = "",
    val attachments: String = "" // Semicolon-separated file links or names
)

@Entity(tableName = "events")
data class CalendarEvent(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val eventDate: Long, // timestamp for day
    val startTime: String, // format "HH:MM"
    val endTime: String, // format "HH:MM"
    val colorHex: String = "#6650a4" // hex styling for custom gradient chips
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val frequency: String = "Daily", // Daily, Weekly
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedDateMs: Long = 0L, // Timestamp of last completion day
    val colorHex: String = "#EC4899",
    val category: String = "Health"
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String = "Personal",
    val progress: Int = 0, // 0 - 100%
    val targetDate: Long,
    val milestones: String = "", // Semicolon-separated list of subchecklists
    val completedMilestones: String = "", // Semicolon-separated list of completed items
    val colorHex: String = "#10B981"
)

@Entity(tableName = "custom_alarms")
data class CustomAlarm(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean = true,
    val isRepeating: Boolean = false,
    val repeatDays: String = "", // "Mon;Tue;Wed" etc.
    val hasVibration: Boolean = true,
    val hasSound: Boolean = true,
    val soundUri: String = "Default",
    val linkedTaskId: Int = -1 // If created automatically via smart reminder parse
)

@Entity(tableName = "pomodoro_sessions")
data class PomodoroSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val durationMinutes: Int,
    val category: String = "Deep Work",
    val scoreGained: Int = 5
)

