# Derive screen state from flows

Use this guide when connecting repository reads, input and actions to a lifecycle ViewModel. Check the actual domain types and feature contracts before adapting the excerpts.

## Choose the input

| What changes | How it reaches the screen |
| --- | --- |
| One observed value | Map it to the screen state, then share the pipeline with `stateIn`. See the [Settings write and observation](../../compose-feature/references/screen-example.md). |
| Several independent values | Use `combine` to build a snapshot from the latest inputs. If values must change atomically, use a single consistent source supplied by the domain or repository. |
| A selection changes which data is observed | Use the selection as the input to `flatMapLatest` when the preceding subscription should end. |
| A user submits a change | Handle the event once in `viewModelScope.launch`. Let the observed source publish the result. Preserve the feature's handling of rejected writes. |

## Combine the Home inputs

This example illustrates a state property inside a ViewModel with the dependencies already used by Home. It shows the observation pattern for generated code. Keep the actual feature's other state, actions and error handling intact.

```kotlin
val state: StateFlow<HomeUiState> = combine(
    dateSource.today,
    calendarRepository.currentCycle(),
    getTwoWeeksDayInfo(dateSource.today),
    calendarRepository.prediction(),
) { today, cycle, days, prediction ->
    HomeUiState(
        today = today,
        currentCycle = cycle,
        calendarDays = days,
        prediction = prediction,
    )
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HomeUiState(today = dateSource.today.value),
)
```

The first snapshot already has the date. A missing prediction and an empty calendar list are valid inputs to the UI. Keep the existing fallback from `state.cycleDay` to `cycle.dayNumber` in the rendering code. Do not turn missing values into a loading phase, a fabricated prediction or a zero day count.

`combine` waits for each source to emit once. Check what each repository emits when there are no records. If a source stays silent, investigate its contract. Do not disguise missing emissions with arbitrary data.

## Check the lifetime

- Keep the observed flows upstream of `stateIn`. With `WhileSubscribed`, the upstream may restart after the screen returns. A separate `viewModelScope.launch` inside `onStart` can leave earlier collectors running.
- Consecutive `collect` calls in one coroutine can leave the second source unreachable when the first never completes. Compose the inputs before sharing them.
- Keep saves, navigation and other one-time actions outside transformations. A resubscription or a date change must never repeat a write.
- Preserve cancellation and expected failure handling. Where the contract handles an upstream exception, handle it before sharing. A fallback emission in `catch` ends that collection unless recovery is defined. Keep actual failure behavior separate from valid empty data.
