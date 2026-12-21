# MVI contract

Read this when defining a screen interaction or reviewing how it reaches the UI. Each destination owns its concrete contract. Its ViewModel extends `androidx.lifecycle.ViewModel` directly.

## Event — Declaring What Happened

### What is an Event?

An event is an input to the state machine. It describes a user action, a lifecycle trigger, or a request to retry or refresh. The event carries the data the handler needs. The ViewModel owns the handling logic.

Declare events in a `sealed interface` and name each event after what happened. Use a singleton for a signal and a `data class` when the handler needs a value.

```kotlin
sealed interface SearchEvent {
    data class QueryChanged(val text: String) : SearchEvent
    object SearchClicked : SearchEvent
    object Refresh : SearchEvent
}
```

### Why Events Matter

Content passes named inputs such as `CalendarEvent.SelectDate(date)` to `onEvent(event)`. A single entry point makes it easier to trace UI-driven state changes and verify which state or effect follows a given event.

## UI Effects — One-Time Actions

Use a `sealed interface` for actions the Screen should perform once after a ViewModel decision. Examples include navigation, toasts, snackbars and a one-time command to open a dialog. Keep the dialog's visible content and any visibility the UI must reconstruct in view state. A navigation-only click can bind `navigator::openSettings` directly.

```kotlin
sealed interface SearchEffect {
    data class ShowError(val message: String) : SearchEffect
    object NavigateToDetails : SearchEffect
}
```

```kotlin
private val _effect = MutableSharedFlow<SearchEffect>()
val effect = _effect.asSharedFlow()
```

Emit each action once from the event handler or its private helper and collect it in one lifecycle-aware Screen collector. Key the collector by the ViewModel and lifecycle. Keep effects out of state. A default `MutableSharedFlow` has no replay, so an action emitted without an active collector is dropped. Keep outcomes the user must be able to recover in observable state backed by the feature's restoration or persistence mechanism. Preserve the delivery policy of existing effects when updating an interaction.

```kotlin
val lifecycle = LocalLifecycleOwner.current.lifecycle

LaunchedEffect(viewModel, lifecycle) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SearchEffect.ShowError -> showErrorToast(effect.message)
                SearchEffect.NavigateToDetails -> navigateToDetails()
            }
        }
    }
}
```

## ViewState — Single Source of Truth

ViewState is the complete snapshot the UI renders, including selection, results, visible errors and the visibility of state-driven details. Put these values in one immutable data class. The Screen collects the latest snapshot with `collectAsStateWithLifecycle()` and passes it to Content. Compose can recompose from the same snapshot without replaying effects or reconciling separate sources for loading, results and errors.

This generic example includes loading. For Period Tracker screens, follow the [project's working agreement](../../compose/SKILL.md#working-agreement) on renderable defaults.

```kotlin
data class SearchViewState(
    val query: String = "",
    val isLoading: Boolean = false,
    val results: List<Recipe> = emptyList(),
    val error: String? = null,
)
```

In Calendar, `CalendarUiState.selectedDate` drives the highlight and `selectedDay` supplies the data for the day details card. A tap on the selected date sets `isDayDetailsOpen`. The Screen renders the day details sheet from that state, and dismissal or a successful period change clears the flag.

## Handle state updates

Run suspend writes and effect emission in `viewModelScope`, preserve the feature's failure handling, and emit any success effect after the write succeeds. Let repository observations provide updated data. Keep flow transformations and `update` lambdas free of side effects because they can run again. See [State and flows](state-and-flows.md).

For the full interaction, read [CalendarViewModel](../../../../app/src/main/java/com/ca/periodtracker/ui/calendar/CalendarViewModel.kt) and [CalendarScreen](../../../../app/src/main/java/com/ca/periodtracker/ui/calendar/CalendarScreen.kt). Adapted from [Meet Miyani's MVI contract](https://github.com/Meet-Miyani/compose-skill/blob/main/skills/compose-architecture/references/mvi-contract.md).
