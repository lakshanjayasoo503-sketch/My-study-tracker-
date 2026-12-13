package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.FocusSoundPlayer
import com.example.data.SoundPreferencesRepository
import com.example.data.StudyRepository
import com.example.model.DailyFocusLog
import com.example.model.StudySubject
import com.example.model.StudyTask
import com.example.model.TaskFilter
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TimerUiState(
    val customMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val activeTaskId: String? = null,
    val activeTaskTitle: String? = null,
    val activeSubject: StudySubject = StudySubject.COMBINED_MATHS
) {
    val totalPlannedSeconds: Int
        get() = (customMinutes.coerceIn(1, 300)) * 60

    val progressFraction: Float
        get() = if (totalPlannedSeconds <= 0) 0f
        else 1f - (remainingSeconds.toFloat() / totalPlannedSeconds.toFloat()).coerceIn(0f, 1f)

    val formattedTime: String
        get() {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
}

data class AlarmAlert(
    val message: String,
    val isTimerFinish: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModel(
    private val repository: StudyRepository,
    private val soundPrefs: SoundPreferencesRepository,
    private val currentUserId: String
) : ViewModel() {

    private val soundPlayer = FocusSoundPlayer()
    private val todayDateFlow = MutableStateFlow(currentDateString())
    val todayDate: StateFlow<String> = todayDateFlow.asStateFlow()

    val tasksState: StateFlow<UiState<List<StudyTask>>> = repository.observeTasks(currentUserId)
        .map<List<StudyTask>, UiState<List<StudyTask>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tasks", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load tasks"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val todayFocusState: StateFlow<UiState<DailyFocusLog>> = todayDateFlow
        .flatMapLatest { date -> repository.observeDailyFocusLog(currentUserId, date) }
        .map<DailyFocusLog, UiState<DailyFocusLog>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing focus log", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load focus summary"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val soundEnabled: StateFlow<Boolean> = soundPrefs.soundEnabledFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = true
        )

    private val _currentFilter = MutableStateFlow(TaskFilter.ALL)
    val currentFilter: StateFlow<TaskFilter> = _currentFilter.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _activeAlarm = MutableStateFlow<AlarmAlert?>(null)
    val activeAlarm: StateFlow<AlarmAlert?> = _activeAlarm.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        startAlarmCheckerLoop()
    }

    fun setFilter(filter: TaskFilter) {
        _currentFilter.value = filter
    }

    fun toggleSound() {
        val next = !soundEnabled.value
        viewModelScope.launch {
            soundPrefs.setSoundEnabled(next)
        }
        if (!next) {
            soundPlayer.stopAlarmLoop()
        }
    }

    fun updateGeneralSubject(subject: StudySubject) {
        _timerState.update { state ->
            if (state.activeTaskId == null) {
                state.copy(activeSubject = subject)
            } else {
                state
            }
        }
    }

    fun setCustomMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 300)
        timerJob?.cancel()
        timerJob = null
        _timerState.update {
            it.copy(
                customMinutes = clamped,
                remainingSeconds = clamped * 60,
                isRunning = false
            )
        }
    }

    fun startTimerForTask(task: StudyTask) {
        timerJob?.cancel()
        timerJob = null
        val mins = _timerState.value.customMinutes.coerceIn(1, 300)
        _timerState.value = TimerUiState(
            customMinutes = mins,
            remainingSeconds = mins * 60,
            isRunning = false,
            activeTaskId = task.id,
            activeTaskTitle = task.title,
            activeSubject = task.subjectEnum()
        )
        startOrResumeTimer()
    }

    fun startOrResumeTimer(fallbackSubject: StudySubject? = null) {
        val current = _timerState.value
        if (current.isRunning) return

        if (current.remainingSeconds <= 0) {
            val mins = current.customMinutes.coerceIn(1, 300)
            _timerState.update { it.copy(remainingSeconds = mins * 60) }
        }

        if (current.activeTaskId == null && fallbackSubject != null) {
            _timerState.update { it.copy(activeSubject = fallbackSubject) }
        }

        _timerState.update { it.copy(isRunning = true) }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val snapshot = _timerState.value
                if (!snapshot.isRunning) break
                if (snapshot.remainingSeconds > 0) {
                    val nextSec = snapshot.remainingSeconds - 1
                    _timerState.update { it.copy(remainingSeconds = nextSec) }
                    if (nextSec in 1..5 && soundEnabled.value) {
                        soundPlayer.playCountdownTick()
                    }
                    if (nextSec == 0) {
                        onTimerFinished()
                        break
                    }
                } else {
                    onTimerFinished()
                    break
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerState.update { it.copy(isRunning = false) }
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerState.update { state ->
            val mins = state.customMinutes.coerceIn(1, 300)
            state.copy(
                remainingSeconds = mins * 60,
                isRunning = false
            )
        }
    }

    fun clearActiveTaskFocus() {
        if (!_timerState.value.isRunning) {
            _timerState.update {
                it.copy(activeTaskId = null, activeTaskTitle = null)
            }
        }
    }

    private fun onTimerFinished() {
        timerJob?.cancel()
        timerJob = null
        val finished = _timerState.value
        val completedMins = finished.customMinutes.coerceIn(1, 300).toLong()
        val subject = finished.activeSubject
        val taskId = finished.activeTaskId

        _timerState.update { it.copy(isRunning = false, remainingSeconds = 0) }

        val today = currentDateString()
        todayDateFlow.value = today

        viewModelScope.launch {
            val result = repository.recordCompletedFocusSession(
                userId = currentUserId,
                date = today,
                subject = subject,
                minutes = completedMins,
                taskId = taskId
            )
            result.onFailure { error ->
                _feedbackMessage.value = error.localizedMessage ?: "Failed to save focus session"
            }
        }

        triggerAlarm(
            message = "Timer finished! (+$completedMins min in ${subject.label})",
            isTimerFinish = true
        )
    }

    fun addTask(title: String, subject: StudySubject, alarmTime: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            _feedbackMessage.value = "Please enter a task title"
            return
        }
        val today = currentDateString()
        todayDateFlow.value = today

        viewModelScope.launch {
            val result = repository.addTask(
                userId = currentUserId,
                title = trimmed,
                subject = subject,
                alarmTime = alarmTime,
                createdDate = today
            )
            result.onFailure { error ->
                _feedbackMessage.value = error.localizedMessage ?: "Failed to add task"
            }
        }
    }

    fun toggleTaskCompleted(task: StudyTask) {
        viewModelScope.launch {
            val result = repository.toggleTaskCompleted(
                userId = currentUserId,
                taskId = task.id,
                completed = !task.completed
            )
            result.onFailure { error ->
                _feedbackMessage.value = error.localizedMessage ?: "Failed to update task"
            }
        }
    }

    fun deleteTask(task: StudyTask) {
        if (_timerState.value.activeTaskId == task.id) {
            _timerState.update { it.copy(activeTaskId = null, activeTaskTitle = null) }
        }
        viewModelScope.launch {
            val result = repository.deleteTask(
                userId = currentUserId,
                taskId = task.id
            )
            result.onFailure { error ->
                _feedbackMessage.value = error.localizedMessage ?: "Failed to delete task"
            }
        }
    }

    fun dismissAlarm() {
        _activeAlarm.value = null
        soundPlayer.stopAlarmLoop()
    }

    fun consumeFeedbackMessage() {
        _feedbackMessage.value = null
    }

    private fun triggerAlarm(message: String, isTimerFinish: Boolean) {
        _activeAlarm.value = AlarmAlert(message = message, isTimerFinish = isTimerFinish)
        if (soundEnabled.value) {
            soundPlayer.startAlarmLoop()
        }
    }

    private fun startAlarmCheckerLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(5000L)
                val today = currentDateString()
                if (todayDateFlow.value != today) {
                    todayDateFlow.value = today
                }
                val nowHHMM = currentTimeHHMM()
                val state = tasksState.value
                if (state is UiState.Success) {
                    val dueTask = state.data.firstOrNull { task ->
                        !task.completed &&
                            task.alarmTime.isNotBlank() &&
                            task.alarmTime == nowHHMM &&
                            task.alarmTriggeredDate != today
                    }
                    if (dueTask != null) {
                        repository.markAlarmTriggered(currentUserId, dueTask.id, today)
                        triggerAlarm(
                            message = "[${dueTask.subject}] ${dueTask.title}",
                            isTimerFinish = false
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        soundPlayer.release()
    }

    companion object {
        private const val TAG = "StudyViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun currentDateString(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun currentTimeHHMM(): String =
            SimpleDateFormat("HH:mm", Locale.US).format(Date())
    }
}
