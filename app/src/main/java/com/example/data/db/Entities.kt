package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "targets",
    indices = [
        Index(value = ["target_type"]),
        Index(value = ["status"]),
        Index(value = ["start_date"]),
    ],
)
data class TargetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "target_type") val targetType: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String,
    @ColumnInfo(name = "duration_days") val durationDays: Int,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "repeat_type") val repeatType: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["target_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["target_id"]),
        Index(value = ["task_date"]),
        Index(value = ["status"]),
    ],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "target_id") val targetId: String?,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "task_date") val taskDate: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "start_time") val startTime: String?,
    @ColumnInfo(name = "completed_at") val completedAt: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "challenge_days",
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["target_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["target_id", "day_number"], unique = true),
        Index(value = ["target_id", "activity_date"]),
        Index(value = ["activity_date"]),
    ],
)
data class ChallengeDayEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "target_id") val targetId: String,
    @ColumnInfo(name = "day_number") val dayNumber: Int,
    @ColumnInfo(name = "activity_date") val activityDate: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "theme") val theme: String = "system",
    @ColumnInfo(name = "reminder_enabled") val reminderEnabled: Boolean = false,
    @ColumnInfo(name = "reminder_time") val reminderTime: String = "08:00",
    @ColumnInfo(name = "date_format") val dateFormat: String = "DD MMM YYYY",
    @ColumnInfo(name = "week_starts_on") val weekStartsOn: String = "monday",
)
