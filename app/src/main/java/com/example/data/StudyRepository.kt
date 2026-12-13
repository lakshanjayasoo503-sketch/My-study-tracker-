package com.example.data

import android.content.Context
import com.example.R
import com.example.model.DailyFocusLog
import com.example.model.StudySubject
import com.example.model.StudyTask
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    fun observeTasks(userId: String): Flow<List<StudyTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyFocusLog(userId: String, date: String): Flow<DailyFocusLog> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/focusLogs/$date"
        emitAll(
            db.collection("users").document(uid).collection("focusLogs").document(date)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            DailyFocusLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: DailyFocusLog(id = date, userId = uid, date = date)
                    } else {
                        DailyFocusLog(id = date, userId = uid, date = date)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addTask(
        userId: String,
        title: String,
        subject: StudySubject,
        alarmTime: String,
        createdDate: String
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        val cleanAlarm = alarmTime.trim().take(10)
        var docPath = "users/$userId/tasks"
        return try {
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 200) {
                "Task title must be between 1 and 200 characters."
            }
            require(createdDate.isNotBlank() && createdDate.length <= 20) {
                "Invalid date."
            }
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to trimmedTitle,
                "subject" to subject.label,
                "alarmTime" to cleanAlarm,
                "alarmTriggeredDate" to "",
                "completed" to false,
                "spentMinutes" to 0L,
                "createdDate" to createdDate,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleTaskCompleted(
        userId: String,
        taskId: String,
        completed: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAlarmTriggered(
        userId: String,
        taskId: String,
        date: String
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            require(date.isNotBlank() && date.length <= 20) { "Date invalid" }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "alarmTriggeredDate" to date,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedFocusSession(
        userId: String,
        date: String,
        subject: StudySubject,
        minutes: Long,
        taskId: String?
    ): Result<Unit> {
        val logPath = "users/$userId/focusLogs/$date"
        return try {
            require(minutes in 1L..300L) { "Focus minutes must be between 1 and 300." }
            require(date.isNotBlank() && date.length <= 20) { "Invalid date." }
            val uid = requireUserId(userId)
            val logRef = db.collection("users").document(uid).collection("focusLogs").document(date)

            val subjectField = when (subject) {
                StudySubject.COMBINED_MATHS -> "combinedMathsMinutes"
                StudySubject.PHYSICS -> "physicsMinutes"
                StudySubject.CHEMISTRY -> "chemistryMinutes"
                StudySubject.OTHER -> "otherMinutes"
            }

            db.runTransaction { transaction ->
                val snap = transaction.get(logRef)
                if (!snap.exists()) {
                    val createMap = mapOf(
                        "userId" to uid,
                        "date" to date,
                        "totalMinutes" to minutes,
                        "combinedMathsMinutes" to if (subject == StudySubject.COMBINED_MATHS) minutes else 0L,
                        "physicsMinutes" to if (subject == StudySubject.PHYSICS) minutes else 0L,
                        "chemistryMinutes" to if (subject == StudySubject.CHEMISTRY) minutes else 0L,
                        "otherMinutes" to if (subject == StudySubject.OTHER) minutes else 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.set(logRef, createMap)
                } else {
                    val currentTotal = snap.getLong("totalMinutes") ?: 0L
                    val currentSubj = snap.getLong(subjectField) ?: 0L
                    val newTotal = (currentTotal + minutes).coerceAtMost(14400L)
                    val newSubj = (currentSubj + minutes).coerceAtMost(14400L)
                    transaction.update(
                        logRef,
                        mapOf(
                            "totalMinutes" to newTotal,
                            subjectField to newSubj,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            if (!taskId.isNullOrBlank()) {
                val taskRef = db.collection("users").document(uid).collection("tasks").document(taskId)
                try {
                    db.runTransaction { transaction ->
                        val taskSnap = transaction.get(taskRef)
                        if (taskSnap.exists()) {
                            val currentSpent = taskSnap.getLong("spentMinutes") ?: 0L
                            val newSpent = (currentSpent + minutes).coerceAtMost(100000L)
                            transaction.update(
                                taskRef,
                                mapOf(
                                    "spentMinutes" to newSpent,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }.await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.UPDATE, taskRef.path)
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logPath)
            Result.failure(e)
        }
    }
}
