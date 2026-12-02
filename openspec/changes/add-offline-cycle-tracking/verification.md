# Implementation verification

## 2026-12-02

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
