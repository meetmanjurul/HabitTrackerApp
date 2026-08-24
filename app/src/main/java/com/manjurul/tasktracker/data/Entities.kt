package com.manjurul.tasktracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoBase64: String = "",
    val websiteLink: String = "",
    val linkedinLink: String = "",
    val twitterLink: String = "",
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String,
    val timeStart: String,
    val timeEnd: String,
    val isActive: Boolean = true,
    val createdDate: String
)

@Entity(tableName = "day_logs")
data class DayLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val monthYear: String,
    val year: String,
    val taskCompletions: String,
    val progressPercent: Int,
    val rating: String,
    val notes: String,
    val dayOfWeek: String,
    val isEdited: Boolean = false,
    val editedDate: Long = System.currentTimeMillis(),
    val timestamp: Long = System.currentTimeMillis()
)

data class AnalyticsData(
    val totalDays: Int = 0,
    val avgProgress: Double = 0.0,
    val wasted: Int = 0, val poor: Int = 0, val lazy: Int = 0, val balanced: Int = 0, val productive: Int = 0, val disciplined: Int = 0,
    val bestDay: Int = 0, val worstDay: Int = 0
)

data class UITask(
    val id: String,
    val name: String,
    val emoji: String,
    val time: String,
    var isCompleted: Boolean = false
)
