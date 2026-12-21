# Stateless content and focused callbacks

Use this guide when extracting part of a screen, binding a control or deciding what to render when data is absent. The examples use Android resources in Period Tracker. In shared code, use the receiving project's [resource and platform conventions](../../compose-platform/SKILL.md#shared-code).

## Render only the parts that have data

In `ui/home/HomeScreen.kt`, the calendar, cycle information and action occupy separate parts of the screen. Keep their visibility decisions separate. For example, inside `HomeCycleInfo`, after its existing current-cycle check, the next-period card depends on a prediction.

```kotlin
state.prediction?.expectedPeriod?.let { period ->
    InfoCard(
        title = stringResource(
            id = R.string.next_period,
        ),
        value = formatDate(period.startDate),
        icon = R.drawable.ic_calendar_outline,
    )
}
```

Without a prediction, omit this card. The available cycle information remains readable. The calendar has its own condition, `state.calendarDays.isNotEmpty()`. Keep an established empty message or unavailable-value label where the feature calls for one. Do not replace the screen with a progress indicator while waiting for an emission.

## Give a reusable control one job

The [Settings example](../../compose-feature/references/screen-example.md) shows the event and write. Inside its private `DurationCard`, the caller already supplied a resource ID for the title, the current `value` and an `onValueChange: (Int) -> Unit` callback. The control can render without any knowledge of the selected setting.

```kotlin
val label = stringResource(
    id = title,
)
NumberStepper(
    valueText = value.toString(),
    decreaseLabel = stringResource(
        id = R.string.setting_decrease,
        formatArgs = arrayOf(label),
    ),
    increaseLabel = stringResource(
        id = R.string.setting_increase,
        formatArgs = arrayOf(label),
    ),
    decreaseEnabled = value > 1,
    increaseEnabled = value < 30,
    onDecrease = { onValueChange(value - 1) },
    onIncrease = { onValueChange(value + 1) },
)
```

The bounds above belong to this existing Settings call site. Keep them out of the shared `NumberStepper`. Use the actual control's rules elsewhere. A click proposes a value and the parent decides which event to send. Never mirror `value` in a remembered counter.

## Check an extraction

- Preserve the parent's visibility condition, modifier order, spacing and inset ownership. A child moved out of a conditional block can appear for the wrong state.
- Give the leaf the narrowest useful inputs. A row that opens a record can take `onClick: () -> Unit` while its caller captures the record ID. Keep screen events and navigation lookup out of reusable rows.
- Inspect the default snapshot, a populated snapshot and any supported partial values. If previewing, supply deterministic state and callbacks under `EveTheme`. No injection or repository should be required.
