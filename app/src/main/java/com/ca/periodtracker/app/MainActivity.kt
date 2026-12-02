package com.ca.periodtracker.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ca.periodtracker.core.designsystem.theme.PeriodTrackerTheme
import com.ca.periodtracker.feature.cycletracking.presentation.CycleTrackingScreen
import com.ca.periodtracker.feature.cycletracking.presentation.CycleTrackingViewModel
import com.ca.periodtracker.feature.cycletracking.presentation.LocalCycleTrackingViewModelFactory

class MainActivity : ComponentActivity() {
    private val container by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PeriodTrackerTheme {
                val factory = remember {
                    viewModelFactory {
                        initializer {
                            CycleTrackingViewModel(container.periodRepository, createSavedStateHandle())
                        }
                    }
                }
                CompositionLocalProvider(
                    LocalNavigator provides Navigator { finish() },
                    LocalCycleTrackingViewModelFactory provides factory,
                ) {
                    CycleTrackingScreen()
                }
            }
        }
    }
}
