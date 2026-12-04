package com.ca.periodtracker

import androidx.lifecycle.*
import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.Period
import com.ca.domain.model.UserPreferencies
import com.ca.periodtracker.app.AppNavigationViewModel
import com.ca.periodtracker.core.domain.*
import com.ca.periodtracker.core.model.*
import com.ca.periodtracker.core.navigation.*
import com.ca.periodtracker.feature.calendar.domain.CalendarRepository
import com.ca.periodtracker.feature.calendar.domain.InvalidPeriodRecordException
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.feature.home.presentation.*
import com.ca.periodtracker.feature.calendar.presentation.*
import com.ca.periodtracker.feature.stats.presentation.*
import com.ca.periodtracker.feature.settings.presentation.*
import com.ca.periodtracker.ui.calendar.CalendarViewModel
import com.ca.periodtracker.ui.home.HomeEvent
import com.ca.periodtracker.ui.home.HomeViewModel
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeatureViewModelsTest {
    private var today = LocalDate.parse("2026-12-02")
    private val dateSource = CurrentDateSource { today }
    private val periods = FakePeriods { today }
    private val settings = FakeSettings()
    private val stores = mutableListOf<ViewModelStore>()
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun teardown() { stores.forEach(ViewModelStore::clear); Dispatchers.resetMain() }

    @Test fun `home start and inclusive end update every observer`() = runTest {
        val home = home(); val calendar = calendar(); val stats = stats()
        assertNull(home.state.value.prediction)
        home.onEvent(HomeEvent.OpenAction)
        assertEquals(today, home.state.value.input!!.date)
        home.onEvent(HomeEvent.SelectDate(today.plusDays(1)))
        home.onEvent(HomeEvent.Confirm)
        assertEquals(PeriodValidationError.StartDateInFuture, home.state.value.input!!.error)
        assertTrue(periods.records.value.isEmpty())
        home.onEvent(HomeEvent.SelectDate(today.minusDays(2)))
        home.onEvent(HomeEvent.Confirm)
        assertNull(home.state.value.input)
        assertEquals(3L, home.state.value.ongoingDays)
        assertNotNull(calendar.state.value.prediction)
        assertEquals(0, stats.state.value.statistics.completedCycles.size)
        assertNull(stats.state.value.statistics.averagePeriodDays)
        home.onEvent(HomeEvent.OpenAction)
        home.onEvent(HomeEvent.Confirm)
        assertNull(home.state.value.activePeriod)
        assertEquals(today, periods.records.value.single().endDate)
        assertEquals(3L, stats.state.value.statistics.averagePeriodDays)
        assertEquals(periods.records.value, calendar.state.value.history)
    }

    @Test fun `home cancel and storage failure preserve actual data and input`() = runTest {
        val home = home()
        home.onEvent(HomeEvent.OpenAction); home.onEvent(HomeEvent.Dismiss)
        assertTrue(periods.records.value.isEmpty())
        periods.failWrite = true
        home.onEvent(HomeEvent.OpenAction); home.onEvent(HomeEvent.Confirm)
        assertEquals(today, home.state.value.input!!.date)
        assertEquals(R.string.operation_failed, home.state.value.notice)
        assertTrue(periods.records.value.isEmpty())
        periods.failWrite = false
        home.onEvent(HomeEvent.Confirm)
        assertEquals(1, periods.records.value.size)
        assertNull(home.state.value.input)
    }

    @Test fun `home input and validation restore without creating records`() = runTest {
        val saved = SavedStateHandle()
        val original = home(saved)
        original.onEvent(HomeEvent.OpenAction)
        original.onEvent(HomeEvent.SelectDate(today.plusDays(2)))
        original.onEvent(HomeEvent.Confirm)
        assertEquals(original.state.value.input, home(saved).state.value.input)
        assertTrue(periods.records.value.isEmpty())
    }

    @Test fun `calendar edit request is focused consumed and may explicitly recur`() = runTest {
        val record = record(1, "2026-10-01", "2026-10-05")
        periods.records.value = listOf(record)
        val handle = SavedStateHandle()
        val calendar = calendar(handle)
        calendar.onEvent(CalendarEvent.SelectDate(today))
        calendar.onEvent(CalendarEvent.OpenRequestedPeriod(CalendarEditRequest(1, 1)))
        assertEquals(record.startDate, calendar.state.value.selectedDate)
        assertEquals(YearMonth.of(2026, 10), calendar.state.value.month)
        assertEquals(record.startDate, calendar.state.value.editor!!.startDate)
        assertEquals(record.endDate, calendar.state.value.editor!!.endDate)
        assertEquals(1L, calendar.state.value.handledRequest)
        calendar.onEvent(CalendarEvent.Dismiss)
        calendar.onEvent(CalendarEvent.OpenRequestedPeriod(CalendarEditRequest(1, 1)))
        assertNull(calendar.state.value.editor)
        calendar.onEvent(CalendarEvent.OpenRequestedPeriod(CalendarEditRequest(1, 2)))
        pick(calendar, true, LocalDate.parse("2026-09-30"))
        val restored = calendar(handle)
        assertEquals(calendar.state.value.editor, restored.state.value.editor)
        restored.onEvent(CalendarEvent.Save)
        assertEquals(LocalDate.parse("2026-09-30"), periods.records.value.single().startDate)
        restored.onEvent(CalendarEvent.OpenRequestedPeriod(CalendarEditRequest(99, 3)))
        assertNull(restored.state.value.editor)
        assertEquals(R.string.record_unavailable, restored.state.value.notice)
        assertEquals(1, periods.records.value.size)
    }

    @Test fun `calendar validates both dates and preserves failed edits`() = runTest {
        val older = record(1, "2026-10-01", "2026-10-05")
        val newer = record(2, "2026-11-01", "2026-11-05")
        periods.records.value = listOf(older, newer)
        val calendar = calendar()
        calendar.onEvent(CalendarEvent.EditPeriod(1))
        pick(calendar, false, older.startDate.minusDays(1))
        calendar.onEvent(CalendarEvent.Save)
        assertEquals(PeriodValidationError.EndBeforeStart, calendar.state.value.editor!!.error)
        assertEquals(listOf(older, newer), periods.records.value)
        pick(calendar, false, newer.startDate)
        calendar.onEvent(CalendarEvent.Save)
        assertEquals(PeriodValidationError.OverlapsExistingPeriod, calendar.state.value.editor!!.error)
        calendar.onEvent(CalendarEvent.SetOngoing(true)); calendar.onEvent(CalendarEvent.Save)
        assertEquals(PeriodValidationError.OverlapsExistingPeriod, calendar.state.value.editor!!.error)
        calendar.onEvent(CalendarEvent.SetOngoing(false))
        periods.failWrite = true
        calendar.onEvent(CalendarEvent.Save)
        assertNotNull(calendar.state.value.editor)
        assertEquals(R.string.operation_failed, calendar.state.value.notice)
    }

    @Test fun `calendar requires explicit active-period resolution and rejects future recording`() = runTest {
        val active = record(1, "2026-11-01")
        periods.records.value = listOf(active)
        val calendar = calendar()
        calendar.onEvent(CalendarEvent.SelectDate(LocalDate.parse("2026-11-29")))
        calendar.onEvent(CalendarEvent.StartPeriod)
        assertEquals(1L, calendar.state.value.editor!!.periodId)
        assertNull(calendar.state.value.editor!!.endDate)
        assertEquals(listOf(active), periods.records.value)
        pick(calendar, false, LocalDate.parse("2026-11-05"))
        calendar.onEvent(CalendarEvent.Save)
        calendar.onEvent(CalendarEvent.SelectDate(LocalDate.parse("2026-11-29")))
        calendar.onEvent(CalendarEvent.StartPeriod)
        calendar.onEvent(CalendarEvent.Save)
        assertEquals(2, periods.records.value.size)
        assertEquals(LocalDate.parse("2026-11-05"), periods.records.value.first().endDate)
        calendar.onEvent(CalendarEvent.SelectDate(today.plusDays(1)))
        calendar.onEvent(CalendarEvent.StartPeriod)
        assertNull(calendar.state.value.editor)
    }

    @Test fun `canceling a date picker keeps editor values and future dates fail validation`() = runTest {
        val calendar = calendar()
        calendar.onEvent(CalendarEvent.StartPeriod)
        val original = calendar.state.value.editor
        calendar.onEvent(CalendarEvent.PickField(true))
        calendar.onEvent(CalendarEvent.SelectPickerDate(today.minusDays(3)))
        calendar.onEvent(CalendarEvent.Dismiss)
        assertEquals(original, calendar.state.value.editor)
        pick(calendar, true, today.plusDays(1))
        calendar.onEvent(CalendarEvent.Save)
        assertEquals(PeriodValidationError.StartDateInFuture, calendar.state.value.editor!!.error)
    }

    @Test fun `calendar delete is confirmed and refreshes combined intervals and empty state`() = runTest {
        periods.records.value = listOf(record(1, "2026-09-01", "2026-09-05"), record(2, "2026-10-01", "2026-10-05"), record(3, "2026-11-01", "2026-11-05"))
        val calendar = calendar(); val home = home(); val stats = stats()
        calendar.onEvent(CalendarEvent.EditPeriod(2)); calendar.onEvent(CalendarEvent.RequestDelete)
        calendar.onEvent(CalendarEvent.CancelDelete)
        assertEquals(3, periods.records.value.size)
        calendar.onEvent(CalendarEvent.RequestDelete); calendar.onEvent(CalendarEvent.ConfirmDelete)
        assertEquals(61L, stats.state.value.statistics.completedCycles.single().lengthDays)
        for (id in listOf(3L, 1L)) {
            calendar.onEvent(CalendarEvent.EditPeriod(id)); calendar.onEvent(CalendarEvent.RequestDelete); calendar.onEvent(CalendarEvent.ConfirmDelete)
        }
        assertTrue(periods.records.value.isEmpty())
        assertNull(home.state.value.prediction)
        assertNull(stats.state.value.statistics.currentPeriod)
    }

    @Test fun `settings save duration values and keep observed averages independent`() = runTest {
        periods.records.value = listOf(record(1, "2026-10-01", "2026-10-05"), record(2, "2026-11-01", "2026-11-05"))
        val home = home(); val calendar = calendar(); val stats = stats()
        val model = settings()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.state.collect() }
        runCurrent()
        assertEquals(UserPreferencies(5, 28, 14), model.state.value.userPreferencies)
        model.onEvent(SettingsEvent.UpdateCycleDuration(29))
        model.onEvent(SettingsEvent.UpdateCycleDuration(30))
        runCurrent()
        assertEquals(30, model.state.value.userPreferencies.averageCycleDuration)
        assertEquals(LocalDate.parse("2026-12-01"), home.state.value.prediction!!.nextPeriod.start)
        assertEquals(home.state.value.prediction, calendar.state.value.prediction)
        assertEquals(31L, stats.state.value.statistics.averageCycleDays)
        assertEquals(5L, stats.state.value.statistics.averagePeriodDays)
        assertEquals(2, periods.records.value.size)
        model.onEvent(SettingsEvent.UpdateMenstruationDuration(6))
        model.onEvent(SettingsEvent.UpdateLutealPhaseDuration(13))
        runCurrent()
        assertEquals(UserPreferencies(6, 30, 13), settings.values.value)
        assertEquals(settings.values.value, model.state.value.userPreferencies)
    }

    @Test fun `settings persist duration changes independently of each other`() = runTest {
        settings.values.value = UserPreferencies(1, 15, 14)
        val model = settings()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.state.collect() }
        runCurrent()

        val decreasePeriodTo = requireNotNull(model.state.value.periodDuration.decreaseTo)
        val decreaseCycleTo = requireNotNull(model.state.value.cycleLength.decreaseTo)
        val increaseLutealTo = requireNotNull(model.state.value.lutealPhase.increaseTo)
        model.onEvent(SettingsEvent.UpdateMenstruationDuration(decreasePeriodTo))
        model.onEvent(SettingsEvent.UpdateCycleDuration(decreaseCycleTo))
        model.onEvent(SettingsEvent.UpdateLutealPhaseDuration(increaseLutealTo))
        runCurrent()

        assertEquals(UserPreferencies(0, 14, 15), settings.values.value)
        assertEquals(settings.values.value, model.state.value.userPreferencies)
    }

    @Test fun `date refresh updates feature state without changing stored dates`() = runTest {
        periods.records.value = listOf(Period(1, today.minusDays(27)))
        val home = home(); val calendar = calendar(); val stats = stats()
        val records = periods.records.value
        today = today.plusDays(2); dateSource.refresh()
        assertEquals(30L, home.state.value.cycleDay)
        assertEquals(30L, home.state.value.ongoingDays)
        assertEquals(-1L, home.state.value.prediction!!.daysUntilNextPeriod)
        assertEquals(today, calendar.state.value.today)
        assertEquals(30L, stats.state.value.currentCycleDay)
        assertEquals(records, periods.records.value)
    }

    @Test fun `calendar month and today navigation survive year changes and restoration`() = runTest {
        val handle = SavedStateHandle()
        val calendar = calendar(handle)
        calendar.onEvent(CalendarEvent.SelectDate(LocalDate.parse("2028-02-29")))
        calendar.onEvent(CalendarEvent.ChangeMonth(-2))
        assertEquals(YearMonth.of(2027, 12), calendar.state.value.month)
        assertEquals(calendar.state.value.month, calendar(handle).state.value.month)
        calendar.onEvent(CalendarEvent.Today)
        assertEquals(today, calendar.state.value.selectedDate)
        assertEquals(YearMonth.from(today), calendar.state.value.month)
    }

    @Test fun `failed loading stays distinct from an empty history and retry works`() = runTest {
        periods.failRead = true
        val home = home(); val calendar = calendar(); val stats = stats()
        assertTrue(home.state.value.loadFailed)
        assertTrue(calendar.state.value.loadFailed)
        assertTrue(stats.state.value.loadFailed)
        periods.failRead = false
        home.onEvent(HomeEvent.Retry); calendar.onEvent(CalendarEvent.Retry); stats.onEvent(StatsEvent.Retry)
        assertFalse(home.state.value.loadFailed)
        assertFalse(calendar.state.value.loading)
        assertFalse(stats.state.value.loadFailed)
    }

    @Test fun `stats emits the requested period once and app navigation consumes requests`() = runTest {
        val stats = stats()
        stats.onEvent(StatsEvent.OpenCycle(42))
        assertEquals(StatsEffect.OpenCalendar(42), stats.effects.first())
        assertNull(withTimeoutOrNull(50) { stats.effects.first() })
        val saved = SavedStateHandle()
        val navigation = own { AppNavigationViewModel(saved) }
        navigation.editPeriod(42)
        val first = navigation.state.value.editRequest!!
        navigation.navigate(MainTab.Calendar)
        assertEquals(first, navigation.state.value.editRequest)
        navigation.consumeEditRequest(first.token)
        navigation.editPeriod(42)
        assertTrue(navigation.state.value.editRequest!!.token > first.token)
        navigation.consumeEditRequest(navigation.state.value.editRequest!!.token)
        navigation.navigate(MainTab.Stats)
        assertEquals(MainTab.Stats, own { AppNavigationViewModel(saved) }.state.value.tab)
        navigation.back()
        assertEquals(MainTab.Home, navigation.state.value.tab)
    }

    private fun home(handle: SavedStateHandle = SavedStateHandle()) = own {
        HomeViewModel(
            periods,
            settings,
            dateSource,
            handle
        )
    }
    private fun calendar(handle: SavedStateHandle = SavedStateHandle()) = own {
        CalendarViewModel(
            periods,
            settings,
            dateSource,
            handle
        )
    }
    private fun stats() = own { StatsViewModel(periods, dateSource) }
    private fun settings() = own { SettingsViewModel(settings) }
    private inline fun <reified T : ViewModel> own(crossinline factory: () -> T): T {
        val store = ViewModelStore().also(stores::add)
        val provider = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST") override fun <M : ViewModel> create(modelClass: Class<M>): M = factory() as M
        }
        return ViewModelProvider(store, provider)[T::class.java]
    }
    private fun record(id: Long, start: String, end: String? = null) =
        Period(id, LocalDate.parse(start), end?.let(LocalDate::parse))
    private fun pick(model: CalendarViewModel, start: Boolean, date: LocalDate) {
        model.onEvent(CalendarEvent.PickField(start)); model.onEvent(CalendarEvent.SelectPickerDate(date)); model.onEvent(CalendarEvent.ConfirmPicker)
    }
}

private class FakePeriods(private val today: () -> LocalDate) : CalendarRepository {
    val records = MutableStateFlow<List<Period>>(emptyList())
    var failWrite = false
    var failRead = false
    override fun observePeriods(): Flow<List<Period>> = if (failRead) flow { throw IOException() } else records
    override suspend fun getPeriods() = records.value
    override suspend fun save(record: Period): Period {
        if (failWrite) throw IOException()
        val validation = PeriodRecordValidator(today).validate(record, records.value)
        if (validation is PeriodValidationResult.Invalid) throw InvalidPeriodRecordException(validation.error)
        val saved = if (record.id == 0L) record.copy(id = (records.value.maxOfOrNull { it.id } ?: 0) + 1) else record
        records.value = records.value.filterNot { it.id == saved.id } + saved
        return saved
    }
    override suspend fun delete(id: Long) {
        if (failWrite) throw IOException()
        records.value = records.value.filterNot { it.id == id }
    }
}

private class FakeSettings : SettingsRepository {
    val values = MutableStateFlow(UserPreferencies(5, 28, 14))
    override fun appPreferencies() = flowOf(AppPreferencies(darkTheme = false))
    override fun userPreferencies() = values
    override suspend fun updateMenstruationDuration(days: Int) = values.update { it.copy(averageMenstruationDuration = days) }
    override suspend fun updateCycleDuration(days: Int) = values.update { it.copy(averageCycleDuration = days) }
    override suspend fun updateLutealPhaseDuration(days: Int) = values.update { it.copy(averageLutealPhase = days) }
}
