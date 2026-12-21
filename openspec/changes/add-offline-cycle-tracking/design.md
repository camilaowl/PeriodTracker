# Design

## Context

The app already implements an Android API 30+ single-module Compose/MVI tracking dashboard. It uses Room version 1, date-only domain records, epoch-day database columns, a transactional repository, a pure estimator, a shared design system, and local/Android tests. The existing estimator requires completed cycles, predicts from their rounded mean, uses a fixed luteal offset, and widens the fertile window from historical variation.

The revised proposal replaces those product choices with four destinations, three configured prediction parameters, ISO date-string persistence, and predictions available from one actual start. See the seven capability specs for observable behavior. The original 13 completed tasks document the earlier implementation; new tasks track this revision.

## Goals / Non-Goals

**Goals:**
- Retain the working persistence and MVI boundaries while expanding presentation proportionately.
- Use actual records and explicit configuration as the only persistent product data.
- Make arithmetic, validation, prediction priority, and empty/overdue states deterministic and testable.
- Preserve existing local records through the storage change.
- Keep every destination usable offline, including the first launch.

**Non-Goals:**
- New Gradle modules, a dependency-injection framework, prediction caches, or unnecessary cross-feature abstractions.
- Additional tracking categories, settings, accounts, remote services, medical recommendations, or contraception guidance.
- An introductory setup destination or completion flag. A new installation opens Home immediately.

## Decisions

### 1. Organize the single module into four features

Keep the existing app Gradle module and replace the cycletracking package with four feature directories: home, calendar, stats, and settings. Each owns its destination's presentation and any feature-specific data/domain behavior:

```text
com.ca.periodtracker/
├── app/                         # Activity, navigation shell, dependency wiring
├── core/
│   ├── database/                # Room construction, schemas, migrations
│   ├── data/
│   │   ├── dao/                 # Shared Room access
│   │   ├── entity/              # Entities and colocated mapping extensions
│   │   └── repository/          # Shared period/settings implementations
│   ├── domain/                  # Shared repository contracts, validation, calculations, date source
│   ├── model/                   # Android-independent records/settings
│   ├── navigation/              # Destinations, Navigator contract, LocalNavigator
│   └── designsystem/
│       ├── theme/               # Theme tokens, CompositionLocal provider/accessors
│       └── components/          # Shared stateless Compose components
└── feature/
    ├── home/
    │   ├── data/                # Home-specific data adaptation, when needed
    │   ├── domain/              # Home-specific behavior, when needed
    │   └── presentation/        # HomeScreen/Content, UiState, events, ViewModel, effects
    ├── calendar/
    │   ├── data/                # Calendar-specific data adaptation, when needed
    │   ├── domain/              # Calendar-specific behavior, when needed
    │   └── presentation/        # CalendarScreen/Content, selection, editor state, MVI
    │       └── components/
    │           └── periodeditor/ # Calendar-owned full period editor
    ├── stats/
    │   ├── data/                # Statistics-specific data adaptation, when needed
    │   ├── domain/              # Statistics-specific behavior, when needed
    │   └── presentation/        # StatsScreen/Content, chart/history, MVI
    └── settings/
        ├── data/                # Settings-specific data adaptation, when needed
        ├── domain/              # Settings-specific behavior, when needed
        └── presentation/        # SettingsScreen/Content, numeric editors, MVI
```

The data/domain/presentation split is the convention inside each feature; create feature-specific data/domain files only for actual behavior. Shared repository contracts, validators, cycle/statistics calculators, and the date source belong in core/domain. Their Room-backed implementations belong in core/data/repository. Keep one implementation of each shared rule instead of copying it into four feature packages.

Feature presentation depends on its own domain and shared core contracts/models; data implements domain contracts, and domain depends only on pure models and date arithmetic. core/database registers entities from core/data; core/data maps to core/model and implements core/domain contracts. Shared core packages never depend on a feature, and features never import one another. app owns concrete wiring and assembles the four destinations.

The full period editor belongs exclusively to feature/calendar/presentation/components/periodeditor. Calendar owns its start/end editing state, validation messages, save/delete events, and repository calls through shared domain/data contracts. Home has only a small date-selection sheet for Period Started / Period Ended; it does not expose a general edit or delete flow. Statistics displays history and requests navigation to Calendar to edit the selected cycle's associated period; it owns no period editor or editing state. Only genuinely shared UI primitives belong in core/designsystem/components, with focused values/callbacks and no feature, repository, or navigation dependencies.

Shared UI belongs under core/designsystem/components. A shared workflow that later needs its own ViewModel and independent state belongs in a separate feature. Do not introduce an additional shared presentation package under core.

Keep the existing PeriodRecord name where useful; it represents the proposal's MenstrualPeriod with id, startDate, and nullable endDate. UserSettings contains only periodDurationDays, cycleLengthDays, and lutealPhaseDurationDays.

**Alternative:** A single cycletracking feature no longer matches the requested ownership. Four Gradle modules or duplicate feature repositories would add overhead; four feature packages sharing core behavior provide the requested structure within the existing module.

### 2. Give each feature its own MVI contract

HomeViewModel, CalendarViewModel, StatsViewModel, and SettingsViewModel own their respective immutable UiState, user events, and justified one-time effects. Home owns the daily overview and start/end date selection; Calendar owns the selected date/month, day details, and full period editor; Stats owns read-only chart/history presentation and navigation requests; Settings owns numeric editing and validation. Each state includes only the actual records, configuration, derivations, and input/loading/error state needed by that feature.

Retain sealed user events through onEvent, StateFlow for renderable state, and a separate non-replaying effect flow where needed. Keep one-time navigation/snackbar effects outside state. Each navigation-facing Screen obtains its feature ViewModel, collects state lifecycle-aware, reads LocalNavigator.current, handles effects once, and delegates rendering to Content(state, onEvent). Content may read ambient theme values but never obtains a navigator, ViewModel, or repository. ViewModels remain independent of Compose, theme tokens, and navigation controllers.

The app container creates shared repository/date-source instances and calculator dependencies for the four feature ViewModels. Each observes committed records, settings, and current local date from those shared sources and delegates arithmetic to the same core/domain calculators. A mutation in any feature refreshes all affected observed states without direct feature-to-feature calls. Features resume with current data instead of treating an old snapshot as authoritative. Invalid writes keep editor input and the last committed values; storage errors remain visible and retryable.

Restore feature-owned selection/editor state through the feature's SavedStateHandle. The app navigation owner restores selected destination and tab state separately; a feature ViewModel does not own the global bottom-bar selection.

**Alternative:** One global CycleTrackingViewModel would couple unrelated screen state and preserve the superseded feature boundary. Independent feature ViewModels backed by shared repositories preserve both ownership and cross-screen consistency.

### 2a. Provide theme and navigation through CompositionLocals

The app root wraps the entire navigation shell in PeriodTrackerTheme and CompositionLocalProvider. core/designsystem/theme defines immutable theme tokens, LocalPeriodTrackerTheme, and composable PeriodTrackerTheme accessors for colors, typography, and shapes. The theme provider supplies the tokens through LocalPeriodTrackerTheme and configures MaterialTheme from the same values, so Material controls and application components use one consistent palette and scale. Feature UI and shared components read theme values from those accessors/CompositionLocals rather than receiving theme objects through parameter chains or relying on mutable global styling.

core/navigation defines the typed Home, Calendar, Stats, and Settings destinations, the Navigator interface, and LocalNavigator. Calendar accepts an optional period identifier for an edit request; it still represents the same Calendar tab. app owns the concrete navigation implementation and provides it once above the Scaffold and destination host. Navigation-facing Screens and the app bottom bar obtain it with LocalNavigator.current; feature ViewModels emit navigation effects when necessary and Screens execute them. Keep core/designsystem components navigation-independent and use callbacks for their interactions. Theme/navigation providers do not expose repositories through the ambient tree.

Production fails clearly if a required provider is absent. Previews and Compose tests wrap Content in the theme provider and provide a fake LocalNavigator only when testing a Screen or the navigation shell. Verify that overriding the theme provider changes rendered tokens and overriding LocalNavigator captures navigation without constructing the production controller.

**Alternative:** Passing a theme/navigator through every composable obscures focused UI APIs, while a global singleton cannot be scoped or replaced per composition. CompositionLocals provide scoped access and test overrides.

### 2b. Own the four-tab bottom bar in the app shell

The app shell uses one Scaffold with a Material 3 NavigationBar in its bottomBar slot and a destination host in the content slot. Apply Scaffold content padding and system insets so screens do not render underneath the bar. Render exactly four NavigationBarItems in this order:

| Tab label | Destination | Feature owner |
| --- | --- | --- |
| Home | Home | feature/home |
| Calendar | Calendar | feature/calendar |
| Statistics | Stats | feature/stats |
| Settings | Settings | feature/settings |

Each item has a recognizable icon, visible text label, accessible selected state, and an adequate touch target. Statistics is the user-facing label; stats is the package/destination name. The root defaults to Home and keeps the bar visible on all four main screens, with sheets overlaying the active screen as needed.

Read the selected item from the navigation owner's observable current destination, using the same LocalNavigator-provided navigation owner that handles tab clicks. Do not maintain a second remembered selection index. Selecting an inactive tab changes the destination, preserves/restores each tab's selection/scroll/editor state as appropriate, and reuses that tab's retained feature ViewModel. Selecting the current tab does not push a duplicate destination or reset its state. Restore the active tab after recreation and avoid accumulating repeated tab entries in the back stack. Normal Back first dismisses an open sheet; from another main tab it returns to Home, and from Home it exits the root activity.

**Alternative:** A bottom bar inside each feature would duplicate navigation state and layout. Root ownership gives every tab the same navigation behavior, theme providers, and inset handling.

### 3. Persist ISO calendar dates and a three-value settings row

Room version 2 stores actual dates as text in YYYY-MM-DD format with no timestamp or timezone. Domain code uses LocalDate and explicit mapping extensions colocated with entities. Preserve primary identifiers and add a unique start-date constraint; overlap and ongoing-order rules remain transactional domain validation.

Store UserSettings as a singleton row in the same local database, initialized once with 5/28/14. The row key is an implementation identifier, not a fourth configurable parameter. Validate the resulting complete settings tuple before each update. No first-launch metadata is needed.

Only actual periods and the three configured values persist. Completed cycles, chart samples, statistics, cycle status, and predictions are immutable derived values, never tables or caches.

**Alternative:** Epoch-day storage was date-safe but differs from the requested persistent representation. Separate preferences would add another persistence mechanism without a clear benefit for three values.

### 4. Preserve existing records with an explicit migration

Add a version-1-to-version-2 migration that reads each epoch-day value, converts it with LocalDate.ofEpochDay(...).toString(), and writes the new date columns while preserving ids and null ends. Rebuild indexes/constraints and initialize the default settings row inside the migration transaction. Compare migrated rows to the original records, not to predictions.

Do not use destructive migration fallback. Migration failure must leave the original database recoverable rather than silently clearing health records. Existing valid history satisfies unique-start and single-ongoing invariants; unexpected corrupt or conflicting rows must fail visibly without inventing, deleting, or merging records.

Verify migrations with an actual version-1 database containing completed, ongoing, leap-day, and boundary records, then reopen version 2. Test fresh version-2 initialization separately.

**Alternative:** Clearing a development database is simpler but would violate the approved record-preservation requirement.

### 5. Centralize whole-history and settings validation

Before every period mutation, read current history, apply the candidate change in memory, validate the resulting complete history, and commit within the repository transaction. Exclude the edited record from self-conflict checks. Enforce:
- No future actual start/end; end is inclusive and never before start.
- Unique starts and no shared actual bleeding day.
- At most one missing end, belonging to the latest start.
- An ongoing interval conflicts with any later actual period, even if the later candidate has an end.

Permit earlier non-overlapping completed insertions while the latest period remains ongoing. Starting a later period requires an explicit earlier end before the new start; never infer that end. If resolving the end and starting the new period uses separate confirmations, each committed intermediate state must remain valid.

Settings accept representable positive whole integers only. Period duration and luteal duration must each be strictly less than cycle length, which also guarantees a one-based ovulation cycle day. Reject invalid changes without adjusting another value automatically. Check numeric conversion and date arithmetic without integer wraparound.

**Alternative:** UI-only validation misses edits, races, and repository callers. Database constraints alone cannot express the complete historical rules or useful field errors.

### 6. Use the exact configured calendar formulas

Sort actual starts ascending. For consecutive starts S and N:
- Completed cycle spans S through N - 1 day; length = daysBetween(S, N).
- Cycle day at D = daysBetween(latest actual start on/before D, D) + 1; unavailable before history.
- Completed bleeding duration = daysBetween(start, end) + 1.
- Ongoing bleeding duration = daysBetween(start, today) + 1 without assigning an end.

For latest actual start L and configured period P, cycle C, luteal T:
- Next start = L + C days.
- Next predicted end = next start + P - 1 days.
- Days until next = daysBetween(today, next start).
- Ovulation cycle day = C - T.
- Ovulation date = L + (C - T - 1) days.
- Fertile window = ovulation - 5 days through ovulation + 1 day, inclusive.

For L = January 1, 2026 and defaults 5/28/14, next period is January 29–February 2, ovulation is January 14, and the window is January 9–15. This intentionally replaces the old next-start-minus-14 calculation, which would yield January 15.

One actual start is sufficient. No starts means no predictions. Never substitute historical averages for configuration or expand the window from historical min/max. Do not clamp a short configuration's fertile window to L; preserve the formula and use actual-record visual priority.

If next start is today, show due today. If it passed, show the absolute overdue count and mark estimates uncertain. Continue current cycle counting from L; never auto-start, wrap, or extrapolate repeated future cycles. A newly confirmed actual start re-anchors estimates.

**Alternative:** The delivered rolling-history predictor conflicts with the revised explicit configuration and first-record behavior. Do not retain it as a fallback mode.

### 7. Derive statistics independently

Form completed cycles only from actual adjacent starts. Use the latest six completed intervals for cycle mean and chart; count all completed cycles for the summary. Independently take the latest six periods with recorded ends for period-duration mean, including the latest period when bleeding ended but its cycle is ongoing. Exclude null ends.

Use integer-safe sums and half-up rounding to whole days for displayed means, matching the existing convention. Draw the chart reference at the unrounded arithmetic mean, label it with the displayed rounding convention, and use actual lengths for bars. Display only available bars in chronological order, with date and length labels plus accessible equivalents. History is newest first; current cycle is separately marked ongoing and shows cycle day, not a completed length.

No minimum/maximum display, artificial records, default-filled averages, or outlier removal. A long observed gap remains one actual interval.

**Alternative:** Sharing prediction settings with summary cards would misrepresent configured values as observed history. Completed bleeding and completed cycles also need independent samples.

### 8. Keep period editing in Calendar with explicit navigation and date precedence

Home has one large Period Started/Period Ended action that opens its date-selection sheet defaulting to today. It can record a start or the inclusive end of the active period, but does not offer full historical editing or deletion. Calendar actions prefill the selected past date, and Calendar's own full editor permits changing both dates and explicitly confirming deletion. All actual-record pickers disable dates after today, and the repository validates again on save.

Tapping a Statistics history item emits a request to open Calendar with the associated actual period id. A cycle is derived, so use the stable period id rather than a chart/list index or a separately persisted cycle identifier. StatsScreen executes the request through LocalNavigator; the app selects the existing Calendar tab and forwards the request to CalendarScreen without importing Calendar presentation into Stats.

Calendar resolves the period from current repository data, displays its start month, selects its start date, and automatically opens its populated full editor with no second tap. This also works for the current ongoing cycle. Apply each navigation request once: recomposition, ordinary tab changes, save, or dismiss must not replay a consumed request and reopen the sheet. A new explicit history tap may issue a new request for the same period. Restore an editor that was still open across recreation without replaying an already dismissed edit request. If the target no longer exists, show a clear unavailable-record message, keep Calendar usable, and do not open an empty editor or create a replacement record. A normal Calendar tab selection supplies no edit request.

Saving in Calendar refreshes observed data in all features. Statistics recalculates its chart/history from the saved record; it never hosts a second editor. Canceling an edit makes no record changes. Cycle lengths and boundaries remain derived from actual period starts, not directly editable fields.

The calendar owns displayed month and selected date, initially today's month/date. Today resets both. Tapping a date opens details; retain a compact day summary and legend below the grid instead of repeating Home.

Render recorded completed intervals inclusively and ongoing intervals through today only. Overlay the latest actual cycle's estimated fertile/ovulation dates and next predicted period. The predicted start does not become a cycle boundary. For status, prioritize actual menstruation, estimated ovulation, estimated fertile window, then outside-window status; today and selection are independent indicators.

Home progress uses current cycle day / configured cycle length clamped to the visual range. Text retains the true cycle day and overdue count after the ring reaches its bound. Use pink/turquoise tokens with sufficient contrast, rounded cards, scalable text, generous targets, semantic descriptions, and non-color shapes/symbols. Keep feature-only elements inside presentation.

Every predicted value is labeled. Place a concise calendar-estimate limitation near fertility/ovulation information: not medically confirmed and not reliable contraception. Do not introduce medical recommendations, safe-day labels, or configuration switches for safety copy.

**Alternative:** A dense dashboard below Calendar would duplicate Home. Color-only states and an automatically wrapping ring would obscure record provenance and overdue behavior.

### 9. Refresh using the current local calendar date

Inject a date source into validators and calculators. Re-read local today on foreground/resume, date/timezone change, and local midnight while visible. Use lifecycle-bound refresh rather than reminders, alarm scheduling, or background services. Store actual dates unchanged when the timezone changes.

Material date-picker timestamps are transport values: decode date selections using the picker's UTC calendar convention rather than a local instant conversion that could shift the selected day.

**Alternative:** Fixed-duration 24-hour arithmetic fails around daylight saving; calculating once at app launch leaves today's values stale.

### 10. Retain the offline/privacy boundary

Keep app-private Room storage, no internet/network-state permissions, and no accounts, network clients, remote crash reporters, analytics, ads, or tracking SDKs. Retain disabled backup and extraction exclusions for database, preferences, and all app-private data, including the new settings row. Runtime operation requires no downloads.

**Alternative:** Cloud backup or export would provide recovery but is explicitly excluded. Avoid adding recovery controls or additional settings.

## Risks / Trade-offs

- **[Calendar estimates mistaken for certainty]** → Visible estimate/provenance labels, the contraception limitation, actual-record precedence, and uncertainty after a missed estimate.
- **[Configuration differs from observed history]** → Keep Settings and Statistics explicitly independent; never silently tune values.
- **[ISO storage migration loses dates]** → Transactional conversion, preserved identifiers/null ends, migration/reopen tests, and no destructive fallback.
- **[Long missing-history gap distorts averages]** → Show actual contributing dates and samples and permit correction; never fabricate or filter records.
- **[Many calendar states conflict visually]** → Defined precedence with additive today/selection markers and non-color accessibility checks.
- **[No backup means uninstall loses the only app-managed copy]** → Keep local-only behavior clear without adding an out-of-scope backup feature.

## Migration Plan

1. Deliver version-2 schemas, preserved-record migration, local default settings, and storage/validation tests before changing presentation.
2. Replace the predictor and extend independent statistics with exact formula and date-boundary tests.
3. Move shared contracts, repository implementations, and calculators into the specified core packages. Replace feature/cycletracking with feature/home, feature/calendar, feature/stats, and feature/settings, giving each its own MVI contract/ViewModel and Screen/Content boundary. Keep the full period editor in feature/calendar/presentation/components/periodeditor and Home's start/end date selector in Home.
4. Add root theme/navigation CompositionLocal providers and the four-tab Scaffold/NavigationBar, wire Statistics history taps to preopened Calendar edits by period id, then verify request consumption, provider overrides, state restoration, and cross-feature refresh.
5. Recheck merged release permissions/extraction rules and exercise all four tabs offline after restart and database upgrade.
6. Before release, a code rollback must preserve any database already upgraded. After a version-2 database exists, do not launch version-1 code against it or enable destructive downgrade; use a forward corrective migration if needed.
