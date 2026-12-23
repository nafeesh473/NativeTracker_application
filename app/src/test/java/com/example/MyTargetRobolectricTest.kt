package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.TargetType
import com.example.core.model.WorkStatus
import com.example.data.db.MyTargetDatabase
import com.example.data.repository.ProgressCalculator
import com.example.data.repository.RoomMyTargetRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyTargetRobolectricTest {

    private lateinit var db: MyTargetDatabase
    private lateinit var repository: RoomMyTargetRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = MyTargetDatabase.createInMemory(context)
        repository = RoomMyTargetRepository(db.myTargetDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `full workflow - challenge generation, progress, tasks, backup and restore`() = runTest {
        // 1. Create a 40-day challenge starting Dec 23, 2026
        val challengeId = repository.createTarget(
            title = "40 Days Exercise Challenge",
            description = "Daily workout habit",
            targetType = TargetType.CUSTOM,
            startDate = "2026-12-23",
            durationDays = 40,
        )

        val target = repository.getTargetById(challengeId)!!
        assertEquals("2027-01-31", target.endDate)
        assertEquals(40, target.durationDays)

        val days = repository.getChallengeDays(challengeId)
        assertEquals(40, days.size)
        assertEquals("2026-12-23", days.first().activityDate)
        assertEquals("2027-01-31", days.last().activityDate)

        // 2. Mark first 12 days as Success -> 30%
        val today = "2027-01-10"
        days.take(12).forEach { day ->
            repository.updateChallengeDay(day.id, WorkStatus.SUCCESS, "Completed workout", today)
        }
        val updatedDays = repository.getChallengeDays(challengeId)
        val progress = ProgressCalculator.computeTargetWithProgress(target, updatedDays, emptyList(), today)
        assertEquals(12, progress.successfulDays)
        assertEquals(30.0, progress.completionPercent, 0.001)

        // 3. Future day cannot be marked Success
        val futureDay = updatedDays.last()
        val futureError = runCatching {
            repository.updateChallengeDay(futureDay.id, WorkStatus.SUCCESS, "", today)
        }
        assertTrue(futureError.isFailure)

        // 4. Create monthly target & verify December 2026 end date
        val monthlyId = repository.createTarget(
            title = "Read 3 Books",
            description = "",
            targetType = TargetType.MONTHLY,
            startDate = "2026-12-01",
            durationDays = 31,
        )
        assertEquals("2026-12-31", repository.getTargetById(monthlyId)!!.endDate)

        // 5. Create & update daily task status
        val taskId = repository.createTask(
            title = "Evening stretch",
            description = "15 minutes",
            taskDate = today,
            targetId = challengeId,
            startTime = "19:30",
        )
        repository.updateTaskStatus(taskId, WorkStatus.IN_PROGRESS)
        val statsMid = repository.getDashboardStatistics(today)
        assertEquals(1, statsMid.todayTaskCount)
        assertEquals(1, statsMid.inProgressTaskCount)
        assertEquals(0, statsMid.completedTaskCount)

        repository.updateTaskStatus(taskId, WorkStatus.SUCCESS)
        assertEquals(1, repository.getDashboardStatistics(today).completedTaskCount)

        // 6. Export JSON backup, clear DB, restore JSON backup
        val json = repository.exportBackupJson()
        repository.clearAllUserData()
        assertEquals(0, repository.getTargets().size)
        assertEquals(0, repository.getTasks().size)

        val summary = repository.importBackupJson(json)
        assertEquals(2, summary.targetsCount)
        assertEquals(1, summary.tasksCount)
        assertEquals(71, summary.challengeDaysCount) // 40 + 31 days

        // 7. Reject corrupted backup
        val badRestore = runCatching { repository.importBackupJson("{ \"app_name\": \"WrongApp\" }") }
        assertTrue(badRestore.isFailure)

        // 8. Deleting target cascades challenge days while preserving task safely
        repository.deleteTarget(challengeId)
        assertEquals(0, repository.getChallengeDays(challengeId).size)
        val preservedTask = repository.getTasks().first()
        assertEquals(null, preservedTask.targetId)
    }
}
