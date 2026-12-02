# Tasks

Sections 1–5 preserve the 13 completed tasks for the original delivered dashboard. Their checked boxes are historical evidence for that earlier scope, not verification of the revised specs. In particular, the epoch-day schema, average-based predictor, expanded variability window, and single-dashboard presentation are superseded by sections 6–14. The revised implementation is incomplete until the new unchecked tasks pass their stated verification.

## 1. Domain and Local Data Foundation

- [x] 1.1 Add Room, KSP, lifecycle ViewModel/Compose, coroutine-test, Room-test, and required AndroidX test dependencies without adding network-capable SDKs; verify `./gradlew :app:assembleDebug` resolves and compiles the dependency setup.
- [x] 1.2 Add the date-only `PeriodRecord` domain model and centralized validator for ordering, future dates, overlaps, edits, and a single ongoing period; verify focused local unit tests cover every valid and invalid scenario in `period-history`.
- [x] 1.3 Implement the Room entity, DAO, version-1 database, epoch-day mappers, repository contract, and transactional repository mutations; verify instrumented tests cover insert, observe-newest-first, update, delete, database reopen, and rejected invalid mutations.

## 2. Cycle Statistics and Estimates

- [x] 2.1 Implement the pure cycle estimator for chronological cycle lengths, the most recent six-cycle arithmetic mean with half-up rounding, and sample-count metadata; verify local unit tests cover unsorted input, one-to-six samples, more than six samples, and recalculation after history changes.
- [x] 2.2 Add next-period, estimated-ovulation, observed-variation, possible-fertile-window, limited-history, variable-cycle, and late-period results exactly as specified; verify parameterized unit tests cover date boundaries, a 28-day example, min/max expansion, insufficient history, a spread above seven days, and a passed estimate that is not auto-advanced.
- [x] 2.3 Map estimator results to presentation text/state that always uses “estimated” or “possible,” includes the not-for-contraception-or-diagnosis notice, and never emits safe-day labels; verify local tests assert the safety copy and every empty/warning state.

## 3. ViewModel and Compose Tracking Experience

- [x] 3.1 Add the app dependency container plus `CycleTrackingUiState`, `CycleTrackingEvent`, and `CycleTrackingEffect` MVI contracts, and implement a ViewModel that exposes state and a non-replaying effect flow while handling all user intents; verify ViewModel tests with a fake repository cover event-to-state transitions, validation persistence, repository refresh, event-to-effect emission, and effect non-replay.
- [x] 3.2 Replace the sample greeting with a navigation-facing `CycleTrackingScreen` that owns the ViewModel, collects state/effects lifecycle-aware, and obtains navigation from its CompositionLocal, plus a stateless `CycleTrackingContent(state, onEvent)` dashboard; verify Content tests assert representative rendering and emitted events, and Screen tests with a fake navigation CompositionLocal cover navigation and toast/snackbar effects.
- [x] 3.3 Implement the reusable start/end date editor with ongoing-period support, field/form errors, and save/cancel behavior; verify Compose tests cover completed and ongoing entry, finishing a period, future/end-before-start/overlap rejection, and preserving user input after an error.
- [x] 3.4 Implement the newest-first history list with bleeding duration, edit, confirmed delete, and all user-facing copy in string resources; verify Compose tests cover ordering, edit refresh, deletion confirmation/cancel, deletion refresh, and date formatting.

## 4. Offline and Privacy Boundary

- [x] 4.1 Disable Android backup and device-transfer extraction, retain a manifest with no internet or network-state permissions, and remove unused template backup behavior; verify an automated manifest/configuration test inspects the merged release manifest and extraction rules for the no-network/no-backup contract.
- [x] 4.2 Audit production dependencies and code paths for accounts, analytics, ads, remote configuration, workers, or network clients and add a first-launch offline instrumentation case; verify the app launches, records a period, restarts, and displays the same data while the test device has connectivity disabled.

## 5. Integrated Verification

- [x] 5.1 Run the complete local, lint, debug-build, and connected Android test suites, then manually smoke-test add/finish/edit/delete and every insight state on an API 30+ emulator in airplane mode; verify all commands pass and record any environment-only skipped connected check in the implementation handoff.

## 6. Revised Local Models, Settings, and Migration

- [x] 6.1 Add the pure three-value UserSettings model and whole-tuple validator with defaults 5/28/14; verify unit tests cover positive whole numbers, input conversion/overflow, strict period/luteal relationships, cycle reductions, and a valid Cycle Day 1 ovulation configuration.
- [x] 6.2 Introduce Room version 2 with YYYY-MM-DD date text, a unique start constraint, and a singleton settings row; implement the non-destructive version-1 migration preserving ids and null ends, and verify fresh initialization plus migration/reopen tests using completed, ongoing, leap-day, and year-boundary records.
- [x] 6.3 Add observable local settings access and transactional validated updates; verify repository tests cover default initialization, valid updates, rejected updates preserving the last tuple, and persistence after database reopening.
- [x] 6.4 Strengthen whole-history validation and transactional mutations for duplicate starts, inclusive overlaps, latest-only null ends, and explicit active-period resolution; verify tests cover unchanged self-edits, historical reordering, backdated completed insertions, future dates, shared boundary rejection, and competing invalid saves.

## 7. Revised Calculations and Derivations

- [x] 7.1 Implement completed cycle boundaries, selected/current one-based cycle days, and inclusive completed/ongoing bleeding durations; verify unit tests cover same-day bleeding, dates before history, adjacent actual starts, sparse history, and an ended period within an ongoing cycle.
- [x] 7.2 Replace the average-based estimator and variability-expanded window with the exact configured next-period, inclusive end, ovulation-cycle-day, and fertile-window formulas; verify tests cover zero/one actual starts, the January 1 default example (January 14 ovulation), configurable luteal values, short valid settings, and arithmetic without wraparound.
- [x] 7.3 Derive independent six-sample cycle and period averages with half-up displayed rounding, all-time completed-cycle count, six-cycle chart data, and ongoing-cycle history; verify tests cover more/fewer than six samples, exclusion rules, half-day rounding, raw chart mean, and independence from settings.
- [x] 7.4 Derive actual-versus-estimated day status, recorded priority, bounded progress, countdown/due/overdue state, and the single next-period projection; verify tests cover overlapping indicators, uncertainty, no automatic advance, no recursive forecast, record edits/deletions, month/year boundaries, leap years, DST, and timezone changes.

## 8. Four Feature Directories, CompositionLocals, and Bottom Navigation

- [x] 8.1 Replace feature/cycletracking with feature/home, feature/calendar, feature/stats, and feature/settings; move shared contracts/calculators/validation to core/domain and repository implementations to core/data/repository, keep the full editor and its state/events in feature/calendar/presentation/components/periodeditor and Calendar's MVI contract, and verify package/import review and compilation show no feature-to-feature or core-to-feature dependencies and the relocated domain/repository tests pass.
- [x] 8.2 Introduce Home, Calendar, Stats, and Settings UiState/events/ViewModels with non-replaying effects where justified and Screen/Content boundaries; observe the same shared repositories and date source, and verify ViewModel tests cover cross-feature refresh, preserved invalid input, storage errors, feature-owned SavedStateHandle restoration, and effect non-replay.
- [x] 8.3 Add root PeriodTrackerTheme/LocalPeriodTrackerTheme and LocalNavigator providers with typed destinations, an optional Calendar period-edit request, and an app-owned navigator implementation; verify Compose tests override theme tokens and the navigator, render themed stateless Content, and capture Statistics-to-Calendar navigation effects without giving Content or ViewModels a navigator.
- [x] 8.4 Add the root Scaffold with a Material 3 bottom NavigationBar and exactly four icon-and-label tabs (Home, Calendar, Statistics, Settings), selected from the navigator's current destination; verify Compose tests cover first launch to Home, tab order/selection, retained state, reselection without duplicate entries, recreation, Back/sheet dismissal, inset handling, accessible labels/targets, and no introductory setup flow.
- [x] 8.5 Refresh date-dependent state on foreground/resume, visible local midnight, and date/timezone changes without alarms or reminders; verify injected-date tests update every affected feature's cycle day, ongoing duration, today marker, countdown, and overdue state while preserving stored dates.

## 9. Home Overview and Start/End Date Selection

- [x] 9.1 Implement Home overview, accessible circular progress, recorded/estimated statuses, empty state, ongoing bleeding duration, and due/overdue copy; verify Content tests cover every status, one-start estimates, no-history suppression, true cycle day after the ring is full, and the visible fertility limitation.
- [x] 9.2 Implement Home's single Period Started/Period Ended action and small date-selection sheet with today default, past-date selection, future-date disabling, and inclusive ends; verify Compose tests cover successful starts/ends, cancel, invalid inputs, UTC date-picker conversion, preserved errors/input, and the absence of full editing/deletion controls on Home.
- [x] 9.3 Add Home mutation feedback and cross-feature refresh after start/end recording; verify tests cover storage failure preserving inputs and immediate consistent Home, Calendar, and Statistics results without silently assigning any unconfirmed date.

## 10. Calendar Destination

- [x] 10.1 Implement monthly navigation, Today reset, initial today selection, grid indicators, and recorded priority with additive today/selection markers; verify Compose/domain tests cover month/year/leap transitions, predicted intervals spanning months, ongoing bleeding through today only, and no repeated future forecasts.
- [x] 10.2 Add selected-date details, contextual recording actions, and the Calendar-owned full start/end editor with ongoing-period resolution and confirmed deletion; verify tests cover past-date prefill, both-date editing/validation, future recording rejection, no silent end assignment, canceled edits/deletions, and confirmed intermediate/latest/only-record deletion with cross-feature refresh.
- [x] 10.3 Add the compact selected-day summary/legend and pink/turquoise calendar styles with non-color symbols, contrast, semantic descriptions, and sufficient touch targets; verify date-before-history and historical/estimated/future summaries plus accessibility/large-text checks distinguishing all seven indicators without duplicating the full Home overview.
- [x] 10.4 Handle Statistics edit requests by actual period id, select its start month/date, and preopen Calendar's populated editor; verify navigation/Compose tests cover prior Calendar selection, completed/current cycles, request consumption after save/dismiss/recomposition/tab revisit, repeated explicit history taps, recreation while open, and a missing target without creating a blank record.

## 11. Statistics Destination

- [x] 11.1 Implement the three summary cards and up-to-six-cycle bar chart with cycle dates, individual day values, an arithmetic-mean reference line, and accessible equivalents; verify Content tests cover zero/one/six/more samples, independent missing averages, and absence of minimum/maximum or fabricated data.
- [x] 11.2 Implement newest-first completed cycle history plus a clearly ongoing current cycle with current day and associated menstrual dates/duration; make item taps navigate through LocalNavigator to Calendar with the associated period editor already open, and verify tests cover the correct target id, no editing controls/state in Statistics, missing ends, and chart/history refresh after Calendar edits/deletions.

## 12. Settings Destination

- [x] 12.1 Implement exactly three settings with their current days values and numeric input or number pickers, immediate valid application, and field-level errors; verify Compose tests cover defaults, valid changes, fractions/blank/nonpositive values, invalid relationships, and no additional settings.
- [x] 12.2 Connect settings updates to Home/Calendar predictions while keeping actual-history statistics independent; verify integration tests cover changed cycle/luteal/period values, no-history suppression, unchanged actual records/averages, and offline persistence after restart.

## 13. Revised Offline and Privacy Verification

- [x] 13.1 Extend the permission, dependency, and backup/extraction audit to the migrated database and settings storage; verify the merged release manifest has no internet/network-state permissions and configuration tests exclude all private data from cloud backup and transfer, with no remote SDKs or excluded product features.
- [x] 13.2 Extend offline instrumentation across direct first launch, all four tabs, record start/end/edit/delete, settings changes, and process/database reopening; verify operation with connectivity disabled, restored local records/custom values, no accounts/setup gate, and no prediction rows persisted.

## 14. Integrated Verification of the Revised Product

- [x] 14.1 Run ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug and ./gradlew :app:connectedDebugAndroidTest for the revised implementation; verify all runnable checks pass and report any environment-only skipped Android check explicitly rather than treating it as passed.
- [x] 14.2 Smoke-test the migrated and fresh app on API 30+ offline with enlarged text/assistive navigation, all four tabs, every status, overdue behavior, year/leap boundaries, and corrections/deletions; record results against the seven capability specs and verify no predictions become actual history or overwrite settings.

## Workflow follow-up

- Use openspec-apply-change for the unchecked revised implementation tasks. The planning update does not change application code.
- Archive only after the revised tasks and verification are complete; do not archive based on the original 13 checked tasks.
