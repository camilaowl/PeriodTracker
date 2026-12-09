package com.ca.periodtracker.ui.home

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.*
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen() {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val view = LocalView.current

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }

    //LifecycleResumeEffect(viewModel) { viewModel.refresh(); onPauseOrDispose { } }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.today),
                onSettingsClick = navigator::openSettings,
                containerColor = Color(0xFF163454),
                contentColor = Color.White
            )
        }
    ) { padding ->
        HomeContent(
            state,
            viewModel::onEvent,
            padding
        )
    }
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    innerPadding: PaddingValues
) {
    Surface(

    ) {
        TwoWeekCalendar(
            weekOf = state.today,
            periodDays = state.history
        )
    }
}
