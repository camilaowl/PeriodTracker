# MVI contract

Read this when defining a screen interaction or reviewing how it reaches the UI. Each destination owns its concrete contract. Its ViewModel extends `androidx.lifecycle.ViewModel` directly.

| Contract | Direction | Calendar example |
| --- | --- | --- |
| `<Name>Event` | Content passes user input to `viewModel.onEvent(event)`. | `SelectDate(date)` tells the ViewModel which date the user tapped. |
| `<Name>UiState` | The Screen observes the latest renderable values and passes them to Content. | `selectedDate` tells the calendar which day to highlight on every render. |
| `<Name>Effect` | The ViewModel asks the Screen to perform a transient UI action. | `ShowDayDetails(date)` asks the Screen to open the details sheet. |

Use a data class with immutable fields for state and a sealed interface for events. Name each event after the user's interaction. Use a `data object` for a signal and a `data class` when the handler needs a value. Introduce a sealed effect type only when a ViewModel decision leads to a UI action. For a click that always opens Settings, the Screen can bind `navigator::openSettings` directly.

## Handle the event in the ViewModel

These excerpts isolate date selection from Calendar's other fields, repository observations and events. A day cell accepts a focused callback. Content binds it with `onDayClick = { date -> onEvent(CalendarEvent.SelectDate(date)) }`. The ViewModel decides what the tap means using the current selection.

```kotlin
data class CalendarUiState(val selectedDate: LocalDate? = null)

sealed interface CalendarEvent {
    data class SelectDate(val date: LocalDate) : CalendarEvent
}

internal sealed interface CalendarEffect {
    data class ShowDayDetails(val date: LocalDate) : CalendarEffect
}

class CalendarViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = mutableState.asStateFlow()

    private val effectChannel = Channel<CalendarEffect>(Channel.CONFLATED)
    internal val effects: Flow<CalendarEffect> = effectChannel.receiveAsFlow()

    fun onEvent(event: CalendarEvent) {
        when (event) {
            is CalendarEvent.SelectDate -> {
                if (mutableState.value.selectedDate == event.date) {
                    effectChannel.trySend(CalendarEffect.ShowDayDetails(event.date))
                } else {
                    mutableState.update { it.copy(selectedDate = event.date) }
                }
            }
        }
    }
}
```

Keep writes and effect emission in the event handler or its private helpers. For a suspend write, launch it in `viewModelScope`, preserve the feature's failure handling, and emit any success effect after the write succeeds. Let the repository observation provide the updated data. A state transformation can run again on resubscription, and an `update` lambda can be retried. Keep both free of side effects. See [State and flows](state-and-flows.md).

## Handle the effect at the Screen boundary

The Screen owns the sheet and collects effects in one place. Key the collector by the ViewModel and lifecycle so recomposing Content keeps the same collector. In this excerpt, opening details sets a local sheet selection. Calendar renders the sheet while that date matches the visible selection and clears the local value on dismissal.

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
val lifecycle = LocalLifecycleOwner.current.lifecycle
var detailsDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

LaunchedEffect(viewModel, lifecycle) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CalendarEffect.ShowDayDetails -> detailsDate = effect.date
            }
        }
    }
}

CalendarContent(state = state, onEvent = viewModel::onEvent)
```

Preserve the feature's delivery policy. Calendar's conflated channel keeps only the latest pending effect while the collector is stopped. When each pending command matters within the ViewModel's lifetime, use a buffered channel and suspending `send` from a coroutine so a full buffer can apply backpressure. A channel cannot guarantee delivery through cancellation or process death. Keep outcomes the user must be able to recover in observable state backed by the feature's restoration or persistence mechanism.

For the full interaction, read [CalendarViewModel](../../../../app/src/main/java/com/ca/periodtracker/ui/calendar/CalendarViewModel.kt) and [CalendarScreen](../../../../app/src/main/java/com/ca/periodtracker/ui/calendar/CalendarScreen.kt). Adapted from [Meet Miyani's MVI contract](https://github.com/Meet-Miyani/compose-skill/blob/main/skills/compose-architecture/references/mvi-contract.md).
