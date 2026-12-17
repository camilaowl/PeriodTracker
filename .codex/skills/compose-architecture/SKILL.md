---
name: compose-architecture
description: >-
  Generate or review Compose presentation logic, state ownership, Kotlin Flow pipelines, screen events and effects, Koin wiring and typed navigation. Use for ViewModels and interactions that cross the UI boundary.
---

# Compose architecture

Apply the [working agreement](../compose/SKILL.md#working-agreement) and [verification](../compose/SKILL.md#verification). Start with the screen's current state, callers and repository contracts. Use the conventions below for new Period Tracker code. Preserve existing code outside the request.

## Assign one owner per value

| Value or action | Owner |
| --- | --- |
| Stored records, preferences and business calculations | Existing [domain and data code](../compose-data/SKILL.md). Observe the source of truth. |
| Renderable values, draft selection and validation that affect behavior | `<Name>UiState` data class with `val` fields. The ViewModel derives it from observations and any necessary input state. |
| Scroll position, focus, transient animation or picker mechanics | The composable that needs them. Keep screen data out of duplicate `remember` or `rememberSaveable` variables. |
| Input that must survive recreation | Follow the existing restoration contract. Use `SavedStateHandle` for small restorable inputs where required and derive state from them. |
| Screen interaction | A meaningful `<Name>Event` in a sealed interface. Use a `data object` for a signal or a `data class` for an argument. Handle it in `onEvent(event)`. |
| Navigation, permissions and transient UI commands | Execute at the screen or platform host. Use a typed effect only when a ViewModel decision has to reach the UI. |

Use domain values directly when they describe what the UI needs. Derive presentation values where formatting, multiple inputs or visibility rules require it. Keep resources, composables, navigation objects and Android contexts out of ViewModels. Preserve semantic dates and errors until display.

Read the [MVI contract](references/mvi-contract.md) when defining events, deciding whether an interaction needs an effect, or wiring the Screen collector.

## Generate the ViewModel

1. Extend `androidx.lifecycle.ViewModel()` directly. Use constructor injection and `viewModelScope`. Do not introduce a custom superclass, generic state container, dispatcher for events or coroutine wrapper.
2. For ongoing data, expose a read-only `val state: StateFlow<NameUiState>`. Map one repository flow, or `combine` independent sources, then call `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState)` on that pipeline. Match any explicitly required lifetime. Use a renderable initial value with normal domain defaults. In Period Tracker, never add loading flags, a loading state variant or a sentinel that hides the screen until a flow emits.
3. If user input also drives the state, keep only that input in a private `MutableStateFlow` or the existing saved state. Combine it with observed data. Use `update { it.copy(...) }` for immutable changes to compound input. Keep update lambdas pure. Never mutate a published list in place.
4. For a changing query or selection, use `flatMapLatest` when the old observation should stop. Combine concurrent sources instead of placing a second collection after an indefinite one. Let Flow manage observation and cancellation. Never store a loading `Job`, manually cancel and relaunch observers, or launch an independent collector from `onStart` or a composable.
5. For a discrete suspend action, use `viewModelScope.launch` from `onEvent` or its private handler. Let observable writes feed state back through the pipeline. Preserve the operation's existing repeat-click and error behavior. Rethrow `CancellationException` when catching broadly. Keep expected failure handling local to the operation.
6. Keep legitimate empty results, validation and operation failures distinct. Preserve existing error behavior. Never turn a failure into a successful empty result or invent a retry mechanism to start observation.

For several sources, initial values or resubscription, read [State and flows](references/state-and-flows.md). For a single observed preference and a write action, see the [Settings example](../compose-feature/references/screen-example.md).

## Connect the screen

- Register ViewModels through `viewModelOf(::NameViewModel)` in `di/AppModule.kt`. Reuse the existing Koin definitions. The application starts Koin in `PeriodTrackerApplication.kt`.
- Resolve `koinViewModel()` and collect `state` with `collectAsStateWithLifecycle()` in `<Name>Screen`. Pass `state` and `viewModel::onEvent` to `<Name>Content`. See [Compose UI](../compose-ui/SKILL.md) for child callbacks.
- For navigation-only gestures, read `LocalNavigator.current` at the screen boundary and pass a focused callback such as `navigator::openSettings`. If an operation determines the outcome, preserve the feature's existing delivery mechanism. Handle a transient effect once in a lifecycle-aware Screen collector. Keep durable results in state. Do not add a channel or effect type for a simple navigation click.
- Inspect `navigation/NavGraph.kt`, `NavHost.kt` and `AppNavigator.kt` together. Use the existing serializable destinations and typed Navigation Compose `composable<Destination>` registrations. Pass identifiers across destinations. Preserve back-stack, single-top, saved-state and restoration behavior. Only main tabs belong in `MainRoute` and `navigation/bottombar/BottomBarRoute.kt`. Settings illustrates a separate destination.
- For shared source sets, verify that lifecycle, navigation, DI and saved-state APIs exist on the declared targets. Follow the [platform guidance](../compose-platform/SKILL.md) for host-specific handling.
