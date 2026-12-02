package com.ca.periodtracker.app

import androidx.compose.runtime.staticCompositionLocalOf

fun interface Navigator {
    fun back()
}

val LocalNavigator = staticCompositionLocalOf<Navigator> {
    error("A Navigator must be provided by the app")
}
