package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.date.LocalDateUtil
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.data.db.TargetEntity

private val CUSTOM_DURATION_PRESETS = listOf(7, 21, 30, 40, 60, 90)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TargetFormSheet(
    editingTarget: TargetEntity? = null,
    initialType: TargetType = TargetType.CUSTOM,
    defaultStartDate: String = LocalDateUtil.today(),
    dateFormatPattern: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        targetType: TargetType,
        startDate: String,
        durationDays: Int,
        status: TargetStatus,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingTarget) { mutableStateOf(editingTarget?.title ?: "") }
    var description by remember(editingTarget) { mutableStateOf(editingTarget?.description ?: "") }
    var selectedType by remember(editingTarget, initialType) {
        mutableStateOf(
            if (editingTarget != null) TargetType.fromStorage(editingTarget.targetType) else initialType,
        )
    }
    var startDate by remember(editingTarget, defaultStartDate) {
        mutableStateOf(editingTarget?.startDate ?: defaultStartDate)
    }
    var customDaysText by remember(editingTarget, initialType) {
        mutableStateOf(
            editingTarget?.durationDays?.toString()
                ?: if (initialType == TargetType.CUSTOM) "40" else "30",
        )
    }
    var status by remember(editingTarget) {
        mutableStateOf(
            if (editingTarget != null) TargetStatus.fromStorage(editingTarget.status) else TargetStatus.ACTIVE,
        )
    }
    var titleError by remember { mutableStateOf<String?>(null) }
    var durationError by remember { mutableStateOf<String?>(null) }

    val parsedStart = LocalDateUtil.parseOrNull(startDate) ?: LocalDateUtil.parse(LocalDateUtil.today())
    val computedDuration = when (selectedType) {
        TargetType.DAILY -> 1
        TargetType.WEEKLY -> 7
        TargetType.MONTHLY -> LocalDateUtil.daysInMonth(parsedStart.year, parsedStart.month)
        TargetType.YEARLY -> LocalDateUtil.daysInYear(parsedStart.year)
        TargetType.CUSTOM -> customDaysText.toIntOrNull() ?: 0
    }
    val previewEndDate = if (computedDuration in 1..1095) {
        LocalDateUtil.calculateInclusiveEndDate(startDate, computedDuration)
    } else {
        null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (editingTarget == null) "Create New Target" else "Edit Target",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text("Target Title") },
                placeholder = { Text("e.g., 40 Days Exercise Challenge") },
                isError = titleError != null,
                supportingText = titleError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_title_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (Optional)") },
                placeholder = { Text("Add a short goal description") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_description_input"),
            )

            Column {
                Text(
                    text = "Target Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TargetType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                durationError = null
                            },
                            label = { Text(type.label) },
                            modifier = Modifier.testTag("target_type_chip_${type.storageValue}"),
                        )
                    }
                }
            }

            if (selectedType == TargetType.CUSTOM) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Challenge Duration (Days)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CUSTOM_DURATION_PRESETS.forEach { days ->
                            FilterChip(
                                selected = customDaysText == days.toString(),
                                onClick = {
                                    customDaysText = days.toString()
                                    durationError = null
                                },
                                label = { Text("${days}d") },
                                modifier = Modifier.testTag("duration_preset_$days"),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { raw ->
                            customDaysText = raw.filter { it.isDigit() }.take(4)
                            durationError = null
                        },
                        label = { Text("Custom Number of Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = durationError != null,
                        supportingText = durationError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_duration_input"),
                    )
                }
            }

            DatePickerField(
                label = "Start Date (Day 1)",
                dateIso = startDate,
                dateFormatPattern = dateFormatPattern,
                onDateSelected = { startDate = it },
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Schedule Summary (Inclusive Counting)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (previewEndDate != null) {
                            "$computedDuration ${if (computedDuration == 1) "day" else "days"} · Ends ${
                                LocalDateUtil.formatDisplay(previewEndDate, dateFormatPattern)
                            }"
                        } else {
                            "Enter a valid duration between 1 and 1,095 days."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("target_end_date_preview"),
                    )
                }
            }

            if (editingTarget != null) {
                Column {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TargetStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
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
                        var valid = true
                        if (title.trim().isEmpty()) {
                            titleError = "Please enter a target title."
                            valid = false
                        }
                        if (computedDuration !in 1..1095) {
                            durationError = "Enter between 1 and 1,095 days."
                            valid = false
                        }
                        if (valid) {
                            onSave(
                                title.trim(),
                                description.trim(),
                                selectedType,
                                startDate,
                                computedDuration,
                                status,
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_target_button"),
                ) {
                    Text(if (isSaving) "Saving..." else if (editingTarget == null) "Create Target" else "Save Changes")
                }
            }
        }
    }
}
