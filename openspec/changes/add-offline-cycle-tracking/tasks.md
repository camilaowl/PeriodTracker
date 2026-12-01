# Tasks

## 1. Domain and Local Data Foundation

- [ ] 1.1 Add Room, KSP, lifecycle ViewModel/Compose, coroutine-test, Room-test, and required AndroidX test dependencies without adding network-capable SDKs; verify `./gradlew :app:assembleDebug` resolves and compiles the dependency setup.
- [ ] 1.2 Add the date-only `PeriodRecord` domain model and centralized validator for ordering, future dates, overlaps, edits, and a single ongoing period; verify focused local unit tests cover every valid and invalid scenario in `period-history`.
- [ ] 1.3 Implement the Room entity, DAO, version-1 database, epoch-day mappers, repository contract, and transactional repository mutations; verify instrumented tests cover insert, observe-newest-first, update, delete, database reopen, and rejected invalid mutations.

## 2. Cycle Statistics and Estimates

- [ ] 2.1 Implement the pure cycle estimator for chronological cycle lengths, the most recent six-cycle arithmetic mean with half-up rounding, and sample-count metadata; verify local unit tests cover unsorted input, one-to-six samples, more than six samples, and recalculation after history changes.
- [ ] 2.2 Add next-period, estimated-ovulation, observed-variation, possible-fertile-window, limited-history, variable-cycle, and late-period results exactly as specified; verify parameterized unit tests cover date boundaries, a 28-day example, min/max expansion, insufficient history, a spread above seven days, and a passed estimate that is not auto-advanced.
- [ ] 2.3 Map estimator results to presentation text/state that always uses “estimated” or “possible,” includes the not-for-contraception-or-diagnosis notice, and never emits safe-day labels; verify local tests assert the safety copy and every empty/warning state.

## 3. ViewModel and Compose Tracking Experience

- [ ] 3.1 Add the app dependency container plus `CycleTrackingUiState`, `CycleTrackingEvent`, and `CycleTrackingEffect` MVI contracts, and implement a ViewModel that exposes state and a non-replaying effect flow while handling all user intents; verify ViewModel tests with a fake repository cover event-to-state transitions, validation persistence, repository refresh, event-to-effect emission, and effect non-replay.
- [ ] 3.2 Replace the sample greeting with a navigation-facing `CycleTrackingScreen` that owns the ViewModel, collects state/effects lifecycle-aware, and obtains navigation from its CompositionLocal, plus a stateless `CycleTrackingContent(state, onEvent)` dashboard; verify Content tests assert representative rendering and emitted events, and Screen tests with a fake navigation CompositionLocal cover navigation and toast/snackbar effects.
- [ ] 3.3 Implement the reusable start/end date editor with ongoing-period support, field/form errors, and save/cancel behavior; verify Compose tests cover completed and ongoing entry, finishing a period, future/end-before-start/overlap rejection, and preserving user input after an error.
- [ ] 3.4 Implement the newest-first history list with bleeding duration, edit, confirmed delete, and all user-facing copy in string resources; verify Compose tests cover ordering, edit refresh, deletion confirmation/cancel, deletion refresh, and date formatting.

## 4. Offline and Privacy Boundary

- [ ] 4.1 Disable Android backup and device-transfer extraction, retain a manifest with no internet or network-state permissions, and remove unused template backup behavior; verify an automated manifest/configuration test inspects the merged release manifest and extraction rules for the no-network/no-backup contract.
- [ ] 4.2 Audit production dependencies and code paths for accounts, analytics, ads, remote configuration, workers, or network clients and add a first-launch offline instrumentation case; verify the app launches, records a period, restarts, and displays the same data while the test device has connectivity disabled.

## 5. Integrated Verification

- [ ] 5.1 Run the complete local, lint, debug-build, and connected Android test suites, then manually smoke-test add/finish/edit/delete and every insight state on an API 30+ emulator in airplane mode; verify all commands pass and record any environment-only skipped connected check in the implementation handoff.
