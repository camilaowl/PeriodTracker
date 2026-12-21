# Spec Delta

## Purpose

Provide the daily cycle overview and the app's four-screen navigation with minimal input, clear estimates, and a single primary period action.

## ADDED Requirements

### Requirement: Navigate among four main screens
The system SHALL provide exactly four persistent bottom-bar tabs in order: Home, Calendar, Statistics, and Settings. Each SHALL have an icon, visible label, and accessible selected state. The system SHALL open directly to Home on first launch using default settings.

#### Scenario: First launch without history
- **WHEN** the user first opens the app
- **THEN** Home is displayed with an empty state and a Period Started action
- **AND** all four tabs are available immediately without an introductory setup flow

#### Scenario: Select a tab
- **WHEN** the user selects a bottom navigation destination
- **THEN** the corresponding screen is displayed and its tab is identified as selected
- **AND** existing actual records and configured values remain available across destinations

#### Scenario: Four-tab bottom bar
- **WHEN** any main screen is displayed
- **THEN** the bottom bar shows Home, Calendar, Statistics, and Settings in that order with their icons and labels
- **AND** exactly the current destination is identified as selected without obscuring screen content

#### Scenario: Reselect the current tab
- **GIVEN** a main tab is already selected
- **WHEN** the user selects it again
- **THEN** no duplicate destination is added and its current state is retained

#### Scenario: Restore navigation and feature state
- **GIVEN** the user selected another tab after browsing a calendar month or scrolling history
- **WHEN** the user returns to that tab or the app is recreated
- **THEN** the active tab and applicable per-tab state are restored
- **AND** actual records and settings are refreshed from current local data

### Requirement: Display the current cycle overview
The system SHALL display the current cycle day, cycle status, next estimated period start, countdown or overdue count, estimated ovulation date, estimated fertile window, and a circular cycle progress indicator when an actual start exists.

#### Scenario: Recorded start with future prediction
- **GIVEN** the latest actual start is January 1, 2026 and settings are 5, 28, and 14 days
- **WHEN** Home is viewed on January 10
- **THEN** it shows Cycle Day 10, an estimated next start of January 29, and 19 days until that date
- **AND** it shows estimated ovulation on January 14 and an estimated fertile window of January 9 through January 15

#### Scenario: No actual start
- **WHEN** Home is viewed without recorded periods
- **THEN** it encourages recording the first period
- **AND** no cycle day, progress value, ovulation date, fertile window, or next-period prediction is fabricated

### Requirement: Distinguish recorded and estimated cycle statuses
The system SHALL identify Menstruation, Estimated ovulation day, Estimated fertile window, or Outside the estimated fertile window. Recorded menstruation SHALL take priority, followed by estimated ovulation, the estimated fertile window, and outside-window status.

#### Scenario: Recorded menstruation overlaps an estimated status
- **GIVEN** today is covered by an actual completed or ongoing period
- **WHEN** Home derives today's status
- **THEN** it displays Menstruation with a recorded or ongoing label rather than an estimated fertile status

#### Scenario: Estimated ovulation day
- **GIVEN** today equals the estimated ovulation date and is not an actual menstrual day
- **WHEN** Home is displayed
- **THEN** the status is Estimated ovulation day

#### Scenario: Outside the estimated fertile window
- **GIVEN** today is neither recorded menstruation nor inside the estimated fertile window
- **WHEN** Home is displayed
- **THEN** the status is Outside the estimated fertile window
- **AND** it does not imply safety from pregnancy or confirmed infertility

### Requirement: Provide one context-aware primary action
The system SHALL display a single primary action labeled Period Started when no period is ongoing, or Period Ended when a period is ongoing. Either action SHALL open a date-selection bottom sheet defaulting to today and allow past dates.

#### Scenario: Start a period
- **GIVEN** no period is ongoing
- **WHEN** the user selects Period Started
- **THEN** the sheet defaults to today's start date
- **AND** confirmation of a valid date creates an actual period with an unrecorded end

#### Scenario: End a period
- **GIVEN** a period is ongoing
- **WHEN** the user selects Period Ended and confirms a valid date
- **THEN** that same period receives the selected inclusive last bleeding date
- **AND** the primary action changes to Period Started

#### Scenario: Cancel or submit invalid input
- **WHEN** the user cancels the sheet or submits an invalid date
- **THEN** no actual record changes
- **AND** invalid input remains available for correction with a relevant error

#### Scenario: Home exposes only start/end recording
- **WHEN** the user views Home or opens its primary-action date selector
- **THEN** the available period action is recording a start or the active period's end
- **AND** historical date editing, deletion, and the full period editor are available on Calendar rather than Home

### Requirement: Display ongoing duration
The system SHALL display an ongoing period's recorded duration as the number of calendar days from its actual start through today, inclusive, without assigning a predicted end to the record.

#### Scenario: Third day of ongoing bleeding
- **GIVEN** an ongoing period started January 1
- **WHEN** Home is viewed on January 3
- **THEN** its ongoing duration is 3 days and its stored end remains absent

### Requirement: Display overdue predictions without advancing the cycle
The system SHALL display a positive number of days past the predicted next start when that date has passed, and SHALL retain the cycle anchored to the last actual start. The progress indicator SHALL not wrap to a fictitious new cycle.

#### Scenario: Predicted start is today
- **GIVEN** the predicted next start is today
- **WHEN** Home is viewed
- **THEN** it displays that the estimated period is due today rather than an overdue count

#### Scenario: Predicted start passed
- **GIVEN** a January 1 start, a 28-day configured cycle, and no later actual start
- **WHEN** Home is viewed on February 1
- **THEN** it shows Cycle Day 32 and 3 days past the January 29 estimate
- **AND** predictions are visibly uncertain, progress remains bounded, and no new record or cycle is created

### Requirement: Render accessible minimalist controls
The system SHALL use a soft pink/turquoise palette, clear hierarchy, rounded cards, scalable readable typography, sufficient contrast, and large accessible actions. Progress and cycle statuses SHALL have text or accessibility descriptions.

#### Scenario: Progress without visual interpretation
- **WHEN** a user reads Home with assistive technology or enlarged text
- **THEN** cycle day, status, estimate labels, and the primary action remain understandable without interpreting colors or the circular graphic

### Requirement: Refresh all affected views after confirmation
The system SHALL update Home and every affected calendar, statistic, and history value after a successful period mutation, without requiring an application restart.

#### Scenario: Confirm a past period start
- **WHEN** the user confirms a valid past start in the Home sheet
- **THEN** the current cycle and configured estimates update immediately
- **AND** the Calendar and Statistics reflect that same saved record when opened
