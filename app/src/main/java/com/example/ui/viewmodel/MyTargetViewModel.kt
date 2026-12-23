package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.date.LocalDateUtil
import com.example.core.model.ReportPeriodFilter
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity
import com.example.data.model.AppSettings
import com.example.data.model.CalendarDaySummary
import com.example.data.model.ChallengeDayWithTarget
import com.example.data.model.DashboardStats
import com.example.data.model.ReportsData
import com.example.data.model.TargetWithProgress
import com.example.data.repository.MyTargetRepository
import com.example.data.repository.ProgressCalculator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
}

data class MyTargetUiState(
    val isLoading: Boolean = true,
    val todayDate: String = LocalDateUtil.today(),
    val targets: List<TargetWithProgress> = emptyList(),
    val allTasks: List<TaskEntity> = emptyList(),
    val todayTasks: List<TaskEntity> = emptyList(),
    val allChallengeDays: List<ChallengeDayEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val dashboardStats: DashboardStats = DashboardStats(
        todayDate = LocalDateUtil.today(),
        todayTaskCount = 0,
        completedTaskCount = 0,
        pendingTaskCount = 0,
        inProgressTaskCount = 0,
        notStartedTaskCount = 0,
        activeTargetsCount = 0,
        activeChallengesCount = 0,
        overallProgressPercent = 0.0,
    ),
    val calendarSummaries: Map<String, CalendarDaySummary> = emptyMap(),
    val challengeDaysByDate: Map<String, List<ChallengeDayWithTarget>> = emptyMap(),
)

class MyTargetViewModel(
    private val repository: MyTargetRepository,
) : ViewModel() {

    private val todayFlow = MutableStateFlow(LocalDateUtil.today())

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<MyTargetUiState> = combine(
        repository.targets,
        repository.tasks,
        repository.challengeDays,
        repository.settings,
        todayFlow,
    ) { targets, tasks, days, settings, today ->
        buildUiState(targets, tasks, days, settings, today)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MyTargetUiState(isLoading = true),
    )

    fun refreshTodayDate() {
        val current = LocalDateUtil.today()
        if (todayFlow.value != current) {
            todayFlow.value = current
        }
    }

    private fun buildUiState(
        targets: List<TargetEntity>,
        tasks: List<TaskEntity>,
        days: List<ChallengeDayEntity>,
        settings: AppSettings,
        today: String,
    ): MyTargetUiState {
        val daysByTarget = days.groupBy { it.targetId }
        val tasksByTarget = tasks.groupBy { it.targetId }
        val targetMap = targets.associateBy { it.id }

        val targetsWithProgress = targets.map { target ->
            ProgressCalculator.computeTargetWithProgress(
                target = target,
                days = daysByTarget[target.id].orEmpty(),
                linkedTasks = tasksByTarget[target.id].orEmpty(),
                todayDate = today,
            )
        }

        val todayTasks = tasks.filter { it.taskDate == today }
            .sortedWith(compareBy({ it.startTime ?: "99:99" }, { it.createdAt }))

        val dashboardStats = ProgressCalculator.computeDashboardStats(targets, tasks, days, today)

        val summaryBuilders = HashMap<String, CalendarDaySummary>()
        fun updateSummary(date: String, transform: (CalendarDaySummary) -> CalendarDaySummary) {
            val existing = summaryBuilders[date] ?: CalendarDaySummary(date = date)
            summaryBuilders[date] = transform(existing)
        }

        for (task in tasks) {
            val status = WorkStatus.fromStorage(task.status)
            updateSummary(task.taskDate) { s ->
                s.copy(
                    hasSuccess = s.hasSuccess || status == WorkStatus.SUCCESS,
                    hasInProgress = s.hasInProgress || status == WorkStatus.IN_PROGRESS,
                    hasPending = s.hasPending || status == WorkStatus.PENDING,
                    hasNotStarted = s.hasNotStarted || status == WorkStatus.NOT_STARTED,
                    taskCount = s.taskCount + 1,
                )
            }
        }

        val challengeDaysByDate = HashMap<String, MutableList<ChallengeDayWithTarget>>()
        for (day in days) {
            val parent = targetMap[day.targetId] ?: continue
            val status = WorkStatus.fromStorage(day.status)
            updateSummary(day.activityDate) { s ->
                s.copy(
                    hasSuccess = s.hasSuccess || status == WorkStatus.SUCCESS,
                    hasInProgress = s.hasInProgress || status == WorkStatus.IN_PROGRESS,
                    hasPending = s.hasPending || status == WorkStatus.PENDING,
                    hasNotStarted = s.hasNotStarted || status == WorkStatus.NOT_STARTED,
                    challengeDayCount = s.challengeDayCount + 1,
                )
            }
            challengeDaysByDate.getOrPut(day.activityDate) { mutableListOf() }.add(
                ChallengeDayWithTarget(
                    day = day,
                    targetTitle = parent.title,
                    targetTotalDays = parent.durationDays,
                    targetStatus = TargetStatus.fromStorage(parent.status),
                ),
            )
        }

        for (target in targets) {
            if (target.startDate > today && TargetStatus.fromStorage(target.status) == TargetStatus.ACTIVE) {
                updateSummary(target.startDate) { s -> s.copy(hasUpcomingTarget = true) }
            }
        }

        return MyTargetUiState(
            isLoading = false,
            todayDate = today,
            targets = targetsWithProgress,
            allTasks = tasks,
            todayTasks = todayTasks,
            allChallengeDays = days,
            settings = settings,
            dashboardStats = dashboardStats,
            calendarSummaries = summaryBuilders,
            challengeDaysByDate = challengeDaysByDate,
        )
    }

    fun computeReports(state: MyTargetUiState, filter: ReportPeriodFilter): ReportsData {
        val today = state.todayDate
        val currentMonth = LocalDateUtil.yearMonthKey(today)
        val currentYear = LocalDateUtil.yearKey(today)

        fun matchesPeriod(dateStr: String): Boolean = when (filter) {
            ReportPeriodFilter.ALL -> true
            ReportPeriodFilter.TODAY -> dateStr == today
            ReportPeriodFilter.THIS_MONTH -> LocalDateUtil.yearMonthKey(dateStr) == currentMonth
            ReportPeriodFilter.THIS_YEAR -> LocalDateUtil.yearKey(dateStr) == currentYear
        }

        val filteredTargets = state.targets.filter { matchesPeriod(it.startDate) || matchesPeriod(it.endDate) }
        val filteredTasks = state.allTasks.filter { matchesPeriod(it.taskDate) }
        val filteredDays = state.allChallengeDays.filter { matchesPeriod(it.activityDate) }

        val successTasks = filteredTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS }
        val pendingTasks = filteredTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.PENDING }
        val inProgressTasks = filteredTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.IN_PROGRESS }
        val notStartedTasks = filteredTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.NOT_STARTED }

        val todayTasks = state.allTasks.filter { it.taskDate == today }
        val dailyRate = if (todayTasks.isNotEmpty()) {
            todayTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS } * 100.0 / todayTasks.size
        } else {
            0.0
        }

        val monthTasks = state.allTasks.filter {
            LocalDateUtil.yearMonthKey(it.taskDate) == currentMonth && it.taskDate <= today
        }
        val monthDays = state.allChallengeDays.filter {
            LocalDateUtil.yearMonthKey(it.activityDate) == currentMonth && it.activityDate <= today
        }
        val monthTotal = monthTasks.size + monthDays.size
        val monthSuccess =
            monthTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS } +
                monthDays.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS }
        val monthlyRate = if (monthTotal > 0) monthSuccess * 100.0 / monthTotal else 0.0

        val yearTasks = state.allTasks.filter {
            LocalDateUtil.yearKey(it.taskDate) == currentYear && it.taskDate <= today
        }
        val yearDays = state.allChallengeDays.filter {
            LocalDateUtil.yearKey(it.activityDate) == currentYear && it.activityDate <= today
        }
        val yearTotal = yearTasks.size + yearDays.size
        val yearSuccess =
            yearTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS } +
                yearDays.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS }
        val yearlyRate = if (yearTotal > 0) yearSuccess * 100.0 / yearTotal else 0.0

        val completedChallenges = filteredTargets.count {
            it.hasChallengeDays &&
                (it.status == TargetStatus.COMPLETED || (it.totalDays > 0 && it.successfulDays == it.totalDays))
        }

        val successfulChallengeDays = filteredDays.count {
            WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS && it.activityDate <= today
        }

        return ReportsData(
            totalTargetsCreated = filteredTargets.size,
            totalTargetsCompleted = filteredTargets.count { it.status == TargetStatus.COMPLETED },
            totalSuccessfulTasks = successTasks,
            totalPendingTasks = pendingTasks,
            totalInProgressTasks = inProgressTasks,
            totalNotStartedTasks = notStartedTasks,
            totalTasks = filteredTasks.size,
            dailyCompletionRate = dailyRate,
            monthlyCompletionRate = monthlyRate,
            yearlyProgressRate = yearlyRate,
            completedChallengesCount = completedChallenges,
            totalSuccessfulChallengeDays = successfulChallengeDays,
            totalChallengeDays = filteredDays.size,
        )
    }

    fun saveTarget(
        editingId: String?,
        title: String,
        description: String,
        targetType: TargetType,
        startDate: String,
        durationDays: Int,
        status: TargetStatus = TargetStatus.ACTIVE,
        onSaved: (String) -> Unit = {},
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val targetId = if (editingId == null) {
                    val newId = repository.createTarget(
                        title = title,
                        description = description,
                        targetType = targetType,
                        startDate = startDate,
                        durationDays = durationDays,
                    )
                    _events.emit(UiEvent.ShowMessage("Target created."))
                    newId
                } else {
                    repository.updateTarget(
                        id = editingId,
                        title = title,
                        description = description,
                        targetType = targetType,
                        startDate = startDate,
                        durationDays = durationDays,
                        status = status,
                    )
                    _events.emit(UiEvent.ShowMessage("Target updated."))
                    editingId
                }
                onSaved(targetId)
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to save target.", isError = true))
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateTargetStatus(targetId: String, status: TargetStatus) {
        viewModelScope.launch {
            try {
                repository.updateTargetStatus(targetId, status)
                val msg = when (status) {
                    TargetStatus.ACTIVE -> "Target resumed."
                    TargetStatus.PAUSED -> "Target paused."
                    TargetStatus.COMPLETED -> "Target marked as completed."
                }
                _events.emit(UiEvent.ShowMessage(msg))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Could not update target status.", isError = true))
            }
        }
    }

    fun deleteTarget(targetId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.deleteTarget(targetId)
                _events.emit(UiEvent.ShowMessage("Target deleted."))
                onDeleted()
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to delete target.", isError = true))
            }
        }
    }

    fun saveTask(
        editingId: String?,
        title: String,
        description: String,
        taskDate: String,
        targetId: String?,
        startTime: String?,
        status: WorkStatus,
        onSaved: () -> Unit = {},
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                if (editingId == null) {
                    repository.createTask(
                        title = title,
                        description = description,
                        taskDate = taskDate,
                        targetId = targetId,
                        startTime = startTime,
                        status = status,
                    )
                    _events.emit(UiEvent.ShowMessage("Task added."))
                } else {
                    repository.updateTask(
                        id = editingId,
                        title = title,
                        description = description,
                        taskDate = taskDate,
                        targetId = targetId,
                        startTime = startTime,
                        status = status,
                    )
                    _events.emit(UiEvent.ShowMessage("Task updated."))
                }
                onSaved()
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to save task.", isError = true))
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateTaskStatus(taskId: String, status: WorkStatus) {
        viewModelScope.launch {
            try {
                repository.updateTaskStatus(taskId, status)
                _events.emit(UiEvent.ShowMessage("Task set to ${status.label}."))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to update task.", isError = true))
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            try {
                repository.deleteTask(taskId)
                _events.emit(UiEvent.ShowMessage("Task deleted."))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to delete task.", isError = true))
            }
        }
    }

    fun updateChallengeDay(dayId: String, status: WorkStatus, note: String, onDone: () -> Unit = {}) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.updateChallengeDay(
                    dayId = dayId,
                    status = status,
                    note = note,
                    todayDate = LocalDateUtil.today(),
                )
                _events.emit(UiEvent.ShowMessage("Day updated to ${status.label}."))
                onDone()
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to update day.", isError = true))
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateSettings(settings: AppSettings) {
        viewModelScope.launch {
            try {
                repository.saveSettings(settings)
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to save settings.", isError = true))
            }
        }
    }

    suspend fun exportBackupJson(): Result<String> = runCatching {
        repository.exportBackupJson()
    }

    fun importBackupJson(rawJson: String) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val summary = repository.importBackupJson(rawJson)
                _events.emit(
                    UiEvent.ShowMessage(
                        "Restored ${summary.targetsCount} targets, ${summary.tasksCount} tasks, ${summary.challengeDaysCount} challenge days.",
                    ),
                )
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Invalid backup file.", isError = true))
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun emitMessage(message: String, isError: Boolean = false) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message, isError = isError))
        }
    }

    fun clearAllUserData() {
        viewModelScope.launch {
            try {
                repository.clearAllUserData()
                _events.emit(UiEvent.ShowMessage("All application data cleared."))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to clear data.", isError = true))
            }
        }
    }

    class Factory(private val repository: MyTargetRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MyTargetViewModel::class.java)) {
                return MyTargetViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
