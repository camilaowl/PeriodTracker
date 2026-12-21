---
name: compose-ui
description: >-
  Write, change or review Period Tracker's Jetpack Compose UI and reusable Compose Multiplatform UI. Use for stateless Content, reusable components, theme and resources, lazy lists, adaptive layouts, accessibility, focus, animation, previews and recomposition.
---

# Compose UI

Apply the [working agreement](../compose/SKILL.md#working-agreement) and [verification](../compose/SKILL.md#verification). In Period Tracker, inspect `ui/home/HomeScreen.kt` and `ui/settings/SettingsScreen.kt` for the composition boundary, then inspect the component and its actual callers. Resolve project paths relative to `app/src/main/java/com/ca/periodtracker/`.

## Build a stateless content tree

When extracting a component or deciding where to handle missing values and clicks, read [Stateless content](references/stateless-content.md).

- `<Name>Screen` is the stateful entry point. It obtains the Koin ViewModel, collects state with lifecycle awareness, connects navigation and any effects, and usually hosts the `Scaffold` and top bar. See [Compose architecture](../compose-architecture/SKILL.md) for that wiring.
- `<Name>Content(state, onEvent, …)` renders a snapshot. It must work with sample state and callbacks alone. Pass layout inputs such as `innerPadding` when the caller owns them. Keep injection, collection of ViewModel flows, navigation lookup, repository calls and business calculations out of Content.
- Adapt user actions to typed events at the point where their meaning is known. In Settings, `DurationCard` receives a value and `onValueChange`. The parent turns that value into `SettingsEvent.UpdateCycleDuration(days)`. The shared `NumberStepper` only needs display text, action labels, enabled states and increment/decrement callbacks.
- Keep helpers private beside Content when they serve one screen. Prefer small named functions for distinct UI responsibilities. Preserve the surrounding visibility, parameter names and ordering when extending an existing component.
- Use a caller-supplied `modifier: Modifier = Modifier` on the root of a new reusable component. Apply it once. Check how size, clip, background, clickable and padding order affect the visible surface and hit area. Prefer a slot for variable content when the existing component already exposes one.

## Reuse the design system

1. Search `ui/designsystem/components/` and usages before adding UI. Check signatures and behaviors, including disabled or hidden states. Look for `AppTopBar`, `InfoCard`, `ControlCard`, `NumberStepper`, `DateSelectionSheet` and the calendar components as appropriate. Keep feature decisions in the feature. Place genuinely shared UI with its design-system peers.
2. Check `ui/designsystem/theme/Theme.kt` for `Theme.colors`, `typography`, `shapes`, `spacing`, `elevations` and `alphas`. Prefer matching tokens over copied literals. Preserve the requested appearance and existing styling outside the change. `EveTheme` supplies the local tokens. Do not assume a Material default has the same value.
3. On Android, use `app/src/main/res/values/strings.xml` and `app/src/main/res/drawable/` with `R.string`, `R.plurals` and `R.drawable`. Resolve values in composition using `stringResource`, `pluralStringResource` or `painterResource`. Match the callee's parameter type, including `@StringRes` or `@DrawableRes` when passing IDs. Keep translations and format arguments consistent across existing locales.
4. Check `ui/designsystem/utils/` for `formatDate`, `countText` and `resourceId()` mappings. Resolve labels at display time. For shared resources, follow the [target's resource setup](../compose-platform/SKILL.md#shared-code).
5. For a requested or useful preview, wrap Content or a leaf with `EveTheme` and supply deterministic data and callbacks. See `SettingsScreenPreview`. Keep previews independent of Koin, navigation, storage and live dates.

## Layout and interaction

Use multiline formatting for composable calls with arguments inside parentheses, even when there is only one argument. Break the line immediately after `(` and write one named argument per indented line, with a trailing comma after the last argument. Align the closing `)` with the start of the call and keep any trailing content lambda after it.

```kotlin
Column(
    modifier = Modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(16.dp),
) {
    // Column content
}
```

```kotlin
Column(
    modifier = Modifier.fillMaxWidth(),
) {
    // Column content
}
```

- Trace the outer scaffold in `ui/main/PeriodTrackerApp.kt` before applying screen padding. Each inset has one owner. Apply a given `PaddingValues` once, using `.padding(padding).consumeWindowInsets(padding)` where appropriate. Check system bars, the bottom bar, the keyboard and sheet dismissal.
- Adapt to the width the component receives and the user's font scale. `ControlCard` shows how to move an action below text when space is tight. Use existing size classes for larger layout changes. Keep one state owner across variants. Avoid device-name checks and duplicate screens.
- Period Tracker renders Content immediately. Do not generate loading branches, spinners, progress bars, skeletons or shimmer. An absent optional value affects only the UI it describes. Keep legitimate empty content distinct from failure. Bind enabled, selected and dismiss behavior to the actual state and handlers.
- Use semantic controls, readable contrast and accessible touch targets. Give icon-only actions localized labels. Use `contentDescription = null` for decoration. Avoid duplicate announcements. Preserve semantics and existing tags, support RTL, and check wrapping with large text.
- Keep focus and IME behavior local. Request focus from an appropriately keyed effect when needed. Route IME and button submission through the same action. Preserve dismissal and Back behavior.

## State reads and rendering cost

- Identify what changes and which scope reads it. Keep frequently changing reads close to the leaf. Defer scroll or animation reads to placement or drawing lambdas when only position or appearance changes. Keep ticking display strings out of screen state.
- Use `remember` with all relevant keys for expensive pure work. Use `derivedStateOf` when the derived value changes less often than its inputs. Neither is a substitute for removing duplicate state. Only promise `@Immutable` when the complete value is immutable.
- Use simple layouts for small bounded content. For long lists or grids, use stable unique item identities, supply `contentType` for distinct row types and keep sorting, parsing and repeated calculations outside the item builder. Avoid unbounded nested scrolling on the same axis.
- For motion, match the API to the changing property. Use value animation for one target, a transition for coordinated properties and visibility animation when content enters or leaves. Keep gesture and animation state local. Check that motion preserves click and accessibility behavior.
- Use existing image loaders and the project's placeholder and failure conventions when applicable. Check requested image size and accessibility. Do not install an image library to display a drawable.
