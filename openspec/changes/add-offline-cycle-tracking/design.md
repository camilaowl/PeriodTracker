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
- Keep the initial architecture proportionate to a small single-module application while leaving clear package boundaries.

**Non-Goals:**
- Detecting or confirming ovulation through hormones, basal body temperature, cervical mucus, wearables, or clinical data.
- Providing contraception, pregnancy prevention, diagnosis, treatment, or individualized medical advice.
- Accounts, synchronization, sharing, export, reminders, multiple profiles, symptom tracking, or custom encryption beyond Android app-private storage and device encryption.

## Decisions

### Use a single-module layered architecture

Keep the existing `app` module and separate code by responsibility:
- `data`: Room entity, DAO, database, and repository implementation.
- `domain`: period model, validation, cycle estimator, and repository contract.
- `ui`: screen state, ViewModel, Compose screens/components, and date formatting.

The activity creates the app-level dependencies and hosts one ViewModel. The ViewModel combines the repository's observable history with the pure estimator to expose immutable screen state. This avoids a dependency-injection framework for the small initial scope while keeping construction replaceable in tests.

Alternatives considered:
- Multiple Gradle modules would improve hard isolation but add disproportionate build and configuration overhead for the current one-screen starter.
- Putting database calls and arithmetic directly in composables would be quicker initially but would couple lifecycle, persistence, and calculation behavior and make tests brittle.

### Persist date-only records with Room

Add Room and store a `PeriodRecord` with a generated identifier, `startEpochDay`, and nullable `endEpochDay`. Map those values to `java.time.LocalDate` at the data boundary. A DAO emits all rows ordered by start date, and repository mutations run through one validator before writing.

Epoch-day storage preserves calendar meaning across time zones and daylight-saving changes. Derived cycle lengths and predictions are not persisted; they are recalculated from current records so edits and deletions cannot leave stale insight rows.

Alternatives considered:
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

Use Material 3 date pickers, semantic labels, scalable typography, and string resources. A compact single-activity flow avoids adding navigation until the product needs multiple destinations.

### Enforce offline-only behavior at application boundaries

Do not declare `INTERNET`, network-state, advertising, analytics, or account permissions. Use only local AndroidX dependencies. Set `android:allowBackup="false"`, disable data extraction for cloud backup and device transfer, and add verification that the merged release manifest contains no network permission and does not allow backup.

Room stores data in the app-private sandbox. Clearing app data or uninstalling removes the only app-managed copy. No export, synchronization worker, telemetry SDK, or remote crash reporter is introduced.

### Test the behavior at three levels

- Local unit tests cover validation, chronological derivation, six-cycle selection, rounding, date boundaries, variability, late status, and safety-message state.
- Instrumented Room tests cover persistence, ordering, update/delete behavior, and process-independent reopening of the database.
- Compose tests cover empty entry, add/edit/end/delete flows, insight labels, insufficient-history messaging, and warnings. A manifest/configuration test checks the no-network and no-backup boundary.

## Risks / Trade-offs

- **[Calendar estimates may be mistaken for biological certainty]** → Use “estimated” and “possible” in every relevant label, show the warning alongside results, widen the window using observed variability, and never show safe days.
- **[Missing period entries can create an abnormally long derived cycle]** → Show the contributing sample size and recent history, allow correction, and recalculate immediately rather than silently filtering user data.
- **[A six-cycle mean can lag after a lasting cycle change]** → Limit the sample to the most recent six and show the observed range; later work can change the model only with an explicit spec update.
- **[Disabling backup means uninstalling permanently loses data]** → State the local-only behavior clearly; export and encrypted user-controlled backup remain future features.
- **[App-private storage is not an app-specific encryption layer]** → Rely on Android sandboxing and device encryption for this version, avoid all exfiltration paths, and keep custom encryption or an app lock as separately reviewed future scope.

## Migration Plan

1. Add Room, ViewModel/Compose lifecycle, and test dependencies without adding network-capable SDKs.
2. Introduce the version-1 period database and domain validation/calculation layer; there is no production schema or user data to migrate from the placeholder app.
3. Replace the sample UI with the dashboard, editor, and history flow.
4. Disable backup/transfer, confirm the merged manifest has no network permissions, and run local plus instrumented tests.
5. Rollback can remove the new code and version-1 database before release; after release, any schema rollback must preserve or explicitly discard local records through a reviewed migration.
