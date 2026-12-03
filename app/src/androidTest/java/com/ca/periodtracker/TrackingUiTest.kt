package com.ca.periodtracker

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.UserPreferencies
import com.ca.periodtracker.ui.main.AppScaffold
import com.ca.periodtracker.ui.designsystem.components.formatDate
import com.ca.periodtracker.ui.designsystem.components.pickerDate
import com.ca.periodtracker.ui.designsystem.components.toPickerMillis
import com.ca.periodtracker.core.domain.*
import com.ca.periodtracker.core.model.*
import com.ca.periodtracker.core.navigation.*
import com.ca.periodtracker.feature.calendar.domain.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.feature.home.presentation.*
import com.ca.periodtracker.feature.calendar.presentation.*
import com.ca.periodtracker.feature.stats.presentation.*
import com.ca.periodtracker.feature.settings.presentation.*
import com.ca.periodtracker.ui.designsystem.theme.LightColors
import com.ca.periodtracker.ui.designsystem.theme.LocalPeriodTrackerColors
import com.ca.periodtracker.ui.designsystem.theme.PeriodTrackerTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.theme.calendarColors
import com.ca.periodtracker.ui.home.HomeContent
import com.ca.periodtracker.ui.home.HomeDateInput
import com.ca.periodtracker.ui.home.HomeEvent
import com.ca.periodtracker.ui.home.HomeUiState
import java.time.LocalDate
import java.time.YearMonth
import java.util.TimeZone
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrackingUiTest {
    @get:Rule val compose = createComposeRule()
    private val today = LocalDate.parse("2026-12-02")

    @Test fun compositionLocalThemeAndNavigatorControlTheFourTabShell() {
        val navigation = FakeNavigator()
        val custom = LightColors.copy(primary = Color(0xFF0055AA))
        var observed = Color.Unspecified
        var material = Color.Unspecified
        var overridden = Color.Unspecified
        var exits = 0
        lateinit var backDispatcher: OnBackPressedDispatcher
        compose.setContent {
            PeriodTrackerTheme(darkTheme = false) {
                val providedColor = Theme.colors.primary
                val materialColor = MaterialTheme.colorScheme.primary
                val providedBackDispatcher =
                    LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
                SideEffect {
                    observed = providedColor; material = materialColor; backDispatcher =
                    providedBackDispatcher
                }
                CompositionLocalProvider(LocalPeriodTrackerColors provides custom) {
                    val overrideColor = Theme.colors.primary
                    SideEffect { overridden = overrideColor }
                }
                CompositionLocalProvider(LocalNavigator provides navigation) {
                    AppScaffold(onExit = { exits++ }) {
                        Text(
                            "Body $it"
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Home").assertIsSelected()
        for ((label, tab) in listOf("Calendar" to MainTab.Calendar, "Statistics" to MainTab.Stats, "Settings" to MainTab.Settings, "Home" to MainTab.Home)) {
            compose.onNodeWithText(label).performClick().assertIsSelected()
            compose.onNodeWithText("Body $tab").assertIsDisplayed()
            compose.runOnIdle { assertEquals(tab, navigation.state.value.tab) }
        }
        compose.runOnIdle { assertEquals(LightColors.primary, observed); assertEquals(observed, material); assertEquals(Color(0xFF0055AA), overridden) }
        compose.onNodeWithText("Calendar").performClick()
        compose.runOnIdle { backDispatcher.onBackPressed() }
        compose.onNodeWithText("Home").assertIsSelected()
        compose.runOnIdle { backDispatcher.onBackPressed() }
        compose.runOnIdle { assertEquals(1, exits) }
    }

    @Test fun homeRendersEmptyRecordedEstimatedAndOverdueStatesWithoutAnEditor() {
        val events = mutableListOf<HomeEvent>()
        val data = mutableStateOf(HomeUiState(loading = false, today = today))
        compose.setContent { PeriodTrackerTheme { HomeContent(data.value, events::add) } }
        compose.onNodeWithText("Period Started").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(HomeEvent.OpenAction, events.last()) }
        compose.onNodeWithText("Edit period").assertDoesNotExist()
        compose.onNodeWithText("Delete").assertDoesNotExist()
        val start = LocalDate.parse("2026-01-01")
        val records = listOf(PeriodRecord(1, start, start.plusDays(4)))
        val calculator = CycleCalculator()
        for ((date, expected) in listOf("2026-01-02" to "Menstruation", "2026-01-10" to "Estimated fertile window", "2026-01-14" to "Estimated ovulation day", "2026-01-20" to "Outside the estimated fertile window", "2026-02-01" to "Outside the estimated fertile window")) {
            val day = LocalDate.parse(date)
            val settings = UserPreferencies()
            val prediction = calculator.predict(records, settings, day)
            compose.runOnIdle { data.value = HomeUiState(
                records,
                day,
                prediction,
                calculator.cycleDay(records, day),
                calculator.dayInfo(records, prediction, day, day).status,
                calculator.progress(records, settings, day),
                loading = false
            )
            }
            compose.onNodeWithText(expected).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("3 days past the estimated date").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("32").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Calendar estimates do not confirm ovulation or fertility and are not a reliable method of contraception.").performScrollTo().assertIsDisplayed()
    }

    @Test fun homeDateSelectorDisablesFutureDatesAndEmitsConfirmedInput() {
        val events = mutableListOf<HomeEvent>()
        compose.setContent {
            PeriodTrackerTheme {
                HomeContent(
                    HomeUiState(
                        today = today,
                        loading = false,
                        input = HomeDateInput(0, today)
                    ), events::add
                )
            }
        }
        val future = hasText("December 3, 2026", substring = true)
        compose.onNode(future).assertIsNotEnabled()
        compose.onNode(hasText("December 1, 2026", substring = true)).performClick()
        compose.runOnIdle { assertTrue(events.contains(HomeEvent.SelectDate(today.minusDays(1)))) }
        compose.onNodeWithText("Confirm date").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(HomeEvent.Confirm, events.last()) }
    }

    @Test fun calendarHasSemanticIndicatorsMonthNavigationAndSelectedDayEvents() {
        val start = LocalDate.parse("2026-01-01")
        val records = listOf(PeriodRecord(1, start, start.plusDays(4)))
        val day = LocalDate.parse("2026-01-14")
        val events = mutableListOf<CalendarEvent>()
        val prediction = CycleCalculator().predict(records, UserPreferencies(), day)
        compose.setContent {
            PeriodTrackerTheme {
                CalendarContent(
                    CalendarUiState(
                        history = records,
                        today = day,
                        month = YearMonth.from(day),
                        selectedDate = day,
                        prediction = prediction,
                        loading = false
                    ), events::add
                )
            }
        }
        compose.onNodeWithTag("day-2026-01-01").assertContentDescriptionContains("Recorded period", substring = true)
        compose.onNodeWithTag("day-2026-01-14").assertContentDescriptionContains("Estimated ovulation day", substring = true).assertIsSelected()
        compose.onNodeWithTag("day-2026-01-14").assertContentDescriptionContains("Today", substring = true)
        compose.onNodeWithTag("day-2026-01-29").assertContentDescriptionContains("Predicted next period start", substring = true)
        compose.onNodeWithTag("day-2026-01-10").performClick()
        compose.runOnIdle { assertEquals(CalendarEvent.SelectDate(LocalDate.parse("2026-01-10")), events.last()) }
        compose.onNodeWithContentDescription("Next month").performClick()
        compose.runOnIdle { assertEquals(CalendarEvent.ChangeMonth(1), events.last()) }
    }

    @Test fun calendarEditorShowsValidationAndRequiresDeleteConfirmation() {
        val editor = PeriodEditorState(1, today.minusDays(3), today.minusDays(4), PeriodValidationError.EndBeforeStart)
        val data = mutableStateOf(CalendarUiState(today = today, editor = editor, loading = false))
        val events = mutableListOf<CalendarEvent>()
        compose.setContent { PeriodTrackerTheme { CalendarContent(data.value, events::add) } }
        compose.onNodeWithText("End date must be on or after the start date.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(CalendarEvent.Save, events.last()) }
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(CalendarEvent.RequestDelete, events.last()); data.value = data.value.copy(pendingDelete = 1) }
        compose.onNodeWithText("Delete period?").assertIsDisplayed()
        compose.onAllNodesWithText("Cancel").onLast().performClick()
        compose.runOnIdle { assertEquals(CalendarEvent.CancelDelete, events.last()) }
    }

    @Test fun statisticsOpensSelectedPeriodOnCalendarAndDoesNotReplayDismissedRequests() {
        val records = listOf(
            PeriodRecord(1, LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-05")),
            PeriodRecord(2, LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-05")),
        )
        val periods = UiPeriods(records)
        val settings = UiSettings()
        val dates = CurrentDateSource { today }
        val navigation = FakeNavigator(MainTab.Stats)
        val factory = viewModelFactory {
            initializer { StatsViewModel(periods, dates) }
            initializer { CalendarViewModel(periods, settings, dates, createSavedStateHandle()) }
        }
        compose.setContent {
            PeriodTrackerTheme {
                CompositionLocalProvider(LocalNavigator provides navigation) {
                    AppScaffold { tab ->
                        if (tab == MainTab.Stats) StatsScreen(factory) else if (tab == MainTab.Calendar) CalendarScreen(
                            factory
                        ) else Text("Other")
                    }
                }
            }
        }
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Ongoing cycle").performScrollTo().performClick()
        compose.onNodeWithText("Edit period").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2L, navigation.lastPeriod); assertNull(navigation.state.value.editRequest) }
        compose.onNodeWithText("Cancel").performScrollTo().performClick()
        compose.onNodeWithText("Statistics").performClick()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithText("Edit period").assertDoesNotExist()
        compose.onNodeWithText("Statistics").performClick()
        compose.onNodeWithText("Ongoing cycle").assertIsDisplayed()
        compose.onNodeWithText("Ongoing cycle").performScrollTo().performClick()
        compose.onNodeWithText("Edit period").assertIsDisplayed()
    }

    @Test fun settingsShowThreeIndependentSteppers() {
        val events = mutableListOf<SettingsEvent>()
        val data = mutableStateOf(SettingsUiState())
        compose.setContent { PeriodTrackerTheme { SettingsContent(data.value, events::add) } }
        for (name in listOf("Menstrual period duration", "Menstrual cycle length", "Luteal phase duration")) compose.onNodeWithText(name).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase Menstrual period duration").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Increase Menstrual cycle length").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Decrease Luteal phase duration").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(
                listOf(
                    SettingsEvent.UpdateMenstruationDuration(6),
                    SettingsEvent.UpdateCycleDuration(29),
                    SettingsEvent.UpdateLutealPhaseDuration(13),
                ),
                events,
            )
            events.clear()
            data.value = data.value.copy(userPreferencies = UserPreferencies(1, 15, 14))
        }
        compose.onNodeWithContentDescription("Decrease Menstrual period duration").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithContentDescription("Decrease Menstrual cycle length").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithContentDescription("Increase Luteal phase duration").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(
                listOf(
                    SettingsEvent.UpdateMenstruationDuration(0),
                    SettingsEvent.UpdateCycleDuration(14),
                    SettingsEvent.UpdateLutealPhaseDuration(15),
                ),
                events,
            )
        }
    }

    @Test fun statisticsShowOnlyAvailableRecentChartSamplesAndNoMinMax() {
        val data = mutableStateOf(StatsUiState(loading = false))
        val calculator = CycleCalculator()
        compose.setContent { PeriodTrackerTheme { StatsContent(data.value) {} } }
        compose.onAllNodesWithText("Not enough data").assertCountEquals(2)
        for (count in listOf(1, 2, 7, 8)) {
            val records = (0 until count).map { index ->
                val start = LocalDate.parse("2025-01-01").plusDays(index * 28L)
                PeriodRecord(index + 1L, start, start.plusDays(4))
            }
            val statistics = calculator.statistics(records)
            compose.runOnIdle { data.value = StatsUiState(statistics, 10, loading = false) }
            if (count == 1) compose.onNodeWithText("Record another period start to see a completed cycle in the chart.").assertExists()
            for (cycle in statistics.recentCycles) {
                compose.onNodeWithText("${formatDate(cycle.period.startDate)} – ${formatDate(cycle.endDate)}: 28 days").performScrollTo().assertIsDisplayed()
            }
            if (count == 8) {
                val excluded = statistics.completedCycles.first()
                compose.onNodeWithText("${formatDate(excluded.period.startDate)} – ${formatDate(excluded.endDate)}: 28 days").assertDoesNotExist()
            }
        }
        compose.onNodeWithText("Minimum", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Maximum", substring = true).assertDoesNotExist()
    }

    @Test fun pickerDatesAndCalendarTextContrastRemainAccessible() {
        val original = TimeZone.getDefault()
        try {
            for (zone in listOf("America/Los_Angeles", "Europe/Kyiv", "Pacific/Auckland")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone))
                assertEquals(today, pickerDate(today.toPickerMillis()))
            }
        } finally { TimeZone.setDefault(original) }
        for (dark in listOf(false, true)) {
            val palette = calendarColors(dark)
            fun contrast(a: Color, b: Color): Float = (maxOf(a.luminance(), b.luminance()) + .05f) / (minOf(a.luminance(), b.luminance()) + .05f)
            assertTrue(contrast(palette.onRecorded, palette.recorded) >= 4.5f)
            assertTrue(contrast(palette.onLight, palette.predicted) >= 4.5f)
            assertTrue(contrast(palette.onLight, palette.fertile) >= 4.5f)
        }
    }
}

private class FakeNavigator(initial: MainTab = MainTab.Home) : Navigator {
    private val data = MutableStateFlow(NavigationState(initial))
    override val state = data.asStateFlow()
    private var sequence = 0L
    var lastPeriod: Long? = null
    override fun navigate(tab: MainTab) { if (tab != data.value.tab) data.value = NavigationState(tab) }
    override fun editPeriod(periodId: Long) { lastPeriod = periodId; data.value = NavigationState(MainTab.Calendar, CalendarEditRequest(periodId, ++sequence)) }
    override fun consumeEditRequest(token: Long) { if (data.value.editRequest?.token == token) data.value = data.value.copy(editRequest = null) }
    override fun back() { navigate(MainTab.Home) }
}

private class UiPeriods(initial: List<PeriodRecord>) : CalendarRepository {
    private val records = MutableStateFlow(initial)
    override fun observePeriods() = records
    override suspend fun getPeriods() = records.value
    override suspend fun save(record: PeriodRecord): PeriodRecord {
        val saved = if (record.id == 0L) record.copy(id = (records.value.maxOfOrNull { it.id } ?: 0L) + 1) else record
        records.value = records.value.filterNot { it.id == saved.id } + saved
        return saved
    }
    override suspend fun delete(id: Long) { records.value = records.value.filterNot { it.id == id } }
}
private class UiSettings : SettingsRepository {
    override fun appPreferencies() = flowOf(AppPreferencies(darkTheme = false))
    override fun userPreferencies() = flowOf(UserPreferencies(5, 28, 14))
    override suspend fun updateMenstruationDuration(days: Int) = error("Unexpected settings write")
    override suspend fun updateCycleDuration(days: Int) = error("Unexpected settings write")
    override suspend fun updateLutealPhaseDuration(days: Int) = error("Unexpected settings write")
}
