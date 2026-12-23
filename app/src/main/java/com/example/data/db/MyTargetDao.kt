package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MyTargetDao {

    // Targets
    @Query("SELECT * FROM targets ORDER BY created_at DESC")
    fun observeTargets(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM targets ORDER BY created_at DESC")
    suspend fun getAllTargetsOnce(): List<TargetEntity>

    @Query("SELECT * FROM targets WHERE id = :id LIMIT 1")
    fun observeTargetById(id: String): Flow<TargetEntity?>

    @Query("SELECT * FROM targets WHERE id = :id LIMIT 1")
    suspend fun getTargetById(id: String): TargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTarget(target: TargetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargets(targets: List<TargetEntity>)

    @Update
    suspend fun updateTarget(target: TargetEntity)

    @Query("DELETE FROM targets WHERE id = :id")
    suspend fun deleteTargetById(id: String)

    @Query("DELETE FROM targets")
    suspend fun deleteAllTargets()

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY task_date DESC, COALESCE(start_time, '99:99') ASC, created_at DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY task_date DESC, COALESCE(start_time, '99:99') ASC, created_at DESC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE task_date = :date ORDER BY COALESCE(start_time, '99:99') ASC, created_at ASC")
    fun observeTasksByDate(date: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    // Challenge Days
    @Query("SELECT * FROM challenge_days ORDER BY target_id ASC, day_number ASC")
    fun observeAllChallengeDays(): Flow<List<ChallengeDayEntity>>

    @Query("SELECT * FROM challenge_days ORDER BY target_id ASC, day_number ASC")
    suspend fun getAllChallengeDaysOnce(): List<ChallengeDayEntity>

    @Query("SELECT * FROM challenge_days WHERE target_id = :targetId ORDER BY day_number ASC")
    fun observeChallengeDays(targetId: String): Flow<List<ChallengeDayEntity>>

    @Query("SELECT * FROM challenge_days WHERE target_id = :targetId ORDER BY day_number ASC")
    suspend fun getChallengeDaysOnce(targetId: String): List<ChallengeDayEntity>

    @Query("SELECT * FROM challenge_days WHERE id = :id LIMIT 1")
    suspend fun getChallengeDayById(id: String): ChallengeDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallengeDays(days: List<ChallengeDayEntity>)

    @Update
    suspend fun updateChallengeDay(day: ChallengeDayEntity)

    @Query("DELETE FROM challenge_days WHERE target_id = :targetId")
    suspend fun deleteChallengeDaysForTarget(targetId: String)

    @Query("DELETE FROM challenge_days")
    suspend fun deleteAllChallengeDays()

    // Settings
    @Query("SELECT * FROM settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    // Transactional operations
    @Transaction
    suspend fun createTargetWithChallengeDays(
        target: TargetEntity,
        days: List<ChallengeDayEntity>,
    ) {
        insertTarget(target)
        if (days.isNotEmpty()) {
            insertChallengeDays(days)
        }
    }

    @Transaction
    suspend fun updateTargetAndSyncChallengeDays(
        target: TargetEntity,
        newDays: List<ChallengeDayEntity>,
        replaceDays: Boolean,
    ) {
        updateTarget(target)
        if (replaceDays) {
            deleteChallengeDaysForTarget(target.id)
            if (newDays.isNotEmpty()) {
                insertChallengeDays(newDays)
            }
        }
    }

    @Transaction
    suspend fun replaceAllData(
        targets: List<TargetEntity>,
        tasks: List<TaskEntity>,
        challengeDays: List<ChallengeDayEntity>,
        settings: SettingsEntity,
    ) {
        deleteAllChallengeDays()
        deleteAllTasks()
        deleteAllTargets()
        if (targets.isNotEmpty()) insertTargets(targets)
        if (challengeDays.isNotEmpty()) insertChallengeDays(challengeDays)
        if (tasks.isNotEmpty()) insertTasks(tasks)
        upsertSettings(settings.copy(id = 1))
    }

    @Transaction
    suspend fun clearUserData() {
        deleteAllChallengeDays()
        deleteAllTasks()
        deleteAllTargets()
    }
}
