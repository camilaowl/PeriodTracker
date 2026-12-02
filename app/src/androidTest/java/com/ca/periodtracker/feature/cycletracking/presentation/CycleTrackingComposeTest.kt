package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import android.view.WindowManager
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ca.periodtracker.app.LocalNavigator
import com.ca.periodtracker.app.Navigator
import com.ca.periodtracker.core.designsystem.theme.PeriodTrackerTheme
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.feature.cycletracking.domain.*
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CycleTrackingComposeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val today = LocalDate.of(2026, 12, 2)
    private val store = ViewModelStore()
    private val repository = UiTestRepository(today)
    private lateinit var model: CycleTrackingViewModel
    private var backs = 0

    @Before fun keepScreenAwake() {
        compose.activity.runOnUiThread { compose.activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    @After fun clear() { compose.runOnIdle { store.clear() } }

    @Test fun contentRendersEstimatesAndEmitsIntents() {
        var event: CycleTrackingEvent? = null
        val records = listOf(PeriodRecord(1, today.minusDays(28)), PeriodRecord(2, today))
        compose.setContent {
            PeriodTrackerTheme {
                CycleTrackingContent(CycleTrackingUiState(
                    insights = CycleEstimator().estimate(records, today).toUiState(), isLoading = false,
                )) { event = it }
            }
        }
        compose.onNodeWithText("Add period").performClick()
        compose.runOnIdle { assertEquals(CycleTrackingEvent.AddPeriod, event) }
        compose.onNodeWithText("Estimated next period start").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Estimated ovulation date").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Possible fertile window").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("tracking-list").performScrollToNode(hasText("Calendar estimates cannot confirm ovulation.", substring = true))
        compose.onNodeWithText("Calendar estimates cannot confirm ovulation.", substring = true).assertIsDisplayed()
    }

    @Test fun screenUsesCompositionLocalNavigation() {
        showScreen()
        compose.runOnIdle { model.onEvent(CycleTrackingEvent.Back) }
        compose.waitUntil { backs == 1 }
    }

    @Test fun ongoingEntryShowsSavedSnackbar() {
        showScreen()
        compose.onNodeWithText("Start today").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Period saved").assertIsDisplayed()
        compose.runOnIdle { assertEquals(null, repository.records.value.single().endDate) }
        compose.onNodeWithText("Finish period").performScrollTo().assertIsDisplayed()
    }

    @Test fun completedEntryUsesDatePickerAndFinishUpdatesSameRecord() {
        showScreen()
        compose.onNodeWithText("Add period").performClick()
        compose.onNodeWithContentDescription("Ongoing period").performClick()
        // Both dates initially use today; choosing the same day is a valid completed period.
        compose.onAllNodesWithText(formatDate(today)).onLast().performClick()
        compose.onNodeWithText("Choose date").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle { assertNotNull(repository.records.value.single().endDate) }
    }

    @Test fun finishingOngoingPeriodKeepsIdAndUpdatesDuration() {
        repository.records.value = listOf(PeriodRecord(8, today.minusDays(3)))
        showScreen()
        compose.onNodeWithText("Finish period").performScrollTo().performClick()
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle { assertEquals(8L, repository.records.value.single().id) }
        compose.onNodeWithText("4 bleeding days").performScrollTo().assertIsDisplayed()
    }

    @Test fun validationErrorsKeepEditorAndUserDates() {
        repository.records.value = listOf(PeriodRecord(1, today.minusDays(10), today.minusDays(6)))
        showScreen()
        compose.onNodeWithText("Add period").performClick()
        compose.runOnIdle { model.onEvent(CycleTrackingEvent.SetStartDate(today.plusDays(1))) }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Start date cannot be in the future.").assertIsDisplayed()
        compose.onNodeWithText(formatDate(today.plusDays(1))).assertIsDisplayed()
        compose.runOnIdle {
            model.onEvent(CycleTrackingEvent.SetStartDate(today.minusDays(2)))
            model.onEvent(CycleTrackingEvent.SetEndDate(today.minusDays(3)))
        }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("End date must be on or after the start date.").assertIsDisplayed()
        compose.runOnIdle {
            model.onEvent(CycleTrackingEvent.SetStartDate(today.minusDays(8)))
            model.onEvent(CycleTrackingEvent.SetEndDate(today.minusDays(5)))
        }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("These dates overlap", substring = true).assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, repository.records.value.size) }
    }

    @Test fun historyEditsAndConfirmedDeleteRefreshWhileCancelKeepsRecord() {
        repository.records.value = listOf(PeriodRecord(1, today.minusDays(28), today.minusDays(24)))
        showScreen()
        compose.onNodeWithText("Edit period").performScrollTo().performClick()
        compose.runOnIdle { model.onEvent(CycleTrackingEvent.SetEndDate(today.minusDays(23))) }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("6 bleeding days").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(1, repository.records.value.size) }
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onAllNodesWithText("Delete").onLast().performClick()
        compose.onNodeWithText("No periods recorded yet.").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertTrue(repository.records.value.isEmpty()) }
    }

    @Test fun historyRendersNewestFirstWithLocalizedDates() {
        repository.records.value = listOf(
            PeriodRecord(1, today.minusDays(28), today.minusDays(24)),
            PeriodRecord(2, today.minusDays(1), today),
        )
        showScreen()
        compose.onNodeWithTag("tracking-list").performScrollToNode(hasTestTag("history-1"))
        val newer = compose.onNodeWithTag("history-2").fetchSemanticsNode().positionInRoot.y
        val older = compose.onNodeWithTag("history-1").fetchSemanticsNode().positionInRoot.y
        assertTrue(newer < older)
        compose.onNodeWithText(formatDate(today.minusDays(1))).assertIsDisplayed()
    }

    private fun showScreen() {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                CycleTrackingViewModel(repository, SavedStateHandle(), { today }) as T
        }
        model = ViewModelProvider(store, factory)[CycleTrackingViewModel::class.java]
        compose.setContent {
            PeriodTrackerTheme {
                CompositionLocalProvider(LocalNavigator provides Navigator { backs++ }) { CycleTrackingScreen(model) }
            }
        }
    }
}

private class UiTestRepository(private val today: LocalDate) : PeriodRepository {
    val records = MutableStateFlow<List<PeriodRecord>>(emptyList())
    override fun observePeriods() = records
    override suspend fun getPeriods() = records.value
    override suspend fun save(record: PeriodRecord): PeriodRecord {
        val valid = PeriodRecordValidator { today }.validate(record, records.value)
        if (valid is PeriodValidationResult.Invalid) throw InvalidPeriodRecordException(valid.error)
        val saved = if (record.id == 0L) record.copy(id = (records.value.maxOfOrNull { it.id } ?: 0) + 1) else record
        records.value = records.value.filterNot { it.id == saved.id } + saved
        return saved
    }
    override suspend fun delete(id: Long) { records.value = records.value.filterNot { it.id == id } }
}
