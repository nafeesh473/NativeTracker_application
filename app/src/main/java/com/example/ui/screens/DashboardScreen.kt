package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.date.LocalDateUtil
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.WorkStatus
import com.example.data.db.TaskEntity
import com.example.data.model.TargetWithProgress
import com.example.data.repository.ProgressCalculator
import com.example.ui.components.CleanBorderedCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TargetProgressBar
import com.example.ui.components.TaskCardItem
import com.example.ui.theme.MyTargetTheme
import com.example.ui.viewmodel.MyTargetUiState

@Composable
fun DashboardScreen(
    state: MyTargetUiState,
    onQuickAddTarget: () -> Unit,
    onQuickAddTask: () -> Unit,
    onOpenTarget: (String) -> Unit,
    onSeeAllTargets: () -> Unit,
    onSeeAllChallenges: () -> Unit,
    onOpenReports: () -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onChangeTaskStatus: (String, WorkStatus) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = state.dashboardStats
    val ext = MyTargetTheme.colors
    val targetTitles = state.targets.associate { it.id to it.title }
    val activeChallenges = state.targets.filter {
        it.status == TargetStatus.ACTIVE && it.hasChallengeDays &&
            (it.type == TargetType.CUSTOM || it.type == TargetType.WEEKLY || it.type == TargetType.MONTHLY || it.type == TargetType.YEARLY)
    }.take(3)
    val recentPastTasks = state.allTasks.filter { it.taskDate < state.todayDate }.take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: Greeting + Date + Reports shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = LocalDateUtil.greetingForHour(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = LocalDateUtil.formatFullWithWeekday(state.todayDate),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenReports,
                    modifier = Modifier.testTag("dashboard_reports_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Assessment,
                        contentDescription = stringResource(R.string.cd_reports),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onQuickAddTarget,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_target_button"),
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Target", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onQuickAddTask,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_task_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Task", maxLines = 1)
                }
            }
        }

        // Overall Progress Summary Card
        item {
            CleanBorderedCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Overall Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${stats.activeTargetsCount} active targets · ${stats.activeChallengesCount} challenges",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = ProgressCalculator.formatPercent(stats.overallProgressPercent),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    TargetProgressBar(percent = stats.overallProgressPercent)
                }
            }
        }

        // Compact 2x2 Task KPI Grid (Bootstrap clean outlined tiles)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DashboardStatTile(
                        label = "Today's Tasks",
                        value = stats.todayTaskCount.toString(),
                        accent = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    DashboardStatTile(
                        label = "Completed",
                        value = stats.completedTaskCount.toString(),
                        accent = ext.successFg,
                        icon = {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = ext.successFg,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DashboardStatTile(
                        label = "In Progress",
                        value = stats.inProgressTaskCount.toString(),
                        accent = ext.inProgressFg,
                        icon = {
                            Icon(
                                Icons.Outlined.HourglassTop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = ext.inProgressFg,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    DashboardStatTile(
                        label = "Pending",
                        value = stats.pendingTaskCount.toString(),
                        accent = ext.pendingFg,
                        icon = {
                            Icon(
                                Icons.Outlined.PendingActions,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = ext.pendingFg,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // First-launch friendly empty state if completely fresh
        if (state.targets.isEmpty() && state.allTasks.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Start planning your goals",
                    subtitle = "Create a daily target, task, or a 40-day challenge. Everything stays stored privately on your device.",
                    actionLabel = "Create First Target",
                    onAction = onQuickAddTarget,
                )
            }
        } else {
            // Today's Tasks Section
            item {
                SectionHeader(
                    title = "Today's Tasks",
                    actionText = "Add Task",
                    onAction = onQuickAddTask,
                )
            }

            if (state.todayTasks.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No tasks scheduled for today",
                        subtitle = "Add a focused task for today and update its status as you make progress.",
                        actionLabel = "Add Today's Task",
                        onAction = onQuickAddTask,
                        showIllustration = false,
                    )
                }
            } else {
                items(state.todayTasks, key = { "today_${it.id}" }) { task ->
                    TaskCardItem(
                        task = task,
                        linkedTargetTitle = task.targetId?.let { targetTitles[it] },
                        onChangeStatus = { newStatus -> onChangeTaskStatus(task.id, newStatus) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) },
                    )
                }
            }

            // Active Challenges Section
            item {
                SectionHeader(
                    title = "Active Challenges",
                    actionText = if (activeChallenges.isNotEmpty()) "View All" else "All Targets",
                    onAction = if (activeChallenges.isNotEmpty()) onSeeAllChallenges else onSeeAllTargets,
                )
            }

            if (activeChallenges.isEmpty()) {
                item {
                    CleanBorderedCard(onClick = onQuickAddTarget) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No active multi-day challenges",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = "Try a 21, 30, or 40-day habit challenge with day-wise tracking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = onQuickAddTarget) {
                                Text("Create")
                            }
                        }
                    }
                }
            } else {
                items(activeChallenges, key = { "challenge_${it.id}" }) { challenge ->
                    CompactChallengeRow(
                        item = challenge,
                        dateFormatPattern = state.settings.dateFormat.pattern,
                        onClick = { onOpenTarget(challenge.id) },
                    )
                }
            }

            // Recent Task History
            if (recentPastTasks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Recent Task History",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                items(recentPastTasks, key = { "hist_${it.id}" }) { task ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = LocalDateUtil.formatDisplay(task.taskDate, state.settings.dateFormat.pattern),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        TaskCardItem(
                            task = task,
                            linkedTargetTitle = task.targetId?.let { targetTitles[it] },
                            onChangeStatus = { newStatus -> onChangeTaskStatus(task.id, newStatus) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DashboardStatTile(
    label: String,
    value: String,
    accent: Color,
    icon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    CleanBorderedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (icon != null) icon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
    }
}

@Composable
private fun CompactChallengeRow(
    item: TargetWithProgress,
    dateFormatPattern: String,
    onClick: () -> Unit,
) {
    CleanBorderedCard(onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.successfulDays}/${item.totalDays} days · Ends ${
                            LocalDateUtil.formatDisplay(item.endDate, dateFormatPattern)
                        }",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = ProgressCalculator.formatPercent(item.completionPercent),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
            TargetProgressBar(percent = item.completionPercent)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionText)
            }
        }
    }
}
