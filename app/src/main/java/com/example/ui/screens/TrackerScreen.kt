package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.ExamResult
import com.example.model.ExamSchedule
import com.example.model.SscCatalog
import com.example.model.StudyLog
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.WeeklyStudyChart
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun TrackerScreen(
    profileState: UiState<UserProfile?>,
    studyLogsState: UiState<List<StudyLog>>,
    schedulesState: UiState<List<ExamSchedule>>,
    resultsState: UiState<List<ExamResult>>,
    timerRunning: Boolean,
    timerElapsedSeconds: Long,
    timerSubjectId: String,
    onSelectTimerSubject: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveTimerSession: () -> Unit,
    onUpdateDailyGoal: (Long) -> Unit,
    onAddStudyLog: (subjectId: String, subjectTitle: String, dateKey: String, minutes: Long, notes: String?) -> Unit,
    onDeleteStudyLog: (String) -> Unit,
    onAddExamSchedule: (subjectId: String, subjectTitle: String, examTitle: String, dateEpochMs: Long, targetScore: Long, notes: String?) -> Unit,
    onToggleScheduleCompleted: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onOpenBook: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data
    val logs = (studyLogsState as? UiState.Success)?.data ?: emptyList()
    val schedules = (schedulesState as? UiState.Success)?.data ?: emptyList()
    val results = (resultsState as? UiState.Success)?.data ?: emptyList()
    val goalMinutes = profile?.dailyGoalMinutes ?: 240L

    var showLogDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val weeklyData = remember(logs) {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val map = logs.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.minutes } }
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            dayFmt.format(cal.time) to (map[keyFmt.format(cal.time)] ?: 0L)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Study & Exam Planner", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Track daily study hours & upcoming SSC exams",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { showGoalDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("edit_goal_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Goal: ${goalMinutes / 60}h ${goalMinutes % 60}m")
                    }
                }
            }

            item {
                TrackerTimerCard(
                    timerRunning = timerRunning,
                    elapsedSeconds = timerElapsedSeconds,
                    subjectId = timerSubjectId,
                    onSelectSubject = onSelectTimerSubject,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onSaveSession = onSaveTimerSession,
                    onOpenManualLog = { showLogDialog = true },
                )
            }

            item {
                WeeklyStudyChart(dailyMinutes = weeklyData, goalMinutes = goalMinutes)
            }

            // Exam Schedules Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Exam Schedule", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    FilledTonalButton(
                        onClick = { showScheduleDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_schedule_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Exam")
                    }
                }
            }

            if (schedules.isEmpty()) {
                item {
                    EmptyCard(
                        title = "No exam dates scheduled yet",
                        subtitle = "Tap \"Add Exam\" to schedule your SSC model tests and board papers.",
                    )
                }
            } else {
                items(schedules, key = { it.id }) { schedule ->
                    ScheduleItemCard(
                        schedule = schedule,
                        onToggleComplete = { onToggleScheduleCompleted(schedule.id, !schedule.completed) },
                        onOpenBook = { onOpenBook(schedule.subjectId) },
                        onDelete = { onDeleteSchedule(schedule.id) },
                    )
                }
            }

            // Study Logs Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Daily Study Logs", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    FilledTonalButton(
                        onClick = { showLogDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_study_log_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Hours")
                    }
                }
            }

            if (logs.isEmpty()) {
                item {
                    EmptyCard(
                        title = "No study sessions logged yet",
                        subtitle = "Use the Study Timer above or tap \"Log Hours\" to record today's progress.",
                    )
                }
            } else {
                items(logs.take(15), key = { it.id }) { log ->
                    StudyLogItemCard(
                        log = log,
                        onDelete = { onDeleteStudyLog(log.id) },
                    )
                }
            }

            // Past Exam Results
            if (results.isNotEmpty()) {
                item {
                    Text("Recent Exam Results", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                items(results.take(10), key = { it.id }) { res ->
                    ExamResultRowCard(result = res)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showLogDialog) {
        AddStudyLogDialog(
            onDismiss = { showLogDialog = false },
            onSave = { subId, subTitle, mins, notes ->
                showLogDialog = false
                onAddStudyLog(subId, subTitle, MainViewModel.todayDateKey(), mins, notes)
            },
        )
    }

    if (showScheduleDialog) {
        AddExamScheduleDialog(
            onDismiss = { showScheduleDialog = false },
            onSave = { subId, subTitle, examTitle, epochMs, target, notes ->
                showScheduleDialog = false
                onAddExamSchedule(subId, subTitle, examTitle, epochMs, target, notes)
            },
        )
    }

    if (showGoalDialog) {
        EditGoalDialog(
            currentGoalMinutes = goalMinutes,
            onDismiss = { showGoalDialog = false },
            onSave = { newGoal ->
                showGoalDialog = false
                onUpdateDailyGoal(newGoal)
            },
        )
    }
}

@Composable
private fun TrackerTimerCard(
    timerRunning: Boolean,
    elapsedSeconds: Long,
    subjectId: String,
    onSelectSubject: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveSession: () -> Unit,
    onOpenManualLog: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeBook = SscCatalog.findById(subjectId)
    val formatted = String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Live Focus Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box {
                        Text(
                            text = "Subject: ${activeBook.titleBn} ▾",
                            style = MaterialTheme.typography.labelLarge,
                            color = activeBook.accentColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expanded = true }
                                .padding(vertical = 4.dp)
                                .testTag("tracker_timer_subject"),
                        )
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            SscCatalog.allBooks.forEach { book ->
                                DropdownMenuItem(
                                    text = { Text("${book.titleBn} (${book.titleEn})") },
                                    onClick = {
                                        expanded = false
                                        onSelectSubject(book.id)
                                    },
                                )
                            }
                        }
                    }
                }
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (timerRunning) MintSecondary else IndigoPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tracker_timer_toggle"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (timerRunning) WarningAmber else IndigoPrimary),
                ) {
                    Icon(if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (timerRunning) "Pause" else "Start")
                }

                if (elapsedSeconds > 0L) {
                    FilledTonalButton(
                        onClick = onSaveSession,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tracker_timer_save"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save")
                    }
                    IconButton(
                        onClick = onResetTimer,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tracker_timer_reset"),
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset timer")
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenManualLog,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tracker_manual_log_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Manual Log")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleItemCard(
    schedule: ExamSchedule,
    onToggleComplete: () -> Unit,
    onOpenBook: () -> Unit,
    onDelete: () -> Unit,
) {
    val book = SscCatalog.findById(schedule.subjectId)
    val daysLeft = remember(schedule.examDateEpochMs) {
        TimeUnit.MILLISECONDS.toDays(schedule.examDateEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
    }
    val dateText = remember(schedule.examDateEpochMs) {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date(schedule.examDateEpochMs))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = schedule.completed,
                onCheckedChange = { onToggleComplete() },
                modifier = Modifier.testTag("schedule_checkbox_${schedule.id}"),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = schedule.examTitle,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (schedule.completed) TextDecoration.LineThrough else TextDecoration.None,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${schedule.subjectTitle} · $dateText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (schedule.completed) SuccessSoft else book.containerColor,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (schedule.completed) "Completed" else if (daysLeft == 0L) "Today" else "$daysLeft days left",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (schedule.completed) SuccessGreen else book.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "Target: ${schedule.targetScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(
                onClick = onOpenBook,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("schedule_open_book_${schedule.id}"),
            ) {
                Text("Exam")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("schedule_delete_${schedule.id}"),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete schedule")
            }
        }
    }
}

@Composable
private fun StudyLogItemCard(
    log: StudyLog,
    onDelete: () -> Unit,
) {
    val book = SscCatalog.findById(log.subjectId)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(book.containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = book.accentColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${log.subjectTitle} · ${log.minutes} min",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = buildString {
                        append(log.dateKey)
                        if (!log.notes.isNullOrBlank()) append(" · ${log.notes}")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("study_log_delete_${log.id}"),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete study log")
            }
        }
    }
}

@Composable
private fun ExamResultRowCard(result: ExamResult) {
    val isGood = result.percentage >= 70L
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isGood) SuccessSoft else IndigoContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (isGood) SuccessGreen else IndigoPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${result.subjectTitle} (${result.gpaLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${result.correctCount}/${result.totalCount} correct · ${result.percentage}% · ${result.durationSeconds / 60}m ${result.durationSeconds % 60}s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = if (isGood) SuccessSoft else MintContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "${result.percentage}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isGood) SuccessGreen else MintSecondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AddStudyLogDialog(
    onDismiss: () -> Unit,
    onSave: (subjectId: String, subjectTitle: String, minutes: Long, notes: String?) -> Unit,
) {
    var selectedBook by remember { mutableStateOf(SscCatalog.allBooks.first()) }
    var bookMenuExpanded by remember { mutableStateOf(false) }
    var minutesInput by remember { mutableStateOf("45") }
    var notesInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Study Hours") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                    OutlinedButton(
                        onClick = { bookMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_log_subject_picker"),
                    ) {
                        Text("${selectedBook.titleBn} (${selectedBook.titleEn})")
                    }
                    DropdownMenu(expanded = bookMenuExpanded, onDismissRequest = { bookMenuExpanded = false }) {
                        SscCatalog.allBooks.forEach { book ->
                            DropdownMenuItem(
                                text = { Text("${book.titleBn} (${book.titleEn})") },
                                onClick = {
                                    selectedBook = book
                                    bookMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 120).forEach { preset ->
                        FilledTonalButton(
                            onClick = { minutesInput = preset.toString() },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            Text("${preset}m", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { s -> minutesInput = s.filter { it.isDigit() }.take(3) },
                    label = { Text("Minutes studied (1–720)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_log_minutes_input"),
                )

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it.take(300) },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_log_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = (minutesInput.toLongOrNull() ?: 30L).coerceIn(1L, 720L)
                    onSave(selectedBook.id, selectedBook.titleBn, mins, notesInput.takeIf { it.isNotBlank() })
                },
                modifier = Modifier.testTag("dialog_log_save_button"),
            ) {
                Text("Save Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AddExamScheduleDialog(
    onDismiss: () -> Unit,
    onSave: (subjectId: String, subjectTitle: String, examTitle: String, dateEpochMs: Long, targetScore: Long, notes: String?) -> Unit,
) {
    var selectedBook by remember { mutableStateOf(SscCatalog.allBooks.first()) }
    var bookMenuExpanded by remember { mutableStateOf(false) }
    var examTitle by remember { mutableStateOf("SSC Model Test") }
    var daysOffset by remember { mutableIntStateOf(3) }
    var targetScore by remember { mutableFloatStateOf(85f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule SSC Exam") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                    OutlinedButton(
                        onClick = { bookMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_schedule_subject_picker"),
                    ) {
                        Text("${selectedBook.titleBn} (${selectedBook.titleEn})")
                    }
                    DropdownMenu(expanded = bookMenuExpanded, onDismissRequest = { bookMenuExpanded = false }) {
                        SscCatalog.allBooks.forEach { book ->
                            DropdownMenuItem(
                                text = { Text("${book.titleBn} (${book.titleEn})") },
                                onClick = {
                                    selectedBook = book
                                    bookMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it.take(100) },
                    label = { Text("Exam Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_schedule_title_input"),
                )

                Text("Exam Date (from today)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Today", 1 to "Tomorrow", 3 to "+3d", 7 to "+7d", 14 to "+14d").forEach { (d, lbl) ->
                        Surface(
                            color = if (daysOffset == d) IndigoContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { daysOffset = d },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (daysOffset == d) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Column {
                    Text(
                        text = "Target Score: ${targetScore.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = targetScore,
                        onValueChange = { targetScore = it },
                        valueRange = 40f..100f,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysOffset) }
                    onSave(
                        selectedBook.id,
                        selectedBook.titleBn,
                        examTitle.ifBlank { "${selectedBook.titleEn} Exam" },
                        cal.timeInMillis,
                        targetScore.roundToInt().toLong(),
                        null,
                    )
                },
                modifier = Modifier.testTag("dialog_schedule_save_button"),
            ) {
                Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditGoalDialog(
    currentGoalMinutes: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var goalMinutes by remember { mutableFloatStateOf(currentGoalMinutes.toFloat().coerceIn(30f, 600f)) }
    val rounded = ((goalMinutes / 15f).roundToInt() * 15).coerceIn(15, 720)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Study Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${rounded / 60} hours ${rounded % 60} minutes per day",
                    style = MaterialTheme.typography.titleLarge,
                    color = IndigoPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = goalMinutes,
                    onValueChange = { goalMinutes = it },
                    valueRange = 30f..600f,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(rounded.toLong()) },
                modifier = Modifier.testTag("dialog_goal_save_button"),
            ) {
                Text("Update Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
