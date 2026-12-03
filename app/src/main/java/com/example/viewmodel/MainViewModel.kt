package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SscAssetRepository
import com.example.data.StudentFirestoreRepository
import com.example.model.BookContent
import com.example.model.ExamResult
import com.example.model.ExamSchedule
import com.example.model.SscCatalog
import com.example.model.StudyLog
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MainTab {
    DASHBOARD,
    BOOKS,
    TRACKER,
}

class MainViewModel(
    private val currentUserId: String,
    private val firestoreRepo: StudentFirestoreRepository?,
    private val assetRepo: SscAssetRepository,
) : ViewModel() {

    private val localProfileFlow = MutableStateFlow(
        UserProfile(userId = currentUserId, displayName = "SSC Student", dailyGoalMinutes = 240L)
    )
    private val localStudyLogsFlow = MutableStateFlow<List<StudyLog>>(emptyList())
    private val localSchedulesFlow = MutableStateFlow<List<ExamSchedule>>(emptyList())
    private val localResultsFlow = MutableStateFlow<List<ExamResult>>(emptyList())

    val userProfileState: StateFlow<UiState<UserProfile?>> = (
        firestoreRepo?.observeUserProfile() ?: localProfileFlow
        )
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val studyLogsState: StateFlow<UiState<List<StudyLog>>> = (
        firestoreRepo?.observeStudyLogs() ?: localStudyLogsFlow
        )
        .map<List<StudyLog>, UiState<List<StudyLog>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            emit(UiState.Error(root.message ?: "Failed to load study logs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val examSchedulesState: StateFlow<UiState<List<ExamSchedule>>> = (
        firestoreRepo?.observeExamSchedules() ?: localSchedulesFlow
        )
        .map<List<ExamSchedule>, UiState<List<ExamSchedule>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            emit(UiState.Error(root.message ?: "Failed to load exam schedules"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val examResultsState: StateFlow<UiState<List<ExamResult>>> = (
        firestoreRepo?.observeExamResults() ?: localResultsFlow
        )
        .map<List<ExamResult>, UiState<List<ExamResult>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            emit(UiState.Error(root.message ?: "Failed to load exam results"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedTab = MutableStateFlow(MainTab.DASHBOARD)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _activeBookId = MutableStateFlow<String?>(null)
    val activeBookId: StateFlow<String?> = _activeBookId.asStateFlow()

    private val _bookContentState = MutableStateFlow<UiState<BookContent>>(UiState.Loading)
    val bookContentState: StateFlow<UiState<BookContent>> = _bookContentState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Live Study Timer State
    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _timerElapsedSeconds = MutableStateFlow(0L)
    val timerElapsedSeconds: StateFlow<Long> = _timerElapsedSeconds.asStateFlow()

    private val _timerSubjectId = MutableStateFlow("general_math")
    val timerSubjectId: StateFlow<String> = _timerSubjectId.asStateFlow()

    private var timerJob: Job? = null

    init {
        if (firestoreRepo != null) {
            val user = try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
            if (user != null && user.uid == currentUserId) {
                viewModelScope.launch {
                    firestoreRepo.ensureUserProfile(
                        displayName = user.displayName ?: "SSC Student",
                        photoUrl = user.photoUrl?.toString(),
                    )
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _activeBookId.value = null
        _selectedTab.value = tab
    }

    fun openBookDirectly(bookId: String) {
        _activeBookId.value = bookId
        _bookContentState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val content = assetRepo.loadBook(bookId)
                _bookContentState.value = UiState.Success(content)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bookContentState.value = UiState.Error(e.localizedMessage ?: "Failed to load book content")
            }
        }
    }

    fun closeBook() {
        _activeBookId.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun setTimerSubject(subjectId: String) {
        _timerSubjectId.value = subjectId
    }

    fun toggleTimer() {
        if (_timerRunning.value) {
            _timerRunning.value = false
            timerJob?.cancel()
            timerJob = null
        } else {
            _timerRunning.value = true
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _timerElapsedSeconds.value += 1L
                }
            }
        }
    }

    fun resetTimer() {
        _timerRunning.value = false
        timerJob?.cancel()
        timerJob = null
        _timerElapsedSeconds.value = 0L
    }

    fun saveTimerSession() {
        val secs = _timerElapsedSeconds.value
        val mins = ((secs + 59L) / 60L).coerceAtLeast(1L)
        val book = SscCatalog.findById(_timerSubjectId.value)
        resetTimer()
        addStudyLog(
            subjectId = book.id,
            subjectTitle = book.titleBn,
            dateKey = todayDateKey(),
            minutes = mins,
            notes = "Live Focus Timer (${secs / 60}m ${secs % 60}s)",
        )
    }

    fun updateDailyGoal(minutes: Long) {
        val clamped = minutes.coerceIn(15L, 720L)
        val repo = firestoreRepo
        if (repo == null) {
            localProfileFlow.value = localProfileFlow.value.copy(dailyGoalMinutes = clamped)
            _snackbarMessage.value = "Daily study target updated to ${clamped / 60}h ${clamped % 60}m"
            return
        }
        viewModelScope.launch {
            val res = repo.updateDailyGoal(clamped)
            _snackbarMessage.value = if (res.isSuccess) {
                "Daily study target updated to ${clamped / 60}h ${clamped % 60}m"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update daily target"
            }
        }
    }

    fun addStudyLog(
        subjectId: String,
        subjectTitle: String,
        dateKey: String,
        minutes: Long,
        notes: String?,
    ) {
        val repo = firestoreRepo
        if (repo == null) {
            val entry = StudyLog(
                id = "local_${System.currentTimeMillis()}",
                userId = currentUserId,
                subjectId = subjectId,
                subjectTitle = subjectTitle,
                dateKey = dateKey,
                minutes = minutes.coerceIn(1L, 720L),
                notes = notes,
            )
            localStudyLogsFlow.value = listOf(entry) + localStudyLogsFlow.value
            _snackbarMessage.value = "Logged ${entry.minutes} min for $subjectTitle"
            return
        }
        viewModelScope.launch {
            val res = repo.addStudyLog(subjectId, subjectTitle, dateKey, minutes, notes)
            _snackbarMessage.value = if (res.isSuccess) {
                "Logged $minutes min for $subjectTitle"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save study log"
            }
        }
    }

    fun deleteStudyLog(logId: String) {
        val repo = firestoreRepo
        if (repo == null) {
            localStudyLogsFlow.value = localStudyLogsFlow.value.filterNot { it.id == logId }
            return
        }
        viewModelScope.launch {
            val res = repo.deleteStudyLog(logId)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete log"
            }
        }
    }

    fun addExamSchedule(
        subjectId: String,
        subjectTitle: String,
        examTitle: String,
        examDateEpochMs: Long,
        targetScore: Long,
        notes: String?,
    ) {
        val repo = firestoreRepo
        if (repo == null) {
            val entry = ExamSchedule(
                id = "local_${System.currentTimeMillis()}",
                userId = currentUserId,
                subjectId = subjectId,
                subjectTitle = subjectTitle,
                examTitle = examTitle,
                examDateEpochMs = examDateEpochMs,
                targetScore = targetScore.coerceIn(1L, 100L),
                completed = false,
                notes = notes,
            )
            localSchedulesFlow.value = (localSchedulesFlow.value + entry).sortedBy { it.examDateEpochMs }
            _snackbarMessage.value = "Exam scheduled: $examTitle"
            return
        }
        viewModelScope.launch {
            val res = repo.addExamSchedule(
                subjectId = subjectId,
                subjectTitle = subjectTitle,
                examTitle = examTitle,
                examDateEpochMs = examDateEpochMs,
                targetScore = targetScore,
                notes = notes,
            )
            _snackbarMessage.value = if (res.isSuccess) {
                "Exam scheduled: $examTitle"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to schedule exam"
            }
        }
    }

    fun toggleScheduleCompleted(scheduleId: String, completed: Boolean) {
        val repo = firestoreRepo
        if (repo == null) {
            localSchedulesFlow.value = localSchedulesFlow.value.map {
                if (it.id == scheduleId) it.copy(completed = completed) else it
            }
            return
        }
        viewModelScope.launch {
            val res = repo.toggleScheduleCompleted(scheduleId, completed)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update schedule"
            }
        }
    }

    fun deleteExamSchedule(scheduleId: String) {
        val repo = firestoreRepo
        if (repo == null) {
            localSchedulesFlow.value = localSchedulesFlow.value.filterNot { it.id == scheduleId }
            return
        }
        viewModelScope.launch {
            val res = repo.deleteExamSchedule(scheduleId)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete schedule"
            }
        }
    }

    fun recordExamResult(
        subjectId: String,
        subjectTitle: String,
        mode: String,
        correctCount: Int,
        totalCount: Int,
        durationSeconds: Long,
    ) {
        val repo = firestoreRepo
        if (repo == null) {
            val safeTotal = totalCount.coerceIn(1, 500)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val pct = ((safeCorrect * 100.0) / safeTotal).toInt().coerceIn(0, 100)
            val entry = ExamResult(
                id = "local_${System.currentTimeMillis()}",
                userId = currentUserId,
                subjectId = subjectId,
                subjectTitle = subjectTitle,
                mode = if (mode == "PRACTICE") "PRACTICE" else "EXAM",
                correctCount = safeCorrect.toLong(),
                totalCount = safeTotal.toLong(),
                percentage = pct.toLong(),
                durationSeconds = durationSeconds.coerceIn(0L, 43200L),
                gpaLabel = SscCatalog.computeGpaLabel(pct),
            )
            localResultsFlow.value = listOf(entry) + localResultsFlow.value
            return
        }
        viewModelScope.launch {
            val res = repo.saveExamResult(
                subjectId = subjectId,
                subjectTitle = subjectTitle,
                mode = mode,
                correctCount = correctCount,
                totalCount = totalCount,
                durationSeconds = durationSeconds,
            )
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save exam score"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    companion object {
        fun todayDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
