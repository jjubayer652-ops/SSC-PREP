package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BookContent
import com.example.model.McqItem
import com.example.model.SscBookMeta
import com.example.model.SscCatalog
import com.example.ui.components.CongratulationsCelebrationCard
import com.example.ui.components.QuestionDiagramView
import com.example.ui.components.QuestionTableCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.OutlineSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import kotlinx.coroutines.delay
import java.util.Locale

private enum class ExamStage {
    SETUP,
    RUNNING,
    FINISHED,
}

@Composable
fun TimedExamPane(
    studentName: String,
    bookMeta: SscBookMeta,
    content: BookContent,
    onRecordExamResult: (correct: Int, total: Int, durationSeconds: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var stage by remember(bookMeta.id) { mutableStateOf(ExamStage.SETUP) }
    var selectedCount by remember(bookMeta.id) { mutableIntStateOf(minOf(25, content.mcqs.size.coerceAtLeast(1))) }
    var selectedMinutes by remember(bookMeta.id) { mutableIntStateOf(20) }

    var examQuestions by remember(bookMeta.id) { mutableStateOf<List<McqItem>>(emptyList()) }
    val selectedAnswers = remember(bookMeta.id) { mutableStateMapOf<Int, Int>() }
    var currentIndex by remember(bookMeta.id) { mutableIntStateOf(0) }
    var secondsLeft by remember(bookMeta.id) { mutableLongStateOf(0L) }
    var totalDurationSeconds by remember(bookMeta.id) { mutableLongStateOf(0L) }
    var elapsedTakenSeconds by remember(bookMeta.id) { mutableLongStateOf(0L) }

    fun finishExam() {
        if (stage != ExamStage.RUNNING) return
        val taken = (totalDurationSeconds - secondsLeft).coerceAtLeast(1L)
        elapsedTakenSeconds = taken
        val correct = examQuestions.indices.count { i ->
            selectedAnswers[i] == examQuestions[i].answerIndex
        }
        stage = ExamStage.FINISHED
        onRecordExamResult(correct, examQuestions.size.coerceAtLeast(1), taken)
    }

    LaunchedEffect(stage) {
        if (stage == ExamStage.RUNNING) {
            while (secondsLeft > 0L && stage == ExamStage.RUNNING) {
                delay(1000L)
                secondsLeft -= 1L
            }
            if (secondsLeft <= 0L && stage == ExamStage.RUNNING) {
                finishExam()
            }
        }
    }

    if (content.mcqs.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No MCQ questions available for timed exam yet.")
        }
        return
    }

    when (stage) {
        ExamStage.SETUP -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                text = "${bookMeta.titleBn} · Timed Exam",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Exam Mode keeps diagrams completely static so you stay 100% focused under high-stakes conditions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Number of Questions", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(10, 25, 30, 50).filter { it <= content.mcqs.size || it == 10 }.forEach { count ->
                                        val actual = count.coerceAtMost(content.mcqs.size)
                                        val isSelected = selectedCount == actual
                                        Surface(
                                            color = if (isSelected) bookMeta.accentColor else bookMeta.containerColor,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedCount = actual }
                                                .testTag("exam_count_$actual"),
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "$actual Qs",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isSelected) Color.White else bookMeta.accentColor,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Duration (Minutes)", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(10, 20, 30, 45).forEach { mins ->
                                        val isSelected = selectedMinutes == mins
                                        Surface(
                                            color = if (isSelected) IndigoPrimary else IndigoContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedMinutes = mins }
                                                .testTag("exam_duration_$mins"),
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${mins}m",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isSelected) Color.White else IndigoPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val pool = content.mcqs.sortedByDescending { it.importance }
                                    val chosen = pool.shuffled().take(selectedCount.coerceIn(1, pool.size))
                                    examQuestions = chosen
                                    selectedAnswers.clear()
                                    currentIndex = 0
                                    totalDurationSeconds = selectedMinutes * 60L
                                    secondsLeft = totalDurationSeconds
                                    stage = ExamStage.RUNNING
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("start_timed_exam_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = bookMeta.accentColor),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Timed Exam", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }

        ExamStage.RUNNING -> {
            val q = examQuestions[currentIndex]
            val mins = secondsLeft / 60
            val secs = secondsLeft % 60
            val timeStr = String.format(Locale.US, "%02d:%02d", mins, secs)

            Column(modifier = modifier.fillMaxSize()) {
                // Focus Exam Top Status Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Question ${currentIndex + 1} / ${examQuestions.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                color = if (secondsLeft <= 60L) DangerSoft else IndigoContainer,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Timer,
                                        contentDescription = null,
                                        tint = if (secondsLeft <= 60L) DangerRed else IndigoPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = timeStr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (secondsLeft <= 60L) DangerRed else IndigoPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (selectedAnswers.size.toFloat() / examQuestions.size.coerceAtLeast(1).toFloat()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = bookMeta.accentColor,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(examQuestions) { idx, _ ->
                                val answered = selectedAnswers.containsKey(idx)
                                val isCurrent = idx == currentIndex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCurrent -> bookMeta.accentColor
                                                answered -> IndigoContainer
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        )
                                        .clickable { currentIndex = idx },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isCurrent -> Color.White
                                            answered -> IndigoPrimary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (!q.stemPrefix.isNullOrBlank()) {
                                    Text(
                                        text = q.stemPrefix,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = q.question,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )

                                // EXAM MODE: ZERO ANIMATIONS ON DIAGRAMS FOR FOCUS
                                val svg = q.diagramId?.let { content.diagrams[it] }
                                if (!svg.isNullOrBlank()) {
                                    QuestionDiagramView(
                                        svgMarkup = svg,
                                        animStyle = bookMeta.animStyle,
                                        animateInPracticeMode = false,
                                        accentColor = bookMeta.accentColor,
                                    )
                                }

                                if (q.table != null) {
                                    QuestionTableCard(table = q.table, accentColor = bookMeta.accentColor)
                                }

                                q.options.forEachIndexed { optIdx, optionText ->
                                    val chosen = selectedAnswers[currentIndex] == optIdx
                                    val letter = listOf("ক", "খ", "গ", "ঘ").getOrElse(optIdx) { ('A' + optIdx).toString() }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedAnswers[currentIndex] = optIdx }
                                            .testTag("exam_option_${currentIndex}_$optIdx"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (chosen) IndigoContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        border = BorderStroke(
                                            width = if (chosen) 2.dp else 1.dp,
                                            color = if (chosen) IndigoPrimary else OutlineSoft,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(if (chosen) IndigoPrimary else MaterialTheme.colorScheme.surface),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = letter,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Text(
                                                text = optionText,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Navigation & Submit Bar
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (currentIndex > 0) currentIndex -= 1 },
                            enabled = currentIndex > 0,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("exam_prev_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                        }

                        if (currentIndex < examQuestions.lastIndex) {
                            FilledTonalButton(
                                onClick = { currentIndex += 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("exam_next_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Next")
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        }

                        Button(
                            onClick = { finishExam() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exam_submit_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Submit (${selectedAnswers.size}/${examQuestions.size})")
                        }
                    }
                }
            }
        }

        ExamStage.FINISHED -> {
            val total = examQuestions.size.coerceAtLeast(1)
            val correct = examQuestions.indices.count { i -> selectedAnswers[i] == examQuestions[i].answerIndex }
            val percentage = ((correct * 100.0) / total).toInt().coerceIn(0, 100)
            val gpa = SscCatalog.computeGpaLabel(percentage)

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (percentage >= 70) {
                    item {
                        CongratulationsCelebrationCard(
                            studentName = studentName,
                            subjectTitle = bookMeta.titleBn,
                            percentage = percentage,
                            gpaLabel = gpa,
                        )
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (percentage >= 70) "Congratulations! Great Score!" else "Exam Completed · Keep Practicing!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (percentage >= 70) SuccessGreen else IndigoPrimary,
                            )
                            Text(
                                text = "Score: $correct / $total ($percentage%) · Grade: $gpa · Time: ${elapsedTakenSeconds / 60}m ${elapsedTakenSeconds % 60}s",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Button(
                                onClick = { stage = ExamStage.SETUP },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("exam_retake_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Take Another Exam")
                            }
                        }
                    }
                }

                item {
                    Text("Answer Review", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }

                itemsIndexed(examQuestions) { idx, item ->
                    val chosen = selectedAnswers[idx]
                    val isCorrect = chosen == item.answerIndex
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCorrect) SuccessSoft.copy(alpha = 0.5f) else DangerSoft.copy(alpha = 0.45f)
                        ),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${idx + 1}. ${item.question}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val correctText = item.options.getOrNull(item.answerIndex) ?: ""
                            val chosenText = chosen?.let { item.options.getOrNull(it) } ?: "Skipped"
                            Text(
                                text = "Your answer: $chosenText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCorrect) SuccessGreen else DangerRed,
                            )
                            if (!isCorrect) {
                                Text(
                                    text = "Correct answer: $correctText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (item.explanation.isNotBlank()) {
                                Text(
                                    text = item.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
