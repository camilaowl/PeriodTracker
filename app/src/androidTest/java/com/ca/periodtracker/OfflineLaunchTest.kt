package com.ca.periodtracker

import android.os.Build
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ca.periodtracker.ui.main.MainActivity
import com.ca.periodtracker.app.PeriodTrackerApplication
import com.ca.periodtracker.ui.designsystem.components.formatDate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Uses a disposable emulator only; restores its connectivity after the test. */
@RunWith(AndroidJUnit4::class)
class OfflineLaunchTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun allFourTabsCanRecordEditDeleteAndPersistSettingsOffline() {
        assumeTrue(Build.MODEL.startsWith("sdk_") || Build.FINGERPRINT.startsWith("generic"))
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.targetContext.deleteDatabase("period-tracker.db")
        val settings = (instrumentation.targetContext.applicationContext as PeriodTrackerApplication).container.settingsRepository
        runBlocking {
            settings.updateCycleDuration(28)
            settings.updateMenstruationDuration(5)
            settings.updateLutealPhaseDuration(14)
        }
        val originalAirplane = shell("settings get global airplane_mode_on").trim()
        val originalWifi = shell("settings get global wifi_on").trim()
        val originalData = shell("settings get global mobile_data").trim()
        val today = LocalDate.now()
        try {
            shell("cmd connectivity airplane-mode enable")
            shell("svc wifi disable")
            shell("svc data disable")
            assertTrue(shell("settings get global airplane_mode_on").trim() == "1")
            assertTrue(shell("settings get global wifi_on").trim() == "0")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                waitForAction("Period Started")
                compose.onNodeWithText("Period Started").performScrollTo().performClick()
                compose.onNodeWithText("Confirm date").performScrollTo().performClick()
                waitForAction("Period Ended")
                compose.onNodeWithText("Period Ended").performScrollTo().performClick()
                compose.onNodeWithText("Confirm date").performScrollTo().performClick()
                waitForAction("Period Started")
                tab("Settings").performClick()
                waitForAction("28")
                for (expected in 29..30) {
                    compose.onNodeWithContentDescription("Increase Menstrual cycle length").performScrollTo().performClick()
                    waitForAction(expected.toString())
                }
                tab("Calendar").performClick()
                val earlier = today.minusDays(28)
                var month = YearMonth.from(today)
                while (month != YearMonth.from(earlier)) {
                    compose.onNodeWithContentDescription("Previous month").performClick()
                    month = month.minusMonths(1)
                }
                compose.onNodeWithTag("day-$earlier").performScrollTo().performClick()
                compose.onNodeWithText("Record period start").performClick()
                compose.onNodeWithContentDescription("Ongoing period").performScrollTo().performClick()
                compose.onNodeWithText("Save").performScrollTo().performClick()
                tab("Statistics").performClick()
                val cycleLabel = "Cycle: ${formatDate(earlier)} – ${formatDate(today.minusDays(1))}"
                compose.onNodeWithText(cycleLabel).performScrollTo().performClick()
                compose.onNodeWithText("Edit period").assertIsDisplayed()
                tab("Calendar").assertIsSelected()
                val sourceBeforeRecreation = (instrumentation.targetContext.applicationContext as PeriodTrackerApplication).container.dateSource
                scenario.recreate()
                assertSame(sourceBeforeRecreation, (instrumentation.targetContext.applicationContext as PeriodTrackerApplication).container.dateSource)
                compose.onNodeWithText("Edit period").assertIsDisplayed()
                val editStart = earlier.dayOfMonth > 1
                val changedDate = if (editStart) earlier.minusDays(1) else earlier.plusDays(1)
                compose.onNodeWithTag(if (editStart) "edit_start_date" else "edit_end_date").performClick()
                val dateDescription = changedDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
                compose.onNode(hasText(dateDescription, substring = true) and hasAnyAncestor(hasTestTag("date_picker"))).performClick()
                compose.onNodeWithText("Confirm date").performScrollTo().performClick()
                compose.onNodeWithText("Save").performScrollTo().performClick()
                tab("Statistics").performClick()
                val changedStart = if (editStart) changedDate else earlier
                val changedLabel = "Cycle: ${formatDate(changedStart)} – ${formatDate(today.minusDays(1))}"
                compose.onNodeWithText(changedLabel).performScrollTo().performClick()
                compose.onNodeWithText("Delete").performScrollTo().performClick()
                compose.onAllNodesWithText("Cancel").onLast().performClick()
                compose.onNodeWithText("Edit period").assertIsDisplayed()
                compose.onNodeWithText("Delete").performScrollTo().performClick()
                compose.onAllNodesWithText("Delete").onLast().performClick()
                tab("Statistics").performClick()
                compose.onNodeWithText("Ongoing cycle").performScrollTo().performClick()
                compose.onNodeWithText("Delete").performScrollTo().performClick()
                compose.onAllNodesWithText("Delete").onLast().performClick()
                tab("Home").performClick()
                compose.onNodeWithText("Record the start of your first period to begin. Your history stays on this device.").assertExists()
                tab("Settings").performClick()
                waitForAction("30")
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                waitForAction("Period Started")
                tab("Settings").performClick()
                waitForAction("30")
            }
        } finally {
            shell("cmd connectivity airplane-mode ${if (originalAirplane == "1") "enable" else "disable"}")
            shell("svc wifi ${if (originalWifi == "1") "enable" else "disable"}")
            shell("svc data ${if (originalData == "1") "enable" else "disable"}")
        }
    }

    private fun tab(label: String) = compose.onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
    private fun waitForAction(label: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(label) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun shell(command: String): String = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command).use { descriptor ->
        java.io.FileInputStream(descriptor.fileDescriptor).bufferedReader().readText()
    }
}
