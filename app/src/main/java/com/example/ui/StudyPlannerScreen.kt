package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOut
import com.example.model.DailyFocusLog
import com.example.model.StudySubject
import com.example.model.StudyTask
import com.example.model.TaskFilter
import com.example.model.UiState
import com.example.ui.components.AddTaskCard
import com.example.ui.components.AlarmAlertBanner
import com.example.ui.components.DailyStatsCard
import com.example.ui.components.EmptyTasksState
import com.example.ui.components.FilterTabsRow
import com.example.ui.components.FocusTimerCard
import com.example.ui.components.StudyTaskItemCard
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedSlateCard
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyGlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyPlannerScreen(
    viewModel: StudyViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val focusState by viewModel.todayFocusState.collectAsStateWithLifecycle()
    val todayDate by viewModel.todayDate.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val currentFilter by viewModel.currentFilter.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val activeAlarm by viewModel.activeAlarm.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var formSubject by remember { mutableStateOf(StudySubject.COMBINED_MATHS) }

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeFeedbackMessage()
        }
    }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val focusLog = (focusState as? UiState.Success)?.data ?: DailyFocusLog(date = todayDate)

    val filteredTasks = remember(tasks, currentFilter) {
        when (currentFilter) {
            TaskFilter.ALL -> tasks
            TaskFilter.COMBINED_MATHS -> tasks.filter { it.subject == StudySubject.COMBINED_MATHS.label }
            TaskFilter.PHYSICS -> tasks.filter { it.subject == StudySubject.PHYSICS.label }
            TaskFilter.CHEMISTRY -> tasks.filter { it.subject == StudySubject.CHEMISTRY.label }
            TaskFilter.PENDING -> tasks.filter { !it.completed }
            TaskFilter.COMPLETED -> tasks.filter { it.completed }
        }
    }

    Scaffold(
        containerColor = MidnightCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.app_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.toggleSound() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ElevatedSlateCard,
                            contentColor = if (soundEnabled) SkyGlow else MutedSlateText
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_sound_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Toggle alarm sound",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (soundEnabled) {
                                stringResource(id = R.string.sound_on)
                            } else {
                                stringResource(id = R.string.sound_off)
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    IconButton(
                        onClick = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(id = R.string.sign_out),
                            tint = MutedSlateText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MidnightCanvas,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 720.dp

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AlarmAlertBanner(
                            alarm = activeAlarm,
                            onDismiss = { viewModel.dismissAlarm() }
                        )
                        DailyStatsCard(
                            tasks = tasks,
                            todayDate = todayDate,
                            focusLog = focusLog
                        )
                        FocusTimerCard(
                            timerState = timerState,
                            selectedFormSubject = formSubject,
                            onMinutesChanged = { viewModel.setCustomMinutes(it) },
                            onStart = { viewModel.startOrResumeTimer(formSubject) },
                            onPause = { viewModel.pauseTimer() },
                            onReset = { viewModel.resetTimer() },
                            onClearTask = { viewModel.clearActiveTaskFocus() }
                        )
                        AddTaskCard(
                            selectedSubject = formSubject,
                            onSubjectChanged = {
                                formSubject = it
                                viewModel.updateGeneralSubject(it)
                            },
                            onAddTask = { title, subject, alarmTime ->
                                viewModel.addTask(title, subject, alarmTime)
                            }
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilterTabsRow(
                            selectedFilter = currentFilter,
                            onSelectFilter = { viewModel.setFilter(it) }
                        )
                        TaskListPane(
                            tasksState = tasksState,
                            filteredTasks = filteredTasks,
                            activeTaskId = timerState.activeTaskId,
                            onToggleComplete = { viewModel.toggleTaskCompleted(it) },
                            onStartTimer = { viewModel.startTimerForTask(it) },
                            onDelete = { viewModel.deleteTask(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "alarm_banner") {
                            AlarmAlertBanner(
                                alarm = activeAlarm,
                                onDismiss = { viewModel.dismissAlarm() }
                            )
                        }
                        item(key = "stats_card") {
                            DailyStatsCard(
                                tasks = tasks,
                                todayDate = todayDate,
                                focusLog = focusLog
                            )
                        }
                        item(key = "timer_card") {
                            FocusTimerCard(
                                timerState = timerState,
                                selectedFormSubject = formSubject,
                                onMinutesChanged = { viewModel.setCustomMinutes(it) },
                                onStart = { viewModel.startOrResumeTimer(formSubject) },
                                onPause = { viewModel.pauseTimer() },
                                onReset = { viewModel.resetTimer() },
                                onClearTask = { viewModel.clearActiveTaskFocus() }
                            )
                        }
                        item(key = "add_task_card") {
                            AddTaskCard(
                                selectedSubject = formSubject,
                                onSubjectChanged = {
                                    formSubject = it
                                    viewModel.updateGeneralSubject(it)
                                },
                                onAddTask = { title, subject, alarmTime ->
                                    viewModel.addTask(title, subject, alarmTime)
                                }
                            )
                        }
                        item(key = "filter_tabs") {
                            FilterTabsRow(
                                selectedFilter = currentFilter,
                                onSelectFilter = { viewModel.setFilter(it) }
                            )
                        }

                        when (tasksState) {
                            is UiState.Loading -> {
                                item(key = "loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            is UiState.Error -> {
                                val errorMsg = (tasksState as UiState.Error).message
                                item(key = "error") {
                                    ErrorCard(message = errorMsg)
                                }
                            }
                            is UiState.Success -> {
                                if (filteredTasks.isEmpty()) {
                                    item(key = "empty") {
                                        EmptyTasksState()
                                    }
                                } else {
                                    items(
                                        items = filteredTasks,
                                        key = { it.id }
                                    ) { task ->
                                        StudyTaskItemCard(
                                            task = task,
                                            isActiveFocus = timerState.activeTaskId == task.id,
                                            onToggleComplete = { viewModel.toggleTaskCompleted(task) },
                                            onStartTimer = { viewModel.startTimerForTask(task) },
                                            onDelete = { viewModel.deleteTask(task) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskListPane(
    tasksState: UiState<List<StudyTask>>,
    filteredTasks: List<StudyTask>,
    activeTaskId: String?,
    onToggleComplete: (StudyTask) -> Unit,
    onStartTimer: (StudyTask) -> Unit,
    onDelete: (StudyTask) -> Unit,
    modifier: Modifier = Modifier
) {
    when (tasksState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            ErrorCard(message = tasksState.message)
        }
        is UiState.Success -> {
            if (filteredTasks.isEmpty()) {
                EmptyTasksState()
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(items = filteredTasks, key = { it.id }) { task ->
                        StudyTaskItemCard(
                            task = task,
                            isActiveFocus = activeTaskId == task.id,
                            onToggleComplete = { onToggleComplete(task) },
                            onStartTimer = { onStartTimer(task) },
                            onDelete = { onDelete(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp)
        )
    }
}
