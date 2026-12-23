package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.TargetSortOption
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.data.db.TargetEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TargetCardItem
import com.example.ui.viewmodel.MyTargetUiState

enum class TargetFilterTab(val label: String) {
    ALL("All"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    PAUSED("Paused"),
}

@Composable
fun TargetsScreen(
    state: MyTargetUiState,
    onCreateTarget: () -> Unit,
    onOpenTarget: (String) -> Unit,
    onEditTarget: (TargetEntity) -> Unit,
    onChangeTargetStatus: (String, TargetStatus) -> Unit,
    onDeleteTarget: (TargetEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(TargetFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(TargetSortOption.NEWEST) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    val filteredTargets = remember(state.targets, selectedFilter, searchQuery, sortOption) {
        val byFilter = state.targets.filter { item ->
            when (selectedFilter) {
                TargetFilterTab.ALL -> true
                TargetFilterTab.DAILY -> item.type == TargetType.DAILY
                TargetFilterTab.WEEKLY -> item.type == TargetType.WEEKLY
                TargetFilterTab.MONTHLY -> item.type == TargetType.MONTHLY
                TargetFilterTab.YEARLY -> item.type == TargetType.YEARLY
                TargetFilterTab.CUSTOM -> item.type == TargetType.CUSTOM
                TargetFilterTab.ACTIVE -> item.status == TargetStatus.ACTIVE
                TargetFilterTab.COMPLETED -> item.status == TargetStatus.COMPLETED
                TargetFilterTab.PAUSED -> item.status == TargetStatus.PAUSED
            }
        }
        val query = searchQuery.trim()
        val bySearch = if (query.isEmpty()) {
            byFilter
        } else {
            byFilter.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
            }
        }
        when (sortOption) {
            TargetSortOption.NEWEST -> bySearch.sortedByDescending { it.entity.createdAt }
            TargetSortOption.END_DATE -> bySearch.sortedBy { it.endDate }
            TargetSortOption.PROGRESS_HIGH -> bySearch.sortedByDescending { it.completionPercent }
            TargetSortOption.TITLE_AZ -> bySearch.sortedBy { it.title.lowercase() }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "My Targets",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${filteredTargets.size} shown · ${state.targets.size} total",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(
                        onClick = { sortMenuOpen = true },
                        modifier = Modifier.testTag("targets_sort_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sort,
                            contentDescription = "Sort targets",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                    ) {
                        TargetSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (option == sortOption) "✓ ${option.label}" else option.label,
                                    )
                                },
                                onClick = {
                                    sortOption = option
                                    sortMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search targets...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_search_clear),
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("targets_search_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TargetFilterTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("filter_chip_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (filteredTargets.isEmpty()) {
                item {
                    EmptyStateView(
                        title = if (state.targets.isEmpty()) "No targets yet" else "No matching targets",
                        subtitle = if (state.targets.isEmpty()) {
                            "Create daily, weekly, monthly, yearly, or custom duration targets to track real progress."
                        } else {
                            "Try changing the filter or search text."
                        },
                        actionLabel = if (state.targets.isEmpty()) "Create Target" else null,
                        onAction = if (state.targets.isEmpty()) onCreateTarget else null,
                        showIllustration = state.targets.isEmpty(),
                    )
                }
            } else {
                items(filteredTargets, key = { it.id }) { item ->
                    TargetCardItem(
                        item = item,
                        dateFormatPattern = state.settings.dateFormat.pattern,
                        onOpen = { onOpenTarget(item.id) },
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
