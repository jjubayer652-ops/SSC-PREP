package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BookContent
import com.example.model.CqItem
import com.example.model.McqItem
import com.example.model.SqItem
import com.example.model.SscBookMeta
import com.example.model.SscCatalog
import com.example.model.UiState
import com.example.model.WrittenSuggestionItem
import com.example.ui.components.QuestionDiagramView
import com.example.ui.components.QuestionTableCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.OutlineSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.WarningAmber

private enum class HubTab(val label: String) {
    PRACTICE("Practice"),
    EXAM("Timed Exam"),
    SUGGESTIONS("Suggestions"),
}

private enum class PracticeFilter(val label: String) {
    ALL("All MCQs"),
    HIGH_PRIORITY("★★★ Priority"),
    WITH_DIAGRAMS("With Pictures"),
    SQ_PRACTICE("Short Qs (SQ)"),
}

private enum class SuggestionCategory(val label: String) {
    PRIORITY_MCQ("★★★ MCQs"),
    CREATIVE_CQ("Creative (CQ)"),
    WRITTEN("Written / Vocab"),
}

@Composable
fun SubjectHubScreen(
    bookId: String,
    studentName: String,
    contentState: UiState<BookContent>,
    onBack: () -> Unit,
    onRecordExamResult: (subjectId: String, subjectTitle: String, correct: Int, total: Int, durationSeconds: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val bookMeta = remember(bookId) { SscCatalog.findById(bookId) }
    var activeTab by remember(bookId) { mutableStateOf(HubTab.PRACTICE) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
        ) {
            // Top Book Banner
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("subject_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.cd_back),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bookMeta.titleBn,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${bookMeta.titleEn} · Exam & Suggestions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = bookMeta.accentColor,
                            )
                        }
                    }

                    TabRow(selectedTabIndex = activeTab.ordinal) {
                        HubTab.entries.forEach { tab ->
                            Tab(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                modifier = Modifier.testTag("hub_tab_${tab.name.lowercase()}"),
                                text = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                                icon = {
                                    Icon(
                                        imageVector = when (tab) {
                                            HubTab.PRACTICE -> Icons.Filled.Quiz
                                            HubTab.EXAM -> Icons.Filled.Timer
                                            HubTab.SUGGESTIONS -> Icons.Filled.AutoAwesome
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            when (contentState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = bookMeta.accentColor)
                            Text("Loading ${bookMeta.titleEn} Exam & Suggestions...")
                        }
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(contentState.message, color = DangerRed)
                    }
                }

                is UiState.Success -> {
                    val content = contentState.data
                    when (activeTab) {
                        HubTab.PRACTICE -> PracticeModePane(
                            bookMeta = bookMeta,
                            content = content,
                            modifier = Modifier.weight(1f),
                        )

                        HubTab.EXAM -> TimedExamPane(
                            studentName = studentName,
                            bookMeta = bookMeta,
                            content = content,
                            onRecordExamResult = { correct, total, duration ->
                                onRecordExamResult(bookMeta.id, bookMeta.titleBn, correct, total, duration)
                            },
                            modifier = Modifier.weight(1f),
                        )

                        HubTab.SUGGESTIONS -> SuggestionsPane(
                            bookMeta = bookMeta,
                            content = content,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeModePane(
    bookMeta: SscBookMeta,
    content: BookContent,
    modifier: Modifier = Modifier,
) {
    var filter by remember(bookMeta.id) { mutableStateOf(PracticeFilter.ALL) }
    var mcqIdx by remember(bookMeta.id, filter) { mutableIntStateOf(0) }
    val selectedOptionById = remember(bookMeta.id) { mutableStateMapOf<String, Int>() }
    var sqIdx by remember(bookMeta.id) { mutableIntStateOf(0) }
    var showSqAnswer by remember(bookMeta.id, sqIdx) { mutableStateOf(false) }

    val availableFilters = remember(content) {
        buildList {
            add(PracticeFilter.ALL)
            add(PracticeFilter.HIGH_PRIORITY)
            if (content.mcqs.any { !it.diagramId.isNullOrBlank() && content.diagrams.containsKey(it.diagramId) }) {
                add(PracticeFilter.WITH_DIAGRAMS)
            }
            if (content.sqs.isNotEmpty()) add(PracticeFilter.SQ_PRACTICE)
        }
    }

    val filteredMcqs = remember(content.mcqs, filter) {
        when (filter) {
            PracticeFilter.ALL -> content.mcqs
            PracticeFilter.HIGH_PRIORITY -> content.mcqs.filter { it.importance >= 3 }.ifEmpty { content.mcqs }
            PracticeFilter.WITH_DIAGRAMS -> content.mcqs.filter { !it.diagramId.isNullOrBlank() && content.diagrams.containsKey(it.diagramId) }
            PracticeFilter.SQ_PRACTICE -> emptyList()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(availableFilters) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                    modifier = Modifier.testTag("practice_filter_${f.name.lowercase()}"),
                )
            }
        }

        if (filter == PracticeFilter.SQ_PRACTICE) {
            val sqs = content.sqs
            if (sqs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No short questions in this subject.")
                }
            } else {
                val item = sqs[sqIdx.coerceIn(0, sqs.lastIndex)]
                SqPracticeView(
                    item = item,
                    index = sqIdx,
                    total = sqs.size,
                    showAnswer = showSqAnswer,
                    bookMeta = bookMeta,
                    svgMarkup = item.diagramId?.let { content.diagrams[it] },
                    onToggleAnswer = { showSqAnswer = !showSqAnswer },
                    onPrev = { if (sqIdx > 0) sqIdx -= 1 },
                    onNext = { if (sqIdx < sqs.lastIndex) sqIdx += 1 },
                    modifier = Modifier.weight(1f),
                )
            }
        } else if (filteredMcqs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching questions found.")
            }
        } else {
            val safeIdx = mcqIdx.coerceIn(0, filteredMcqs.lastIndex)
            val mcq = filteredMcqs[safeIdx]
            val chosen = selectedOptionById[mcq.id]

            McqPracticeCardView(
                item = mcq,
                index = safeIdx,
                total = filteredMcqs.size,
                selectedOption = chosen,
                bookMeta = bookMeta,
                svgMarkup = mcq.diagramId?.let { content.diagrams[it] },
                onSelectOption = { opt -> selectedOptionById[mcq.id] = opt },
                onPrev = { if (safeIdx > 0) mcqIdx = safeIdx - 1 },
                onNext = { if (safeIdx < filteredMcqs.lastIndex) mcqIdx = safeIdx + 1 },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun McqPracticeCardView(
    item: McqItem,
    index: Int,
    total: Int,
    selectedOption: Int?,
    bookMeta: SscBookMeta,
    svgMarkup: String?,
    onSelectOption: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = item.id) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(color = bookMeta.containerColor, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "MCQ ${index + 1} / $total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = bookMeta.accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            if (item.importance >= 3) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(3) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (item.boards.isNotEmpty()) {
                            Text(
                                text = item.boards.take(3).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (!item.stemPrefix.isNullOrBlank()) {
                            Text(
                                text = item.stemPrefix,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            text = item.question,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )

                        // PRACTICE MODE: Circle-to-rounded reveal + subject SVG animation!
                        if (!svgMarkup.isNullOrBlank()) {
                            QuestionDiagramView(
                                svgMarkup = svgMarkup,
                                animStyle = bookMeta.animStyle,
                                animateInPracticeMode = true,
                                accentColor = bookMeta.accentColor,
                            )
                        }

                        if (item.table != null) {
                            QuestionTableCard(table = item.table, accentColor = bookMeta.accentColor)
                        }

                        item.options.forEachIndexed { optIdx, text ->
                            val isSelected = selectedOption == optIdx
                            val isCorrect = item.answerIndex == optIdx
                            val answered = selectedOption != null

                            val bg = when {
                                answered && isCorrect -> SuccessSoft
                                answered && isSelected && !isCorrect -> DangerSoft
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                            val border = when {
                                answered && isCorrect -> SuccessGreen
                                answered && isSelected && !isCorrect -> DangerRed
                                else -> OutlineSoft
                            }
                            val letter = listOf("ক", "খ", "গ", "ঘ").getOrElse(optIdx) { ('A' + optIdx).toString() }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectOption(optIdx) }
                                    .testTag("practice_option_$optIdx"),
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                border = BorderStroke(1.5.dp, border),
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
                                            .background(
                                                when {
                                                    answered && isCorrect -> SuccessGreen
                                                    answered && isSelected && !isCorrect -> DangerRed
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (answered && (isCorrect || isSelected)) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (answered && isCorrect) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Correct", tint = SuccessGreen)
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = selectedOption != null && item.explanation.isNotBlank()) {
                            Surface(
                                color = bookMeta.containerColor.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = bookMeta.accentColor)
                                    Text(
                                        text = item.explanation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    enabled = index > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("practice_prev_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Previous")
                }

                Button(
                    onClick = onNext,
                    enabled = index < total - 1,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("practice_next_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = bookMeta.accentColor),
                ) {
                    Text("Next Question")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun SqPracticeView(
    item: SqItem,
    index: Int,
    total: Int,
    showAnswer: Boolean,
    bookMeta: SscBookMeta,
    svgMarkup: String?,
    onToggleAnswer: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = item.id) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Short Question ${index + 1} / $total",
                            style = MaterialTheme.typography.labelLarge,
                            color = bookMeta.accentColor,
                        )
                        if (item.boards.isNotEmpty()) {
                            Text(
                                text = item.boards.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = item.question,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!svgMarkup.isNullOrBlank()) {
                            QuestionDiagramView(
                                svgMarkup = svgMarkup,
                                animStyle = bookMeta.animStyle,
                                animateInPracticeMode = true,
                                accentColor = bookMeta.accentColor,
                            )
                        }
                        if (item.table != null) {
                            QuestionTableCard(table = item.table, accentColor = bookMeta.accentColor)
                        }
                        Button(
                            onClick = onToggleAnswer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sq_toggle_answer_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = bookMeta.containerColor, contentColor = bookMeta.accentColor),
                        ) {
                            Text(if (showAnswer) "Hide Solution" else "Show Solution")
                        }
                        AnimatedVisibility(visible = showAnswer) {
                            Surface(
                                color = SuccessSoft.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = item.answer,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    enabled = index > 0,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Previous")
                }
                Button(
                    onClick = onNext,
                    enabled = index < total - 1,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = bookMeta.accentColor),
                ) {
                    Text("Next")
                }
            }
        }
    }
}

@Composable
private fun SuggestionsPane(
    bookMeta: SscBookMeta,
    content: BookContent,
    modifier: Modifier = Modifier,
) {
    val categories = remember(content) {
        buildList {
            if (content.cqs.isNotEmpty()) add(SuggestionCategory.CREATIVE_CQ)
            add(SuggestionCategory.PRIORITY_MCQ)
            if (content.writtenSuggestions.isNotEmpty()) add(SuggestionCategory.WRITTEN)
        }
    }
    var activeCat by remember(bookMeta.id) { mutableStateOf(categories.first()) }
    val priorityMcqs = remember(content.mcqs) {
        content.mcqs.filter { it.importance >= 3 }.ifEmpty { content.mcqs }.take(80)
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(categories) { cat ->
                FilterChip(
                    selected = activeCat == cat,
                    onClick = { activeCat = cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.testTag("suggestion_cat_${cat.name.lowercase()}"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeCat) {
                SuggestionCategory.CREATIVE_CQ -> {
                    items(content.cqs, key = { it.id }) { cq ->
                        CqSuggestionCard(
                            cq = cq,
                            bookMeta = bookMeta,
                            svgMarkup = cq.diagramId?.let { content.diagrams[it] },
                        )
                    }
                }

                SuggestionCategory.PRIORITY_MCQ -> {
                    items(priorityMcqs, key = { it.id }) { mcq ->
                        PriorityMcqSummaryCard(mcq = mcq, bookMeta = bookMeta)
                    }
                }

                SuggestionCategory.WRITTEN -> {
                    items(content.writtenSuggestions, key = { it.id }) { ws ->
                        WrittenSuggestionCard(item = ws, bookMeta = bookMeta)
                    }
                }
            }
        }
    }
}

@Composable
private fun CqSuggestionCard(
    cq: CqItem,
    bookMeta: SscBookMeta,
    svgMarkup: String?,
) {
    var expanded by remember(cq.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(color = bookMeta.containerColor, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = cq.boards.firstOrNull() ?: "Board Suggestion CQ",
                        style = MaterialTheme.typography.labelSmall,
                        color = bookMeta.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (cq.importance >= 3) {
                    Text("★★★", color = WarningAmber, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (cq.stem.isNotBlank()) {
                Text(
                    text = cq.stem,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
            }

            if (!svgMarkup.isNullOrBlank()) {
                QuestionDiagramView(
                    svgMarkup = svgMarkup,
                    animStyle = bookMeta.animStyle,
                    animateInPracticeMode = true,
                    accentColor = bookMeta.accentColor,
                )
            }

            if (cq.table != null) {
                QuestionTableCard(table = cq.table, accentColor = bookMeta.accentColor)
            }

            cq.subQuestions.forEach { sub ->
                Text(
                    text = "(${sub.label}) ${sub.question}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .testTag("cq_toggle_${cq.id}"),
                color = bookMeta.containerColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (expanded) "Hide Answers" else "View ক-খ-গ-ঘ Solutions",
                        style = MaterialTheme.typography.labelLarge,
                        color = bookMeta.accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = bookMeta.accentColor,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cq.subQuestions.forEach { sub ->
                        if (sub.answer.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "(${sub.label}) উত্তর: ${sub.answer}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriorityMcqSummaryCard(mcq: McqItem, bookMeta: SscBookMeta) {
    val correctText = mcq.options.getOrNull(mcq.answerIndex) ?: ""
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (mcq.boards.isNotEmpty()) {
                Text(
                    text = mcq.boards.take(2).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = bookMeta.accentColor,
                )
            }
            Text(text = mcq.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Surface(color = SuccessSoft, shape = RoundedCornerShape(10.dp)) {
                Text(
                    text = "উত্তর: $correctText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SuccessGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            if (mcq.explanation.isNotBlank()) {
                Text(
                    text = mcq.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WrittenSuggestionCard(item: WrittenSuggestionItem, bookMeta: SscBookMeta) {
    var expanded by remember(item.id) { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.chapterName,
                        style = MaterialTheme.typography.labelSmall,
                        color = bookMeta.accentColor,
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (item.content.isNotBlank()) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                    )
                }
            }
            if (item.boards.isNotEmpty()) {
                Text(
                    text = item.boards.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded && item.content.isNotBlank()) {
                Surface(
                    color = bookMeta.containerColor.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}
