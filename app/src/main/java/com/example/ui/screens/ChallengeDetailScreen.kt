package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.date.LocalDateUtil
import com.example.core.model.TargetStatus
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity
import com.example.data.repository.ProgressCalculator
import com.example.ui.components.CleanBorderedCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TargetProgressBar
import com.example.ui.components.TargetTypePill
import com.example.ui.components.TaskCardItem
import com.example.ui.components.targetStatusColors
import com.example.ui.components.workStatusColors
import com.example.ui.theme.MyTargetTheme
import com.example.ui.viewmodel.MyTargetUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeDetailScreen(
    targetId: String,
    state: MyTargetUiState,
    isSaving: Boolean,
    onBack: () -> Unit,
    onEditTarget: (TargetEntity) -> Unit,
    onChangeTargetStatus: (String, TargetStatus) -> Unit,
    onDeleteTarget: (TargetEntity) -> Unit,
    onUpdateDay: (dayId: String, status: WorkStatus, note: String, onDone: () -> Unit) -> Unit,
    onAddLinkedTask: (String) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onChangeTaskStatus: (String, WorkStatus) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val item = state.targets.firstOrNull { it.id == targetId }
    val days = remember(state.allChallengeDays, targetId) {
        state.allChallengeDays.filter { it.targetId == targetId }.sortedBy { it.dayNumber }
    }
    val linkedTasks = remember(state.allTasks, targetId) {
        state.allTasks.filter { it.targetId == targetId }.sortedByDescending { it.taskDate }
    }

    var selectedDay by remember { mutableStateOf<ChallengeDayEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = item?.title ?: "Target Details",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
            },
            actions = {
                if (item != null) {
                    IconButton(onClick = { onEditTarget(item.entity) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit target")
                    }
                    IconButton(onClick = { onDeleteTarget(item.entity) }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete target",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        if (item == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Target not found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        val (statusFg, statusBg) = targetStatusColors(item.status)
        val ext = MyTargetTheme.colors

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Overview Card
            item {
                CleanBorderedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TargetTypePill(item.type)
                            StatusBadge(label = item.status.label, foreground = statusFg, background = statusBg)
                        }
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Start Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    LocalDateUtil.formatDisplay(item.startDate, state.settings.dateFormat.pattern),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("End Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    LocalDateUtil.formatDisplay(item.endDate, state.settings.dateFormat.pattern),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Completion Progress",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = ProgressCalculator.formatPercent(item.completionPercent),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        TargetProgressBar(percent = item.completionPercent)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = if (item.status == TargetStatus.PAUSED) TargetStatus.ACTIVE else TargetStatus.PAUSED
                                    onChangeTargetStatus(item.id, next)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    if (item.status == TargetStatus.PAUSED) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(if (item.status == TargetStatus.PAUSED) "Resume" else "Pause")
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = if (item.status == TargetStatus.COMPLETED) TargetStatus.ACTIVE else TargetStatus.COMPLETED
                                    onChangeTargetStatus(item.id, next)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(if (item.status == TargetStatus.COMPLETED) "Reopen" else "Complete")
                            }
                        }
                    }
                }
            }

            // Challenge Day Metrics
            if (days.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniMetricTile("Total", item.totalDays.toString(), MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
                        MiniMetricTile("Success", item.successfulDays.toString(), ext.successFg, Modifier.weight(1f))
                        MiniMetricTile("Pending", item.pendingDays.toString(), ext.pendingFg, Modifier.weight(1f))
                        MiniMetricTile("Left", item.remainingDays.toString(), ext.inProgressFg, Modifier.weight(1f))
                    }
                }

                // Day-wise Tracker Header + Legend
                item(key = "tracker_header") {
                    CleanBorderedCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Day-wise Tracker (${days.size} Days)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Tap any day to update status and add notes. Missing days won't end your challenge.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LegendDot("Success", ext.successFg)
                                LegendDot("In Prog.", ext.inProgressFg)
                                LegendDot("Pending", ext.pendingFg)
                                LegendDot("Not Started", ext.notStartedFg)
                            }
                        }
                    }
                }

                // Virtualized 5-column visual day grid rows (scales smoothly to 365-1095 days)
                val dayRows = days.chunked(5)
                items(dayRows, key = { row -> "dayrow_${row.first().dayNumber}" }) { rowDays ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowDays.forEach { day ->
                            val st = WorkStatus.fromStorage(day.status)
                            val (fg, bg) = workStatusColors(st)
                            val isToday = day.activityDate == state.todayDate
                            val isFuture = day.activityDate > state.todayDate
                            val borderColor = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isToday) 2.dp else 0.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { selectedDay = day }
                                    .testTag("challenge_day_cell_${day.dayNumber}"),
                                color = bg,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "D${day.dayNumber}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (isFuture && st == WorkStatus.NOT_STARTED) {
                                            fg.copy(alpha = 0.65f)
                                        } else {
                                            fg
                                        },
                                    )
                                    Text(
                                        text = LocalDateUtil.formatShortMonthDay(day.activityDate),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = fg.copy(alpha = 0.85f),
                                        maxLines = 1,
                                    )
                                    if (day.note.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(fg),
                                        )
                                    }
                                }
                            }
                        }
                        repeat(5 - rowDays.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Linked Daily Tasks
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Linked Tasks (${linkedTasks.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    OutlinedButton(onClick = { onAddLinkedTask(item.id) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Add Task")
                    }
                }
            }

            if (linkedTasks.isEmpty()) {
                item {
                    CleanBorderedCard {
                        Text(
                            text = "No daily tasks linked to this target yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(linkedTasks, key = { "linked_${it.id}" }) { task ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = LocalDateUtil.formatDisplay(task.taskDate, state.settings.dateFormat.pattern),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        TaskCardItem(
                            task = task,
                            linkedTargetTitle = null,
                            onChangeStatus = { onChangeTaskStatus(task.id, it) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    val editingDay = selectedDay
    if (editingDay != null) {
        ChallengeDayEditorSheet(
            day = editingDay,
            todayDate = state.todayDate,
            dateFormatPattern = state.settings.dateFormat.pattern,
            isSaving = isSaving,
            onDismiss = { selectedDay = null },
            onSave = { status, note ->
                onUpdateDay(editingDay.id, status, note) {
                    selectedDay = null
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChallengeDayEditorSheet(
    day: ChallengeDayEntity,
    todayDate: String,
    dateFormatPattern: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (WorkStatus, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isFuture = day.activityDate > todayDate
    var status by remember(day) { mutableStateOf(WorkStatus.fromStorage(day.status)) }
    var note by remember(day) { mutableStateOf(day.note) }
    var validationError by remember(day) { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text(
                    text = "Day ${day.dayNumber}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = LocalDateUtil.formatDisplay(day.activityDate, dateFormatPattern) +
                        if (isFuture) " · Future Day" else if (day.activityDate == todayDate) " · Today" else "",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isFuture) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MyTargetTheme.colors.pendingBg,
                    border = BorderStroke(1.dp, MyTargetTheme.colors.pendingFg.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "Future days cannot be marked as Success yet. You can still plan notes ahead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MyTargetTheme.colors.pendingFg,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Column {
                Text(
                    text = "Day Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WorkStatus.entries.forEach { option ->
                        val disabled = isFuture && option == WorkStatus.SUCCESS
                        FilterChip(
                            selected = status == option,
                            enabled = !disabled,
                            onClick = {
                                status = option
                                validationError = null
                            },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("day_status_chip_${option.storageValue}"),
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Day Note (Optional)") },
                placeholder = { Text("Log reps, duration, thoughts, or obstacles...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_note_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !isSaving,
                    onClick = {
                        if (isFuture && status == WorkStatus.SUCCESS) {
                            validationError = "Future days cannot be marked as Success yet."
                        } else {
                            onSave(status, note)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_day_button"),
                ) {
                    Text(if (isSaving) "Saving..." else "Save Day")
                }
            }
        }
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    CleanBorderedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = color,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
