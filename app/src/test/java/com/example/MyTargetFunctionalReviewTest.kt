package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.core.date.LocalDateUtil
import com.example.core.model.ReportPeriodFilter
import com.example.core.model.TargetStatus
import com.example.core.model.TargetType
import com.example.core.model.WorkStatus
import com.example.data.backup.BackupJsonCodec
import com.example.data.db.MyTargetDatabase
import com.example.data.repository.ProgressCalculator
import com.example.data.repository.RoomMyTargetRepository
import com.example.ui.components.TargetFormSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.MyTargetAppTheme
import com.example.ui.viewmodel.MyTargetUiState
import com.example.ui.viewmodel.MyTargetViewModel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class MyTargetFunctionalReviewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: MyTargetDatabase
    private lateinit var repo: RoomMyTargetRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = MyTargetDatabase.createInMemory(context)
        repo = RoomMyTargetRepository(db.myTargetDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `1_daily_target_create_edit_pause_complete_and_delete`() = runTest {
        val id = repo.createTarget(
            title = "Daily Reading",
            description = "30 minutes",
            targetType = TargetType.DAILY,
            startDate = "2026-12-22",
            durationDays = 1,
        )
        val created = repo.getTargetById(id)!!
        assertEquals("daily", created.targetType)
        assertEquals("2026-12-22", created.startDate)
        assertEquals("2026-12-22", created.endDate)
        assertEquals(1, created.durationDays)
        assertTrue(repo.getChallengeDays(id).isEmpty())

        repo.updateTarget(
            id = id,
            title = "Daily Reading 45m",
            description = "Updated description",
            targetType = TargetType.DAILY,
            startDate = "2026-12-22",
            durationDays = 1,
            status = TargetStatus.PAUSED,
        )
        val edited = repo.getTargetById(id)!!
        assertEquals("Daily Reading 45m", edited.title)
        assertEquals("paused", edited.status)

        repo.updateTargetStatus(id, TargetStatus.COMPLETED)
        val completed = repo.getTargetById(id)!!
        assertEquals("completed", completed.status)
        val progress = ProgressCalculator.computeTargetWithProgress(completed, emptyList(), emptyList(), "2026-12-22")
        assertEquals(100.0, progress.completionPercent, 0.001)
        assertEquals(0, progress.remainingDays)

        repo.deleteTarget(id)
        assertNull(repo.getTargetById(id))
    }

    @Test
    fun `2_weekly_monthly_yearly_targets_auto_end_dates_and_leap_year`() = runTest {
        val weeklyId = repo.createTarget("Weekly Sprint", "", TargetType.WEEKLY, "2026-12-28", 7)
        val monthlyFebLeapId = repo.createTarget("Leap Feb Habit", "", TargetType.MONTHLY, "2024-02-01", 29)
        val monthlyFebStdId = repo.createTarget("Std Feb Habit", "", TargetType.MONTHLY, "2025-02-01", 28)
        val yearlyLeapId = repo.createTarget("Leap Year Goal", "", TargetType.YEARLY, "2024-01-01", 366)
        val yearlyStdId = repo.createTarget("Std Year Goal", "", TargetType.YEARLY, "2026-01-01", 365)

        assertEquals("2027-01-03", repo.getTargetById(weeklyId)!!.endDate)
        assertEquals(7, repo.getChallengeDays(weeklyId).size)

        assertEquals("2024-02-29", repo.getTargetById(monthlyFebLeapId)!!.endDate)
        assertEquals(29, repo.getChallengeDays(monthlyFebLeapId).size)

        assertEquals("2025-02-28", repo.getTargetById(monthlyFebStdId)!!.endDate)
        assertEquals(28, repo.getChallengeDays(monthlyFebStdId).size)

        assertEquals("2024-12-31", repo.getTargetById(yearlyLeapId)!!.endDate)
        assertEquals(366, repo.getChallengeDays(yearlyLeapId).size)

        assertEquals("2026-12-31", repo.getTargetById(yearlyStdId)!!.endDate)
        assertEquals(365, repo.getChallengeDays(yearlyStdId).size)
    }

    @Test
    fun `3_custom_40_day_challenge_progress_remaining_and_schedule_edit_preservation`() = runTest {
        val id = repo.createTarget(
            title = "40 Days Exercise Challenge",
            description = "Strength & cardio",
            targetType = TargetType.CUSTOM,
            startDate = "2026-12-23",
            durationDays = 40,
        )
        val target = repo.getTargetById(id)!!
        assertEquals("2027-01-31", target.endDate)
        val days = repo.getChallengeDays(id)
        assertEquals(40, days.size)

        val today = "2027-01-15"
        // Update 12 days to Success, 2 days to Pending, 1 day to In Progress
        days.take(12).forEach { repo.updateChallengeDay(it.id, WorkStatus.SUCCESS, "Done", today) }
        days.slice(12..13).forEach { repo.updateChallengeDay(it.id, WorkStatus.PENDING, "Missed", today) }
        repo.updateChallengeDay(days[14].id, WorkStatus.IN_PROGRESS, "Halfway", today)

        val updatedDays = repo.getChallengeDays(id)
        val progress = ProgressCalculator.computeTargetWithProgress(target, updatedDays, emptyList(), today)
        assertEquals(40, progress.totalDays)
        assertEquals(12, progress.successfulDays)
        assertEquals(2, progress.pendingDays)
        assertEquals(1, progress.inProgressDays)
        assertEquals(28, progress.remainingDays)
        assertEquals(30.0, progress.completionPercent, 0.001)
        assertEquals("30%", ProgressCalculator.formatPercent(progress.completionPercent))

        // Extending duration preserves prior progress on overlapping dates
        repo.updateTarget(id, target.title, target.description, TargetType.CUSTOM, "2026-12-23", 45, TargetStatus.ACTIVE)
        val extendedDays = repo.getChallengeDays(id)
        assertEquals(45, extendedDays.size)
        assertEquals("2027-02-05", repo.getTargetById(id)!!.endDate)
        assertEquals(12, extendedDays.count { it.status == WorkStatus.SUCCESS.storageValue })
        assertEquals(2, extendedDays.count { it.status == WorkStatus.PENDING.storageValue })
    }

    @Test
    fun `4_all_four_task_statuses_dashboard_stats_and_history`() = runTest {
        val today = "2026-12-22"
        val yesterday = "2026-12-21"

        val t1 = repo.createTask("Task Not Started", "", today, startTime = "07:00", status = WorkStatus.NOT_STARTED)
        val t2 = repo.createTask("Task In Progress", "", today, startTime = "09:00", status = WorkStatus.IN_PROGRESS)
        val t3 = repo.createTask("Task Success", "", today, startTime = "11:00", status = WorkStatus.SUCCESS)
        val t4 = repo.createTask("Task Pending", "", today, startTime = "14:00", status = WorkStatus.PENDING)
        repo.createTask("Yesterday Done", "", yesterday, status = WorkStatus.SUCCESS)

        // Verify completedAt populated only on SUCCESS
        assertNull(db.myTargetDao().getTaskById(t1)!!.completedAt)
        assertNull(db.myTargetDao().getTaskById(t2)!!.completedAt)
        assertNotNull(db.myTargetDao().getTaskById(t3)!!.completedAt)
        assertNull(db.myTargetDao().getTaskById(t4)!!.completedAt)

        // Toggle SUCCESS -> PENDING clears completedAt
        repo.updateTaskStatus(t3, WorkStatus.PENDING)
        assertNull(db.myTargetDao().getTaskById(t3)!!.completedAt)
        repo.updateTaskStatus(t3, WorkStatus.SUCCESS)
        assertNotNull(db.myTargetDao().getTaskById(t3)!!.completedAt)

        val stats = repo.getDashboardStatistics(today)
        assertEquals(4, stats.todayTaskCount)
        assertEquals(1, stats.notStartedTaskCount)
        assertEquals(1, stats.inProgressTaskCount)
        assertEquals(1, stats.completedTaskCount)
        assertEquals(1, stats.pendingTaskCount)
        assertEquals(25.0, stats.overallProgressPercent, 0.001)
    }

    @Test
    fun `5_reports_exclude_future_tasks_from_monthly_and_yearly_rates`() = runTest {
        val vm = MyTargetViewModel(repo)
        val today = "2026-12-22"
        repo.createTask("Past Success", "", "2026-12-20", status = WorkStatus.SUCCESS)
        repo.createTask("Today Success", "", today, status = WorkStatus.SUCCESS)
        repo.createTask("Future Task", "", "2026-12-28", status = WorkStatus.NOT_STARTED)

        val fakeState = MyTargetUiState(
            isLoading = false,
            todayDate = today,
            allTasks = repo.getTasks(),
        )
        val report = vm.computeReports(fakeState, ReportPeriodFilter.ALL)
        assertEquals(100.0, report.dailyCompletionRate, 0.001)
        assertEquals(100.0, report.monthlyCompletionRate, 0.001)
        assertEquals(100.0, report.yearlyProgressRate, 0.001)
    }

    @Test
    fun `6_file_database_persistence_across_close_and_reopen`() = runTest {
        val dbName = "mytarget_persistence_test.db"
        context.deleteDatabase(dbName)

        val firstDb = Room.databaseBuilder(context, MyTargetDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addCallback(object : androidx.room.RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    db.execSQL("PRAGMA foreign_keys = ON;")
                }
            })
            .build()
        val firstRepo = RoomMyTargetRepository(firstDb.myTargetDao())
        val targetId = firstRepo.createTarget("Persistent 40d", "Survives restart", TargetType.CUSTOM, "2026-12-23", 40)
        val taskId = firstRepo.createTask("Persistent Task", "Notes", "2026-12-23", targetId, "08:30", WorkStatus.IN_PROGRESS)
        firstDb.close()

        // Reopen database from disk
        val secondDb = Room.databaseBuilder(context, MyTargetDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addCallback(object : androidx.room.RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    db.execSQL("PRAGMA foreign_keys = ON;")
                }
            })
            .build()
        val secondRepo = RoomMyTargetRepository(secondDb.myTargetDao())
        assertEquals(1, secondRepo.getTargets().size)
        assertEquals("Persistent 40d", secondRepo.getTargetById(targetId)!!.title)
        assertEquals(40, secondRepo.getChallengeDays(targetId).size)
        assertEquals("Persistent Task", secondDb.myTargetDao().getTaskById(taskId)!!.title)
        secondDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `7_invalid_inputs_and_backup_validation_rejected_cleanly`() = runTest {
        assertTrue(runCatching { repo.createTarget("   ", "", TargetType.DAILY, "2026-12-22", 1) }.isFailure)
        assertTrue(runCatching { repo.createTarget("Bad Date", "", TargetType.DAILY, "2026-02-30", 1) }.isFailure)
        assertTrue(runCatching { repo.createTarget("Zero Days", "", TargetType.CUSTOM, "2026-12-22", 0) }.isFailure)
        assertTrue(runCatching { repo.createTarget("Too Long", "", TargetType.CUSTOM, "2026-12-22", 1096) }.isFailure)
        assertTrue(runCatching { repo.createTask("", "", "2026-12-22") }.isFailure)
        assertTrue(runCatching { repo.createTask("Bad Time", "", "2026-12-22", startTime = "25:99") }.isFailure)

        // Backup rejects end_date < start_date and duration > 1095
        val invalidRangeJson = """
            {
              "app_name": "MyTarget",
              "schema_version": 1,
              "exported_at": "2026-12-22T00:00:00",
              "targets": [{
                "id": "t1", "title": "Bad", "description": "", "target_type": "custom",
                "start_date": "2026-12-23", "end_date": "2026-12-20", "duration_days": 5, "status": "active"
              }],
              "tasks": [], "challenge_days": []
            }
        """.trimIndent()
        assertTrue(BackupJsonCodec.decodeAndValidate(invalidRangeJson).isFailure)

        val tooLongJson = """
            {
              "app_name": "MyTarget",
              "schema_version": 1,
              "exported_at": "2026-12-22T00:00:00",
              "targets": [{
                "id": "t1", "title": "Too long", "description": "", "target_type": "custom",
                "start_date": "2026-12-23", "end_date": "2032-12-23", "duration_days": 2000, "status": "active"
              }],
              "tasks": [], "challenge_days": []
            }
        """.trimIndent()
        assertTrue(BackupJsonCodec.decodeAndValidate(tooLongJson).isFailure)
    }

    @Test
    fun `8_deleting_target_cascades_challenge_days_and_keeps_linked_tasks_standalone`() = runTest {
        val targetId = repo.createTarget("Delete Me", "", TargetType.CUSTOM, "2026-12-22", 10)
        val taskId = repo.createTask("Keep Me", "", "2026-12-22", targetId = targetId)
        assertEquals(10, repo.getChallengeDays(targetId).size)

        repo.deleteTarget(targetId)
        assertNull(repo.getTargetById(targetId))
        assertEquals(0, repo.getChallengeDays(targetId).size)
        val survivingTask = db.myTargetDao().getTaskById(taskId)
        assertNotNull(survivingTask)
        assertNull(survivingTask!!.targetId)
    }

    @Test
    fun `9_calendar_month_grid_handles_leap_year_and_year_transitions`() {
        val feb2024Mon = LocalDateUtil.buildMonthGrid(2024, 2, weekStartsOnMonday = true)
        assertTrue(feb2024Mon.contains("2024-02-29"))
        assertEquals(0, feb2024Mon.size % 7)

        val feb2025Sun = LocalDateUtil.buildMonthGrid(2025, 2, weekStartsOnMonday = false)
        assertTrue(!feb2025Sun.contains("2025-02-29"))
        assertTrue(feb2025Sun.contains("2025-02-28"))
        assertEquals(0, feb2025Sun.size % 7)
    }

    @Test
    fun `10_compose_empty_state_and_target_form_validation_bug_fix`() {
        var saveCalled = false
        composeTestRule.setContent {
            MyTargetAppTheme(darkTheme = false) {
                DashboardScreen(
                    state = MyTargetUiState(isLoading = false, todayDate = "2026-12-22"),
                    onQuickAddTarget = {},
                    onQuickAddTask = {},
                    onOpenTarget = {},
                    onSeeAllTargets = {},
                    onSeeAllChallenges = {},
                    onOpenReports = {},
                    onEditTask = {},
                    onChangeTaskStatus = { _, _ -> },
                    onDeleteTask = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_add_target_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start planning your goals").assertExists()
        assertTrue(!saveCalled)
    }

    @Test
    fun `11_compose_target_form_rejects_invalid_duration_2000_instead_of_clamping`() {
        var saved = false
        composeTestRule.setContent {
            MyTargetAppTheme(darkTheme = false) {
                TargetFormSheet(
                    editingTarget = null,
                    initialType = TargetType.CUSTOM,
                    defaultStartDate = "2026-12-23",
                    dateFormatPattern = "DD MMM YYYY",
                    isSaving = false,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _ -> saved = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("target_title_input").performScrollTo().performTextInput("Test Challenge")
        composeTestRule.onNodeWithTag("custom_duration_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("custom_duration_input").performTextInput("2000")
        composeTestRule.onNodeWithTag("save_target_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(!saved)
        composeTestRule.onNodeWithText("Enter between 1 and 1,095 days.").performScrollTo().assertIsDisplayed()
    }
}
