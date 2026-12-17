# Settings example — change the cycle duration

Read this when wiring a screen interaction. These excerpts use the existing Settings symbols to illustrate a direct `stateIn` pipeline. Preserve the other controls when editing the real screen. Imports are omitted.

Start in `app/src/main/java/com/ca/periodtracker/ui/settings/`. Its files use `com.ca.periodtracker.feature.settings.presentation`. Keep the spelling of `userPreferencies` from the repository API.

## Derive screen state and launch writes

`SettingsRepository.userPreferencies()` exposes a flow. Each update method is a suspend action. Use the existing `SettingsUiState` and sealed `SettingsEvent`. The example derives the observed field directly, with the existing defaults for initial state.

```kotlin
class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {
    val state: StateFlow<SettingsUiState> = repository.userPreferencies()
        .map { preferences -> SettingsUiState(userPreferencies = preferences) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onEvent(event: SettingsEvent) {
        viewModelScope.launch {
            when (event) {
                is SettingsEvent.UpdateCycleDuration ->
                    repository.updateCycleDuration(event.days)
                is SettingsEvent.UpdateMenstruationDuration ->
                    repository.updateMenstruationDuration(event.days)
                is SettingsEvent.UpdateLutealPhaseDuration ->
                    repository.updateLutealPhaseDuration(event.days)
            }
        }
    }
}
```

This example uses the existing Settings write behavior. Keep the target feature's failure handling. If additional inputs own other fields, combine those sources before `stateIn` so an emission cannot reset the other values. Keep observation inside the pipeline when the screen unsubscribes and returns.

## Wire Screen to Content

`di/AppModule.kt` already registers `viewModelOf(::SettingsViewModel)`. Use the existing registration once.

```kotlin
@Composable
fun SettingsScreen() {
    val viewModel: SettingsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Theme.colors.surface,
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
        ) {
            SettingsContent(
                state = state,
                onEvent = viewModel::onEvent,
            )
        }
    }
}
```

## Bind one control inside SettingsContent

Within `SettingsContent(state: SettingsUiState, onEvent: (SettingsEvent) -> Unit)`, the existing private `DurationCard` accepts resource IDs, an integer and a callback. This is the cycle-length call site.

```kotlin
DurationCard(
    title = R.string.setting_cycle_length,
    description = R.string.setting_cycle_length_description,
    icon = R.drawable.ic_cycle,
    value = state.userPreferencies.averageCycleDuration,
    onValueChange = { days -> onEvent(SettingsEvent.UpdateCycleDuration(days)) },
)
```

`DurationCard` resolves its resources and composes `ControlCard` with `NumberStepper`. Its increase and decrease handlers propose the new value. The event leads to a write, the preferences flow emits and Content renders the new value. A second remembered counter would let the displayed value drift from storage.

For a preview, wrap this call in `EveTheme`.

```kotlin
SettingsContent(
    state = SettingsUiState(),
    onEvent = {},
)
```

In a multiplatform project keep the same ownership flow and use that project's resource types and state collection APIs.
