package com.example.data.repository

import com.example.core.date.LocalDateUtil
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.WorkStatus
import com.example.data.backup.BackupJsonCodec
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.MyTargetDao
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity
import com.example.data.model.AppSettings
import com.example.data.model.BackupPayload
import com.example.data.model.DashboardStats
import com.example.data.model.TargetWithProgress
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomMyTargetRepository(
    private val dao: MyTargetDao,
) : MyTargetRepository {

    override val targets: Flow<List<TargetEntity>> = dao.observeTargets()
    override val tasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    override val challengeDays: Flow<List<ChallengeDayEntity>> = dao.observeAllChallengeDays()
    override val settings: Flow<AppSettings> = dao.observeSettings().map { AppSettings.fromEntity(it) }

    override fun observeTargetById(id: String): Flow<TargetEntity?> = dao.observeTargetById(id)

    override fun observeChallengeDays(targetId: String): Flow<List<ChallengeDayEntity>> =
        dao.observeChallengeDays(targetId)

    override suspend fun getTargetById(id: String): TargetEntity? = dao.getTargetById(id)
    override suspend fun getTargets(): List<TargetEntity> = dao.getAllTargetsOnce()
    override suspend fun getTasks(): List<TaskEntity> = dao.getAllTasksOnce()
    override suspend fun getChallengeDays(targetId: String): List<ChallengeDayEntity> =
        dao.getChallengeDaysOnce(targetId)

    override suspend fun createTarget(
        title: String,
        description: String,
        targetType: TargetType,
        startDate: String,
        durationDays: Int,
        repeatType: String,
    ): String {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Target title is required." }
        require(LocalDateUtil.isValidDate(startDate)) { "Invalid start date." }
        require(durationDays in 1..1095) { "Duration must be between 1 and 1,095 days." }

        val id = UUID.randomUUID().toString()
        val now = LocalDateUtil.nowIsoTimestamp()
        val endDate = LocalDateUtil.calculateInclusiveEndDate(startDate, durationDays)

        val target = TargetEntity(
            id = id,
            title = cleanTitle,
            description = description.trim(),
            targetType = targetType.storageValue,
            startDate = startDate,
            endDate = endDate,
            durationDays = durationDays,
            status = TargetStatus.ACTIVE.storageValue,
            repeatType = repeatType,
            createdAt = now,
            updatedAt = now,
        )

        val days = if (shouldGenerateChallengeDays(targetType, durationDays)) {
            generateChallengeDays(id, startDate, durationDays, now)
        } else {
            emptyList()
        }

        dao.createTargetWithChallengeDays(target, days)
        return id
    }

    override suspend fun updateTarget(
        id: String,
        title: String,
        description: String,
        targetType: TargetType,
        startDate: String,
        durationDays: Int,
        status: TargetStatus,
        repeatType: String,
    ) {
        val existing = dao.getTargetById(id) ?: throw IllegalStateException("Target not found.")
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Target title is required." }
        require(LocalDateUtil.isValidDate(startDate)) { "Invalid start date." }
        require(durationDays in 1..1095) { "Duration must be between 1 and 1,095 days." }

        val now = LocalDateUtil.nowIsoTimestamp()
        val endDate = LocalDateUtil.calculateInclusiveEndDate(startDate, durationDays)

        val scheduleChanged =
            existing.startDate != startDate ||
                existing.durationDays != durationDays ||
                TargetType.fromStorage(existing.targetType) != targetType

        val updated = existing.copy(
            title = cleanTitle,
            description = description.trim(),
            targetType = targetType.storageValue,
            startDate = startDate,
            endDate = endDate,
            durationDays = durationDays,
            status = status.storageValue,
            repeatType = repeatType,
            updatedAt = now,
        )

        if (!scheduleChanged) {
            dao.updateTargetAndSyncChallengeDays(updated, emptyList(), replaceDays = false)
            return
        }

        val shouldHaveDays = shouldGenerateChallengeDays(targetType, durationDays)
        val mergedDays = if (shouldHaveDays) {
            val previousByDate = dao.getChallengeDaysOnce(id).associateBy { it.activityDate }
            (1..durationDays).map { dayNumber ->
                val date = LocalDateUtil.addDays(startDate, dayNumber - 1)
                val preserved = previousByDate[date]
                ChallengeDayEntity(
                    id = preserved?.id ?: UUID.randomUUID().toString(),
                    targetId = id,
                    dayNumber = dayNumber,
                    activityDate = date,
                    status = preserved?.status ?: WorkStatus.NOT_STARTED.storageValue,
                    note = preserved?.note ?: "",
                    updatedAt = now,
                )
            }
        } else {
            emptyList()
        }

        dao.updateTargetAndSyncChallengeDays(updated, mergedDays, replaceDays = true)
    }

    override suspend fun updateTargetStatus(id: String, status: TargetStatus) {
        val existing = dao.getTargetById(id) ?: return
        dao.updateTarget(
            existing.copy(
                status = status.storageValue,
                updatedAt = LocalDateUtil.nowIsoTimestamp(),
            ),
        )
    }

    override suspend fun deleteTarget(id: String) {
        dao.deleteTargetById(id)
    }

    override suspend fun createTask(
        title: String,
        description: String,
        taskDate: String,
        targetId: String?,
        startTime: String?,
        status: WorkStatus,
    ): String {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Task title is required." }
        require(LocalDateUtil.isValidDate(taskDate)) { "Invalid task date." }

        val cleanTime = startTime?.trim()?.ifEmpty { null }
        require(cleanTime == null || TIME_REGEX.matches(cleanTime)) {
            "Invalid start time format. Use HH:MM (00:00–23:59)."
        }
        val now = LocalDateUtil.nowIsoTimestamp()
        val id = UUID.randomUUID().toString()
        val completedAt = if (status == WorkStatus.SUCCESS) now else null

        dao.insertTask(
            TaskEntity(
                id = id,
                targetId = targetId?.ifBlank { null },
                title = cleanTitle,
                description = description.trim(),
                taskDate = taskDate,
                status = status.storageValue,
                startTime = cleanTime,
                completedAt = completedAt,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    override suspend fun updateTask(
        id: String,
        title: String,
        description: String,
        taskDate: String,
        targetId: String?,
        startTime: String?,
        status: WorkStatus,
    ) {
        val existing = dao.getTaskById(id) ?: throw IllegalStateException("Task not found.")
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Task title is required." }
        require(LocalDateUtil.isValidDate(taskDate)) { "Invalid task date." }

        val cleanTime = startTime?.trim()?.ifEmpty { null }
        require(cleanTime == null || TIME_REGEX.matches(cleanTime)) {
            "Invalid start time format. Use HH:MM (00:00–23:59)."
        }
        val now = LocalDateUtil.nowIsoTimestamp()
        val completedAt = when (status) {
            WorkStatus.SUCCESS -> existing.completedAt ?: now
            else -> null
        }

        dao.updateTask(
            existing.copy(
                title = cleanTitle,
                description = description.trim(),
                taskDate = taskDate,
                targetId = targetId?.ifBlank { null },
                startTime = cleanTime,
                status = status.storageValue,
                completedAt = completedAt,
                updatedAt = now,
            ),
        )
    }

    override suspend fun updateTaskStatus(id: String, status: WorkStatus) {
        val existing = dao.getTaskById(id) ?: return
        val now = LocalDateUtil.nowIsoTimestamp()
        val completedAt = when (status) {
            WorkStatus.SUCCESS -> existing.completedAt ?: now
            else -> null
        }
        dao.updateTask(
            existing.copy(
                status = status.storageValue,
                completedAt = completedAt,
                updatedAt = now,
            ),
        )
    }

    override suspend fun deleteTask(id: String) {
        dao.deleteTaskById(id)
    }

    override suspend fun updateChallengeDay(
        dayId: String,
        status: WorkStatus,
        note: String,
        todayDate: String,
    ) {
        val existing = dao.getChallengeDayById(dayId)
            ?: throw IllegalStateException("Challenge day not found.")
        if (status == WorkStatus.SUCCESS && existing.activityDate > todayDate) {
            throw IllegalArgumentException("Future days cannot be marked as Success yet.")
        }
        dao.updateChallengeDay(
            existing.copy(
                status = status.storageValue,
                note = note.trim(),
                updatedAt = LocalDateUtil.nowIsoTimestamp(),
            ),
        )
    }

    override suspend fun getDashboardStatistics(todayDate: String): DashboardStats {
        val allTargets = dao.getAllTargetsOnce()
        val allTasks = dao.getAllTasksOnce()
        val allDays = dao.getAllChallengeDaysOnce()
        return ProgressCalculator.computeDashboardStats(allTargets, allTasks, allDays, todayDate)
    }

    override suspend fun saveSettings(settings: AppSettings) {
        dao.upsertSettings(settings.toEntity())
    }

    override suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            schemaVersion = BackupJsonCodec.SCHEMA_VERSION,
            appName = "MyTarget",
            exportedAt = LocalDateUtil.nowIsoTimestamp(),
            targets = dao.getAllTargetsOnce(),
            tasks = dao.getAllTasksOnce(),
            challengeDays = dao.getAllChallengeDaysOnce(),
            settings = dao.getSettingsOnce() ?: AppSettings().toEntity(),
        )
        return BackupJsonCodec.encode(payload)
    }

    override suspend fun importBackupJson(rawJson: String): ImportSummary {
        val payload = BackupJsonCodec.decodeAndValidate(rawJson).getOrThrow()
        dao.replaceAllData(
            targets = payload.targets,
            tasks = payload.tasks,
            challengeDays = payload.challengeDays,
            settings = payload.settings,
        )
        return ImportSummary(
            targetsCount = payload.targets.size,
            tasksCount = payload.tasks.size,
            challengeDaysCount = payload.challengeDays.size,
        )
    }

    override suspend fun clearAllUserData() {
        dao.clearUserData()
    }

    private fun shouldGenerateChallengeDays(type: TargetType, durationDays: Int): Boolean =
        when (type) {
            TargetType.CUSTOM -> durationDays >= 1
            TargetType.WEEKLY, TargetType.MONTHLY, TargetType.YEARLY -> durationDays >= 2
            TargetType.DAILY -> false
        }

    private fun generateChallengeDays(
        targetId: String,
        startDate: String,
        durationDays: Int,
        timestamp: String,
    ): List<ChallengeDayEntity> =
        (1..durationDays).map { dayNumber ->
            ChallengeDayEntity(
                id = UUID.randomUUID().toString(),
                targetId = targetId,
                dayNumber = dayNumber,
                activityDate = LocalDateUtil.addDays(startDate, dayNumber - 1),
                status = WorkStatus.NOT_STARTED.storageValue,
                note = "",
                updatedAt = timestamp,
            )
        }

    companion object {
        private val TIME_REGEX = Regex("""^([01]\d|2[0-3]):([0-5]\d)$""")
    }
}

object ProgressCalculator {

    fun computeTargetWithProgress(
        target: TargetEntity,
        days: List<ChallengeDayEntity>,
        linkedTasks: List<TaskEntity>,
        todayDate: String,
    ): TargetWithProgress {
        val type = TargetType.fromStorage(target.targetType)
        val status = TargetStatus.fromStorage(target.status)
        val completedLinkedTasks = linkedTasks.count {
            WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS && it.taskDate <= todayDate
        }

        if (days.isNotEmpty()) {
            val total = days.size
            // Never count future days as completed.
            val successful = days.count {
                WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS && it.activityDate <= todayDate
            }
            val pending = days.count {
                WorkStatus.fromStorage(it.status) == WorkStatus.PENDING
            }
            val inProgress = days.count {
                WorkStatus.fromStorage(it.status) == WorkStatus.IN_PROGRESS
            }
            val remaining = (total - successful).coerceAtLeast(0)
            val pct = if (total > 0) (successful.toDouble() / total.toDouble()) * 100.0 else 0.0
            return TargetWithProgress(
                entity = target,
                type = type,
                status = status,
                totalDays = total,
                successfulDays = successful,
                pendingDays = pending,
                inProgressDays = inProgress,
                remainingDays = remaining,
                completionPercent = pct.coerceIn(0.0, 100.0),
                hasChallengeDays = true,
                linkedTaskCount = linkedTasks.size,
                completedTaskCount = completedLinkedTasks,
            )
        }

        // Daily target without challenge_days: calculate from linked tasks or explicit completion.
        val pct = when {
            status == TargetStatus.COMPLETED -> 100.0
            linkedTasks.isNotEmpty() ->
                (completedLinkedTasks.toDouble() / linkedTasks.size.toDouble()) * 100.0
            else -> 0.0
        }
        return TargetWithProgress(
            entity = target,
            type = type,
            status = status,
            totalDays = target.durationDays,
            successfulDays = if (status == TargetStatus.COMPLETED) target.durationDays else 0,
            pendingDays = linkedTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.PENDING },
            inProgressDays = linkedTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.IN_PROGRESS },
            remainingDays = if (status == TargetStatus.COMPLETED) 0 else target.durationDays,
            completionPercent = pct.coerceIn(0.0, 100.0),
            hasChallengeDays = false,
            linkedTaskCount = linkedTasks.size,
            completedTaskCount = completedLinkedTasks,
        )
    }

    fun computeDashboardStats(
        targets: List<TargetEntity>,
        tasks: List<TaskEntity>,
        days: List<ChallengeDayEntity>,
        todayDate: String,
    ): DashboardStats {
        val todayTasks = tasks.filter { it.taskDate == todayDate }
        val completed = todayTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.SUCCESS }
        val pending = todayTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.PENDING }
        val inProgress = todayTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.IN_PROGRESS }
        val notStarted = todayTasks.count { WorkStatus.fromStorage(it.status) == WorkStatus.NOT_STARTED }

        val activeTargets = targets.filter { TargetStatus.fromStorage(it.status) == TargetStatus.ACTIVE }
        val daysByTarget = days.groupBy { it.targetId }
        val tasksByTarget = tasks.groupBy { it.targetId }

        val activeChallenges = activeTargets.count {
            val type = TargetType.fromStorage(it.targetType)
            type == TargetType.CUSTOM || (daysByTarget[it.id]?.isNotEmpty() == true && type != TargetType.DAILY)
        }

        val overallProgress = if (activeTargets.isNotEmpty()) {
            activeTargets.map { target ->
                computeTargetWithProgress(
                    target = target,
                    days = daysByTarget[target.id].orEmpty(),
                    linkedTasks = tasksByTarget[target.id].orEmpty(),
                    todayDate = todayDate,
                ).completionPercent
            }.average()
        } else if (todayTasks.isNotEmpty()) {
            (completed.toDouble() / todayTasks.size.toDouble()) * 100.0
        } else {
            0.0
        }

        return DashboardStats(
            todayDate = todayDate,
            todayTaskCount = todayTasks.size,
            completedTaskCount = completed,
            pendingTaskCount = pending,
            inProgressTaskCount = inProgress,
            notStartedTaskCount = notStarted,
            activeTargetsCount = activeTargets.size,
            activeChallengesCount = activeChallenges,
            overallProgressPercent = overallProgress.coerceIn(0.0, 100.0),
        )
    }

    fun formatPercent(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
    }
}
