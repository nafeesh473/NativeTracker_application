package com.example.data.repository

import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity
import com.example.data.model.AppSettings
import com.example.data.model.DashboardStats
import kotlinx.coroutines.flow.Flow

interface MyTargetRepository {
    val targets: Flow<List<TargetEntity>>
    val tasks: Flow<List<TaskEntity>>
    val challengeDays: Flow<List<ChallengeDayEntity>>
    val settings: Flow<AppSettings>

    fun observeTargetById(id: String): Flow<TargetEntity?>
    fun observeChallengeDays(targetId: String): Flow<List<ChallengeDayEntity>>

    suspend fun getTargetById(id: String): TargetEntity?
    suspend fun getTargets(): List<TargetEntity>
    suspend fun getTasks(): List<TaskEntity>
    suspend fun getChallengeDays(targetId: String): List<ChallengeDayEntity>

    suspend fun createTarget(
        title: String,
        description: String,
        targetType: TargetType,
        startDate: String,
        durationDays: Int,
        repeatType: String = "none",
    ): String

    suspend fun updateTarget(
        id: String,
        title: String,
        description: String,
        targetType: TargetType,
        startDate: String,
        durationDays: Int,
        status: TargetStatus,
        repeatType: String = "none",
    )

    suspend fun updateTargetStatus(id: String, status: TargetStatus)
    suspend fun deleteTarget(id: String)

    suspend fun createTask(
        title: String,
        description: String,
        taskDate: String,
        targetId: String? = null,
        startTime: String? = null,
        status: WorkStatus = WorkStatus.NOT_STARTED,
    ): String

    suspend fun updateTask(
        id: String,
        title: String,
        description: String,
        taskDate: String,
        targetId: String? = null,
        startTime: String? = null,
        status: WorkStatus,
    )

    suspend fun updateTaskStatus(id: String, status: WorkStatus)
    suspend fun deleteTask(id: String)

    suspend fun updateChallengeDay(
        dayId: String,
        status: WorkStatus,
        note: String,
        todayDate: String,
    )

    suspend fun getDashboardStatistics(todayDate: String): DashboardStats

    suspend fun saveSettings(settings: AppSettings)
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(rawJson: String): ImportSummary
    suspend fun clearAllUserData()
}

data class ImportSummary(
    val targetsCount: Int,
    val tasksCount: Int,
    val challengeDaysCount: Int,
)
