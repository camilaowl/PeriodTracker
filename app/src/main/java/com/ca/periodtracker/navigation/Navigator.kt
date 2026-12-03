package com.ca.periodtracker.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow

enum class MainTab { Home, Calendar, Stats, Settings }
data class CalendarEditRequest(val periodId: Long, val token: Long)
data class NavigationState(val tab: MainTab = MainTab.Home, val editRequest: CalendarEditRequest? = null)

interface Navigator {
    val state: StateFlow<NavigationState>
    fun navigate(tab: MainTab)
    fun editPeriod(periodId: Long)
    fun consumeEditRequest(token: Long)
    fun back()
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("A Navigator must be provided") }
