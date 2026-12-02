# Implementation verification

## Revised four-tab product (2026-12-02)

The results in this section cover the revised proposal, seven capability specs, and four-feature architecture. The original dashboard results are retained below as historical evidence only.

- **44 local tests passed**, with zero failures or skips. Coverage includes settings parsing and whole-tuple validation, complete-history date validation, configured predictions from one actual start, independent six-sample averages, leap/year/DST/timezone boundaries, all four ViewModels, state restoration, navigation request consumption, storage errors, and release-manifest/backup rules.
- **All 20 instrumented tests passed on the API 36.1 emulator**, with zero failures or skips. This includes actual version-1-to-version-2 Room migrations, persistence/concurrent mutations, CompositionLocal theme/navigation overrides, tab navigation/Back behavior, date selection, Calendar editing/deletion, Statistics-to-Calendar requests, chart samples, contrast checks, and the full offline flow.
- Debug APK assembly passed: `app/build/outputs/apk/debug/app-debug.apk`.
- Android lint passed with **0 errors and 19 non-blocking warnings** for dependency-update suggestions and unused/obsolete starter resources. No lint baseline or suppression was added.
- Strict OpenSpec validation and `git diff --check` passed.

### Acceptance coverage

| Capability | Verification |
| --- | --- |
| home-overview | Empty, recorded, estimated-fertile, estimated-ovulation, outside-window, and overdue states rendered in Compose tests; actual start/end recording exercised offline. A real recorded period survived force-stop and a fresh process launch. |
| calendar-view | Month/year navigation, today/selection and prediction indicators, color-independent semantics/contrast, both-date editing, future-date rejection, confirmed/canceled deletion, and preopened Statistics edit requests tested. Normal and 200% text layouts inspected. |
| cycle-statistics | Independent averages and sample limits, available-only chart samples/reference line, completed/current history, and absence of min/max or inline editing checked. History opens the associated actual period on Calendar and reflects subsequent edits/deletions. |
| cycle-settings | Exactly three defaults and numeric/cross-field validation tested; accepted changes refresh Home/Calendar estimates while preserving observed statistics. Custom settings survive reopening offline. |
| period-history | Whole-history and transactional mutation tests cover duplicates, overlaps, null-end ordering, explicit ongoing-period resolution, concurrent saves, cancellation, storage failures, and record preservation across reopen/migration. |
| cycle-estimates | January 1 defaults yield January 14 ovulation, January 9–15 fertile dates, and January 29–February 2 predicted bleeding. Unit tests cover current/selected cycle days, inclusive durations, no-history/one-start behavior, overdue uncertainty without auto-advance, extreme valid settings, and calendar boundaries. |
| local-data-privacy | All four tabs and record/configuration operations run with Wi-Fi/data disabled; release manifest forbids networking and backup, extraction rules exclude private storage, and the production dependency/import audit finds no network/telemetry SDKs. Migrated storage contains only actual period and settings tables. |

### Actual-device smoke checks

Only the disposable `emulator-5554` data was used for these smoke fixtures.

1. Installed the final debug APK, opened Home directly, and recorded/ended a period offline. Force-stopped the process and relaunched it to verify the same actual record remained.
2. Inspected all four destinations at normal and 200% system text size. Confirmed the date sheet opens with reachable confirmation/cancel controls and hardware Back dismisses it without saving. Long bottom-tab labels stay on one line with ellipsis while retaining full accessibility labels.
3. With empty test history, installed a version-1 database fixture into the app's private database location and launched the actual app. Home, Calendar, Statistics, and the populated Calendar editor showed the migrated history.
4. Copied the stopped app's migrated fixture database for a local integrity check: schema version is 2; ids 7, 19, and 42, their ISO dates, and the null end are preserved; settings initialize to 5/28/14; only `period_records` and `user_settings` exist besides SQLite/Room internal tables.
5. Relaunched the upgraded app after another force-stop, then deleted all three disposable records through Calendar. The app is left installed on empty Home. Original emulator font scale and connectivity were restored.

Screenshots are available under `/tmp/periodtracker-smoke-*.png`, including `home-after-process-restart`, each tab at normal/large text, the large-text date picker, and `migrated-home`, `migrated-statistics`, `migrated-calendar`, and `migrated-editor`.

### Revised commands

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain

env ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1024m --console=plain

openspec validate add-offline-cycle-tracking --strict
git diff --check
```

The final connected XML report records 20 tests, 0 failures, 0 errors, and 0 skips. Two early repository/settings runs also selected the connected SM-S931B despite the Gradle device property; those runs exercised temporary database fixtures. Subsequent runs explicitly used `ANDROID_SERIAL=emulator-5554`. An interrupted emulator run and a System UI stall were resolved by restarting the emulator headlessly and dismissing its System UI ANR; the complete final suite and visual checks then passed. Back-handler tests dispatch through the Activity, and the separate smoke check also exercises an actual ADB Back key.

No environment-only verification remains deferred. Review the revised implementation before archiving this change.

## Original dashboard baseline (2026-12-02)

- The earlier filesystem/socket restrictions were resolved. Final checks use the normal, unmodified Gradle wrapper and configured Kotlin 2.4.20 toolchain.
- **40 local tests passed**, covering validation, chronological cycle derivation, six-cycle selection/rounding, date boundaries, estimate warnings, safety copy, ViewModel state/effects/restoration, and merged-release-manifest/extraction rules.
- **13 general instrumentation tests passed on the SM-S931B phone**, including four Room tests and eight Compose tests. `OfflineLaunchTest` is intentionally emulator-only, so its phone invocation is skipped.
- The same **13 general instrumentation tests passed on the API 36.1 emulator in airplane mode**. The additional **offline launch/save/reopen case passed on the emulator** with Wi-Fi and mobile data disabled. The final Gradle connected run on the emulator passed **all 14 tests with no skips**.
- Debug APK assembly passed. Android lint passed with **0 errors and 16 warnings** (dependency update suggestions and unused starter color resources).
- Production `releaseRuntimeClasspath` and source audit found no account, analytics, ads, remote configuration, worker, or network-client SDKs/code paths. XML namespace/documentation URLs are not runtime networking.

## Commands

```bash
JAVA_HOME=/opt/android-studio/jbr ./gradlew \
  :app:testDebugUnitTest :app:assembleDebug :app:connectedDebugAndroidTest :app:lint \
  --max-workers=1 --no-daemon --console=plain \
  -Dorg.gradle.jvmargs=-Xmx1024m -Pkotlin.compiler.execution.strategy=in-process

JAVA_HOME=/opt/android-studio/jbr ./gradlew :app:dependencies \
  --configuration releaseRuntimeClasspath --console=plain

JAVA_HOME=/opt/android-studio/jbr ./gradlew :app:test \
  --max-workers=1 --no-daemon --console=plain \
  -Dorg.gradle.jvmargs=-Xmx768m -Pkotlin.compiler.execution.strategy=in-process

openspec validate add-offline-cycle-tracking --strict
```

Devices were selected for the Gradle connected suite with `ANDROID_SERIAL`; the final passing combined run used `ANDROID_SERIAL=emulator-5554`. Emulator cases were also invoked directly through the generated test APK's `AndroidJUnitRunner`.

## Manual airplane-mode smoke checks

- Saved a period, force-stopped/restarted the process, and confirmed the persisted ongoing entry.
- Finished the entry, confirmed its inclusive duration, edited it back to ongoing, and confirmed deletion refreshed the empty history.
- Added another period through the UI and confirmed the saved entry/snackbar.
- Reviewed rendered empty, single-start, limited-history, stable-cycle, variable-cycle, and late-estimate states. Disposable emulator database fixtures supplied the historical dates for the latter states.
- Confirmed qualified estimate labels, the expanded fertile window, the late estimate remaining on its original date, readable warning text, and the contraception/diagnosis notice. Checked singular/plural copy after correcting it.

Only disposable emulator test records were replaced during fixture setup. The final Gradle runner removed the emulator test installations and their data, and the emulator was shut down after verification. No environment-only verification remains deferred. Review the implementation before archiving the change.
