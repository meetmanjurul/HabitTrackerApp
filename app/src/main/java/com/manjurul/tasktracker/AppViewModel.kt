package com.manjurul.tasktracker

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manjurul.tasktracker.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AppViewModel(context: Context) : ViewModel() {
    private val database = AppDatabase.getDatabase(context)
    private val profileDao = database.profileDao()
    private val taskDao = database.taskDao()
    private val dayLogDao = database.dayLogDao()

    private val _currentYear = MutableStateFlow(LocalDate.now().year.toString())
    val currentYear: StateFlow<String> = _currentYear

    private val _currentMonth = MutableStateFlow(LocalDate.now().monthValue.toString().padStart(2, '0'))
    val currentMonth: StateFlow<String> = _currentMonth

    private val _allYears = MutableStateFlow<List<String>>(emptyList())
    val allYears: StateFlow<List<String>> = _allYears

    private val _allTasks = MutableStateFlow<List<UITask>>(emptyList())
    val allTasks: StateFlow<List<UITask>> = _allTasks

    private val _todayTasks = MutableStateFlow<List<UITask>>(emptyList())
    val todayTasks: StateFlow<List<UITask>> = _todayTasks

    private val _monthLogs = MutableStateFlow<List<DayLogEntity>>(emptyList())
    val monthLogs: StateFlow<List<DayLogEntity>> = _monthLogs

    private val _analytics = MutableStateFlow(AnalyticsData())
    val analytics: StateFlow<AnalyticsData> = _analytics

    private val _profile = MutableStateFlow<ProfileEntity?>(null)
    val profile: StateFlow<ProfileEntity?> = _profile

    private val _syncStatus = MutableStateFlow("Not synced")
    val syncStatus: StateFlow<String> = _syncStatus

    init {
        initDefaultTasks()
        loadAllYears()
        loadAllTasks()
        loadProfile()
        loadTodayData()
        loadMonthData()
    }

    private fun initDefaultTasks() {
        viewModelScope.launch {
            val tasks = listOf(
                TaskEntity("1", "5 Times Prayer", "🕌", "6:00", "6:30", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("2", "Learn Quran", "📚", "6:30", "7:30", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("3", "Certification", "🎓", "7:45", "8:05", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("4", "Learn English", "🌐", "6:50", "7:20", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("5", "Read Book", "📖", "7:30", "9:30", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("6", "Typing", "⌨️", "9:40", "10:00", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("7", "Workout", "💪", "", "", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE)),
                TaskEntity("8", "No Phone", "📵", "", "", true, LocalDate.now().format(DateTimeFormatter.ISO_DATE))
            )
            tasks.forEach { taskDao.insertTask(it) }
        }
    }

    private fun loadAllYears() {
        viewModelScope.launch {
            dayLogDao.getAllYears().collect { years ->
                val allYears = (years.map { it.toInt() }.toMutableList().apply { 
                    add(LocalDate.now().year)
                    sort()
                    reverse()
                }).map { it.toString() }
                _allYears.value = if (allYears.isEmpty()) listOf(LocalDate.now().year.toString()) else allYears
            }
        }
    }

    private fun loadAllTasks() {
        viewModelScope.launch {
            taskDao.getAllTasks().collect { tasks ->
                _allTasks.value = tasks.map { UITask(it.id, it.name, it.emoji, "${it.timeStart}-${it.timeEnd}".trim('-')) }
                loadTodayData()
            }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            profileDao.getProfile().collect { profile ->
                _profile.value = profile ?: ProfileEntity()
            }
        }
    }

    private fun loadTodayData() {
        viewModelScope.launch {
            val today = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
            val log = dayLogDao.getLogByDate(today)
            if (log != null) {
                val completions = JSONObject(log.taskCompletions)
                _todayTasks.value = _allTasks.value.map { task ->
                    task.copy(isCompleted = completions.optBoolean(task.id, false))
                }
            } else {
                _todayTasks.value = _allTasks.value.map { it.copy(isCompleted = false) }
            }
        }
    }

    fun loadMonthData() {
        viewModelScope.launch {
            val monthStr = "${_currentYear.value}-${_currentMonth.value}"
            dayLogDao.getLogsByMonth(monthStr).collect { logs ->
                _monthLogs.value = logs
                updateAnalytics(logs)
            }
        }
    }

    fun changeYear(year: String) {
        _currentYear.value = year
        loadMonthData()
    }

    fun changeMonth(month: String) {
        _currentMonth.value = month.padStart(2, '0')
        loadMonthData()
    }

    fun previousMonth() {
        var year = _currentYear.value.toInt()
        var month = _currentMonth.value.toInt() - 1
        if (month < 1) {
            month = 12
            year--
        }
        _currentYear.value = year.toString()
        _currentMonth.value = month.toString().padStart(2, '0')
        loadMonthData()
    }

    fun nextMonth() {
        var year = _currentYear.value.toInt()
        var month = _currentMonth.value.toInt() + 1
        if (month > 12) {
            month = 1
            year++
        }
        _currentYear.value = year.toString()
        _currentMonth.value = month.toString().padStart(2, '0')
        loadMonthData()
    }

    fun toggleTask(taskId: String) {
        _todayTasks.value = _todayTasks.value.map { if (it.id == taskId) it.copy(isCompleted = !it.isCompleted) else it }
    }

    fun saveToday(notes: String) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val completed = _todayTasks.value.count { it.isCompleted }
            val progress = if (_todayTasks.value.isNotEmpty()) (completed * 100) / _todayTasks.value.size else 0
            val rating = getRating(progress)
            val completions = JSONObject()
            _todayTasks.value.forEach { completions.put(it.id, it.isCompleted) }

            val log = DayLogEntity(
                date = today.format(DateTimeFormatter.ISO_DATE),
                monthYear = today.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                year = today.year.toString(),
                taskCompletions = completions.toString(),
                progressPercent = progress,
                rating = rating,
                notes = notes,
                dayOfWeek = today.format(DateTimeFormatter.ofPattern("EEEE"))
            )
            dayLogDao.insertLog(log)
            loadTodayData()
            loadMonthData()
        }
    }

    fun addTask(name: String, emoji: String, timeStart: String, timeEnd: String) {
        viewModelScope.launch {
            val id = (System.currentTimeMillis() % 10000).toString()
            val task = TaskEntity(id, name, emoji, timeStart, timeEnd, true, LocalDate.now().format(DateTimeFormatter.ISO_DATE))
            taskDao.insertTask(task)
        }
    }

    fun updateTaskDirect(task: TaskEntity) {
        viewModelScope.launch {
            taskDao.updateTask(task)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskDao.deleteTask(taskId)
        }
    }

    fun getCurrentProgress(): Int {
        val completed = _todayTasks.value.count { it.isCompleted }
        return if (_todayTasks.value.isNotEmpty()) (completed * 100) / _todayTasks.value.size else 0
    }

    fun getCurrentRating(): String = getRating(getCurrentProgress())

    private fun updateAnalytics(logs: List<DayLogEntity>) {
        var wasted = 0; var poor = 0; var lazy = 0; var balanced = 0; var productive = 0; var disciplined = 0
        var bestDay = 0; var worstDay = 100; var totalProgress = 0

        logs.forEach { log ->
            when (log.rating) {
                "Wasted" -> wasted++
                "Poor" -> poor++
                "Lazy" -> lazy++
                "Balanced" -> balanced++
                "Productive" -> productive++
                "Disciplined" -> disciplined++
            }
            bestDay = maxOf(bestDay, log.progressPercent)
            worstDay = minOf(worstDay, log.progressPercent)
            totalProgress += log.progressPercent
        }

        val avgProgress = if (logs.isNotEmpty()) totalProgress.toDouble() / logs.size else 0.0
        _analytics.value = AnalyticsData(
            totalDays = logs.size, avgProgress = avgProgress,
            wasted = wasted, poor = poor, lazy = lazy, balanced = balanced, productive = productive, disciplined = disciplined,
            bestDay = bestDay, worstDay = worstDay
        )
    }

    private fun getRating(percent: Int): String = when {
        percent <= 20 -> "Wasted"; percent <= 35 -> "Poor"; percent <= 49 -> "Lazy"
        percent <= 70 -> "Balanced"; percent <= 85 -> "Productive"; else -> "Disciplined"
    }

    fun exportToGoogleSheets() {
        viewModelScope.launch {
            _syncStatus.value = "✓ Export ready (copy to Sheets manually)"
        }
    }

    fun updateProfile(name: String, email: String, phone: String, photoBase64: String, website: String, linkedin: String, twitter: String) {
        viewModelScope.launch {
            val profile = ProfileEntity(name = name, email = email, phone = phone, photoBase64 = photoBase64, websiteLink = website, linkedinLink = linkedin, twitterLink = twitter)
            profileDao.insertProfile(profile)
            loadProfile()
        }
    }

    fun generateCSV(): String {
        val logs = _monthLogs.value
        val csv = StringBuilder("Date,Day,Progress,Rating,Notes\n")
        logs.forEach { log ->
            csv.append("${log.date},${log.dayOfWeek},${log.progressPercent}%,${log.rating},\"${log.notes}\"\n")
        }
        return csv.toString()
    }
}
