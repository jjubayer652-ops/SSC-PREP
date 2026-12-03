package com.example.data

import android.content.Context
import com.example.model.ExamResult
import com.example.model.ExamSchedule
import com.example.model.SscCatalog
import com.example.model.StudyLog
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private fun resolveFirestoreDatabaseId(context: Context): String {
    val appCtx = context.applicationContext
    val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
    return if (resId != 0) appCtx.getString(resId) else "(default)"
}

class StudentFirestoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(resolveFirestoreDatabaseId(context))
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserProfile(displayName: String, photoUrl: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val cleanName = displayName.trim().take(80).ifBlank { "SSC Student" }
            val cleanPhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    if (cleanPhoto != null) put("photoUrl", cleanPhoto)
                    put("dailyGoalMinutes", 240L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", cleanName)
                    if (cleanPhoto != null) put("photoUrl", cleanPhoto)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateDailyGoal(minutes: Long): Result<Unit> {
        val clamped = minutes.coerceIn(15L, 720L)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "dailyGoalMinutes" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudyLogs(): Flow<List<StudyLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/studyLogs"
        emitAll(
            db.collection("users").document(uid).collection("studyLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addStudyLog(
        subjectId: String,
        subjectTitle: String,
        dateKey: String,
        minutes: Long,
        notes: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studyLogs"
        return try {
            val uid = requireUserId()
            val cleanSubjectId = subjectId.trim().take(40).ifBlank { "general_math" }
            val cleanTitle = subjectTitle.trim().take(80).ifBlank { "SSC Study" }
            val cleanDate = dateKey.trim()
            require(cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date key" }
            val clampedMinutes = minutes.coerceIn(1L, 720L)
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotBlank() }

            val docRef = db.collection("users").document(uid).collection("studyLogs").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("subjectId", cleanSubjectId)
                put("subjectTitle", cleanTitle)
                put("dateKey", cleanDate)
                put("minutes", clampedMinutes)
                if (cleanNotes != null) put("notes", cleanNotes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyLog(logId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studyLogs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Study log ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("studyLogs").document(logId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeExamSchedules(): Flow<List<ExamSchedule>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/examSchedules"
        emitAll(
            db.collection("users").document(uid).collection("examSchedules")
                .orderBy("examDateEpochMs", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addExamSchedule(
        subjectId: String,
        subjectTitle: String,
        examTitle: String,
        examDateEpochMs: Long,
        targetScore: Long,
        notes: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/examSchedules"
        return try {
            val uid = requireUserId()
            val cleanSubjectId = subjectId.trim().take(40).ifBlank { "general_math" }
            val cleanSubjectTitle = subjectTitle.trim().take(80).ifBlank { "SSC Exam" }
            val cleanExamTitle = examTitle.trim().take(100).ifBlank { "SSC Model Test" }
            val clampedTarget = targetScore.coerceIn(1L, 100L)
            val safeEpoch = examDateEpochMs.coerceAtLeast(1L)
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotBlank() }

            val docRef = db.collection("users").document(uid).collection("examSchedules").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("subjectId", cleanSubjectId)
                put("subjectTitle", cleanSubjectTitle)
                put("examTitle", cleanExamTitle)
                put("examDateEpochMs", safeEpoch)
                put("targetScore", clampedTarget)
                put("completed", false)
                if (cleanNotes != null) put("notes", cleanNotes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleScheduleCompleted(scheduleId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/examSchedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { "Schedule ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("examSchedules").document(scheduleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExamSchedule(scheduleId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/examSchedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { "Schedule ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("examSchedules").document(scheduleId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeExamResults(): Flow<List<ExamResult>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/examResults"
        emitAll(
            db.collection("users").document(uid).collection("examResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveExamResult(
        subjectId: String,
        subjectTitle: String,
        mode: String,
        correctCount: Int,
        totalCount: Int,
        durationSeconds: Long,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/examResults"
        return try {
            val uid = requireUserId()
            val safeTotal = totalCount.coerceIn(1, 500)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val pct = ((safeCorrect * 100.0) / safeTotal).toInt().coerceIn(0, 100)
            val gpa = SscCatalog.computeGpaLabel(pct)
            val safeMode = if (mode == "PRACTICE") "PRACTICE" else "EXAM"

            val docRef = db.collection("users").document(uid).collection("examResults").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "subjectId" to subjectId.trim().take(40).ifBlank { "general_math" },
                "subjectTitle" to subjectTitle.trim().take(80).ifBlank { "SSC Exam" },
                "mode" to safeMode,
                "correctCount" to safeCorrect.toLong(),
                "totalCount" to safeTotal.toLong(),
                "percentage" to pct.toLong(),
                "durationSeconds" to durationSeconds.coerceIn(0L, 43200L),
                "gpaLabel" to gpa,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
