package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.date.LocalDateUtil
import com.example.core.model.WeekStartOption
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.TaskEntity
import com.example.ui.components.CleanBorderedCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaskCardItem
import com.example.ui.components.workStatusColors
import com.example.ui.theme.MyTargetTheme
import com.example.ui.viewmodel.MyTargetUiState

@Composable
fun CalendarScreen(
    state: MyTargetUiState,
    isSaving: Boolean,
    onAddTaskForDate: (String) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onChangeTaskStatus: (String, WorkStatus) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onOpenTarget: (String) -> Unit,
    onUpdateChallengeDay: (dayId: String, status: WorkStatus, note: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialCivil = remember(state.todayDate) { LocalDateUtil.parse(state.todayDate) }
    var displayYear by remember { mutableIntStateOf(initialCivil.year) }
    var displayMonth by remember { mutableIntStateOf(initialCivil.month) }
    var selectedDate by remember { mutableStateOf(state.todayDate) }
    var editingDay by remember { mutableStateOf<ChallengeDayEntity?>(null) }

    val weekStartsMonday = state.settings.weekStartsOn == WeekStartOption.MONDAY
    val grid = remember(displayYear, displayMonth, weekStartsMonday) {
        LocalDateUtil.buildMonthGrid(displayYear, displayMonth, weekStartsMonday)
    }
    val headers = remember(weekStartsMonday) { LocalDateUtil.weekdayHeaders(weekStartsMonday) }
    val targetTitles = remember(state.targets) { state.targets.associate { it.id to it.title } }

    val selectedTasks = remember(state.allTasks, selectedDate) {
        state.allTasks.filter { it.taskDate == selectedDate }
            .sortedWith(compareBy({ it.startTime ?: "99:99" }, { it.createdAt }))
    }
    val selectedChallengeDays = remember(state.challengeDaysByDate, selectedDate) {
        state.challengeDaysByDate[selectedDate].orEmpty()
    }
    val upcomingTargets = remember(state.targets, selectedDate, state.todayDate) {
        state.targets.filter { it.startDate == selectedDate && selectedDate > state.todayDate }
    }

    val ext = MyTargetTheme.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                    onClick = {
                        val today = LocalDateUtil.parse(state.todayDate)
                        displayYear = today.year
                        displayMonth = today.month
                        selectedDate = state.todayDate
                    },
                    modifier = Modifier.testTag("calendar_today_button"),
                ) {
                    Text("Today")
                }
            }
        }

        // Month & Year Calendar Card
        item {
            CleanBorderedCard {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Year controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { displayYear = (displayYear - 1).coerceAtLeast(1970) },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_year),
                            )
                        }
                        Text(
                            text = displayYear.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(
                            onClick = { displayYear = (displayYear + 1).coerceAtMost(2150) },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_year),
                            )
                        }
                    }

                    // Month controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                if (displayMonth == 1) {
                                    displayMonth = 12
                                    displayYear = (displayYear - 1).coerceAtLeast(1970)
                                } else {
                                    displayMonth -= 1
                                }
                            },
                            modifier = Modifier.testTag("calendar_prev_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_month),
                            )
                        }
                        Text(
                            text = "${LocalDateUtil.monthNameFull(displayMonth)} $displayYear",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        IconButton(
                            onClick = {
                                if (displayMonth == 12) {
                                    displayMonth = 1
                                    displayYear = (displayYear + 1).coerceAtMost(2150)
                                } else {
                                    displayMonth += 1
                                }
                            },
                            modifier = Modifier.testTag("calendar_next_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_month),
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        headers.forEach { dayName ->
                            Text(
                                text = dayName,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Calendar grid rows
                    grid.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                        ) {
                            week.forEach { dateStr ->
                                if (dateStr == null) {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val summary = state.calendarSummaries[dateStr]
                                    val isSelected = dateStr == selectedDate
                                    val isToday = dateStr == state.todayDate
                                    val dayNumber = dateStr.takeLast(2).trimStart('0').ifEmpty { "0" }

                                    val cellBg = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    }
                                    val cellFg = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onBackground
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .border(
                                                width = if (isToday && !isSelected) 1.dp else 0.dp,
                                                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .clickable { selectedDate = dateStr }
                                            .testTag("calendar_day_$dateStr"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = dayNumber,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = cellFg,
                                            )
                                            if (summary != null) {
                                                Spacer(Modifier.height(2.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (summary.hasSuccess) {
                                                        StatusDot(if (isSelected) Color.White else ext.successFg)
                                                    }
                                                    if (summary.hasInProgress) {
                                                        StatusDot(if (isSelected) Color.White.copy(alpha = 0.85f) else ext.inProgressFg)
                                                    }
                                                    if (summary.hasPending) {
                                                        StatusDot(if (isSelected) Color.White.copy(alpha = 0.85f) else ext.pendingFg)
                                                    }
                                                    if (summary.hasUpcomingTarget && !summary.hasSuccess && !summary.hasPending && !summary.hasInProgress) {
                                                        StatusDot(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                                    }
                                                    if (summary.hasNotStarted && !summary.hasSuccess && !summary.hasInProgress && !summary.hasPending && !summary.hasUpcomingTarget) {
                                                        StatusDot(if (isSelected) Color.White.copy(alpha = 0.7f) else ext.notStartedFg)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        CalendarLegend("Success", ext.successFg)
                        CalendarLegend("In Prog.", ext.inProgressFg)
                        CalendarLegend("Pending", ext.pendingFg)
                        CalendarLegend("Scheduled", ext.notStartedFg)
                    }
                }
            }
        }

        // Selected Date Agenda Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = LocalDateUtil.formatDisplay(selectedDate, state.settings.dateFormat.pattern),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${selectedTasks.size} tasks · ${selectedChallengeDays.size} challenge days",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { onAddTaskForDate(selectedDate) },
                    modifier = Modifier.testTag("calendar_add_task_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Add Task")
                }
            }
        }

        // Upcoming targets starting this date
        if (upcomingTargets.isNotEmpty()) {
            items(upcomingTargets, key = { "up_${it.id}" }) { target ->
                CleanBorderedCard(onClick = { onOpenTarget(target.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Starts: ${target.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${target.type.label} · ${target.durationDays} days",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Challenge days on this date
        if (selectedChallengeDays.isNotEmpty()) {
            items(selectedChallengeDays, key = { "cd_${it.day.id}" }) { entry ->
                val (fg, bg) = workStatusColors(entry.workStatus)
                CleanBorderedCard(onClick = { editingDay = entry.day }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.targetTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Day ${entry.day.dayNumber} of ${entry.targetTotalDays}" +
                                    if (entry.day.note.isNotBlank()) " · ${entry.day.note}" else "",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        StatusBadge(label = entry.workStatus.label, foreground = fg, background = bg)
                    }
                }
            }
        }

        // Tasks on selected date
        if (selectedTasks.isNotEmpty()) {
            items(selectedTasks, key = { "caltask_${it.id}" }) { task ->
                TaskCardItem(
                    task = task,
                    linkedTargetTitle = task.targetId?.let { targetTitles[it] },
                    onChangeStatus = { onChangeTaskStatus(task.id, it) },
                    onEdit = { onEditTask(task) },
                    onDelete = { onDeleteTask(task) },
                )
            }
        }

        if (selectedTasks.isEmpty() && selectedChallengeDays.isEmpty() && upcomingTargets.isEmpty()) {
            item {
                CleanBorderedCard {
                    Text(
                        text = "No tasks or challenge activities scheduled for this date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    val dayToEdit = editingDay
    if (dayToEdit != null) {
        ChallengeDayEditorSheet(
            day = dayToEdit,
            todayDate = state.todayDate,
            dateFormatPattern = state.settings.dateFormat.pattern,
            isSaving = isSaving,
            onDismiss = { editingDay = null },
            onSave = { status, note ->
                onUpdateChallengeDay(dayToEdit.id, status, note) {
                    editingDay = null
                }
            },
        )
    }
}

@Composable
private fun StatusDot(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun CalendarLegend(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
