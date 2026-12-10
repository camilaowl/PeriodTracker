package com.ca.periodtracker.ui.main

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ScaffoldDefaults
import com.ca.periodtracker.navigation.bottombar.bottomBarItems
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ca.periodtracker.navigation.AppNavHost
import com.ca.periodtracker.navigation.AppNavigator
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.navigation.MainRoute
import com.ca.periodtracker.navigation.bottombar.BottomBar
import com.ca.periodtracker.ui.designsystem.theme.PeriodTrackerTheme

@Composable
fun PeriodTrackerApp(onExit: () -> Unit) {
    val controller = rememberNavController()
    val navigator = remember(controller) { AppNavigator(controller) }
    val backStackEntry by controller.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isMainDestination = bottomBarItems.any { item ->
        currentDestination?.hasRoute(item.route::class) == true
    }

    BackHandler(enabled = currentDestination?.hasRoute<MainRoute.Home>() == true, onBack = onExit)

    if (isMainDestination) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.context as? Activity)?.window
            val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            val previous = insetsController?.isAppearanceLightStatusBars
            insetsController?.isAppearanceLightStatusBars = false
            onDispose { if (previous != null) insetsController.isAppearanceLightStatusBars = previous }
        }
    }

    PeriodTrackerTheme {
        CompositionLocalProvider(LocalNavigator provides navigator) {
            Scaffold(
                contentWindowInsets = if (isMainDestination) {
                    WindowInsets(0, 0, 0, 0)
                } else {
                    ScaffoldDefaults.contentWindowInsets
                },
                bottomBar = {
                    if (isMainDestination) {
                        BottomBar(currentDestination)
                    }
                },
            ) { padding ->
                AppNavHost(
                    controller = controller,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .consumeWindowInsets(padding),
                )
            }
        }
    }
}
