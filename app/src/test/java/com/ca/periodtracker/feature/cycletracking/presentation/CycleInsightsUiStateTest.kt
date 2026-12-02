package com.ca.periodtracker.feature.cycletracking.presentation

import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.feature.cycletracking.domain.CycleEstimator
import java.io.File
import java.time.LocalDate
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleInsightsUiStateTest {
    private val estimator = CycleEstimator()
    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun `empty history and one start explain missing estimates`() {
        val empty = estimator.estimate(emptyList(), today).toUiState()
        val one = estimator.estimate(listOf(PeriodRecord(startDate = today)), today).toUiState()

        assertEquals(InsightCopy.NoPeriods, empty.emptyMessage)
        assertEquals(InsightCopy.AnotherStartNeeded, one.emptyMessage)
        listOf(empty, one).forEach { state ->
            assertNull(state.averageCycleDays)
            assertNull(state.estimatedNextPeriod)
            assertNull(state.estimatedOvulation)
            assertNull(state.possibleFertileWindow)
            assertTrue(state.warnings.isEmpty())
            assertEquals(InsightCopy.SafetyNotice, state.safetyNotice)
        }
    }

    @Test
    fun `limited variable and late warnings can appear together`() {
        val records = listOf("2026-08-01", "2026-08-26", "2026-09-28")
            .map { PeriodRecord(startDate = LocalDate.parse(it)) }
        val insights = estimator.estimate(records, today)
        val state = insights.toUiState()

        assertNull(state.emptyMessage)
        assertEquals(2, state.sampleCount)
        assertEquals(insights.estimatedNextPeriodStart, state.estimatedNextPeriod)
        assertEquals(insights.estimatedOvulationDate, state.estimatedOvulation)
        assertEquals(insights.possibleFertileWindow, state.possibleFertileWindow)
        assertEquals(insights.observedVariation, state.observedVariation)
        assertEquals(
            listOf(InsightCopy.LimitedHistory, InsightCopy.VariableCycles, InsightCopy.EstimatedStartPassed),
            state.warnings,
        )
    }

    @Test
    fun `stable history has no warning and every prediction label is qualified`() {
        val records = (0..3).map { PeriodRecord(startDate = today.minusDays(it * 28L)) }
        val state = estimator.estimate(records, today).toUiState()
        val strings = readStrings()

        assertTrue(state.warnings.isEmpty())
        assertEquals(3, state.sampleCount)
        assertEquals(28, state.averageCycleDays)
        assertTrue(strings.getValue(state.nextPeriodLabel.resourceName).contains("Estimated"))
        assertTrue(strings.getValue(state.ovulationLabel.resourceName).contains("Estimated"))
        assertTrue(strings.getValue(state.fertileWindowLabel.resourceName).contains("Possible"))
        val safety = strings.getValue(state.safetyNotice.resourceName)
        assertTrue(safety.contains("cannot confirm ovulation"))
        assertTrue(safety.contains("contraception"))
        assertTrue(safety.contains("medical diagnosis"))
    }

    @Test
    fun `all copy exists in resources and never labels days safe`() {
        val strings = readStrings()
        InsightCopy.entries.forEach { copy ->
            val text = strings.getValue(copy.resourceName).lowercase()
            assertTrue(text.isNotBlank())
            listOf("safe day", "infertile", "pregnancy-free").forEach { forbidden ->
                assertFalse(text.contains(forbidden))
            }
        }
    }

    private fun readStrings(): Map<String, String> {
        // Gradle runs in app/; the standalone compiler check runs at the repository root.
        val file = listOf(File("src/main/res/values/strings.xml"), File("app/src/main/res/values/strings.xml"))
            .first(File::isFile)
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val node = nodes.item(index)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }
}
