package com.example.data.backup

import com.example.core.date.LocalDateUtil
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.ThemeMode
import com.example.core.model.WeekStartOption
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.SettingsEntity
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity
import com.example.data.model.BackupPayload
import org.json.JSONArray
import org.json.JSONObject

object BackupJsonCodec {

    const val SCHEMA_VERSION = 1
    private const val APP_NAME = "MyTarget"

    private val VALID_TARGET_TYPES = TargetType.entries.map { it.storageValue }.toSet()
    private val VALID_TARGET_STATUSES = TargetStatus.entries.map { it.storageValue }.toSet()
    private val VALID_WORK_STATUSES = WorkStatus.entries.map { it.storageValue }.toSet()
    private val VALID_THEMES = ThemeMode.entries.map { it.storageValue }.toSet()
    private val VALID_WEEK_STARTS = WeekStartOption.entries.map { it.storageValue }.toSet()
    private val TIME_REGEX = Regex("""^([01]\d|2[0-3]):([0-5]\d)$""")

    fun encode(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app_name", APP_NAME)
        root.put("schema_version", SCHEMA_VERSION)
        root.put("exported_at", payload.exportedAt)

        val targetsArray = JSONArray()
        for (t in payload.targets) {
            targetsArray.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("description", t.description)
                    put("target_type", t.targetType)
                    put("start_date", t.startDate)
                    put("end_date", t.endDate)
                    put("duration_days", t.durationDays)
                    put("status", t.status)
                    put("repeat_type", t.repeatType)
                    put("created_at", t.createdAt)
                    put("updated_at", t.updatedAt)
                },
            )
        }
        root.put("targets", targetsArray)

        val tasksArray = JSONArray()
        for (task in payload.tasks) {
            tasksArray.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("target_id", task.targetId ?: JSONObject.NULL)
                    put("title", task.title)
                    put("description", task.description)
                    put("task_date", task.taskDate)
                    put("status", task.status)
                    put("start_time", task.startTime ?: JSONObject.NULL)
                    put("completed_at", task.completedAt ?: JSONObject.NULL)
                    put("created_at", task.createdAt)
                    put("updated_at", task.updatedAt)
                },
            )
        }
        root.put("tasks", tasksArray)

        val daysArray = JSONArray()
        for (day in payload.challengeDays) {
            daysArray.put(
                JSONObject().apply {
                    put("id", day.id)
                    put("target_id", day.targetId)
                    put("day_number", day.dayNumber)
                    put("activity_date", day.activityDate)
                    put("status", day.status)
                    put("note", day.note)
                    put("updated_at", day.updatedAt)
                },
            )
        }
        root.put("challenge_days", daysArray)

        root.put(
            "settings",
            JSONObject().apply {
                put("id", 1)
                put("theme", payload.settings.theme)
                put("reminder_enabled", payload.settings.reminderEnabled)
                put("reminder_time", payload.settings.reminderTime)
                put("date_format", payload.settings.dateFormat)
                put("week_starts_on", payload.settings.weekStartsOn)
            },
        )

        return root.toString(2)
    }

    fun decodeAndValidate(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) throw IllegalArgumentException("Backup file is empty.")

            val root = JSONObject(trimmed)
            val appName = root.optString("app_name", "")
            if (appName != APP_NAME) {
                throw IllegalArgumentException("Invalid backup file: expected MyTarget backup format.")
            }
            val version = root.optInt("schema_version", -1)
            if (version != SCHEMA_VERSION) {
                throw IllegalArgumentException("Unsupported backup version: $version.")
            }
            val exportedAt = root.optString("exported_at", LocalDateUtil.nowIsoTimestamp())

            val targetsArray = root.getJSONArray("targets")
            val targets = ArrayList<TargetEntity>(targetsArray.length())
            val targetIds = HashSet<String>()
            for (i in 0 until targetsArray.length()) {
                val obj = targetsArray.getJSONObject(i)
                val id = obj.requireNonBlank("id", "targets[$i]")
                val title = obj.requireNonBlank("title", "targets[$i]")
                val type = obj.requireNonBlank("target_type", "targets[$i]").lowercase()
                if (type !in VALID_TARGET_TYPES) {
                    throw IllegalArgumentException("Invalid target_type '$type' at targets[$i].")
                }
                val startDate = obj.requireNonBlank("start_date", "targets[$i]")
                val endDate = obj.requireNonBlank("end_date", "targets[$i]")
                if (!LocalDateUtil.isValidDate(startDate) || !LocalDateUtil.isValidDate(endDate)) {
                    throw IllegalArgumentException("Invalid date range in targets[$i].")
                }
                if (endDate < startDate) {
                    throw IllegalArgumentException("end_date precedes start_date in targets[$i].")
                }
                val duration = obj.optInt("duration_days", -1)
                if (duration < 1 || duration > 1095) {
                    throw IllegalArgumentException("Invalid duration_days ($duration) at targets[$i].")
                }
                val status = obj.requireNonBlank("status", "targets[$i]").lowercase()
                if (status !in VALID_TARGET_STATUSES) {
                    throw IllegalArgumentException("Invalid status '$status' at targets[$i].")
                }
                if (!targetIds.add(id)) {
                    throw IllegalArgumentException("Duplicate target ID '$id' in backup.")
                }
                targets.add(
                    TargetEntity(
                        id = id,
                        title = title,
                        description = obj.optString("description", ""),
                        targetType = type,
                        startDate = startDate,
                        endDate = endDate,
                        durationDays = duration,
                        status = status,
                        repeatType = obj.optString("repeat_type", "none"),
                        createdAt = obj.optString("created_at", exportedAt),
                        updatedAt = obj.optString("updated_at", exportedAt),
                    ),
                )
            }

            val tasksArray = root.getJSONArray("tasks")
            val tasks = ArrayList<TaskEntity>(tasksArray.length())
            val taskIds = HashSet<String>()
            for (i in 0 until tasksArray.length()) {
                val obj = tasksArray.getJSONObject(i)
                val id = obj.requireNonBlank("id", "tasks[$i]")
                if (!taskIds.add(id)) {
                    throw IllegalArgumentException("Duplicate task ID '$id' in backup.")
                }
                val targetIdRaw = if (obj.isNull("target_id")) null else obj.optString("target_id").ifBlank { null }
                val safeTargetId = if (targetIdRaw != null && targetIdRaw in targetIds) targetIdRaw else null
                val title = obj.requireNonBlank("title", "tasks[$i]")
                val taskDate = obj.requireNonBlank("task_date", "tasks[$i]")
                if (!LocalDateUtil.isValidDate(taskDate)) {
                    throw IllegalArgumentException("Invalid task_date '$taskDate' at tasks[$i].")
                }
                val status = obj.requireNonBlank("status", "tasks[$i]").lowercase()
                if (status !in VALID_WORK_STATUSES) {
                    throw IllegalArgumentException("Invalid status '$status' at tasks[$i].")
                }
                val startTime = if (obj.isNull("start_time")) null else obj.optString("start_time").ifBlank { null }
                if (startTime != null && !TIME_REGEX.matches(startTime)) {
                    throw IllegalArgumentException("Invalid start_time '$startTime' at tasks[$i].")
                }
                val completedAt = if (obj.isNull("completed_at")) null else obj.optString("completed_at").ifBlank { null }
                tasks.add(
                    TaskEntity(
                        id = id,
                        targetId = safeTargetId,
                        title = title,
                        description = obj.optString("description", ""),
                        taskDate = taskDate,
                        status = status,
                        startTime = startTime,
                        completedAt = completedAt,
                        createdAt = obj.optString("created_at", exportedAt),
                        updatedAt = obj.optString("updated_at", exportedAt),
                    ),
                )
            }

            val daysArray = root.getJSONArray("challenge_days")
            val challengeDays = ArrayList<ChallengeDayEntity>(daysArray.length())
            val dayIds = HashSet<String>()
            val targetDayKeys = HashSet<String>()
            for (i in 0 until daysArray.length()) {
                val obj = daysArray.getJSONObject(i)
                val id = obj.requireNonBlank("id", "challenge_days[$i]")
                if (!dayIds.add(id)) {
                    throw IllegalArgumentException("Duplicate challenge day ID '$id' in backup.")
                }
                val targetId = obj.requireNonBlank("target_id", "challenge_days[$i]")
                if (targetId !in targetIds) {
                    throw IllegalArgumentException("Orphaned challenge_day target_id '$targetId' at challenge_days[$i].")
                }
                val dayNumber = obj.optInt("day_number", -1)
                if (dayNumber < 1) {
                    throw IllegalArgumentException("Invalid day_number ($dayNumber) at challenge_days[$i].")
                }
                if (!targetDayKeys.add("$targetId#$dayNumber")) {
                    throw IllegalArgumentException("Duplicate day_number $dayNumber for target '$targetId'.")
                }
                val activityDate = obj.requireNonBlank("activity_date", "challenge_days[$i]")
                if (!LocalDateUtil.isValidDate(activityDate)) {
                    throw IllegalArgumentException("Invalid activity_date '$activityDate' at challenge_days[$i].")
                }
                val status = obj.requireNonBlank("status", "challenge_days[$i]").lowercase()
                if (status !in VALID_WORK_STATUSES) {
                    throw IllegalArgumentException("Invalid status '$status' at challenge_days[$i].")
                }
                challengeDays.add(
                    ChallengeDayEntity(
                        id = id,
                        targetId = targetId,
                        dayNumber = dayNumber,
                        activityDate = activityDate,
                        status = status,
                        note = obj.optString("note", ""),
                        updatedAt = obj.optString("updated_at", exportedAt),
                    ),
                )
            }

            val settingsObj = root.optJSONObject("settings")
            val settings = if (settingsObj != null) {
                val theme = settingsObj.optString("theme", "system").lowercase().let {
                    if (it in VALID_THEMES) it else "system"
                }
                val reminderTime = settingsObj.optString("reminder_time", "08:00").let {
                    if (TIME_REGEX.matches(it)) it else "08:00"
                }
                val weekStart = settingsObj.optString("week_starts_on", "monday").lowercase().let {
                    if (it in VALID_WEEK_STARTS) it else "monday"
                }
                SettingsEntity(
                    id = 1,
                    theme = theme,
                    reminderEnabled = settingsObj.optBoolean("reminder_enabled", false),
                    reminderTime = reminderTime,
                    dateFormat = settingsObj.optString("date_format", "DD MMM YYYY"),
                    weekStartsOn = weekStart,
                )
            } else {
                SettingsEntity()
            }

            BackupPayload(
                schemaVersion = version,
                appName = appName,
                exportedAt = exportedAt,
                targets = targets,
                tasks = tasks,
                challengeDays = challengeDays,
                settings = settings,
            )
        }
    }

    private fun JSONObject.requireNonBlank(key: String, context: String): String {
        if (!has(key) || isNull(key)) {
            throw IllegalArgumentException("Missing required field '$key' at $context.")
        }
        val value = optString(key, "").trim()
        if (value.isEmpty()) {
            throw IllegalArgumentException("Blank required field '$key' at $context.")
        }
        return value
    }
}
