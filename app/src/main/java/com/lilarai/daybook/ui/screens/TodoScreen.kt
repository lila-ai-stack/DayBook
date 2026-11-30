package com.lilarai.daybook.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lilarai.daybook.data.model.ReminderLeadTime
import com.lilarai.daybook.data.model.SubTaskItem
import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.data.model.TaskPriority
import com.lilarai.daybook.data.model.TaskRecurrence
import com.lilarai.daybook.ui.components.DayBookFormDialog
import com.lilarai.daybook.ui.components.DayBookFormField
import com.lilarai.daybook.util.SoundEffectHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class CategorizedTasks(
    val overdue: List<TaskItem>,
    val todayElapsed: List<TaskItem>,
    val todayRemaining: List<TaskItem>,
    val tomorrow: List<TaskItem>,
    val upcoming: List<TaskItem>,
    val completed: List<TaskItem>,
    val todayDayName: String,
    val todayDateStr: String,
    val tomorrowDayName: String,
    val tomorrowDateStr: String
) {
    val hasToday: Boolean get() = todayElapsed.isNotEmpty() || todayRemaining.isNotEmpty()
    val todayTotalCount: Int get() = todayElapsed.size + todayRemaining.size
}

private data class ScheduleDisplayInfo(
    val timeText: String,
    val remainingText: String? = null,
    val remainingColor: Color? = null,
    val fullText: String? = null
)

private val presetTags = listOf("Office Work", "Personal Work", "Marketing", "Health", "Shopping")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    tasks: List<TaskItem>,
    isLoading: Boolean,
    isOfflineMode: Boolean,
    onSaveTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onToggleComplete: (TaskItem) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var selectedViewMode by rememberSaveable { mutableIntStateOf(0) } // 0 = List View, 1 = Calendar View

    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf("All") }

    var isOverdueExpanded by remember { mutableStateOf(true) }
    var isTodayExpanded by remember { mutableStateOf(true) }
    var isTomorrowExpanded by remember { mutableStateOf(true) }
    var isUpcomingExpanded by remember { mutableStateOf(true) }
    var isDoneSectionExpanded by remember { mutableStateOf(true) }

    // Filter tasks by Search Query and Tag
    val activeFilteredTasks = remember(tasks, searchQuery, selectedTagFilter) {
        tasks.filter { task ->
            val matchesTag = selectedTagFilter == "All" || (task.tag?.equals(selectedTagFilter, ignoreCase = true) == true)
            val matchesQuery = searchQuery.isBlank() ||
                    task.title.contains(searchQuery, ignoreCase = true) ||
                    task.subTasks.any { it.title.contains(searchQuery, ignoreCase = true) }
            matchesTag && matchesQuery
        }
    }

    val availableTags = remember(tasks) {
        val set = mutableSetOf("All")
        set.addAll(presetTags)
        tasks.mapNotNull { it.tag }.forEach { if (it.isNotBlank()) set.add(it) }
        set.toList()
    }

    val categorized = remember(activeFilteredTasks) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        val tDayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time)
        val tDateStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)

        cal.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowStart = cal.timeInMillis
        val tmwDayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time)
        val tmwDateStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)

        val active = activeFilteredTasks.filter { !it.completed }.sortedWith(TaskItem.SCHEDULED_DATE_TIME_COMPARATOR)
        val done = activeFilteredTasks.filter { it.completed }.sortedWith(TaskItem.COMPLETED_TASK_COMPARATOR)

        val overdueList = mutableListOf<TaskItem>()
        val todayElapsedList = mutableListOf<TaskItem>()
        val todayRemainingList = mutableListOf<TaskItem>()
        val tomorrowList = mutableListOf<TaskItem>()
        val upcomingList = mutableListOf<TaskItem>()

        for (task in active) {
            val millis = TaskItem.parseScheduledMillis(task.scheduled)
            if (task.scheduled.isNullOrBlank() || millis >= Long.MAX_VALUE - 1) {
                upcomingList.add(task)
            } else {
                val taskCal = Calendar.getInstance().apply { timeInMillis = millis }
                taskCal.set(Calendar.HOUR_OF_DAY, 0)
                taskCal.set(Calendar.MINUTE, 0)
                taskCal.set(Calendar.SECOND, 0)
                taskCal.set(Calendar.MILLISECOND, 0)
                val taskStart = taskCal.timeInMillis

                when {
                    taskStart < todayStart -> overdueList.add(task)
                    taskStart == todayStart -> {
                        val hasTime = task.scheduled.contains(":") ||
                                task.scheduled.contains("AM", ignoreCase = true) ||
                                task.scheduled.contains("PM", ignoreCase = true)
                        if (hasTime && millis < now) {
                            todayElapsedList.add(task)
                        } else {
                            todayRemainingList.add(task)
                        }
                    }
                    taskStart == tomorrowStart -> tomorrowList.add(task)
                    else -> upcomingList.add(task)
                }
            }
        }

        CategorizedTasks(
            overdue = overdueList,
            todayElapsed = todayElapsedList,
            todayRemaining = todayRemainingList,
            tomorrow = tomorrowList,
            upcoming = upcomingList,
            completed = done,
            todayDayName = tDayName,
            todayDateStr = tDateStr,
            tomorrowDayName = tmwDayName,
            tomorrowDateStr = tmwDateStr
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (!isOfflineMode) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showDialog = true
                    },
                    containerColor = Color(0xFF0C72EC),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            // Header Card with Title & View Mode Toggle (List vs Calendar)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE8F0FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF0C72EC),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "To-Do List",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F)
                            )
                            Text(
                                text = "${categorized.completed.size} of ${tasks.size} tasks completed",
                                fontSize = 11.sp,
                                color = Color(0xFF757575)
                            )
                        }
                    }

                    // View Mode Switcher: List vs Calendar
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF1F5F9))
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selectedViewMode == 0) Color.White else Color.Transparent)
                                .clickable { selectedViewMode = 0 }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ViewList,
                                contentDescription = "List View",
                                tint = if (selectedViewMode == 0) Color(0xFF0C72EC) else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selectedViewMode == 1) Color.White else Color.Transparent)
                                .clickable { selectedViewMode = 1 }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = "Calendar View",
                                tint = if (selectedViewMode == 1) Color(0xFF0C72EC) else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            when (selectedViewMode) {
                0 -> {
                    // MODE 0: LIST VIEW WITH SEARCH & TAG FILTER BAR
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Search & Tag Filter Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search tasks or checklist...",
                                            fontSize = 13.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    androidx.compose.foundation.text.BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = androidx.compose.ui.text.TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF0F172A)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tag Filter Chips Row
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(availableTags) { tag ->
                                val isSelected = tag == selectedTagFilter
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) Color(0xFF0C72EC) else Color.White)
                                        .border(1.dp, if (isSelected) Color(0xFF0C72EC) else Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                                        .clickable { selectedTagFilter = tag }
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF475569)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tasks Container Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                when {
                                    isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center).padding(24.dp))
                                    tasks.isEmpty() -> {
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Default.Assignment,
                                                contentDescription = null,
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "No tasks yet",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0A192F)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Tap + to add your first task",
                                                fontSize = 13.sp,
                                                color = Color(0xFF757575)
                                            )
                                        }
                                    }
                                    else -> {
                                        val hasActiveTasks = categorized.overdue.isNotEmpty() ||
                                                categorized.hasToday ||
                                                categorized.tomorrow.isNotEmpty() ||
                                                categorized.upcoming.isNotEmpty()

                                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                                            // 1. Overdue Section
                                            if (categorized.overdue.isNotEmpty()) {
                                                item(key = "overdue_header") {
                                                    TaskSectionHeader(
                                                        title = "Overdue",
                                                        count = categorized.overdue.size,
                                                        icon = Icons.Default.History,
                                                        headerBg = Color(0xFFFEF2F2),
                                                        textColor = Color(0xFF991B1B),
                                                        badgeBg = Color(0xFFFEE2E2),
                                                        badgeTextColor = Color(0xFF991B1B),
                                                        isCollapsible = true,
                                                        isExpanded = isOverdueExpanded,
                                                        onToggle = { isOverdueExpanded = !isOverdueExpanded }
                                                    )
                                                }
                                                if (isOverdueExpanded) {
                                                    items(categorized.overdue, key = { it.id }) { task ->
                                                        TaskRowItem(
                                                            task = task,
                                                            isOfflineMode = isOfflineMode,
                                                            isOverdue = true,
                                                            onToggleComplete = {
                                                                SoundEffectHelper.playTaskDoneSound()
                                                                onToggleComplete(task)
                                                            },
                                                            onEdit = {
                                                                editingTask = task
                                                                showDialog = true
                                                            },
                                                            onDelete = { onDeleteTask(task.id) },
                                                            onSaveTask = onSaveTask
                                                        )
                                                    }
                                                }
                                            }

                                            // 2. Today Section (with day mentioned)
                                            if (categorized.hasToday) {
                                                item(key = "today_header") {
                                                    TaskSectionHeader(
                                                        title = "Today (${categorized.todayDayName}, ${categorized.todayDateStr})",
                                                        count = categorized.todayTotalCount,
                                                        icon = Icons.Default.Today,
                                                        headerBg = Color(0xFFEFF6FF),
                                                        textColor = Color(0xFF1E40AF),
                                                        badgeBg = Color(0xFFDBEAFE),
                                                        badgeTextColor = Color(0xFF1E40AF),
                                                        isCollapsible = true,
                                                        isExpanded = isTodayExpanded,
                                                        onToggle = { isTodayExpanded = !isTodayExpanded }
                                                    )
                                                }
                                                if (isTodayExpanded) {
                                                    // A. Elapsed Today Subsection
                                                    if (categorized.todayElapsed.isNotEmpty()) {
                                                        item(key = "today_elapsed_subheader") {
                                                            TaskSubSectionHeader(
                                                                title = "Elapsed Today",
                                                                count = categorized.todayElapsed.size,
                                                                icon = Icons.Default.AccessTime,
                                                                headerBg = Color(0xFFFFF7ED),
                                                                textColor = Color(0xFFC2410C),
                                                                badgeBg = Color(0xFFFFEDD5),
                                                                badgeTextColor = Color(0xFFC2410C)
                                                            )
                                                        }
                                                        items(categorized.todayElapsed, key = { it.id }) { task ->
                                                            TaskRowItem(
                                                                task = task,
                                                                isOfflineMode = isOfflineMode,
                                                                isOverdue = true,
                                                                onToggleComplete = {
                                                                    SoundEffectHelper.playTaskDoneSound()
                                                                    onToggleComplete(task)
                                                                },
                                                                onEdit = {
                                                                    editingTask = task
                                                                    showDialog = true
                                                                },
                                                                onDelete = { onDeleteTask(task.id) },
                                                                onSaveTask = onSaveTask
                                                            )
                                                        }
                                                    }

                                                    // B. Upcoming / Remaining Today Subsection
                                                    if (categorized.todayRemaining.isNotEmpty()) {
                                                        if (categorized.todayElapsed.isNotEmpty()) {
                                                            item(key = "today_remaining_subheader") {
                                                                TaskSubSectionHeader(
                                                                    title = "Upcoming Today",
                                                                    count = categorized.todayRemaining.size,
                                                                    icon = Icons.Default.Schedule,
                                                                    headerBg = Color(0xFFF8FAFC),
                                                                    textColor = Color(0xFF334155),
                                                                    badgeBg = Color(0xFFE2E8F0),
                                                                    badgeTextColor = Color(0xFF334155)
                                                                )
                                                            }
                                                        }
                                                        items(categorized.todayRemaining, key = { it.id }) { task ->
                                                            TaskRowItem(
                                                                task = task,
                                                                isOfflineMode = isOfflineMode,
                                                                onToggleComplete = {
                                                                    SoundEffectHelper.playTaskDoneSound()
                                                                    onToggleComplete(task)
                                                                },
                                                                onEdit = {
                                                                    editingTask = task
                                                                    showDialog = true
                                                                },
                                                                onDelete = { onDeleteTask(task.id) },
                                                                onSaveTask = onSaveTask
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // 3. Tomorrow Section (with day mentioned)
                                            if (categorized.tomorrow.isNotEmpty()) {
                                                item(key = "tomorrow_header") {
                                                    TaskSectionHeader(
                                                        title = "Tomorrow (${categorized.tomorrowDayName}, ${categorized.tomorrowDateStr})",
                                                        count = categorized.tomorrow.size,
                                                        icon = Icons.Default.Event,
                                                        headerBg = Color(0xFFF5F3FF),
                                                        textColor = Color(0xFF5B21B6),
                                                        badgeBg = Color(0xFFEDE9FE),
                                                        badgeTextColor = Color(0xFF5B21B6),
                                                        isCollapsible = true,
                                                        isExpanded = isTomorrowExpanded,
                                                        onToggle = { isTomorrowExpanded = !isTomorrowExpanded }
                                                    )
                                                }
                                                if (isTomorrowExpanded) {
                                                    items(categorized.tomorrow, key = { it.id }) { task ->
                                                        TaskRowItem(
                                                            task = task,
                                                            isOfflineMode = isOfflineMode,
                                                            onToggleComplete = {
                                                                SoundEffectHelper.playTaskDoneSound()
                                                                onToggleComplete(task)
                                                            },
                                                            onEdit = {
                                                                editingTask = task
                                                                showDialog = true
                                                            },
                                                            onDelete = { onDeleteTask(task.id) },
                                                            onSaveTask = onSaveTask
                                                        )
                                                    }
                                                }
                                            }

                                            // 4. Upcoming Section
                                            if (categorized.upcoming.isNotEmpty()) {
                                                item(key = "upcoming_header") {
                                                    TaskSectionHeader(
                                                        title = "Upcoming",
                                                        count = categorized.upcoming.size,
                                                        icon = Icons.Default.Upcoming,
                                                        headerBg = Color(0xFFF0FDF4),
                                                        textColor = Color(0xFF166534),
                                                        badgeBg = Color(0xFFDCFCE7),
                                                        badgeTextColor = Color(0xFF166534),
                                                        isCollapsible = true,
                                                        isExpanded = isUpcomingExpanded,
                                                        onToggle = { isUpcomingExpanded = !isUpcomingExpanded }
                                                    )
                                                }
                                                if (isUpcomingExpanded) {
                                                    items(categorized.upcoming, key = { it.id }) { task ->
                                                        TaskRowItem(
                                                            task = task,
                                                            isOfflineMode = isOfflineMode,
                                                            onToggleComplete = {
                                                                SoundEffectHelper.playTaskDoneSound()
                                                                onToggleComplete(task)
                                                            },
                                                            onEdit = {
                                                                editingTask = task
                                                                showDialog = true
                                                            },
                                                            onDelete = { onDeleteTask(task.id) },
                                                            onSaveTask = onSaveTask
                                                        )
                                                    }
                                                }
                                            }

                                            // Banner when all active tasks completed
                                            if (!hasActiveTasks && categorized.completed.isNotEmpty()) {
                                                item(key = "all_done_banner") {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 16.dp, horizontal = 12.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            Icons.Default.DoneAll,
                                                            contentDescription = null,
                                                            tint = Color(0xFF2E7D32),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = "All active tasks completed!",
                                                            fontSize = 13.sp,
                                                            color = Color(0xFF2E7D32),
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }

                                            // 5. Completed / Done Section
                                            if (categorized.completed.isNotEmpty()) {
                                                item(key = "completed_header") {
                                                    TaskSectionHeader(
                                                        title = "Completed",
                                                        count = categorized.completed.size,
                                                        icon = Icons.Default.CheckCircle,
                                                        headerBg = Color(0xFFF8FAFC),
                                                        textColor = Color(0xFF475569),
                                                        badgeBg = Color(0xFFE2E8F0),
                                                        badgeTextColor = Color(0xFF475569),
                                                        isCollapsible = true,
                                                        isExpanded = isDoneSectionExpanded,
                                                        onToggle = { isDoneSectionExpanded = !isDoneSectionExpanded }
                                                    )
                                                }
                                                if (isDoneSectionExpanded) {
                                                    items(categorized.completed, key = { it.id }) { task ->
                                                        TaskRowItem(
                                                            task = task,
                                                            isOfflineMode = isOfflineMode,
                                                            onToggleComplete = {
                                                                SoundEffectHelper.playTaskDoneSound()
                                                                onToggleComplete(task)
                                                            },
                                                            onEdit = {
                                                                editingTask = task
                                                                showDialog = true
                                                            },
                                                            onDelete = { onDeleteTask(task.id) },
                                                            onSaveTask = onSaveTask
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

                1 -> {
                    // MODE 1: INTERACTIVE CALENDAR VIEW
                    TodoCalendarView(
                        tasks = tasks,
                        isOfflineMode = isOfflineMode,
                        onToggleComplete = onToggleComplete,
                        onEdit = { task ->
                            editingTask = task
                            showDialog = true
                        },
                        onDelete = { id -> onDeleteTask(id) },
                        onSaveTask = onSaveTask
                    )
                }
            }
        }

        if (showDialog) {
            TaskEditDialog(
                task = editingTask,
                onDismiss = { showDialog = false },
                onSave = { updatedTask ->
                    onSaveTask(updatedTask)
                    showDialog = false
                }
            )
        }
    }
}

@Composable
private fun TodoCalendarView(
    tasks: List<TaskItem>,
    isOfflineMode: Boolean,
    onToggleComplete: (TaskItem) -> Unit,
    onEdit: (TaskItem) -> Unit,
    onDelete: (String) -> Unit,
    onSaveTask: (TaskItem) -> Unit
) {
    var calendarMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDateStr by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time))
    }

    val monthFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    val tasksByDate = remember(tasks) {
        val map = mutableMapOf<String, MutableList<TaskItem>>()
        for (t in tasks) {
            val millis = TaskItem.parseScheduledMillis(t.scheduled)
            if (millis != Long.MAX_VALUE && millis != Long.MAX_VALUE - 1) {
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                map.getOrPut(dateStr) { mutableListOf() }.add(t)
            }
        }
        map
    }

    val selectedDayTasks = remember(tasksByDate, selectedDateStr) {
        tasksByDate[selectedDateStr] ?: emptyList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newCal = calendarMonth.clone() as Calendar
                            newCal.add(Calendar.MONTH, -1)
                            calendarMonth = newCal
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month", tint = Color(0xFF0F172A))
                    }

                    Text(
                        text = monthFormatter.format(calendarMonth.time),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    IconButton(
                        onClick = {
                            val newCal = calendarMonth.clone() as Calendar
                            newCal.add(Calendar.MONTH, 1)
                            calendarMonth = newCal
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = Color(0xFF0F172A))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                        Text(
                            text = d,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                val daysInMonth = calendarMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
                val firstDayCal = (calendarMonth.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val firstDayOfWeek = firstDayCal.get(Calendar.DAY_OF_WEEK) - 1

                val totalCells = firstDayOfWeek + daysInMonth
                val rows = (totalCells + 6) / 7

                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - firstDayOfWeek + 1

                            if (dayNum in 1..daysInMonth) {
                                val dateCal = (calendarMonth.clone() as Calendar).apply {
                                    set(Calendar.DAY_OF_MONTH, dayNum)
                                }
                                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(dateCal.time)
                                val isSelected = dateStr == selectedDateStr
                                val hasTasks = tasksByDate.containsKey(dateStr)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF0C72EC) else if (hasTasks) Color(0xFFEFF6FF) else Color.Transparent)
                                        .clickable { selectedDateStr = dateStr },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected || hasTasks) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color.White else if (hasTasks) Color(0xFF1E40AF) else Color(0xFF0F172A)
                                        )
                                        if (hasTasks && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF0C72EC))
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tasks for $selectedDateStr (${selectedDayTasks.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                }

                if (selectedDayTasks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No tasks scheduled for this date", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(selectedDayTasks, key = { it.id }) { task ->
                            TaskRowItem(
                                task = task,
                                isOfflineMode = isOfflineMode,
                                onToggleComplete = {
                                    SoundEffectHelper.playTaskDoneSound()
                                    onToggleComplete(task)
                                },
                                onEdit = { onEdit(task) },
                                onDelete = { onDelete(task.id) },
                                onSaveTask = onSaveTask
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskSectionHeader(
    title: String,
    count: Int,
    icon: ImageVector,
    headerBg: Color,
    textColor: Color,
    badgeBg: Color,
    badgeTextColor: Color,
    isCollapsible: Boolean = false,
    isExpanded: Boolean = true,
    onToggle: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .then(
                if (isCollapsible && onToggle != null) {
                    Modifier.clickable { onToggle() }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor
                )
            }
        }

        if (isCollapsible) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TaskSubSectionHeader(
    title: String,
    count: Int,
    icon: ImageVector,
    headerBg: Color,
    textColor: Color,
    badgeBg: Color,
    badgeTextColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor
                )
            }
        }
    }
}

@Composable
private fun TaskRowItem(
    task: TaskItem,
    isOfflineMode: Boolean,
    isOverdue: Boolean = false,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSaveTask: (TaskItem) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSubTasksExpanded by remember { mutableStateOf(false) }

    val scheduleInfo = remember(task.scheduled) {
        getScheduleDisplayInfo(task.scheduled)
    }

    val completedSubTasksCount = remember(task.subTasks) {
        task.subTasks.count { it.completed }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { if (!isOfflineMode) onToggleComplete() },
                enabled = !isOfflineMode,
                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0C72EC))
            )

            Spacer(modifier = Modifier.width(4.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = task.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (task.completed) Color(0xFF9E9E9E) else Color(0xFF0A192F),
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (!task.tag.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFE2E8F0))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "#${task.tag}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF334155)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    PriorityBadge(priority = task.priority)

                    if (task.recurrence != TaskRecurrence.NONE) {
                        Spacer(modifier = Modifier.width(6.dp))
                        RecurrenceBadge(recurrence = task.recurrence)
                    }

                    if (task.subTasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFF1F5F9))
                                .clickable { isSubTasksExpanded = !isSubTasksExpanded }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FormatListBulleted,
                                    contentDescription = null,
                                    tint = Color(0xFF475569),
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "$completedSubTasksCount/${task.subTasks.size}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }

                    if (scheduleInfo != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isOverdue && !task.completed) Color(0xFFDC2626) else Color(0xFF64748B),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))

                        if (!scheduleInfo.fullText.isNullOrBlank()) {
                            Text(
                                text = scheduleInfo.fullText,
                                fontSize = 11.sp,
                                fontWeight = if (isOverdue && !task.completed) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isOverdue && !task.completed) Color(0xFFDC2626) else Color(0xFF64748B)
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = scheduleInfo.timeText,
                                    fontSize = 11.sp,
                                    fontWeight = if (isOverdue && !task.completed) FontWeight.SemiBold else FontWeight.Bold,
                                    color = if (isOverdue && !task.completed) Color(0xFFDC2626) else Color(0xFF0F172A)
                                )
                                if (!scheduleInfo.remainingText.isNullOrBlank() && scheduleInfo.remainingColor != null) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(scheduleInfo.remainingColor.copy(alpha = 0.12f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = scheduleInfo.remainingText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheduleInfo.remainingColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Three-dots menu button
            if (!isOfflineMode) {
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Color(0xFF616161),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF616161), modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Delete", fontSize = 13.sp, color = Color.Red) },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }
        }

        // Expanded Sub-tasks Checklist Row
        if (isSubTasksExpanded && task.subTasks.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 36.dp, end = 12.dp, bottom = 6.dp)
            ) {
                task.subTasks.forEachIndexed { index, sub ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = sub.completed,
                            onCheckedChange = { isChecked ->
                                val updatedList = task.subTasks.toMutableList()
                                updatedList[index] = sub.copy(completed = isChecked)
                                onSaveTask(task.copy(subTasks = updatedList))
                            },
                            enabled = !isOfflineMode,
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0C72EC)),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = sub.title,
                            fontSize = 12.sp,
                            color = if (sub.completed) Color(0xFF94A3B8) else Color(0xFF334155),
                            textDecoration = if (sub.completed) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(Color(0xFFEEEEEE))
        )

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Delete Task?") },
                text = { Text("Are you sure you want to delete \"${task.title}\"? This action cannot be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }) { Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun PriorityBadge(priority: TaskPriority) {
    val (bgColor, textColor) = when (priority) {
        TaskPriority.HIGH -> Pair(Color(0xFFFFCDD2), Color(0xFFB71C1C))
        TaskPriority.MEDIUM -> Pair(Color(0xFFFFE0B2), Color(0xFFE65100))
        TaskPriority.LOW -> Pair(Color(0xFFC8E6C9), Color(0xFF1B5E20))
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = priority.displayName,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun RecurrenceBadge(recurrence: TaskRecurrence) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFEEF2FF))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = null,
                tint = Color(0xFF4F46E5),
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = recurrence.displayName,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4F46E5)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditDialog(
    task: TaskItem?,
    onDismiss: () -> Unit,
    onSave: (TaskItem) -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(task?.title ?: "") }
    var priority by remember { mutableStateOf(task?.priority ?: TaskPriority.MEDIUM) }
    var recurrence by remember { mutableStateOf(task?.recurrence ?: TaskRecurrence.NONE) }
    var reminderLeadTime by remember { mutableStateOf(ReminderLeadTime.fromMinutes(task?.reminderLeadMinutes)) }
    var tag by remember { mutableStateOf(task?.tag ?: "") }
    var completed by remember { mutableStateOf(task?.completed ?: false) }

    val subTasks = remember { mutableStateListOf<SubTaskItem>().apply { addAll(task?.subTasks ?: emptyList()) } }
    var newSubTaskText by remember { mutableStateOf("") }

    var expandedPriority by remember { mutableStateOf(false) }
    var expandedRecurrence by remember { mutableStateOf(false) }
    var expandedLeadTime by remember { mutableStateOf(false) }

    val initialMillis = remember(task?.scheduled) {
        task?.scheduled?.let { TaskItem.parseScheduledMillis(it) }
    }
    val initialCal = remember(initialMillis) {
        Calendar.getInstance().apply {
            if (initialMillis != null && initialMillis != Long.MAX_VALUE && initialMillis != Long.MAX_VALUE - 1) {
                timeInMillis = initialMillis
            }
        }
    }

    var hasDate by remember { mutableStateOf(task?.scheduled != null) }
    var hasTime by remember { mutableStateOf(task?.scheduled?.contains(":") == true || task?.scheduled?.contains("AM") == true || task?.scheduled?.contains("PM") == true) }

    var selectedYear by remember { mutableStateOf(initialCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var selectedHour by remember { mutableStateOf(if (hasTime) initialCal.get(Calendar.HOUR_OF_DAY) else 9) }
    var selectedMinute by remember { mutableStateOf(if (hasTime) initialCal.get(Calendar.MINUTE) else 0) }

    val datePickerDialog = remember(context, selectedYear, selectedMonth, selectedDay) {
        DatePickerDialog(
            context,
            { _, y, m, d ->
                selectedYear = y
                selectedMonth = m
                selectedDay = d
                hasDate = true
            },
            selectedYear,
            selectedMonth,
            selectedDay
        )
    }

    val timePickerDialog = remember(context, selectedHour, selectedMinute) {
        TimePickerDialog(
            context,
            { _, h, min ->
                selectedHour = h
                selectedMinute = min
                hasTime = true
                hasDate = true
            },
            selectedHour,
            selectedMinute,
            false
        )
    }

    val dateDisplayText = remember(hasDate, selectedYear, selectedMonth, selectedDay) {
        if (!hasDate) {
            "No date selected"
        } else {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, selectedYear)
                set(Calendar.MONTH, selectedMonth)
                set(Calendar.DAY_OF_MONTH, selectedDay)
            }
            SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(cal.time)
        }
    }

    val timeDisplayText = remember(hasTime, selectedHour, selectedMinute) {
        if (!hasTime) {
            "No time set"
        } else {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, selectedHour)
                set(Calendar.MINUTE, selectedMinute)
            }
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
        }
    }

    val isEditing = task != null
    val dialogTitle = if (isEditing) "Edit Task" else "Add New Task"
    val dialogSubtitle = if (isEditing) "Update task details, subtasks or reminders" else "Create a task with subtasks, reminder lead time and tag"

    DayBookFormDialog(
        title = dialogTitle,
        subtitle = dialogSubtitle,
        icon = if (isEditing) Icons.Default.Edit else Icons.Default.Add,
        iconTint = Color(0xFF6366F1),
        iconBgColor = Color(0xFFEEF2FF),
        confirmButtonText = if (isEditing) "Update Task" else "Save Task",
        confirmButtonColor = Color(0xFF4F46E5),
        isConfirmEnabled = title.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            if (title.isNotBlank()) {
                val scheduledStr = if (hasDate) {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, selectedYear)
                        set(Calendar.MONTH, selectedMonth)
                        set(Calendar.DAY_OF_MONTH, selectedDay)
                        set(Calendar.HOUR_OF_DAY, if (hasTime) selectedHour else 0)
                        set(Calendar.MINUTE, if (hasTime) selectedMinute else 0)
                        set(Calendar.SECOND, 0)
                    }
                    if (hasTime) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(cal.time)
                    } else {
                        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                    }
                } else {
                    null
                }

                val updated = TaskItem(
                    id = task?.id ?: UUID.randomUUID().toString(),
                    title = title.trim(),
                    priority = priority,
                    scheduled = scheduledStr,
                    completed = completed,
                    recurrence = recurrence,
                    reminderLeadMinutes = reminderLeadTime.minutes,
                    tag = tag.trim().ifBlank { null },
                    subTasks = subTasks.toList()
                )
                onSave(updated)
            }
        }
    ) {
        DayBookFormField(
            value = title,
            onValueChange = { title = it },
            label = "Task Title",
            placeholder = "e.g. Pay bills / Grocery shopping",
            leadingIcon = Icons.Default.Assignment
        )

        // Tag Selector Input
        Column(modifier = Modifier.fillMaxWidth()) {
            DayBookFormField(
                value = tag,
                onValueChange = { tag = it },
                label = "Tag / Category (Optional)",
                placeholder = "e.g. Work, Personal, Health",
                leadingIcon = Icons.Default.Label
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(presetTags) { pTag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (tag.equals(pTag, ignoreCase = true)) Color(0xFF6366F1) else Color(0xFFF1F5F9))
                            .clickable { tag = pTag }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = pTag,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (tag.equals(pTag, ignoreCase = true)) Color.White else Color(0xFF475569)
                        )
                    }
                }
            }
        }

        // Sub-tasks / Checklist Section
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Checklist / Sub-tasks (${subTasks.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF334155),
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (newSubTaskText.isEmpty()) {
                            Text(
                                text = "Add sub-task item...",
                                fontSize = 13.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = newSubTaskText,
                            onValueChange = { newSubTaskText = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0F172A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = {
                        if (newSubTaskText.isNotBlank()) {
                            subTasks.add(SubTaskItem(title = newSubTaskText.trim()))
                            newSubTaskText = ""
                        }
                    },
                    modifier = Modifier.height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(10.dp),
                    enabled = newSubTaskText.isNotBlank()
                ) {
                    Text("+ Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (subTasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(8.dp)
                ) {
                    subTasks.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• ${item.title}",
                                fontSize = 12.sp,
                                color = Color(0xFF0F172A),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { subTasks.removeAt(idx) },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Remove", tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Dedicated Date and Time Selector Row
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Schedule Date & Time",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF334155),
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Date Selector Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { datePickerDialog.show() },
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.dp, if (hasDate) Color(0xFF6366F1) else Color(0xFFE2E8F0))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Select Date",
                            tint = if (hasDate) Color(0xFF4F46E5) else Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Date",
                                fontSize = 10.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = dateDisplayText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasDate) Color(0xFF0F172A) else Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                // Time Selector Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { timePickerDialog.show() },
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.dp, if (hasTime) Color(0xFF6366F1) else Color(0xFFE2E8F0))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Select Time",
                            tint = if (hasTime) Color(0xFF4F46E5) else Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Time",
                                fontSize = 10.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = timeDisplayText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasTime) Color(0xFF0F172A) else Color(0xFF94A3B8)
                            )
                        }
                        if (hasTime) {
                            IconButton(
                                onClick = { hasTime = false },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear time",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (hasDate) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Clear Date & Time",
                        fontSize = 11.sp,
                        color = Color(0xFFEF4444),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable {
                                hasDate = false
                                hasTime = false
                            }
                            .padding(4.dp)
                    )
                }
            }
        }

        // Reminder Lead Time Dropdown
        ExposedDropdownMenuBox(
            expanded = expandedLeadTime,
            onExpandedChange = { expandedLeadTime = !expandedLeadTime }
        ) {
            DayBookFormField(
                value = reminderLeadTime.displayName,
                onValueChange = {},
                readOnly = true,
                label = "Notification Reminder",
                placeholder = "Select reminder lead time",
                leadingIcon = Icons.Default.NotificationsActive,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedLeadTime) },
                modifier = Modifier.menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedLeadTime,
                onDismissRequest = { expandedLeadTime = false }
            ) {
                ReminderLeadTime.entries.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.displayName, fontSize = 13.sp) },
                        onClick = {
                            reminderLeadTime = item
                            expandedLeadTime = false
                        }
                    )
                }
            }
        }

        // Repeat / Recurrence Selector Dropdown
        ExposedDropdownMenuBox(
            expanded = expandedRecurrence,
            onExpandedChange = { expandedRecurrence = !expandedRecurrence }
        ) {
            DayBookFormField(
                value = recurrence.displayName,
                onValueChange = {},
                readOnly = true,
                label = "Repeat Frequency",
                placeholder = "Select repeat frequency",
                leadingIcon = Icons.Default.Repeat,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedRecurrence) },
                modifier = Modifier.menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedRecurrence,
                onDismissRequest = { expandedRecurrence = false }
            ) {
                TaskRecurrence.entries.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = if (item == recurrence) FontWeight.Bold else FontWeight.Normal,
                                    color = if (item == recurrence) Color(0xFF4F46E5) else Color(0xFF0F172A)
                                )
                            }
                        },
                        onClick = {
                            recurrence = item
                            expandedRecurrence = false
                        }
                    )
                }
            }
        }

        // Priority Dropdown
        ExposedDropdownMenuBox(
            expanded = expandedPriority,
            onExpandedChange = { expandedPriority = !expandedPriority }
        ) {
            DayBookFormField(
                value = priority.displayName,
                onValueChange = {},
                readOnly = true,
                label = "Priority Level",
                placeholder = "Select priority level",
                leadingIcon = Icons.Default.Flag,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPriority) },
                modifier = Modifier.menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedPriority,
                onDismissRequest = { expandedPriority = false }
            ) {
                TaskPriority.entries.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PriorityBadge(priority = item)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (item) {
                                        TaskPriority.HIGH -> "High - Urgent"
                                        TaskPriority.MEDIUM -> "Medium - Normal"
                                        TaskPriority.LOW -> "Low - Low priority"
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFF475569)
                                )
                            }
                        },
                        onClick = {
                            priority = item
                            expandedPriority = false
                        }
                    )
                }
            }
        }

        if (isEditing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .clickable { completed = !completed }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = completed,
                    onCheckedChange = { completed = it },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF10B981))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Mark as completed",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = if (completed) "Task will move to Completed section" else "Task will remain active",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

private fun getScheduleDisplayInfo(scheduled: String?): ScheduleDisplayInfo? {
    if (scheduled.isNullOrBlank()) return null
    val millis = TaskItem.parseScheduledMillis(scheduled)
    if (millis == Long.MAX_VALUE || millis == Long.MAX_VALUE - 1) return null

    val date = Date(millis)
    val hasTime = scheduled.contains(":") || scheduled.contains("PM", ignoreCase = true) || scheduled.contains("AM", ignoreCase = true)

    val now = System.currentTimeMillis()
    val calTask = Calendar.getInstance().apply { timeInMillis = millis }
    val calNow = Calendar.getInstance().apply { timeInMillis = now }

    val isSameYear = calTask.get(Calendar.YEAR) == calNow.get(Calendar.YEAR)
    val isToday = isSameYear && calTask.get(Calendar.DAY_OF_YEAR) == calNow.get(Calendar.DAY_OF_YEAR)

    val calTomorrow = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
    }
    val isTomorrow = calTask.get(Calendar.YEAR) == calTomorrow.get(Calendar.YEAR) &&
            calTask.get(Calendar.DAY_OF_YEAR) == calTomorrow.get(Calendar.DAY_OF_YEAR)

    if (isToday) {
        if (!hasTime) {
            return ScheduleDisplayInfo(timeText = "Today")
        }
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
        val diffMillis = millis - now
        if (diffMillis > 0) {
            val diffMins = (diffMillis / (1000 * 60)).toInt()
            val hrs = diffMins / 60
            val mins = diffMins % 60
            val remainingStr = when {
                diffMins < 1 -> "due now"
                hrs == 0 -> "$mins min${if (mins > 1) "s" else ""}"
                mins == 0 -> "$hrs hr${if (hrs > 1) "s" else ""}"
                else -> "$hrs hr${if (hrs > 1) "s" else ""} $mins min${if (mins > 1) "s" else ""}"
            }

            val hrsDouble = diffMillis.toDouble() / (1000 * 60 * 60)
            val badgeColor = when {
                hrsDouble > 12.0 -> Color(0xFF22C55E) // Light green
                hrsDouble >= 6.0 -> Color(0xFFD97706) // Yellow
                hrsDouble >= 3.0 -> Color(0xFF16A34A) // Green
                else -> Color(0xFF15803D)             // Dark green (< 3 hours)
            }
            return ScheduleDisplayInfo(timeText = timeStr, remainingText = remainingStr, remainingColor = badgeColor)
        } else {
            return ScheduleDisplayInfo(timeText = timeStr, remainingText = "Elapsed", remainingColor = Color(0xFFDC2626))
        }
    }

    if (isTomorrow) {
        if (!hasTime) {
            return ScheduleDisplayInfo(timeText = "Tomorrow")
        }
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
        return ScheduleDisplayInfo(timeText = timeStr)
    }

    // Overdue or Upcoming beyond Tomorrow
    val fullStr = if (hasTime) {
        SimpleDateFormat("EEE, MMM d 'at' h:mm a", Locale.getDefault()).format(date)
    } else {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
    }
    return ScheduleDisplayInfo(timeText = "", fullText = fullStr)
}
