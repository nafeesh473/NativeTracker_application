package com.example.core.model

enum class TargetType(val storageValue: String, val label: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MONTHLY("monthly", "Monthly"),
    YEARLY("yearly", "Yearly"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromStorage(value: String): TargetType =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: CUSTOM
    }
}

enum class TargetStatus(val storageValue: String, val label: String) {
    ACTIVE("active", "Active"),
    PAUSED("paused", "Paused"),
    COMPLETED("completed", "Completed");

    companion object {
        fun fromStorage(value: String): TargetStatus =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

enum class WorkStatus(val storageValue: String, val label: String) {
    NOT_STARTED("not_started", "Not Started"),
    IN_PROGRESS("in_progress", "In Progress"),
    SUCCESS("success", "Success"),
    PENDING("pending", "Pending");

    companion object {
        fun fromStorage(value: String): WorkStatus =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: NOT_STARTED
    }
}

enum class ThemeMode(val storageValue: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromStorage(value: String): ThemeMode =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

enum class DateFormatOption(val pattern: String, val example: String) {
    DD_MMM_YYYY("DD MMM YYYY", "23 Dec 2026"),
    ISO("YYYY-MM-DD", "2026-12-23"),
    DD_MM_YYYY("DD/MM/YYYY", "23/12/2026"),
    MM_DD_YYYY("MM/DD/YYYY", "12/23/2026");

    companion object {
        fun fromPattern(value: String): DateFormatOption =
            entries.firstOrNull { it.pattern == value } ?: DD_MMM_YYYY
    }
}

enum class WeekStartOption(val storageValue: String, val label: String) {
    SUNDAY("sunday", "Sunday"),
    MONDAY("monday", "Monday");

    companion object {
        fun fromStorage(value: String): WeekStartOption =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: MONDAY
    }
}

enum class TargetSortOption(val label: String) {
    NEWEST("Newest"),
    END_DATE("End Date"),
    PROGRESS_HIGH("Highest Progress"),
    TITLE_AZ("Title A–Z"),
}

enum class ReportPeriodFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
}
