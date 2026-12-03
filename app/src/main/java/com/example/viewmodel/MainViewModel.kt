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
    private val firestoreRepo: StudentFirestoreRepository,
    private val assetRepo: SscAssetRepository,
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> = firestoreRepo.observeUserProfile()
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

    val studyLogsState: StateFlow<UiState<List<StudyLog>>> = firestoreRepo.observeStudyLogs()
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

    val examSchedulesState: StateFlow<UiState<List<ExamSchedule>>> = firestoreRepo.observeExamSchedules()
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

    val examResultsState: StateFlow<UiState<List<ExamResult>>> = firestoreRepo.observeExamResults()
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
        val user = Firebase.auth.currentUser
        if (user != null && user.uid == currentUserId) {
            viewModelScope.launch {
                firestoreRepo.ensureUserProfile(
                    displayName = user.displayName ?: "SSC Student",
                    photoUrl = user.photoUrl?.toString(),
                )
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
        viewModelScope.launch {
            val res = firestoreRepo.updateDailyGoal(minutes)
            _snackbarMessage.value = if (res.isSuccess) {
                "Daily study target updated to ${minutes / 60}h ${minutes % 60}m"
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
        viewModelScope.launch {
            val res = firestoreRepo.addStudyLog(subjectId, subjectTitle, dateKey, minutes, notes)
            _snackbarMessage.value = if (res.isSuccess) {
                "Logged $minutes min for $subjectTitle"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save study log"
            }
        }
    }

    fun deleteStudyLog(logId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteStudyLog(logId)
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
        viewModelScope.launch {
            val res = firestoreRepo.addExamSchedule(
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
        viewModelScope.launch {
            val res = firestoreRepo.toggleScheduleCompleted(scheduleId, completed)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update schedule"
            }
        }
    }

    fun deleteExamSchedule(scheduleId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteExamSchedule(scheduleId)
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
        viewModelScope.launch {
            val res = firestoreRepo.saveExamResult(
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
