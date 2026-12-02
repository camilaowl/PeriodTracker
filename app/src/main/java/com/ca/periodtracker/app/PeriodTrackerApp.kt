package com.ca.periodtracker.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ca.periodtracker.R
import com.ca.periodtracker.core.designsystem.theme.PeriodTrackerTheme
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.navigation.*
import com.ca.periodtracker.feature.home.presentation.*
import com.ca.periodtracker.feature.calendar.presentation.*
import com.ca.periodtracker.feature.stats.presentation.*
import com.ca.periodtracker.feature.settings.presentation.*
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun PeriodTrackerApp(container: AppContainer, onExit: () -> Unit) {
    val factory = remember(container) {
        viewModelFactory {
            initializer { AppNavigationViewModel(createSavedStateHandle()) }
            initializer { HomeViewModel(container.calendarRepository, container.settingsRepository, container.dateSource, createSavedStateHandle()) }
            initializer { CalendarViewModel(container.calendarRepository, container.settingsRepository, container.dateSource, createSavedStateHandle()) }
            initializer { StatsViewModel(container.calendarRepository, container.dateSource) }
            initializer { SettingsViewModel(container.settingsRepository, createSavedStateHandle()) }
        }
    }
    val navigator: AppNavigationViewModel = viewModel(factory = factory)
    RefreshLocalDate(container.dateSource)
    PeriodTrackerTheme {
        CompositionLocalProvider(LocalNavigator provides navigator) {
            AppScaffold(onExit) { tab ->
                when (tab) {
                    MainTab.Home -> HomeScreen(factory)
                    MainTab.Calendar -> CalendarScreen(factory)
                    MainTab.Stats -> StatsScreen(factory)
                    MainTab.Settings -> SettingsScreen(factory)
                }
            }
        }
    }
}

@Composable
fun AppScaffold(onExit: () -> Unit = {}, content: @Composable (MainTab) -> Unit) {
    val navigator = LocalNavigator.current
    val navigation by navigator.state.collectAsStateWithLifecycle()
    val savedTabs = rememberSaveableStateHolder()
    BackHandler { if (navigation.tab == MainTab.Home) onExit() else navigator.back() }
    Scaffold(bottomBar = {
        NavigationBar {
            MainTab.entries.forEach { tab ->
                val label = stringResource(when (tab) { MainTab.Home -> R.string.tab_home; MainTab.Calendar -> R.string.tab_calendar; MainTab.Stats -> R.string.tab_statistics; MainTab.Settings -> R.string.tab_settings })
                val icon = when (tab) { MainTab.Home -> R.drawable.ic_home; MainTab.Calendar -> R.drawable.ic_calendar; MainTab.Stats -> R.drawable.ic_stats; MainTab.Settings -> R.drawable.ic_settings }
                NavigationBarItem(selected = navigation.tab == tab, onClick = { navigator.navigate(tab) }, icon = { Icon(painterResource(icon), contentDescription = null) }, label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) })
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            savedTabs.SaveableStateProvider(navigation.tab.name) { content(navigation.tab) }
        }
    }
}

@Composable
private fun RefreshLocalDate(source: CurrentDateSource) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(context, source) {
        val receiver = object : BroadcastReceiver() { override fun onReceive(context: Context?, intent: Intent?) { source.refresh() } }
        val filter = IntentFilter().apply { addAction(Intent.ACTION_DATE_CHANGED); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED) }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(source, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                source.refresh()
                val now = ZonedDateTime.now()
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, midnight).toMillis().coerceIn(1_000, 60_000))
            }
        }
    }
}
