package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyFocusLog
import com.example.model.StudySubject
import com.example.model.StudyTask
import com.example.model.TaskFilter
import com.example.ui.AlarmAlert
import com.example.ui.TimerUiState
import com.example.ui.theme.AmberPause
import com.example.ui.theme.CoralDelete
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedSlateCard
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.EmeraldFocus
import com.example.ui.theme.MintTint
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyGlow
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SubjectChemistryColor
import com.example.ui.theme.SubjectMathsColor
import com.example.ui.theme.SubjectOtherColor
import com.example.ui.theme.SubjectPhysicsColor
import com.example.ui.theme.WarmGold
import java.util.Locale

fun subjectColor(subject: StudySubject): Color = when (subject) {
    StudySubject.COMBINED_MATHS -> SubjectMathsColor
    StudySubject.PHYSICS -> SubjectPhysicsColor
    StudySubject.CHEMISTRY -> SubjectChemistryColor
    StudySubject.OTHER -> SubjectOtherColor
}

@Composable
fun AlarmAlertBanner(
    alarm: AlarmAlert?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = alarm != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        if (alarm != null) {
            val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 0.78f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "alarm_alpha"
            )
            Surface(
                color = CrimsonAlert,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(alpha)
                    .testTag("alarm_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Alarm active",
                            tint = Color.White
                        )
                        Text(
                            text = alarm.message,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedSlateCard,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stop_alarm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AlarmOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.stop_alarm))
                    }
                }
            }
        }
    }
}

@Composable
fun DailyStatsCard(
    tasks: List<StudyTask>,
    todayDate: String,
    focusLog: DailyFocusLog
) {
    val todayTasks = remember(tasks, todayDate) {
        tasks.filter { it.createdDate == todayDate }
    }
    val totalCount = todayTasks.size
    val doneCount = todayTasks.count { it.completed }
    val pct = if (totalCount == 0) 0 else ((doneCount * 100f) / totalCount).toInt()
    val animatedProgress by animateFloatAsState(
        targetValue = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat(),
        animationSpec = tween(350),
        label = "daily_progress"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlateSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            .testTag("daily_stats_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today: $doneCount / $totalCount completed ($pct%)",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = ElevatedSlateCard,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Focus today: ${focusLog.totalMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintTint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ElevatedSlateCard)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(ElectricBlue, EmeraldFocus)
                            )
                        )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectStatCell(
                        subject = StudySubject.COMBINED_MATHS,
                        minutes = focusLog.minutesFor(StudySubject.COMBINED_MATHS),
                        modifier = Modifier.weight(1f)
                    )
                    SubjectStatCell(
                        subject = StudySubject.PHYSICS,
                        minutes = focusLog.minutesFor(StudySubject.PHYSICS),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectStatCell(
                        subject = StudySubject.CHEMISTRY,
                        minutes = focusLog.minutesFor(StudySubject.CHEMISTRY),
                        modifier = Modifier.weight(1f)
                    )
                    SubjectStatCell(
                        subject = StudySubject.OTHER,
                        minutes = focusLog.minutesFor(StudySubject.OTHER),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectStatCell(
    subject: StudySubject,
    minutes: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ElevatedSlateCard,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(subjectColor(subject))
                )
                Text(
                    text = subject.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${minutes}m",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = SkyGlow
            )
        }
    }
}

@Composable
fun FocusTimerCard(
    timerState: TimerUiState,
    selectedFormSubject: StudySubject,
    onMinutesChanged: (Int) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onClearTask: () -> Unit
) {
    var minutesInput by remember(timerState.customMinutes) {
        mutableStateOf(timerState.customMinutes.toString())
    }

    val statusText = when {
        timerState.activeTaskId != null && timerState.activeTaskTitle != null ->
            "Focusing: [${timerState.activeSubject.label}] ${timerState.activeTaskTitle}"
        timerState.isRunning ->
            "General Study (${timerState.activeSubject.label})"
        else ->
            stringResource(id = R.string.timer_ready)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlateSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (timerState.isRunning) 1.5.dp else 1.dp,
                color = if (timerState.isRunning) EmeraldFocus else ElectricBlue,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("focus_timer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = SkyGlow,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (timerState.activeTaskId != null && !timerState.isRunning) {
                    IconButton(
                        onClick = onClearTask,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Detach task from timer",
                            tint = MutedSlateText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (timerState.activeTaskId == null && !timerState.isRunning) {
                Text(
                    text = "General subject: ${selectedFormSubject.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlateText
                )
            }

            Text(
                text = timerState.formattedTime,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("timer_display")
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ElevatedSlateCard)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(timerState.progressFraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (timerState.isRunning) EmeraldFocus else ElectricBlue)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        minutesInput = digits
                        digits.toIntOrNull()?.let { parsed ->
                            if (parsed in 1..300) {
                                onMinutesChanged(parsed)
                            }
                        }
                    },
                    label = { Text("Min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = SlateBorder,
                        focusedContainerColor = ElevatedSlateCard,
                        unfocusedContainerColor = ElevatedSlateCard
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(84.dp)
                        .testTag("timer_minutes_input")
                )

                Button(
                    onClick = onStart,
                    enabled = !timerState.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAction,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("start_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.start_timer))
                }

                Button(
                    onClick = onPause,
                    enabled = timerState.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPause,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pause_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.pause_timer))
                }

                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reset_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(id = R.string.reset_timer),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskCard(
    selectedSubject: StudySubject,
    onSubjectChanged: (StudySubject) -> Unit,
    onAddTask: (title: String, subject: StudySubject, alarmTime: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var alarmTime by remember { mutableStateOf("") }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    fun submit() {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        onAddTask(trimmed, selectedSubject, alarmTime)
        title = ""
        alarmTime = ""
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlateSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 200) title = it },
                placeholder = { Text(stringResource(id = R.string.task_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = SlateBorder,
                    focusedContainerColor = ElevatedSlateCard,
                    unfocusedContainerColor = ElevatedSlateCard
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = subjectMenuExpanded,
                    onExpandedChange = { subjectMenuExpanded = !subjectMenuExpanded },
                    modifier = Modifier.weight(1.25f)
                ) {
                    OutlinedTextField(
                        value = selectedSubject.label,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenuExpanded)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricBlue,
                            unfocusedBorderColor = SlateBorder,
                            focusedContainerColor = ElevatedSlateCard,
                            unfocusedContainerColor = ElevatedSlateCard
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("subject_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = subjectMenuExpanded,
                        onDismissRequest = { subjectMenuExpanded = false }
                    ) {
                        StudySubject.entries.forEach { subject ->
                            DropdownMenuItem(
                                text = { Text(subject.label) },
                                onClick = {
                                    onSubjectChanged(subject)
                                    subjectMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Surface(
                    color = ElevatedSlateCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .clickable { showTimePicker = true }
                        .testTag("alarm_time_picker_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = stringResource(id = R.string.set_alarm),
                                tint = if (alarmTime.isNotBlank()) WarmGold else MutedSlateText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (alarmTime.isNotBlank()) alarmTime else "Alarm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (alarmTime.isNotBlank()) WarmGold else MutedSlateText,
                                maxLines = 1
                            )
                        }
                        if (alarmTime.isNotBlank()) {
                            IconButton(
                                onClick = { alarmTime = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(id = R.string.clear_alarm),
                                    tint = MutedSlateText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { submit() },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("add_task_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.add_task),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showTimePicker) {
        val initialHour = alarmTime.split(":").getOrNull(0)?.toIntOrNull() ?: 18
        val initialMin = alarmTime.split(":").getOrNull(1)?.toIntOrNull() ?: 0
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMin,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        alarmTime = String.format(
                            Locale.US,
                            "%02d:%02d",
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    }
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("Task Reminder Time") },
            text = { TimePicker(state = timePickerState) }
        )
    }
}

@Composable
fun FilterTabsRow(
    selectedFilter: TaskFilter,
    onSelectFilter: (TaskFilter) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("filter_tabs_row")
    ) {
        items(TaskFilter.entries) { filter ->
            val selected = filter == selectedFilter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DeepCobalt,
                    selectedLabelColor = Color.White,
                    containerColor = DeepSlateSurface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = SlateBorder,
                    selectedBorderColor = DeepCobalt
                ),
                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyTaskItemCard(
    task: StudyTask,
    isActiveFocus: Boolean,
    onToggleComplete: () -> Unit,
    onStartTimer: () -> Unit,
    onDelete: () -> Unit
) {
    val subject = task.subjectEnum()
    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlateSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActiveFocus) 1.5.dp else 1.dp,
                color = if (isActiveFocus) EmeraldFocus else ElevatedSlateCard,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("task_item_card_${task.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = { onToggleComplete() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = EmeraldAction,
                        uncheckedColor = SlateBorder,
                        checkmarkColor = Color.White
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_checkbox_${task.id}")
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.completed) MutedSlateText else MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetaPill(
                            text = task.subject,
                            textColor = subjectColor(subject)
                        )
                        if (task.alarmTime.isNotBlank()) {
                            MetaPill(
                                text = "Alarm ${task.alarmTime}",
                                textColor = WarmGold
                            )
                        }
                        if (task.spentMinutes > 0L) {
                            MetaPill(
                                text = "${task.spentMinutes} min",
                                textColor = MintTint
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartTimer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAction,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_start_timer_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.start_timer) + " Timer",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralDelete,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_delete_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete task",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaPill(
    text: String,
    textColor: Color
) {
    Surface(
        color = ElevatedSlateCard,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyTasksState() {
    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlateSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            .testTag("empty_tasks_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_tasks_1797124816767),
                contentDescription = "No study tasks illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 180.dp, height = 135.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                text = stringResource(id = R.string.empty_tasks_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(id = R.string.empty_tasks_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlateText
            )
        }
    }
}
