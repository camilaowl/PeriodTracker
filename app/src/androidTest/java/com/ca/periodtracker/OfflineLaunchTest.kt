package com.ca.periodtracker

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ca.periodtracker.app.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run on a freshly installed emulator; connectivity is never changed on a physical device. */
@RunWith(AndroidJUnit4::class)
class OfflineLaunchTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun firstLaunchCanSaveAndReopenWithoutConnectivity() {
        assumeTrue(Build.MODEL.startsWith("sdk_") || Build.FINGERPRINT.startsWith("generic"))
        val originalAirplane = shell("settings get global airplane_mode_on").trim()
        val originalWifi = shell("settings get global wifi_on").trim()
        val originalData = shell("settings get global mobile_data").trim()
        try {
            shell("cmd connectivity airplane-mode enable")
            shell("svc wifi disable")
            shell("svc data disable")
            assertTrue(shell("settings get global airplane_mode_on").trim() == "1")
            assertTrue(shell("settings get global wifi_on").trim() == "0")
            ActivityScenario.launch(MainActivity::class.java).use {
                waitForHistory()
                compose.onNodeWithText("Add period").performClick()
                compose.onNodeWithText("Save").performClick()
                compose.waitUntil(10_000) { compose.onAllNodesWithText("Period saved").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithTag("tracking-list").performScrollToNode(hasText("Finish period"))
                compose.onNodeWithText("Finish period").assertIsDisplayed()
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                waitForHistory()
                compose.onNodeWithTag("tracking-list").performScrollToNode(hasText("Finish period"))
                compose.onNodeWithText("Finish period").assertIsDisplayed()
                compose.onNodeWithText("Ongoing period").assertIsDisplayed()
            }
        } finally {
            shell("cmd connectivity airplane-mode ${if (originalAirplane == "1") "enable" else "disable"}")
            shell("svc wifi ${if (originalWifi == "1") "enable" else "disable"}")
            shell("svc data ${if (originalData == "1") "enable" else "disable"}")
        }
    }

    private fun waitForHistory() {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Add period") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun shell(command: String): String =
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command).use { descriptor ->
            java.io.FileInputStream(descriptor.fileDescriptor).bufferedReader().readText()
        }
}
