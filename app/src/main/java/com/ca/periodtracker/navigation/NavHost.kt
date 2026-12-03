package com.ca.periodtracker.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ca.periodtracker.R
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
            HomeScreen(titleAction = { OpenSettingsButton() })
        }
        composable<MainRoute.Calendar> { entry ->
            CalendarScreen(
                navigationState = entry.savedStateHandle,
                titleAction = { OpenSettingsButton() },
            )
        }
        composable<MainRoute.Stats> {
            StatsScreen(titleAction = { OpenSettingsButton() })
        }
        composable<Settings> {
            SettingsScreen()
        }
    }
}

@Composable
private fun OpenSettingsButton() {
    val navigator = LocalNavigator.current
    IconButton(onClick = navigator::openSettings) {
        Icon(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.tab_settings),
        )
    }
}
