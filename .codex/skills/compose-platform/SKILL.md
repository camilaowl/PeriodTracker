---
name: compose-platform
description: >-
  Place Compose code across Android and Kotlin Multiplatform targets. Use for commonMain, platform resources, expect/actual, lifecycle and host services, iOS and Swift interop, desktop windows, web, permissions and background work.
---

# Compose platform

Apply the [working agreement](../compose/SKILL.md#working-agreement) and [verification](../compose/SKILL.md#verification). Check the actual target declarations and source sets before using any platform-specific advice. Keep existing project boundaries and dependencies.

## Android in Period Tracker

Use `app/src/main/java/com/ca/periodtracker/` and Android `res/`. Android `R`, `androidx.compose.ui.res` functions, `java.time` dates and lifecycle-aware collection belong here. Use the app's existing `CurrentDateSource` and formatting helpers. Keep Android services and window APIs at their existing owners.

`MainActivity` enables edge-to-edge. `PeriodTrackerApp` owns the root theme, navigation host wiring, Back handling and outer scaffold. Trace this padding through the destination before adding inset handling. Preserve system bar behavior and restore host changes on disposal. Avoid creating multiplatform source sets, compatibility wrappers or platform stubs in this repository.

## Shared code

Use this section only in a multiplatform build. Determine what the feature already shares. Some targets may share UI and ViewModels, some may host a shared ViewModel with native UI, and others may share only domain and data code.

| Concern | Placement |
| --- | --- |
| Portable state, events, calculations, repository interfaces, shared UI and ViewModels where supported | `commonMain` or the narrowest existing source set shared by the consumers |
| Resources | Use the configured common resources or resource facade. With Compose Resources, use generated `Res` accessors and `org.jetbrains.compose.resources` helpers. Keep Android resource IDs in Android code. |
| OS services, storage paths, permissions, notification scheduling and platform bindings | Follow the existing host or injected service boundary. Keep platform types out of common signatures. |
| Small stateless platform hook or native leaf | Reuse a project `expect`/`actual` pattern where justified. Supply compatible implementations for every declared target. |
| Stateful service or runtime choice | Prefer an existing common interface and host-provided implementation. Follow project approval rules before introducing a new abstraction. |

- Avoid `android.*`, JVM `java.*` or `javax.*` APIs, `LocalContext` and Android `R` in common code. Verify multiplatform support for lifecycle, navigation, coroutines, storage and other libraries against the pinned versions. Reuse portable date types and formatting conventions. Preserve calendar dates separately from timestamps.
- Use the project's supported dispatcher and DI setup. Avoid assuming an IO dispatcher or a reflective ViewModel constructor works on every target. Keep shared observation in Flow and expose read-only state. Tie collection to the host's lifetime.
- Handle safe areas, insets, focus and keyboard behavior at the UI boundary. Keep shared events semantic. Route actions such as sharing or permission prompts through the host. Use available space for layout choices.

## Host details

Read only the relevant target guidance.

- **Android in a multiplatform build.** Keep activity results, permission requests, Android storage paths, manifest entries, intents and window APIs in `androidMain` or the Android host. Bind existing services at startup. Keep Android resource resolution separate from common `Res` calls.
- **iOS and Swift.** Follow the existing SwiftUI or UIKit embedding approach. Keep controller and native view creation separate from updates. Inspect the framework's actual exported names, cancellation and error mapping before calling Kotlin from Swift. Reuse the installed Flow and suspend bridge. Tie observation to the Swift owner's task, update UI on the main actor and release owned resources on disposal. Check safe areas, keyboard overlap and back gestures.
- **Desktop.** Scope work to the owning window and release it when the window closes. Distinguish focus loss or minimization from disposal. Verify a Main dispatcher is configured for UI scopes. Preserve per-window state, keyboard shortcuts, resizing, mouse input and application storage paths.
- **Web, JS and Wasm.** Check the actual browser target, supported APIs and resource packaging. Respect existing URLs, browser history, reload and Back behavior. Account for asynchronous loading of fonts and images. Avoid assuming local files or a final destroy callback. Release listeners when their owner leaves composition.
- **Reminders and background work.** Only address them when requested. Keep permission and scheduling APIs in the host. Ask for permission at the point of use and preserve denial handling. Use the project's existing scheduler for work that must survive the screen. Distinguish a timed notification from deferrable work. Update or cancel by stable identity to avoid duplicate reminders.

Check common metadata and affected platforms with the [build guidance](../compose-project/SKILL.md#verification). Record exactly which targets were verified. An Android build alone cannot establish iOS, desktop or web compatibility.
