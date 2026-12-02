package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import com.ca.periodtracker.R
import com.ca.periodtracker.app.LocalNavigator

val LocalCycleTrackingViewModelFactory = staticCompositionLocalOf<ViewModelProvider.Factory> {
    error("The app must provide a cycle-tracking ViewModel factory")
}

@Composable
fun CycleTrackingScreen(
    viewModel: CycleTrackingViewModel = viewModel(factory = LocalCycleTrackingViewModelFactory.current),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current
    val snackbars = remember { SnackbarHostState() }
    BackHandler { viewModel.onEvent(CycleTrackingEvent.Back) }
    LaunchedEffect(viewModel, lifecycleOwner, navigator, resources) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.onEvent(CycleTrackingEvent.RefreshDate)
            viewModel.effects.collect { effect ->
                if (effect == CycleTrackingEffect.NavigateBack) {
                    navigator.back()
                } else {
                    val resource = when (effect) {
                        CycleTrackingEffect.PeriodSaved -> R.string.period_saved
                        CycleTrackingEffect.PeriodDeleted -> R.string.period_deleted
                        else -> R.string.operation_failed
                    }
                    snackbars.showSnackbar(resources.getString(resource))
                }
            }
        }
    }
    // Effects and their host belong to Screen; Content receives only renderable state and intents.
    androidx.compose.foundation.layout.Box {
        CycleTrackingContent(state, viewModel::onEvent)
        SnackbarHost(snackbars, androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
    }
}
