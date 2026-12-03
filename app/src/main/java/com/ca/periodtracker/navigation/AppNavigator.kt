package com.ca.periodtracker.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

internal class AppNavigator(private val controller: NavHostController) {
    fun navigate(route: MainRoute) {
        if (controller.currentDestination?.hasRoute(route::class) == true) return

        controller.navigate(route) {
            popUpTo(controller.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSettings() {
        controller.navigate(Settings) { launchSingleTop = true }
    }

    fun editPeriod(periodId: Long) {
        navigate(MainRoute.Calendar)
        controller.getBackStackEntry<MainRoute.Calendar>().savedStateHandle[CALENDAR_EDIT_PERIOD_ID] =
            periodId
    }
}

internal const val CALENDAR_EDIT_PERIOD_ID = "calendar.editPeriodId"

internal val LocalNavigator = staticCompositionLocalOf<AppNavigator> {
    error("AppNavigator must be provided")
}
