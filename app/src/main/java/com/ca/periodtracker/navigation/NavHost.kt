package com.ca.periodtracker.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ca.periodtracker.feature.calendar.presentation.CalendarScreen
import com.ca.periodtracker.feature.settings.presentation.SettingsScreen
import com.ca.periodtracker.feature.stats.presentation.StatsScreen
import com.ca.periodtracker.ui.home.HomeScreen

@Composable
internal fun AppNavHost(controller: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = controller,
        startDestination = MainRoute.Home,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
    ) {
        composable<MainRoute.Home> {
            HomeScreen()
        }
        composable<MainRoute.Calendar> { entry ->
            CalendarScreen(
                navigationState = entry.savedStateHandle,
            )
        }
        composable<MainRoute.Stats> {
            StatsScreen()
        }
        composable<Settings> {
            SettingsScreen()
        }
    }
}
