package com.ca.periodtracker.navigation

import kotlinx.serialization.Serializable

interface NavKey

sealed interface MainRoute : NavKey {
    @Serializable
    data object Home : MainRoute

    @Serializable
    data object Calendar : MainRoute

    @Serializable
    data object Stats : MainRoute
}

@Serializable
data object Settings : NavKey
