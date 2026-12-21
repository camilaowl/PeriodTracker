# Spec Delta

## Purpose

Allow users to control the three numerical prediction parameters locally while keeping configuration independent of statistics derived from actual records.

## ADDED Requirements

### Requirement: Provide exactly three configurable parameters
The system SHALL expose only menstrual period duration, menstrual cycle length, and luteal phase duration in Settings, each with its current value in days and a numeric input or number picker.

#### Scenario: Defaults on first use
- **WHEN** Settings is opened before any configuration changes
- **THEN** period duration is 5 days, cycle length is 28 days, and luteal phase duration is 14 days
- **AND** no additional configurable settings are present

#### Scenario: Change a parameter
- **WHEN** the user opens one of the three settings
- **THEN** its current days value is editable using whole-number input or a number picker

### Requirement: Validate positive whole-number settings
The system SHALL accept only positive whole numbers, with period duration and luteal phase duration each strictly shorter than cycle length. The resulting ovulation cycle day (cycle length minus luteal phase duration) SHALL be valid and one-based.

#### Scenario: Valid configuration
- **WHEN** the user sets period duration to 4, cycle length to 30, and luteal phase duration to 12
- **THEN** those values are accepted and the estimated ovulation cycle day is 18

#### Scenario: Invalid numeric input
- **WHEN** the user submits zero, a negative number, a fraction, blank text, nonnumeric text, or a value outside the supported integer range
- **THEN** the input is rejected with a relevant error and the last valid settings remain effective

#### Scenario: Invalid period or luteal relationship
- **WHEN** period duration or luteal phase duration is set equal to or greater than cycle length
- **THEN** the invalid configuration is rejected and the previous valid settings remain effective

#### Scenario: Reduce cycle length below another parameter
- **GIVEN** period duration is 5 and luteal phase duration is 14
- **WHEN** the user tries to reduce cycle length to 14
- **THEN** the change is rejected without silently modifying either other parameter

#### Scenario: Small but valid configuration
- **WHEN** the user provides period duration 1, cycle length 2, and luteal phase duration 1
- **THEN** the configuration is accepted with estimated ovulation on Cycle Day 1
- **AND** the fertile-window formula is not silently clamped or changed

### Requirement: Persist and apply valid changes immediately
The system SHALL persist each valid setting locally and immediately recalculate predictions and their presentation across Home and Calendar, without requiring a restart or separate global save action.

#### Scenario: Updated prediction
- **GIVEN** the latest start is January 1, 2026
- **WHEN** cycle length changes from 28 to 30 while other settings stay at defaults
- **THEN** the predicted next start becomes January 31, estimated ovulation becomes January 16, and the estimated fertile window becomes January 11–17

#### Scenario: Restart
- **GIVEN** the user saved a valid non-default value
- **WHEN** the app or device restarts without connectivity
- **THEN** the saved setting and resulting estimates are restored

#### Scenario: No history
- **WHEN** the user changes a valid setting before recording an actual start
- **THEN** the setting is saved but no next-period, ovulation, or fertile-window prediction is generated

### Requirement: Keep configured values independent of historical averages
The system SHALL use configured values for predictions and SHALL calculate history statistics independently. It SHALL not automatically change settings in response to recorded history.

#### Scenario: Average differs from configuration
- **GIVEN** recent actual cycles average 31 days and configured cycle length is 28 days
- **WHEN** the latest actual period starts January 1, 2026
- **THEN** Statistics reports the actual-history average while the next predicted start is January 29
- **AND** Settings continues to show 28 days

#### Scenario: Historical correction
- **WHEN** actual period dates are edited or deleted
- **THEN** historical averages are recalculated without overwriting any of the three configured values
