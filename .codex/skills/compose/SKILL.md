---
name: compose
description: >-
  Start here for Period Tracker's Jetpack Compose work or Compose Multiplatform tasks spanning screens, UI, state, navigation, data, builds or platform integration. Choose the relevant project skills for implementation, debugging, review or explanation.
---

# Compose

## Working agreement

Read the applicable `AGENTS.md` and the user's request. Inspect the affected code, its callers and the nearest working example. Check package declarations and actual dependency versions before generating imports. Ask a focused question if a missing rule would change the result.

These are Period Tracker's rules. When using this set elsewhere, follow the receiving repository's instructions, installed libraries and source sets. Treat Period Tracker names and paths as examples there.

- In Period Tracker, do not generate loading states, loading jobs or loading UI. Render ordinary screen data from the first composition. Preserve meaningful empty results, validation and error handling. The current Statistics implementation is not a template for new code.
- For a small, clear change, inspect the code, implement just the request and inspect the diff. Preserve user edits, contracts, behavior, business rules, error handling and UI outside the requested change.
- For architectural or non-trivial work, explain the affected components, intended behavior and files to create, change or delete. Wait for explicit approval of that plan. Ask again if its scope changes.
- Keep existing responsibilities. Add no dependencies or architectural layers. Get explicit approval before changing public APIs, introducing patterns or removing existing functionality, declarations or files. Check references before proposing removal.
- Do not use or modify OpenSpec artifacts. Do not create, change or run automated tests. Never discard user changes. Do not reset, restore, commit, push or merge without permission.

## Pick the work

For an explanation, answer from the implementation. For a review, report concrete findings with locations and consequences and leave files unchanged. For a bug fix, trace the failing interaction through the layers it actually reaches. For screen refactors, read the [refactoring guide](../compose-feature/references/refactoring.md) before planning. Preserve behavior outside the approved change and report unrelated issues separately.

Read the relevant skill below. Direct invocation of a specialist only needs the working agreement and verification here, plus the topics the task touches.

| Task | Guidance |
| --- | --- |
| Add or change a screen, destination, sheet or interaction end to end | [Compose feature](../compose-feature/SKILL.md) |
| Decide state ownership, ViewModel flow, effects, navigation or injection | [Compose architecture](../compose-architecture/SKILL.md) |
| Render content, build a component, use resources or diagnose recomposition | [Compose UI](../compose-ui/SKILL.md) |
| Connect a screen to a repository, domain calculation, Room or DataStore | [Compose data](../compose-data/SKILL.md) |
| Locate a module, inspect Compose dependencies or choose build tasks | [Compose project](../compose-project/SKILL.md) |
| Work at a platform boundary, including shared UI and native hosts | [Compose platform](../compose-platform/SKILL.md) |

Period Tracker is Android-only. Use `app/src/main/java/com/ca/periodtracker/` as the base for the app paths in these skills. Check the target build before applying any multiplatform guidance.

## Verification

Inspect the actual diff, including new files. Trace changed callbacks to their handler and state back to the rendered result. Run available compilation and static analysis for affected code, using [project checks](../compose-project/SKILL.md#verification). For visible changes, inspect the UI manually when available. Report modified files, behavior, any approved removals, validation results and limitations. Keep unrelated observations separate.

The seven skill topics follow [Meet Miyani's Compose Kit](https://github.com/Meet-Miyani/compose-skill). The project instructions and local implementations govern generated code.
