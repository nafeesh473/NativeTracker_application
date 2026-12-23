package com.example.data.model

import com.example.core.model.DateFormatOption
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.ThemeMode
import com.example.core.model.WeekStartOption
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.SettingsEntity
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity

data class TargetWithProgress(
    val entity: TargetEntity,
    val type: TargetType,
    val status: TargetStatus,
    val totalDays: Int,
    val successfulDays: Int,
    val pendingDays: Int,
    val inProgressDays: Int,
    val remainingDays: Int,
    val completionPercent: Double,
    val hasChallengeDays: Boolean,
    val linkedTaskCount: Int,
    val completedTaskCount: Int,
) {
    val id: String get() = entity.id
    val title: String get() = entity.title
    val description: String get() = entity.description
    val startDate: String get() = entity.startDate
    val endDate: String get() = entity.endDate
    val durationDays: Int get() = entity.durationDays
}

data class DashboardStats(
    val todayDate: String,
    val todayTaskCount: Int,
    val completedTaskCount: Int,
    val pendingTaskCount: Int,
    val inProgressTaskCount: Int,
    val notStartedTaskCount: Int,
    val activeTargetsCount: Int,
    val activeChallengesCount: Int,
    val overallProgressPercent: Double,
)

data class ReportsData(
    val totalTargetsCreated: Int,
    val totalTargetsCompleted: Int,
    val totalSuccessfulTasks: Int,
    val totalPendingTasks: Int,
    val totalInProgressTasks: Int,
    val totalNotStartedTasks: Int,
    val totalTasks: Int,
    val dailyCompletionRate: Double,
    val monthlyCompletionRate: Double,
    val yearlyProgressRate: Double,
    val completedChallengesCount: Int,
    val totalSuccessfulChallengeDays: Int,
    val totalChallengeDays: Int,
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "08:00",
    val dateFormat: DateFormatOption = DateFormatOption.DD_MMM_YYYY,
    val weekStartsOn: WeekStartOption = WeekStartOption.MONDAY,
) {
    fun toEntity(): SettingsEntity = SettingsEntity(
        id = 1,
        theme = themeMode.storageValue,
        reminderEnabled = reminderEnabled,
        reminderTime = reminderTime,
        dateFormat = dateFormat.pattern,
        weekStartsOn = weekStartsOn.storageValue,
    )

    companion object {
        fun fromEntity(entity: SettingsEntity?): AppSettings {
            if (entity == null) return AppSettings()
            return AppSettings(
                themeMode = ThemeMode.fromStorage(entity.theme),
                reminderEnabled = entity.reminderEnabled,
                reminderTime = entity.reminderTime,
                dateFormat = DateFormatOption.fromPattern(entity.dateFormat),
                weekStartsOn = WeekStartOption.fromStorage(entity.weekStartsOn),
            )
        }
    }
}

data class BackupPayload(
    val schemaVersion: Int,
    val appName: String,
    val exportedAt: String,
    val targets: List<TargetEntity>,
    val tasks: List<TaskEntity>,
    val challengeDays: List<ChallengeDayEntity>,
    val settings: SettingsEntity,
)

data class CalendarDaySummary(
    val date: String,
    val hasSuccess: Boolean = false,
    val hasInProgress: Boolean = false,
    val hasPending: Boolean = false,
    val hasNotStarted: Boolean = false,
    val hasUpcomingTarget: Boolean = false,
    val taskCount: Int = 0,
    val challengeDayCount: Int = 0,
)

data class ChallengeDayWithTarget(
    val day: ChallengeDayEntity,
    val targetTitle: String,
    val targetTotalDays: Int,
    val targetStatus: TargetStatus,
) {
    val workStatus: WorkStatus get() = WorkStatus.fromStorage(day.status)
}
