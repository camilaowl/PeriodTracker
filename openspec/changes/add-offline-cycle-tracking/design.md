# Design

## Context

The repository is a single Android application module targeting API 30+ with a placeholder Jetpack Compose screen, Material 3, and no persistence, navigation, or domain layer. Android backup is currently enabled by the manifest and its extraction-rule files are still templates. See `proposal.md` for motivation and the three delta specs for required behavior.

Period dates alone cannot identify an exact ovulation day. The American Society for Reproductive Medicine describes the calendar convention as ovulation 14 days before the next period but reports a maximum exact-day accuracy of 21% for evaluated calendar apps. It defines the fertile window as the six days ending on ovulation and emphasizes cycle-to-cycle variability. The design therefore produces transparent estimates and an expanded possible window, never confirmed ovulation or safe days.

## Goals / Non-Goals

**Goals:**
- Keep date validation, cycle arithmetic, and safety labels deterministic and independently testable.
- Make local period records the single source of truth and recompute derived insights whenever history changes.
- Work from the first launch without connectivity, accounts, background services, or remote configuration.
- Prevent Android backup and transfer mechanisms from copying the health records.
- Keep the initial architecture proportionate to a small single-module application while organizing code by feature, with explicit layer boundaries inside every feature.

**Non-Goals:**
- Detecting or confirming ovulation through hormones, basal body temperature, cervical mucus, wearables, or clinical data.
- Providing contraception, pregnancy prevention, diagnosis, treatment, or individualized medical advice.
- Accounts, synchronization, sharing, export, reminders, multiple profiles, symptom tracking, or custom encryption beyond Android app-private storage and device encryption.

## Decisions

### Use a single-module feature-first architecture

Keep the existing `app` Gradle module, but organize its Kotlin packages by feature first and by layer second. The initial product is one cohesive `cycletracking` feature because period history and cycle estimates operate on the same records and user flow:

```text
com.ca.periodtracker/
├── app/                         # Activity, app composition, dependency wiring
├── core/
│   ├── database/                # Room database setup and migrations
│   ├── data/
│   │   ├── dao/                 # Shared Room DAOs
│   │   └── entity/              # Shared entities and their mapping extensions
│   ├── model/                   # Shared Android-independent domain models
│   └── designsystem/
│       ├── theme/               # Material theme, colors, typography, shapes
│       └── components/          # Reusable Compose components
└── feature/
    └── cycletracking/
        ├── data/                # Feature repository implementations using core storage
        ├── domain/              # Contracts, validation, estimates, feature-only models
        └── presentation/        # MVI contract, ViewModel, Screen/Content composables
```

Every future feature follows the same `data`, `domain`, and `presentation` split instead of adding new application-wide layer packages. Persistence primitives and domain models intentionally shared by multiple features live under `core`; feature-specific behavior and types remain inside their feature.

`core/designsystem` owns only the application theme and genuinely reusable Compose components. Android resources remain in the app's normal resource directories and are not owned by the design-system package. Feature-specific screens and components remain in that feature's `presentation` layer.

`core/database` owns the Room database class, construction, and migrations. `core/data` owns shared DAOs and entities. Each entity source file also owns that entity's mapping extension functions, such as `PeriodEntity.toDomain()` and any reverse mapping needed for writes, rather than using a separate mapper package. `core/model` contains shared pure-Kotlin domain models such as `PeriodRecord`.

Dependencies point inward: feature `presentation` depends on feature `domain`, feature `data` implements contracts defined by feature `domain`, and feature `domain` does not depend on Android, Room, Compose, or persistence. Feature `data` may depend on `core/database`, `core/data`, and `core/model`; feature `domain` may depend on `core/model`. `core/database` may depend on `core/data` to register shared entities and expose DAOs, while `core/data` may depend on Room and `core/model` but never on a feature. `core/model` depends on no Android or project layer. Feature presentation may depend on `core/designsystem`; data and domain may not. The `app` package owns composition and concrete dependency wiring.

The app navigation graph invokes the feature's navigation-facing Screen composable. The Screen obtains its ViewModel and navigator, while the ViewModel combines observable history with the pure estimator. This avoids a dependency-injection framework for the small initial scope while keeping construction replaceable in tests.

Alternatives considered:
- Top-level `data`, `domain`, and `presentation` packages are familiar but scatter one feature across the project and become harder to navigate as features grow.
- Splitting period history and cycle estimates into separate features now would introduce an unnecessary cross-feature data dependency because both operate on the same period records.
- Multiple Gradle modules would enforce stronger isolation but add disproportionate build and configuration overhead for the current one-feature application; the package boundaries can become modules later.
- Putting database calls and arithmetic directly in composables would be quicker initially but would couple lifecycle, persistence, and calculation behavior and make tests brittle.

### Use MVI in the presentation layer

The cycle-tracking presentation layer uses a unidirectional MVI contract:
- `CycleTrackingUiState` is an immutable data class containing every persistent, renderable value needed to reconstruct the screen, including history, insights, editor state, loading flags, and validation messages.
- `CycleTrackingEvent` is a sealed interface of user intents such as starting, finishing, editing, saving, or deleting a period. The UI sends every interaction through `viewModel.onEvent(event)`.
- `CycleTrackingEffect` is a sealed interface for one-time actions such as showing a toast or snackbar and navigating. Effects never live in `UiState`, so recomposition or state re-collection cannot replay them.

The ViewModel exposes `StateFlow<CycleTrackingUiState>` and a separate non-replaying `Flow<CycleTrackingEffect>`, backed by a buffered channel. Event handling updates state or emits an effect; composables never call repositories or use cases directly. Any transient editor input that must survive recreation is restored through `SavedStateHandle` and folded back into `UiState`.

Split the feature entry point from its stateless rendering function:

```kotlin
@Composable
fun CycleTrackingScreen(
    viewModel: CycleTrackingViewModel = viewModel(),
)

@Composable
fun CycleTrackingContent(
    state: CycleTrackingUiState,
    onEvent: (CycleTrackingEvent) -> Unit,
)
```

`CycleTrackingScreen` is the function registered with navigation. It owns the ViewModel, collects `UiState` lifecycle-aware, collects effects once, obtains the navigator from the navigation CompositionLocal, and interprets navigation and toast/snackbar effects before delegating rendering to `CycleTrackingContent`.

`CycleTrackingContent` receives only state and the ViewModel's event callback. It does not obtain a ViewModel, navigator, or side-effect dependency, which keeps it previewable and independently testable. Child editor and history composables follow the same state-down/event-up rule.

Alternatives considered:
- Passing separate callbacks for every interaction would expand the Screen/Content API and weaken the single intent stream.
- Putting one-time actions in `UiState` would require consumed flags and could replay toasts or navigation after recreation.
- Passing a navigation callback into `CycleTrackingScreen` is unnecessary because the Screen is inside the navigation boundary and can obtain the navigator from its CompositionLocal; the stateless Content remains navigation-agnostic.

### Persist date-only records with Room

Configure Room in `core/database`. Store a `PeriodEntity` in `core/data/entity` with a generated identifier, `startEpochDay`, and nullable `endEpochDay`, and expose it through `PeriodDao` in `core/data/dao`. Keep the shared `PeriodRecord` domain model in `core/model`. `PeriodEntity.kt` co-locates extension functions that map between persistence values and the domain model, including conversion to `java.time.LocalDate`. The repository implementation in `feature/cycletracking/data` consumes the shared DAO, and repository mutations run through the feature's domain validator before writing.

Epoch-day storage preserves calendar meaning across time zones and daylight-saving changes. Derived cycle lengths and predictions are not persisted; they are recalculated from current records so edits and deletions cannot leave stale insight rows.

Alternatives considered:
- Keeping entities and DAOs inside `feature/cycletracking/data` would preserve stricter feature ownership but would duplicate or expose feature internals once other features need the same period records.
- Preferences or a serialized file offer less schema overhead but make overlap queries, atomic updates, and future migrations less robust.
- Persisting prediction results would improve neither performance nor reliability at this scale and would introduce cache invalidation risk.

### Centralize validation before every mutation

A pure validator receives the candidate entry, today's local date, the existing history, and the edited record identifier when applicable. It enforces start/end ordering, no future dates, no interval overlap, and at most one ongoing period. The repository validates and writes in a transaction so the UI cannot bypass the rules.

The UI keeps the editor open and maps validation failures to field-level or form-level messages. Delete requires explicit confirmation; successful mutations flow back through the observed history and refresh all insights.

### Use a transparent rolling calendar model

The estimator sorts period starts chronologically and derives each cycle as the number of days between adjacent starts. It uses the six most recent lengths, calculates their arithmetic mean, and rounds to the nearest whole day using integer half-up rounding because all lengths are positive.

From the same sample:
- `estimatedNextPeriod = latestStart + roundedMeanCycleLength`
- `estimatedOvulation = estimatedNextPeriod - 14 days`
- `earliestOvulation = latestStart + shortestRecentCycle - 14 days`
- `latestOvulation = latestStart + longestRecentCycle - 14 days`
- `possibleFertileWindow = earliestOvulation - 5 days` through `latestOvulation + 1 day`

One derived cycle is enough to show a provisional estimate, but estimates based on fewer than three cycles carry a limited-history message. A recent max/min spread above seven days adds a variable-cycle warning. If the estimated next start passes, the UI marks it late rather than advancing by an invented, unrecorded cycle.

This deliberately favors understandable behavior and a visible uncertainty range over a falsely precise algorithm. The exact ovulation date remains a conventional center estimate. The UI always displays the calendar-only limitation and never categorizes any day as safe or infertile.

Alternatives considered:
- A fixed day-14 model ignores the user's cycle length.
- A machine-learning or opaque probabilistic model would not be supportable from the small, device-local dataset and would make explanations and tests harder.
- The Standard Days Method's fixed days 8–19 is intended for cycles usually between 26 and 32 days and still has meaningful pregnancy risk; it is not presented as contraception in this general tracker.

### Present one dashboard with an integrated history flow

Replace the greeting with a scaffold containing:
- A primary action that starts an ongoing period today or opens a date editor.
- Insight cards for average cycle, estimated next start, estimated ovulation, and possible fertile window.
- Empty, limited-history, variable-cycle, and late states using plain language.
- A newest-first history list whose rows open the editor and expose a confirmed delete action.

Use the theme and reusable Compose components from `core/designsystem` together with Material 3 date pickers, semantic labels, scalable typography, and standard app resources. `CycleTrackingScreen` supplies lifecycle, ViewModel, effect, and CompositionLocal navigation integration, while `CycleTrackingContent` renders the dashboard from state and emits events. A compact single-activity flow avoids adding additional destinations until the product needs them.

### Enforce offline-only behavior at application boundaries

Do not declare `INTERNET`, network-state, advertising, analytics, or account permissions. Use only local AndroidX dependencies. Set `android:allowBackup="false"`, disable data extraction for cloud backup and device transfer, and add verification that the merged release manifest contains no network permission and does not allow backup.

Room stores data in the app-private sandbox. Clearing app data or uninstalling removes the only app-managed copy. No export, synchronization worker, telemetry SDK, or remote crash reporter is introduced.

### Test the behavior at three levels

- Local unit tests cover validation, chronological derivation, six-cycle selection, rounding, date boundaries, variability, late status, and safety-message state.
- Instrumented Room tests cover persistence, ordering, update/delete behavior, and process-independent reopening of the database.
- ViewModel tests cover event-to-state transitions, event-to-effect emission, effect non-replay, and repository-driven state refresh.
- Compose Content tests inject `UiState` and assert rendering plus emitted events without a ViewModel or navigator. Screen-level tests provide a fake navigation CompositionLocal and verify lifecycle-aware state/effect collection, navigation, and toast/snackbar effects. A manifest/configuration test checks the no-network and no-backup boundary.

## Risks / Trade-offs

- **[Calendar estimates may be mistaken for biological certainty]** → Use “estimated” and “possible” in every relevant label, show the warning alongside results, widen the window using observed variability, and never show safe days.
- **[Missing period entries can create an abnormally long derived cycle]** → Show the contributing sample size and recent history, allow correction, and recalculate immediately rather than silently filtering user data.
- **[A six-cycle mean can lag after a lasting cycle change]** → Limit the sample to the most recent six and show the observed range; later work can change the model only with an explicit spec update.
- **[Disabling backup means uninstalling permanently loses data]** → State the local-only behavior clearly; export and encrypted user-controlled backup remain future features.
- **[App-private storage is not an app-specific encryption layer]** → Rely on Android sandboxing and device encryption for this version, avoid all exfiltration paths, and keep custom encryption or an app lock as separately reviewed future scope.

## Migration Plan

1. Add Room, ViewModel/Compose lifecycle, and test dependencies without adding network-capable SDKs.
2. Create the `feature/cycletracking/{data,domain,presentation}` vertical slice plus the minimal `app`, `core/database`, `core/data/{dao,entity}`, `core/model`, and `core/designsystem/{theme,components}` packages, then introduce the version-1 period database and domain validation/calculation layer; there is no production schema or user data to migrate from the placeholder app.
3. Replace the sample UI with the dashboard, editor, and history flow.
4. Disable backup/transfer, confirm the merged manifest has no network permissions, and run local plus instrumented tests.
5. Rollback can remove the new code and version-1 database before release; after release, any schema rollback must preserve or explicitly discard local records through a reviewed migration.
