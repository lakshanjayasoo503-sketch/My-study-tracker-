package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StudySubject(val label: String) {
    COMBINED_MATHS("Combined Maths"),
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry"),
    OTHER("Other");

    companion object {
        fun fromLabel(raw: String?): StudySubject =
            entries.firstOrNull { it.label == raw } ?: OTHER
    }
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    COMBINED_MATHS("Combined Maths"),
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry"),
    PENDING("Pending"),
    COMPLETED("Completed")
}

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = StudySubject.COMBINED_MATHS.label,
    val alarmTime: String = "",
    val alarmTriggeredDate: String = "",
    val completed: Boolean = false,
    val spentMinutes: Long = 0L,
    val createdDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun subjectEnum(): StudySubject = StudySubject.fromLabel(subject)
}

@Keep
@IgnoreExtraProperties
data class DailyFocusLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val totalMinutes: Long = 0L,
    val combinedMathsMinutes: Long = 0L,
    val physicsMinutes: Long = 0L,
    val chemistryMinutes: Long = 0L,
    val otherMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun minutesFor(subject: StudySubject): Long = when (subject) {
        StudySubject.COMBINED_MATHS -> combinedMathsMinutes
        StudySubject.PHYSICS -> physicsMinutes
        StudySubject.CHEMISTRY -> chemistryMinutes
        StudySubject.OTHER -> otherMinutes
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
