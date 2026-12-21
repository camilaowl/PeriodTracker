---
name: compose-feature
description: >-
  Implement, refactor, debug or review a Compose screen, destination, sheet, dialog or interaction across UI and ViewModel boundaries. Use for wiring a feature from a user gesture to state, data and navigation.
---

# Compose feature

Follow the [working agreement](../compose/SKILL.md#working-agreement) before editing and [verification](../compose/SKILL.md#verification) at completion. For a visual-only change, use [Compose UI](../compose-ui/SKILL.md) directly.

For a screen refactor or a mismatch between Content and UiState, read [Refactoring an existing screen](references/refactoring.md) before proposing changes. Treat Statistics as code to inspect only when it is the task's target. Do not copy its implementation into another feature.

## Trace one interaction

Start with what the user should see and what the control should do. Find the screen under `app/src/main/java/com/ca/periodtracker/ui/`. Read the actual package declaration and navigation imports. For example, `ui/settings/SettingsScreen.kt` declares `com.ca.periodtracker.feature.settings.presentation`. Preserve existing paths and package names.

Follow a similar working interaction before generating code. The [Settings example](references/screen-example.md) shows how to connect a stepper to a repository observation. `ui/home/HomeScreen.kt` shows a top bar with a navigation callback. Check both ends of an example before reusing it. An empty handler or an unimplemented repository method is a gap to flag.

## Implement only the requested behavior

1. **Find the owner.** For an existing feature, extend the current files. New Period Tracker screens normally live in `ui/<feature>/` beside `<Name>UiState.kt`, `<Name>Event.kt` and `<Name>ViewModel.kt`. `<Name>Screen.kt` can contain both Screen and Content. Add `<Name>Effect.kt` only for a real transient command. A simple dialog or read-only component can use its parent's state and callbacks.
2. **Check the data contract.** Identify the source of each displayed value and the outcome of each action. Reuse [domain and repository operations](../compose-data/SKILL.md). Preserve validation, failure handling and business calculations.
3. **Wire the interaction.** Use a plain lifecycle ViewModel with read-only `state` and `onEvent`. Derive ongoing state with `stateIn` and launch suspend actions in `viewModelScope`. Use ordinary renderable defaults from the first frame. Never scaffold loading states or progress indicators in Period Tracker. Follow [state and effect ownership](../compose-architecture/SKILL.md). Avoid placeholder events, empty effects and unused fields.
4. **Render it.** In Screen, collect state, handle navigation and pass callbacks. Keep Content stateless and reusable children focused. Check [design-system reuse and layout](../compose-ui/SKILL.md) before writing new components.
5. **Connect entry points only as needed.** Check `di/AppModule.kt` for new constructors. For an approved destination, trace its route definition, host registration, navigator operation and caller. Preserve the distinction between a main tab, a separate destination and a sheet owned by a screen. A new component alone needs none of this wiring.
6. **Follow the result back.** Trace a tap through the callback, event branch and operation to a state emission or a single handled effect. Check navigation away and back, resubscription, repeated input, and any supported empty, error or disabled states. For a review, describe a concrete broken path with file and line evidence.

When working in another target project, identify the feature's actual source set and host boundary with [Compose platform](../compose-platform/SKILL.md) before applying the example.
