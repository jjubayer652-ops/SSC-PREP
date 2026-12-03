package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "SSC Student",
    val photoUrl: String? = null,
    val dailyGoalMinutes: Long = 240L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectTitle: String = "",
    val dateKey: String = "",
    val minutes: Long = 0L,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectTitle: String = "",
    val examTitle: String = "",
    val examDateEpochMs: Long = 0L,
    val targetScore: Long = 80L,
    val completed: Boolean = false,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectTitle: String = "",
    val mode: String = "EXAM",
    val correctCount: Long = 0L,
    val totalCount: Long = 0L,
    val percentage: Long = 0L,
    val durationSeconds: Long = 0L,
    val gpaLabel: String = "A+",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
