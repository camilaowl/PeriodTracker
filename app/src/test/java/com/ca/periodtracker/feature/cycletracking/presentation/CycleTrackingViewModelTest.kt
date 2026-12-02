package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRepository
import com.ca.periodtracker.feature.cycletracking.domain.PeriodValidationError
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CycleTrackingViewModelTest {
    private val today = LocalDate.of(2026, 12, 2)
    private val repository = FakePeriodRepository()
    private val stores = mutableListOf<ViewModelStore>()

    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() {
        stores.forEach(ViewModelStore::clear)
        Dispatchers.resetMain()
    }

    @Test fun `save preserves invalid input then publishes history and a non-replayed effect`() = runTest {
        val model = model()
        model.onEvent(CycleTrackingEvent.AddPeriod)
        model.onEvent(CycleTrackingEvent.SetStartDate(today.plusDays(1)))
        model.onEvent(CycleTrackingEvent.SavePeriod)
        assertEquals(PeriodValidationError.StartDateInFuture, model.state.value.editor?.validationError)
        assertEquals(today.plusDays(1), model.state.value.editor?.startDate)
        assertTrue(repository.records.value.isEmpty())

        model.onEvent(CycleTrackingEvent.SetStartDate(today.minusDays(3)))
        model.onEvent(CycleTrackingEvent.SavePeriod)
        assertEquals(CycleTrackingEffect.PeriodSaved, model.effects.first())
        assertNull(model.state.value.editor)
        assertEquals(1, model.state.value.history.size)
        assertNull(withTimeoutOrNull(100) { model.effects.first() })
    }

    @Test fun `editor and error survive SavedStateHandle restoration`() = runTest {
        val handle = SavedStateHandle()
        val original = model(handle)
        original.onEvent(CycleTrackingEvent.AddPeriod)
        original.onEvent(CycleTrackingEvent.SetEndDate(today.minusDays(1)))
        original.onEvent(CycleTrackingEvent.SavePeriod)
        val restored = model(handle)
        assertEquals(original.state.value.editor, restored.state.value.editor)
        assertEquals(PeriodValidationError.EndBeforeStart, restored.state.value.editor?.validationError)
    }

    @Test fun `finishing editing and confirmed deletion refresh state`() = runTest {
        repository.records.value = listOf(PeriodRecord(1, today.minusDays(3)))
        val model = model()
        model.onEvent(CycleTrackingEvent.FinishPeriod(1))
        assertEquals(today, model.state.value.editor?.endDate)
        model.onEvent(CycleTrackingEvent.SavePeriod)
        assertEquals(today, model.state.value.history.first().endDate)

        model.onEvent(CycleTrackingEvent.EditPeriod(1))
        model.onEvent(CycleTrackingEvent.SetStartDate(today.minusDays(4)))
        model.onEvent(CycleTrackingEvent.SavePeriod)
        assertEquals(today.minusDays(4), model.state.value.history.first().startDate)
        model.onEvent(CycleTrackingEvent.RequestDelete(1))
        model.onEvent(CycleTrackingEvent.CancelDelete)
        assertEquals(1, model.state.value.history.size)
        model.onEvent(CycleTrackingEvent.RequestDelete(1))
        model.onEvent(CycleTrackingEvent.ConfirmDelete)
        assertTrue(model.state.value.history.isEmpty())
        assertNull(model.state.value.pendingDeleteId)
    }

    @Test fun `repository emission sorts history and recalculates estimates`() = runTest {
        val model = model()
        repository.records.value = listOf(
            PeriodRecord(1, today.minusDays(28), today.minusDays(24)),
            PeriodRecord(2, today),
        )
        assertEquals(listOf(2L, 1L), model.state.value.history.map { it.id })
        assertEquals(today.plusDays(28), model.state.value.insights.estimatedNextPeriod)
    }

    @Test fun `failed saves retain input and back closes editor before emitting navigation`() = runTest {
        repository.failSave = true
        val model = model()
        model.onEvent(CycleTrackingEvent.StartToday)
        model.onEvent(CycleTrackingEvent.SavePeriod)
        assertTrue(model.state.value.editor!!.saveFailed)
        assertEquals(today, model.state.value.editor!!.startDate)
        model.onEvent(CycleTrackingEvent.Back)
        assertNull(model.state.value.editor)
        val effect = async { model.effects.first() }
        model.onEvent(CycleTrackingEvent.Back)
        assertEquals(CycleTrackingEffect.NavigateBack, effect.await())
    }

    private fun model(handle: SavedStateHandle = SavedStateHandle()): CycleTrackingViewModel {
        val store = ViewModelStore().also(stores::add)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                CycleTrackingViewModel(repository, handle, { today }) as T
        }
        return ViewModelProvider(store, factory)[CycleTrackingViewModel::class.java]
    }
}

private class FakePeriodRepository : PeriodRepository {
    val records = MutableStateFlow<List<PeriodRecord>>(emptyList())
    var failSave = false
    override fun observePeriods() = records
    override suspend fun getPeriods() = records.value
    override suspend fun save(record: PeriodRecord): PeriodRecord {
        check(!failSave)
        val saved = if (record.id == 0L) record.copy(id = 1) else record
        records.value = records.value.filterNot { it.id == saved.id } + saved
        return saved
    }
    override suspend fun delete(id: Long) { records.value = records.value.filterNot { it.id == id } }
}
