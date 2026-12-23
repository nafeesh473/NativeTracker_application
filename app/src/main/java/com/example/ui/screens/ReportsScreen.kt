package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.ReportPeriodFilter
import com.example.data.model.ReportsData
import com.example.data.repository.ProgressCalculator
import com.example.ui.components.CleanBorderedCard
import com.example.ui.components.TargetProgressBar
import com.example.ui.theme.MyTargetTheme
import com.example.ui.viewmodel.MyTargetUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: MyTargetUiState,
    computeReports: (MyTargetUiState, ReportPeriodFilter) -> ReportsData,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var selectedPeriod by remember { mutableStateOf(ReportPeriodFilter.ALL) }
    val reports = remember(state, selectedPeriod) { computeReports(state, selectedPeriod) }
    val ext = MyTargetTheme.colors

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Achievements & Reports") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReportPeriodFilter.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("report_filter_${period.name.lowercase()}"),
                        )
                    }
                }
            }

            item {
                Text(
                    text = "All metrics are calculated directly from your local database records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Completion Rate Progress Bars
            item {
                CleanBorderedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Completion Rates",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        RateRow("Daily Completion Rate (Today)", reports.dailyCompletionRate, ext.successFg)
                        RateRow("Monthly Completion Rate", reports.monthlyCompletionRate, ext.inProgressFg)
                        RateRow("Yearly Progress Rate", reports.yearlyProgressRate, MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Targets & Challenges Counters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ReportStatCard(
                            label = "Targets Created",
                            value = reports.totalTargetsCreated.toString(),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        ReportStatCard(
                            label = "Targets Completed",
                            value = reports.totalTargetsCompleted.toString(),
                            color = ext.successFg,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ReportStatCard(
                            label = "Completed Challenges",
                            value = reports.completedChallengesCount.toString(),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        ReportStatCard(
                            label = "Successful Days",
                            value = "${reports.totalSuccessfulChallengeDays}/${reports.totalChallengeDays}",
                            color = ext.successFg,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Task Breakdown
            item {
                CleanBorderedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Task Breakdown (${reports.totalTasks} Total)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        BreakdownRow("Successful Tasks", reports.totalSuccessfulTasks, ext.successFg)
                        BreakdownRow("In Progress Tasks", reports.totalInProgressTasks, ext.inProgressFg)
                        BreakdownRow("Pending Tasks", reports.totalPendingTasks, ext.pendingFg)
                        BreakdownRow("Not Started Tasks", reports.totalNotStartedTasks, ext.notStartedFg)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun RateRow(label: String, percent: Double, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = ProgressCalculator.formatPercent(percent),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = color,
            )
        }
        TargetProgressBar(percent = percent, color = color)
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    CleanBorderedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = color,
            )
        }
    }
}

@Composable
private fun BreakdownRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = color,
        )
    }
}
