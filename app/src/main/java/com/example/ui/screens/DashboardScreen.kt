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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ExamResult
import com.example.model.ExamSchedule
import com.example.model.SscBookMeta
import com.example.model.SscCatalog
import com.example.model.StudyLog
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.CongratulationsCelebrationCard
import com.example.ui.components.ThreeDProgressHeroCard
import com.example.ui.components.WeeklyStudyChart
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun DashboardScreen(
    profileState: UiState<UserProfile?>,
    studyLogsState: UiState<List<StudyLog>>,
    schedulesState: UiState<List<ExamSchedule>>,
    resultsState: UiState<List<ExamResult>>,
    timerRunning: Boolean,
    timerElapsedSeconds: Long,
    timerSubjectId: String,
    onSelectTimerSubject: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onSaveTimerSession: () -> Unit,
    onOpenBook: (String) -> Unit,
    onGoToBooks: () -> Unit,
    onGoToTracker: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data
    val logs = (studyLogsState as? UiState.Success)?.data ?: emptyList()
    val schedules = (schedulesState as? UiState.Success)?.data ?: emptyList()
    val results = (resultsState as? UiState.Success)?.data ?: emptyList()

    val studentName = profile?.displayName ?: "SSC Student"
    val goalMinutes = profile?.dailyGoalMinutes ?: 240L
    val todayKey = remember { MainViewModel.todayDateKey() }
    val todayMinutes = remember(logs, todayKey) {
        logs.filter { it.dateKey == todayKey }.sumOf { it.minutes }
    }
    val avgPct = remember(results) {
        if (results.isEmpty()) 0 else (results.sumOf { it.percentage } / results.size).toInt()
    }
    val latestGoodResult = remember(results) {
        results.firstOrNull { it.percentage >= 70L }
    }
    val weeklyData = remember(logs) { buildLast7DaysData(logs) }
    val upcomingSchedules = remember(schedules) {
        schedules.filter { !it.completed }.take(3)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                DashboardHeader(
                    studentName = studentName,
                    photoUrl = profile?.photoUrl,
                    onSignOut = onSignOut,
                )
            }

            item {
                ThreeDProgressHeroCard(
                    studentName = studentName,
                    todayMinutes = todayMinutes,
                    goalMinutes = goalMinutes,
                    examsCompleted = results.size,
                    averagePercentage = avgPct,
                )
            }

            if (latestGoodResult != null) {
                item {
                    CongratulationsCelebrationCard(
                        studentName = studentName,
                        subjectTitle = latestGoodResult.subjectTitle,
                        percentage = latestGoodResult.percentage.toInt(),
                        gpaLabel = latestGoodResult.gpaLabel,
                    )
                }
            }

            item {
                QuickTimerCard(
                    timerRunning = timerRunning,
                    elapsedSeconds = timerElapsedSeconds,
                    subjectId = timerSubjectId,
                    onSelectSubject = onSelectTimerSubject,
                    onToggleTimer = onToggleTimer,
                    onSaveSession = onSaveTimerSession,
                    onOpenTracker = onGoToTracker,
                )
            }

            item {
                SectionHeader(
                    title = "SSC Books · Exam & Suggestions",
                    actionLabel = "All 11 Books",
                    onAction = onGoToBooks,
                    testTag = "see_all_books_button",
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(SscCatalog.allBooks, key = { it.id }) { book ->
                        QuickBookCard(book = book, onClick = { onOpenBook(book.id) })
                    }
                }
            }

            item {
                WeeklyStudyChart(dailyMinutes = weeklyData, goalMinutes = goalMinutes)
            }

            item {
                SectionHeader(
                    title = "Upcoming Exam Schedule",
                    actionLabel = "Manage",
                    onAction = onGoToTracker,
                    testTag = "manage_schedule_button",
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (upcomingSchedules.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No upcoming exams yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Add your SSC mock or school exam dates to get countdown reminders.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            FilledTonalButton(
                                onClick = onGoToTracker,
                                modifier = Modifier.testTag("add_exam_empty_cta"),
                            ) {
                                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        upcomingSchedules.forEach { schedule ->
                            UpcomingExamRow(
                                schedule = schedule,
                                onPracticeClick = { onOpenBook(schedule.subjectId) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DashboardHeader(
    studentName: String,
    photoUrl: String?,
    onSignOut: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Student profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(IndigoContainer),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = studentName.firstOrNull()?.uppercase() ?: "S",
                        style = MaterialTheme.typography.titleLarge,
                        color = IndigoPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column {
                Text(
                    text = "Hello, $studentName",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "SSC 2027 · Stay consistent every day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(
            onClick = onSignOut,
            modifier = Modifier
                .size(48.dp)
                .testTag("sign_out_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = stringResource(id = R.string.sign_out),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuickTimerCard(
    timerRunning: Boolean,
    elapsedSeconds: Long,
    subjectId: String,
    onSelectSubject: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onSaveSession: () -> Unit,
    onOpenTracker: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeBook = SscCatalog.findById(subjectId)
    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = Icons.Filled.Timer, contentDescription = null, tint = MintSecondary)
                    }
                    Column {
                        Text("Study Focus Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Box {
                            Text(
                                text = "${activeBook.titleBn} ▾",
                                style = MaterialTheme.typography.labelLarge,
                                color = activeBook.accentColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { expanded = true }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("timer_subject_selector"),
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
                }

                Text(
                    text = formatted,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (timerRunning) MintSecondary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_timer_toggle_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timerRunning) WarningAmber else IndigoPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (timerRunning) "Pause" else if (elapsedSeconds > 0) "Resume" else "Start Study")
                }

                if (elapsedSeconds > 0) {
                    FilledTonalButton(
                        onClick = onSaveSession,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dashboard_timer_save_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(imageVector = Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Log")
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenTracker,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dashboard_log_manual_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Hours")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBookCard(
    book: SscBookMeta,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("quick_book_${book.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = book.containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(book.accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = book.titleBn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = book.titleEn,
                style = MaterialTheme.typography.labelSmall,
                color = book.accentColor,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Exam & Suggestions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = book.accentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun UpcomingExamRow(
    schedule: ExamSchedule,
    onPracticeClick: () -> Unit,
) {
    val book = SscCatalog.findById(schedule.subjectId)
    val daysLeft = remember(schedule.examDateEpochMs) {
        val diff = schedule.examDateEpochMs - System.currentTimeMillis()
        TimeUnit.MILLISECONDS.toDays(diff).coerceAtLeast(0L)
    }
    val dateLabel = remember(schedule.examDateEpochMs) {
        SimpleDateFormat("dd MMM", Locale.US).format(Date(schedule.examDateEpochMs))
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
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = book.containerColor,
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (schedule.completed) Icons.Filled.CheckCircle else Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = if (schedule.completed) SuccessGreen else book.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (daysLeft == 0L) "Today" else "${daysLeft}d",
                        style = MaterialTheme.typography.labelLarge,
                        color = book.accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = schedule.examTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${schedule.subjectTitle} · $dateLabel · Target ${schedule.targetScore}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FilledTonalButton(
                onClick = onPracticeClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("upcoming_practice_${schedule.subjectId}"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Practice")
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAction)
                .testTag(testTag),
            color = IndigoContainer,
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = IndigoPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

private fun buildLast7DaysData(logs: List<StudyLog>): List<Pair<String, Long>> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val totalsByDate = logs.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.minutes } }

    return (6 downTo 0).map { daysAgo ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        val key = keyFmt.format(cal.time)
        val label = dayFmt.format(cal.time)
        label to (totalsByDate[key] ?: 0L)
    }
}
