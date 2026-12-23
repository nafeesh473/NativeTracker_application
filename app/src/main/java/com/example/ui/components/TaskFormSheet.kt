package com.example.ui.components

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.date.LocalDateUtil
import com.example.core.model.WorkStatus
import com.example.data.db.TaskEntity
import com.example.data.model.TargetWithProgress
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskFormSheet(
    editingTask: TaskEntity? = null,
    defaultDate: String = LocalDateUtil.today(),
    initialTargetId: String? = null,
    availableTargets: List<TargetWithProgress>,
    dateFormatPattern: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (
        title: String,
        description: String,
        taskDate: String,
        targetId: String?,
        startTime: String?,
        status: WorkStatus,
    ) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var description by remember(editingTask) { mutableStateOf(editingTask?.description ?: "") }
    var taskDate by remember(editingTask, defaultDate) { mutableStateOf(editingTask?.taskDate ?: defaultDate) }
    var startTime by remember(editingTask) { mutableStateOf(editingTask?.startTime) }
    var selectedTargetId by remember(editingTask, initialTargetId) {
        mutableStateOf(editingTask?.targetId ?: initialTargetId)
    }
    var status by remember(editingTask) {
        mutableStateOf(
            if (editingTask != null) WorkStatus.fromStorage(editingTask.status) else WorkStatus.NOT_STARTED,
        )
    }
    var titleError by remember { mutableStateOf<String?>(null) }
    var targetDropdownExpanded by remember { mutableStateOf(false) }

    val selectedTargetName = availableTargets.firstOrNull { it.id == selectedTargetId }?.title ?: "None (Standalone task)"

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingTask == null) "Add Daily Task" else "Edit Task",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (editingTask != null && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text("Task Title") },
                placeholder = { Text("e.g., Morning 30-min walk") },
                isError = titleError != null,
                supportingText = titleError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (Optional)") },
                placeholder = { Text("Notes or checklist details") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_description_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                DatePickerField(
                    label = "Task Date",
                    dateIso = taskDate,
                    dateFormatPattern = dateFormatPattern,
                    onDateSelected = { taskDate = it },
                    modifier = Modifier.weight(1.2f),
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Start Time (Opt.)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val parts = startTime?.split(":")
                                val initHour = parts?.getOrNull(0)?.toIntOrNull() ?: 8
                                val initMin = parts?.getOrNull(1)?.toIntOrNull() ?: 0
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        startTime = String.format(Locale.US, "%02d:%02d", h, m)
                                    },
                                    initHour,
                                    initMin,
                                    true,
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("task_time_picker_button"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = startTime ?: "Set time",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (startTime != null) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                        if (startTime != null) {
                            IconButton(
                                onClick = { startTime = null },
                                modifier = Modifier.testTag("clear_task_time_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear start time",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (availableTargets.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = targetDropdownExpanded,
                    onExpandedChange = { targetDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedTargetName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Link to Target (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = targetDropdownExpanded,
                        onDismissRequest = { targetDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Standalone task)") },
                            onClick = {
                                selectedTargetId = null
                                targetDropdownExpanded = false
                            },
                        )
                        availableTargets.forEach { target ->
                            DropdownMenuItem(
                                text = { Text("${target.title} (${target.type.label})") },
                                onClick = {
                                    selectedTargetId = target.id
                                    targetDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WorkStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("task_status_option_${st.storageValue}"),
                        )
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
                        if (title.trim().isEmpty()) {
                            titleError = "Please enter a task title."
                        } else {
                            onSave(
                                title.trim(),
                                description.trim(),
                                taskDate,
                                selectedTargetId,
                                startTime,
                                status,
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_task_button"),
                ) {
                    Text(if (isSaving) "Saving..." else if (editingTask == null) "Add Task" else "Save Task")
                }
            }
        }
    }
}
