package com.example

import com.example.core.date.LocalDateUtil
import com.example.core.model.WorkStatus
import com.example.data.db.ChallengeDayEntity
import com.example.data.db.TargetEntity
import com.example.data.repository.ProgressCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyTargetLogicTest {

    @Test
    fun `40 day challenge inclusive end date crosses year boundary accurately`() {
        val endDate = LocalDateUtil.calculateInclusiveEndDate("2026-12-23", 40)
        assertEquals("2027-01-31", endDate)
        assertEquals(40, LocalDateUtil.inclusiveDaysBetween("2026-12-23", "2027-01-31"))
    }

    @Test
    fun `leap year and month end dates compute accurately`() {
        assertTrue(LocalDateUtil.isLeapYear(2024))
        assertFalse(LocalDateUtil.isLeapYear(2025))
        assertFalse(LocalDateUtil.isLeapYear(1900))
        assertTrue(LocalDateUtil.isLeapYear(2000))

        assertEquals("2024-02-29", LocalDateUtil.calculateInclusiveEndDate("2024-02-01", 29))
        assertEquals("2024-03-01", LocalDateUtil.addDays("2024-02-28", 2))
        assertEquals("2025-02-28", LocalDateUtil.calculateInclusiveEndDate("2025-02-01", 28))
        assertEquals("2025-03-01", LocalDateUtil.addDays("2025-02-28", 1))
    }

    @Test
    fun `12 successful days out of 40 yields 30 percent and ignores future success`() {
        val target = TargetEntity(
            id = "t1",
            title = "40 Days Exercise Challenge",
            description = "",
            targetType = "custom",
            startDate = "2026-12-01",
            endDate = LocalDateUtil.calculateInclusiveEndDate("2026-12-01", 40),
            durationDays = 40,
            status = "active",
            repeatType = "none",
            createdAt = "2026-12-01T00:00:00",
            updatedAt = "2026-12-01T00:00:00",
        )
        val today = "2026-12-20"
        val days = (1..40).map { dayNum ->
            val date = LocalDateUtil.addDays("2026-12-01", dayNum - 1)
            val status = when {
                dayNum <= 12 -> WorkStatus.SUCCESS.storageValue
                dayNum == 13 -> WorkStatus.PENDING.storageValue
                dayNum == 35 -> WorkStatus.SUCCESS.storageValue // future day: must NOT count!
                else -> WorkStatus.NOT_STARTED.storageValue
            }
            ChallengeDayEntity(
                id = "d$dayNum",
                targetId = "t1",
                dayNumber = dayNum,
                activityDate = date,
                status = status,
                note = "",
                updatedAt = "2026-12-20T00:00:00",
            )
        }

        val result = ProgressCalculator.computeTargetWithProgress(
            target = target,
            days = days,
            linkedTasks = emptyList(),
            todayDate = today,
        )

        assertEquals(40, result.totalDays)
        assertEquals(12, result.successfulDays)
        assertEquals(1, result.pendingDays)
        assertEquals(28, result.remainingDays)
        assertEquals(30.0, result.completionPercent, 0.001)
    }

    @Test
    fun `display date formatting respects user preference`() {
        assertEquals("23 Dec 2026", LocalDateUtil.formatDisplay("2026-12-23", "DD MMM YYYY"))
        assertEquals("2026-12-23", LocalDateUtil.formatDisplay("2026-12-23", "YYYY-MM-DD"))
        assertEquals("23/12/2026", LocalDateUtil.formatDisplay("2026-12-23", "DD/MM/YYYY"))
        assertEquals("12/23/2026", LocalDateUtil.formatDisplay("2026-12-23", "MM/DD/YYYY"))
    }
}
