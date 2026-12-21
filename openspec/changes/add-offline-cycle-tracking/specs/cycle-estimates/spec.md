# Spec Delta

## Purpose

Derive cycle days and transparent calendar estimates from actual period starts and configured parameters without persisting predictions or presenting fertility estimates as confirmed events.

## ADDED Requirements

### Requirement: Derive actual cycle intervals
The system SHALL sort actual period starts chronologically. A completed cycle SHALL begin on one actual start, end the day before the next actual start, and have length equal to the calendar-day difference between those starts.

#### Scenario: Consecutive actual starts
- **GIVEN** actual periods start January 1 and January 29, 2026
- **WHEN** cycles are derived
- **THEN** the earlier cycle spans January 1–28 and lasts 28 days

#### Scenario: Missing history
- **GIVEN** actual starts exist January 1 and March 1, 2026
- **WHEN** cycles are derived
- **THEN** one 59-day completed interval exists and no February start is invented

### Requirement: Calculate one-based cycle days
The system SHALL calculate the current cycle day as daysBetween(latestActualStart, today) + 1. For a selected date, it SHALL use the latest actual start on or before that date, and SHALL leave cycle day unavailable before the earliest actual start.

#### Scenario: First and later cycle days
- **GIVEN** the latest actual start is January 1
- **WHEN** the current date is January 1 or January 10
- **THEN** the cycle day is 1 or 10 respectively

#### Scenario: Historical cycle boundary
- **GIVEN** starts exist January 1 and January 29
- **WHEN** cycle day is calculated for January 28 and January 29
- **THEN** the results are Day 28 of the earlier cycle and Day 1 of the later cycle

#### Scenario: Prediction is not a cycle boundary
- **GIVEN** the next predicted start has passed with no new actual start
- **WHEN** the cycle day is calculated
- **THEN** counting continues from the latest actual start without resetting

### Requirement: Calculate inclusive menstrual duration
The system SHALL calculate a completed menstrual period's duration as daysBetween(startDate, endDate) + 1. A missing end SHALL remain missing, while ongoing duration through today SHALL use the same inclusive counting.

#### Scenario: Same-day bleeding
- **WHEN** a period starts and ends on January 1
- **THEN** its recorded duration is 1 day

#### Scenario: Completed and ongoing durations
- **GIVEN** a period started January 1
- **WHEN** its end is January 5 or it is still ongoing on January 5
- **THEN** its completed or ongoing duration respectively is 5 days
- **AND** ongoing duration does not persist an invented end

### Requirement: Gate predictions on an actual start
The system SHALL generate calendar predictions after at least one actual period start is recorded, using configured period duration, cycle length, and luteal phase duration. Completed cycles SHALL not be required.

#### Scenario: One actual start
- **GIVEN** exactly one actual period start exists
- **WHEN** estimates are requested
- **THEN** configured predictions are available even though no average cycle length exists

#### Scenario: No actual start
- **WHEN** no actual period start exists
- **THEN** no next-period, predicted duration interval, ovulation, or fertile-window prediction is generated

### Requirement: Predict the next menstrual interval
The system SHALL calculate predictedNextPeriodStart = latestActualStart + configuredCycleLength days and predictedPeriodEnd = predictedNextPeriodStart + configuredPeriodDuration - 1 day. It SHALL label both boundaries as predicted.

#### Scenario: Default predicted interval
- **GIVEN** an actual start on January 1, 2026 and settings 5, 28, and 14
- **WHEN** the next period is predicted
- **THEN** the predicted interval is January 29 through February 2 inclusive

#### Scenario: Historical averages differ
- **GIVEN** actual completed cycles average 31 days and configured cycle length is 28
- **WHEN** the next start is predicted
- **THEN** the system adds 28 days to the latest actual start and leaves both the average and settings unchanged

### Requirement: Estimate ovulation from configured cycle day
The system SHALL calculate ovulationCycleDay = configuredCycleLength - configuredLutealPhaseDuration and ovulationDate = latestActualStart + (ovulationCycleDay - 1) days. It SHALL identify that date as estimated.

#### Scenario: Default Cycle Day 14
- **GIVEN** a January 1 start, cycle length 28, and luteal phase 14
- **WHEN** ovulation is estimated
- **THEN** its cycle day is 14 and its date is January 14, not January 15

#### Scenario: Configured luteal phase
- **GIVEN** a January 1 start, cycle length 30, and luteal phase 12
- **WHEN** ovulation is estimated
- **THEN** its cycle day is 18 and its date is January 18

### Requirement: Estimate the fertile window
The system SHALL calculate an inclusive estimated fertile window from five days before the estimated ovulation date through one day after it. It SHALL not expand the window from historical minimum/maximum cycle lengths or silently clamp it to the actual start.

#### Scenario: Default fertile window
- **GIVEN** estimated ovulation on January 14
- **WHEN** the fertile window is calculated
- **THEN** its inclusive boundaries are January 9–15

#### Scenario: Short valid configuration crosses cycle start
- **GIVEN** an actual January 10 start, cycle length 2, and luteal phase 1
- **WHEN** the window is calculated
- **THEN** ovulation is estimated January 10 and the estimated window spans January 5–11
- **AND** actual menstrual records retain visual priority on overlapping dates

### Requirement: Retain overdue cycle and uncertainty
The system SHALL calculate daysUntilNextPeriod = daysBetween(today, predictedNextPeriodStart). Zero SHALL mean due today; a negative value SHALL be displayed as a positive overdue count with uncertain estimates. It SHALL not automatically advance or record a new cycle.

#### Scenario: Overdue by three days
- **GIVEN** a January 29 predicted start with no newer actual start
- **WHEN** today is February 1
- **THEN** the UI reports 3 days past the estimate, retains January 29 as the predicted start, and identifies future predictions as uncertain

#### Scenario: Record a later actual start
- **GIVEN** the previous prediction is overdue
- **WHEN** a valid new actual start is recorded
- **THEN** cycle day and predictions re-anchor to that actual start

### Requirement: Keep derivations current and separate from records
The system SHALL derive cycle information, statistics, and predictions dynamically and SHALL recalculate after actual-record or setting mutations and changes to today's local date. No prediction SHALL modify actual data or generate repeated future cycles.

#### Scenario: Changed records
- **WHEN** an actual start or end is created, edited, or deleted
- **THEN** every affected cycle interval, statistic, prediction, and calendar indicator is recomputed from the resulting history and current settings

#### Scenario: Midnight or timezone change
- **GIVEN** stored dates and settings are unchanged
- **WHEN** the device's current local calendar date changes
- **THEN** current cycle day, ongoing duration, countdown, overdue state, and today indicators refresh without shifting saved dates

#### Scenario: Latest record deleted
- **WHEN** the latest actual period is deleted
- **THEN** predictions anchor to the remaining latest actual start, or become unavailable if history is empty

### Requirement: Use calendar-day arithmetic
The system SHALL calculate dates without elapsed-hour or timestamp semantics so month/year boundaries, leap years, daylight saving, and timezone changes do not shift recorded menstrual dates.

#### Scenario: Leap-year boundary
- **GIVEN** actual starts on February 1 and March 1, 2028
- **WHEN** the cycle length is derived
- **THEN** it is 29 days

#### Scenario: Predicted year boundary
- **GIVEN** a December 15, 2026 start and configured cycle length 28
- **WHEN** the next start is calculated
- **THEN** it is January 12, 2027

#### Scenario: Daylight saving or device-zone change
- **WHEN** a stored period interval crosses a daylight-saving transition or is viewed in a different timezone
- **THEN** its date values, completed durations, and completed cycle lengths remain unchanged

### Requirement: Communicate prediction limits
The system SHALL label all period, ovulation, and fertile-window predictions as estimates and visibly explain that ovulation and fertility are not medically confirmed and are not a reliable contraception method. It SHALL never label outside-window dates safe, infertile, or pregnancy-free.

#### Scenario: Estimates are shown
- **WHEN** Home or Calendar displays an estimated ovulation date or fertile window
- **THEN** estimate labels and the not-confirmed/not-for-contraception limitation are visible with the relevant information

#### Scenario: Outside-window date
- **WHEN** a date outside the estimated fertile window is described
- **THEN** it is described as outside the estimated window without asserting biological certainty or pregnancy safety
