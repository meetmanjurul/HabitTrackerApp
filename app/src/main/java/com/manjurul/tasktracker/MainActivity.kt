package com.manjurul.tasktracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manjurul.tasktracker.data.*
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = AppViewModel(this)
        setContent { AppUI(viewModel) }
    }
}

@Composable
fun AppUI(viewModel: AppViewModel) {
    val primaryBlue = Color(0xFF3B82F6)
    val darkBg = Color(0xFF1E1E32)
    val darkBlue = Color(0xFF0F4C98)
    val lightBlue = Color(0xFF90CAF9)
    val brightBlue = Color(0xFF60A5FA)
    val darkestBg = Color(0xFF0A1929)
    val darkBgAlt = Color(0xFF0F2847)
    val successGreen = Color(0xFF10B981)

    val currentYear = viewModel.currentYear.collectAsState().value
    val currentMonth = viewModel.currentMonth.collectAsState().value
    val todayTasks = viewModel.todayTasks.collectAsState().value
    val monthLogs = viewModel.monthLogs.collectAsState().value
    val analytics = viewModel.analytics.collectAsState().value
    val profile = viewModel.profile.collectAsState().value
    val allTasks = viewModel.allTasks.collectAsState().value

    var selectedTab by remember { mutableStateOf(0) }
    var notes by remember { mutableStateOf("") }

    val progress = viewModel.getCurrentProgress()
    val rating = viewModel.getCurrentRating()
    val ratingEmoji = getRatingEmoji(rating)
    val ratingColor = getRatingColor(rating)

    MaterialTheme(colorScheme = darkColorScheme(primary = primaryBlue, surface = darkBg, background = darkestBg)) {
        Surface(modifier = Modifier.fillMaxSize(), color = darkestBg) {
            Column(modifier = Modifier.fillMaxSize().background(darkestBg)) {
                Column(modifier = Modifier.fillMaxWidth().background(darkBlue).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Daily Tracker Pro", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy")), fontSize = 12.sp, color = lightBlue)
                }

                Row(modifier = Modifier.fillMaxWidth().background(darkBgAlt).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.previousMonth() }) { Icon(Icons.Default.ChevronLeft, "Prev", tint = brightBlue) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$currentYear", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${monthName(currentMonth.toInt())}", fontSize = 14.sp, color = brightBlue)
                    }
                    IconButton(onClick = { viewModel.nextMonth() }) { Icon(Icons.Default.ChevronRight, "Next", tint = brightBlue) }
                }

                Row(modifier = Modifier.fillMaxWidth().background(darkBlue).padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    repeat(5) { idx ->
                        val labels = listOf("Today", "Month", "Analytics", "Tasks", "Profile")
                        TabButton(labels[idx], selectedTab == idx, primaryBlue, darkBlue) { selectedTab = idx }
                    }
                }

                when (selectedTab) {
                    0 -> TodayScreen(viewModel, todayTasks, progress, rating, ratingEmoji, ratingColor, notes, { notes = it }, primaryBlue, darkBlue, darkBgAlt, lightBlue, brightBlue, successGreen)
                    1 -> MonthScreen(monthLogs, darkBlue, darkBgAlt, lightBlue, brightBlue)
                    2 -> AnalyticsScreen(analytics, darkBlue, darkBgAlt, primaryBlue, successGreen)
                    3 -> TasksScreen(allTasks, viewModel, darkBlue, darkBgAlt, lightBlue, brightBlue, primaryBlue)
                    4 -> ProfileScreen(profile, viewModel, darkBlue, darkBgAlt, lightBlue, brightBlue, primaryBlue)
                }

                if (selectedTab == 0) {
                    Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.saveToday(notes) }, modifier = Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = successGreen), shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Default.Save, contentDescription = "Save", modifier = Modifier.size(18.dp))
                            Text("Save", fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                        Button(onClick = { viewModel.exportToGoogleSheets() }, modifier = Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34A853)), shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "Sync", modifier = Modifier.size(18.dp))
                            Text("Sheets", fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(label: String, isSelected: Boolean, primaryBlue: Color, darkBlue: Color, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.height(36.dp).widthIn(min = 60.dp), colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) primaryBlue else darkBlue), shape = RoundedCornerShape(6.dp)) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TodayScreen(viewModel: AppViewModel, tasks: List<UITask>, progress: Int, rating: String, emoji: String, color: Color, notes: String, onNotesChange: (String) -> Unit, primaryBlue: Color, darkBlue: Color, darkBgAlt: Color, lightBlue: Color, brightBlue: Color, successGreen: Color) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        item {
            Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).clip(RoundedCornerShape(20.dp)), color = darkBlue) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("$progress%", fontSize = 56.sp, fontWeight = FontWeight.Bold, color = color)
                    Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(emoji, fontSize = 28.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(rating, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
                    }
                }
            }
        }
        items(tasks) { task ->
            Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)), color = darkBgAlt, onClick = { viewModel.toggleTask(task.id) }) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(task.emoji, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(task.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (task.isCompleted) successGreen else lightBlue)
                        }
                        if (task.time.isNotEmpty() && !task.time.endsWith("-")) Text(task.time, fontSize = 9.sp, color = brightBlue, modifier = Modifier.padding(start = 26.dp, top = 2.dp))
                    }
                    Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTask(task.id) }, colors = CheckboxDefaults.colors(checkedColor = successGreen))
                }
            }
        }
        item {
            Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(10.dp)), color = darkBlue) {
                TextField(value = notes, onValueChange = onNotesChange, placeholder = { Text("Notes...", color = brightBlue) }, modifier = Modifier.fillMaxWidth().padding(10.dp).heightIn(min = 50.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = Color.Transparent, focusedContainerColor = Color.Transparent, unfocusedTextColor = lightBlue, focusedTextColor = Color.White), maxLines = 2)
            }
            Spacer(modifier = Modifier.height(50.dp))
        }
    }
}

@Composable
fun MonthScreen(logs: List<DayLogEntity>, darkBlue: Color, darkBgAlt: Color, lightBlue: Color, brightBlue: Color) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        if (logs.isEmpty()) {
            item { Text("No data for this month", color = lightBlue, modifier = Modifier.padding(32.dp)) }
        } else {
            items(logs) { log ->
                Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)), color = darkBgAlt) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.date, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("${log.progressPercent}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = brightBlue)
                        }
                        Text("${log.dayOfWeek} - ${log.rating}", fontSize = 10.sp, color = lightBlue)
                        if (log.notes.isNotEmpty()) Text(log.notes, fontSize = 9.sp, color = lightBlue, modifier = Modifier.padding(top = 3.dp))
                        if (log.isEdited) Text("(Edited)", fontSize = 8.sp, color = Color(0xFFEAB308))
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
fun AnalyticsScreen(analytics: AnalyticsData, darkBlue: Color, darkBgAlt: Color, primaryBlue: Color, successGreen: Color) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        item { Text("Monthly Stats", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(vertical = 6.dp)) }
        item { AnalyticsRow("Days", "${analytics.totalDays}", darkBlue, primaryBlue) }
        item { AnalyticsRow("Avg %", "%.1f%%".format(analytics.avgProgress), darkBlue, primaryBlue) }
        item { AnalyticsRow("Best", "${analytics.bestDay}%", darkBlue, successGreen) }
        item { AnalyticsRow("Worst", "${analytics.worstDay}%", darkBlue, Color(0xFFDC2626)) }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item { AnalyticsRow("🔥 Disciplined", "${analytics.disciplined}", darkBlue, Color(0xFF8B5CF6)) }
        item { AnalyticsRow("😊 Productive", "${analytics.productive}", darkBlue, successGreen) }
        item { AnalyticsRow("😐 Balanced", "${analytics.balanced}", darkBlue, primaryBlue) }
        item { AnalyticsRow("😴 Lazy", "${analytics.lazy}", darkBlue, Color(0xFFEAB308)) }
        item { AnalyticsRow("😞 Poor", "${analytics.poor}", darkBlue, Color(0xFFF97316)) }
        item { AnalyticsRow("⛔ Wasted", "${analytics.wasted}", darkBlue, Color(0xFFDC2626)) }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
fun AnalyticsRow(label: String, value: String, darkBlue: Color, color: Color) {
    Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(8.dp)), color = darkBlue) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun TasksScreen(tasks: List<UITask>, viewModel: AppViewModel, darkBlue: Color, darkBgAlt: Color, lightBlue: Color, brightBlue: Color, primaryBlue: Color) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingTaskId by remember { mutableStateOf("") }
    var editTaskName by remember { mutableStateOf("") }
    var editTaskEmoji by remember { mutableStateOf("") }
    var editTaskStart by remember { mutableStateOf("") }
    var editTaskEnd by remember { mutableStateOf("") }
    var newTaskName by remember { mutableStateOf("") }
    var newTaskEmoji by remember { mutableStateOf("") }
    var newTaskStart by remember { mutableStateOf("") }
    var newTaskEnd by remember { mutableStateOf("") }
    
    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        item { Text("Tasks (Edit or Delete)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        items(tasks) { task ->
            Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)), color = darkBgAlt) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${task.emoji} ${task.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = lightBlue)
                        if (task.time.isNotEmpty()) Text(task.time, fontSize = 10.sp, color = brightBlue)
                    }
                    Row {
                        IconButton(onClick = { 
                            editingTaskId = task.id
                            editTaskName = task.name
                            editTaskEmoji = task.emoji
                            val parts = task.time.split("-")
                            editTaskStart = parts.getOrNull(0)?.trim() ?: ""
                            editTaskEnd = parts.getOrNull(1)?.trim() ?: ""
                            showEditDialog = true
                        }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Edit, "Edit", tint = brightBlue, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { viewModel.deleteTask(task.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = { 
                newTaskName = ""
                newTaskEmoji = ""
                newTaskStart = ""
                newTaskEnd = ""
                showAddDialog = true 
            }, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), colors = ButtonDefaults.buttonColors(containerColor = primaryBlue)) {
                Icon(Icons.Default.Add, "Add", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add New Task", fontSize = 12.sp)
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
    
    if (showEditDialog) {
        AlertDialog(onDismissRequest = { showEditDialog = false }, title = { Text("✏️ Edit Task") }, text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                TextField(value = editTaskName, onValueChange = { editTaskName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                TextField(value = editTaskEmoji, onValueChange = { editTaskEmoji = it }, label = { Text("Emoji") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextField(value = editTaskStart, onValueChange = { editTaskStart = it }, label = { Text("Start Time (e.g. 6:00)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextField(value = editTaskEnd, onValueChange = { editTaskEnd = it }, label = { Text("End Time (e.g. 6:30)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }, confirmButton = {
            Button(onClick = {
                if (editTaskName.isNotEmpty() && editTaskEmoji.isNotEmpty()) {
                    viewModel.updateTaskDirect(TaskEntity(editingTaskId, editTaskName, editTaskEmoji, editTaskStart, editTaskEnd, true, java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ISO_DATE)))
                    showEditDialog = false
                }
            }) { Text("Save") }
        }, dismissButton = {
            Button(onClick = { showEditDialog = false }) { Text("Cancel") }
        })
    }
    
    if (showAddDialog) {
        AlertDialog(onDismissRequest = { showAddDialog = false }, title = { Text("➕ Add Task") }, text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                TextField(value = newTaskName, onValueChange = { newTaskName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                TextField(value = newTaskEmoji, onValueChange = { newTaskEmoji = it }, label = { Text("Emoji") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextField(value = newTaskStart, onValueChange = { newTaskStart = it }, label = { Text("Start Time (optional)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextField(value = newTaskEnd, onValueChange = { newTaskEnd = it }, label = { Text("End Time (optional)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }, confirmButton = {
            Button(onClick = {
                if (newTaskName.isNotEmpty() && newTaskEmoji.isNotEmpty()) {
                    viewModel.addTask(newTaskName, newTaskEmoji, newTaskStart, newTaskEnd)
                    showAddDialog = false
                }
            }) { Text("Add") }
        }, dismissButton = {
            Button(onClick = { showAddDialog = false }) { Text("Cancel") }
        })
    }
}

@Composable
fun ProfileScreen(profile: ProfileEntity?, viewModel: AppViewModel, darkBlue: Color, darkBgAlt: Color, lightBlue: Color, brightBlue: Color, primaryBlue: Color) {
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var email by remember { mutableStateOf(profile?.email ?: "") }
    var phone by remember { mutableStateOf(profile?.phone ?: "") }
    var website by remember { mutableStateOf(profile?.websiteLink ?: "") }
    var linkedin by remember { mutableStateOf(profile?.linkedinLink ?: "") }
    var twitter by remember { mutableStateOf(profile?.twitterLink ?: "") }
    
    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        item {
            Surface(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).padding(vertical = 8.dp), color = darkBlue) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Surface(modifier = Modifier.size(100.dp).clip(CircleShape), color = Color(0xFF444)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, "Profile", tint = lightBlue, modifier = Modifier.size(60.dp))
                        }
                    }
                    Text("Profile Photo (300x300)", fontSize = 10.sp, color = brightBlue, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item { TextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = darkBgAlt, focusedContainerColor = darkBgAlt)) }
        item { TextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = darkBgAlt, focusedContainerColor = darkBgAlt)) }
        item { TextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = darkBgAlt, focusedContainerColor = darkBgAlt)) }
        item { TextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = darkBgAlt, focusedContainerColor = darkBgAlt)) }
        item { TextField(value = linkedin, onValueChange = { linkedin = it }, label = { Text("LinkedIn") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = darkBgAlt, focusedContainerColor = darkBgAlt)) }
        item { TextField(value = twitter, onValueChange = { twitter = it }, label = { Text("Twitter") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = TextFieldDefaults.colors(unfocusedContainerColor = darkBgAlt, focusedContainerColor = darkBgAlt)) }
        item {
            Button(onClick = { viewModel.updateProfile(name, email, phone, "", website, linkedin, twitter) }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), colors = ButtonDefaults.buttonColors(containerColor = primaryBlue)) {
                Text("Save Profile", fontSize = 12.sp)
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

fun getRatingEmoji(rating: String) = when (rating) {
    "Wasted" -> "⛔"; "Poor" -> "😞"; "Lazy" -> "😴"; "Balanced" -> "😐"; "Productive" -> "😊"; "Disciplined" -> "🔥"; else -> "?"
}

fun getRatingColor(rating: String) = when (rating) {
    "Wasted" -> Color(0xFFDC2626); "Poor" -> Color(0xFFF97316); "Lazy" -> Color(0xFFEAB308)
    "Balanced" -> Color(0xFF3B82F6); "Productive" -> Color(0xFF10B981); "Disciplined" -> Color(0xFF8B5CF6); else -> Color(0xFF60A5FA)
}

fun monthName(month: Int) = arrayOf("", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")[month]
