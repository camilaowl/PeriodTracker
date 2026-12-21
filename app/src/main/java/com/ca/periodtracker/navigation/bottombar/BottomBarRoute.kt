package com.ca.periodtracker.navigation.bottombar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.MainRoute

sealed class BottomBarRoute(
    val route: MainRoute,
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
) {
    data object Home : BottomBarRoute(
        route = MainRoute.Home,
        icon = R.drawable.ic_home,
        label = R.string.tab_home,
    )

    data object Calendar : BottomBarRoute(
        route = MainRoute.Calendar,
        icon = R.drawable.ic_calendar,
        label = R.string.tab_calendar,
    )

    data object Stats : BottomBarRoute(
        route = MainRoute.Stats,
        icon = R.drawable.ic_stats,
        label = R.string.tab_statistics,
    )
}

val bottomBarItems = listOf(
    BottomBarRoute.Home,
    BottomBarRoute.Calendar,
    BottomBarRoute.Stats
)
