# Refactoring an existing Compose screen

Use this when a screen's implementation conflicts with project conventions or its UI, state and ViewModel disagree. A review produces findings only. For a non-trivial refactor, propose the concrete changes and wait for approval before editing.

## Establish what must survive

1. Inspect the destination, Screen, Content, state, event handlers, related repository methods and any effect consumer. Check actual package declarations and callers, including DI registration.
2. Trace each visible value back to its source and each user action forward to its outcome. Record the behaviors that must stay intact, including navigation arguments, formatting, ordering, visibility, validation and error handling.
3. Separate genuine behavior from incomplete code. When a field is missing, compare the state declaration, writes and reads with the user's rule before deciding which side needs correction. A compiler diagnostic alone does not justify adding a new state field.
4. Name every affected file, the observable changes and any proposed removals. Ask for a decision if preserving an existing interaction conflicts with the requested result. Do not treat a refactor as permission to fix adjacent features.

## Apply the approved change

- For ongoing data, follow [State and flows](../../compose-architecture/references/state-and-flows.md). Keep the existing domain calculations and inputs. Let the shared pipeline own the subscription. Avoid manual start, cancel and restart bookkeeping.
- For rendering, follow [Stateless content](../../compose-ui/references/stateless-content.md). Keep the first snapshot renderable. Never create a screen-wide waiting state to reconcile stale UI references.
- Keep interaction changes independent of observation changes. A navigation-only click can be a Screen callback in new code. Preserve existing event and effect contracts during an incremental refactor unless their replacement is approved.
- Check the diff against the approved plan. Trace initial display, later emissions, leaving and returning, and each supported action. Follow the [project verification steps](../../compose/SKILL.md#verification).

## When Statistics is the requested target

The existing Statistics code is a known mismatch. Recheck the files before applying these notes. Do not use that implementation as a template for other screens.

- Compare `StatsUiState.kt` with `StatsViewModel.kt` and `StatsScreen.kt`. The state currently describes `statistics` and `currentCycleDay`. Do not add `loading` or `loadFailed` just to satisfy stale references. Identify the intended error and retry behavior separately before proposing its removal or replacement.
- Trace `observePeriods()` and `dateSource.today` through `CycleCalculator`. Preserve the inputs used for statistics and the date selection used to calculate the current day. Keep missing averages distinct from zero and preserve the history order.
- Trace the clicked period ID through the Calendar navigation request and check the receiving side. Report any gap separately. Do not expand a Statistics refactor into Calendar changes without approval.
