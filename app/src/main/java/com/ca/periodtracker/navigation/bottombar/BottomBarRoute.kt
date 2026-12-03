package com.ca.periodtracker.navigation.bottombar

import androidx.annotation.DrawableRes
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.MainRoute

sealed class BottomBarRoute(
    val route: MainRoute,
    @DrawableRes val icon: Int
) {
    data object Home : BottomBarRoute(
        route = MainRoute.Home,
        icon = R.drawable.ic_home
    )

    data object Calendar : BottomBarRoute(
        route = MainRoute.Calendar,
        icon = R.drawable.ic_calendar
    )

    data object Stats : BottomBarRoute(
        route = MainRoute.Stats,
        icon = R.drawable.ic_stats
    )
}

val bottomBarItems = listOf(
    BottomBarRoute.Home,
    BottomBarRoute.Calendar,
    BottomBarRoute.Stats
)