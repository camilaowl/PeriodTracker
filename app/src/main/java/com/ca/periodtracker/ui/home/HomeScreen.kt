package com.ca.periodtracker.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.AppTopBar
import com.ca.periodtracker.ui.designsystem.components.DateSelectionSheet
import com.ca.periodtracker.ui.designsystem.components.LoadingOrError
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.ScreenColumn
import com.ca.periodtracker.ui.designsystem.components.countText
import com.ca.periodtracker.ui.designsystem.components.formatDate
import com.ca.periodtracker.ui.designsystem.components.resourceId
import org.koin.compose.viewmodel.koinViewModel
import kotlin.io.encoding.Base64

@Composable
fun HomeScreen() {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current

    Scaffold(
        topBar = {
            AppTopBar(title = stringResource(R.string.tab_home), onSettingsClick = navigator::openSettings)
        },
    ) { padding ->
        HomeContent(
            state,
            viewModel::onEvent,
            padding)
    }
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    innerPadding: PaddingValues
) {
    Surface(
        modifier = Modifier.padding(innerPadding),
    ) {

    }
}
