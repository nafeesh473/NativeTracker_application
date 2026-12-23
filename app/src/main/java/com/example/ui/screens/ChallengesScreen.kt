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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.model.TargetStatus
import com.example.data.db.TargetEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TargetCardItem
import com.example.ui.viewmodel.MyTargetUiState

private enum class ChallengeTabFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
}

@Composable
fun ChallengesScreen(
    state: MyTargetUiState,
    onCreateChallenge: () -> Unit,
    onOpenChallenge: (String) -> Unit,
    onEditTarget: (TargetEntity) -> Unit,
    onChangeTargetStatus: (String, TargetStatus) -> Unit,
    onDeleteTarget: (TargetEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(ChallengeTabFilter.ALL) }

    val challenges = remember(state.targets, filter) {
        state.targets
            .filter { it.hasChallengeDays }
            .filter {
                when (filter) {
                    ChallengeTabFilter.ALL -> true
                    ChallengeTabFilter.ACTIVE -> it.status == TargetStatus.ACTIVE
                    ChallengeTabFilter.PAUSED -> it.status == TargetStatus.PAUSED
                    ChallengeTabFilter.COMPLETED -> it.status == TargetStatus.COMPLETED
                }
            }
            .sortedByDescending { it.entity.createdAt }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Challenges & Habits",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Track day-by-day consistency. Missing a day never ends your challenge.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChallengeTabFilter.entries.forEach { tab ->
                    FilterChip(
                        selected = filter == tab,
                        onClick = { filter = tab },
                        label = { Text(tab.label) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (challenges.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No challenges yet",
                        subtitle = "Create a 7, 21, 30, 40, 60, 90-day or custom challenge to unlock the visual day-wise tracker.",
                        actionLabel = "Create Challenge",
                        onAction = onCreateChallenge,
                    )
                }
            } else {
                items(challenges, key = { it.id }) { item ->
                    TargetCardItem(
                        item = item,
                        dateFormatPattern = state.settings.dateFormat.pattern,
                        onOpen = { onOpenChallenge(item.id) },
                        onEdit = { onEditTarget(item.entity) },
                        onChangeStatus = { newStatus -> onChangeTargetStatus(item.id, newStatus) },
                        onDelete = { onDeleteTarget(item.entity) },
                    )
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
