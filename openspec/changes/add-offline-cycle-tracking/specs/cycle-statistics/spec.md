# Spec Delta

## Purpose

Summarize actual menstrual history with recent averages, a six-cycle chart, and editable completed and ongoing cycle records without fabricating missing data.

## ADDED Requirements

### Requirement: Show three statistics summary cards
The system SHALL display average cycle length, average menstrual period duration, and the total number of completed cycles. It SHALL not display minimum or maximum cycle lengths.

#### Scenario: Available summary values
- **GIVEN** completed cycle intervals and completed periods exist
- **WHEN** Statistics is viewed
- **THEN** each available average is displayed in days and the total completed-cycle count is shown
- **AND** minimum and maximum cycle lengths are absent

#### Scenario: Only one completed period
- **GIVEN** exactly one period has both dates and there is no later start
- **WHEN** Statistics is viewed
- **THEN** its duration contributes to average period duration, the completed-cycle count is zero, and average cycle length is unavailable

### Requirement: Average recent completed cycles
The system SHALL calculate average cycle length from up to the six most recent completed cycles, excluding the current incomplete cycle. It SHALL display the contributing sample count and round the arithmetic mean to whole days using half-up rounding.

#### Scenario: Seven completed cycles
- **GIVEN** consecutive completed lengths are 40, 26, 27, 28, 29, 30, and 31 days from oldest to newest
- **WHEN** Statistics calculates its summary
- **THEN** the mean uses only 26 through 31, displays 29 days with 6 contributing cycles, and the completed-cycle count is 7

#### Scenario: Only two completed cycles
- **GIVEN** two completed cycles have lengths 27 and 28 days
- **WHEN** Statistics calculates its summary
- **THEN** the displayed average is 28 days from 2 cycles and the current elapsed cycle days do not enter the sample

### Requirement: Average recent completed periods independently
The system SHALL calculate average menstrual duration from up to the six most recent periods with recorded end dates, using inclusive duration, regardless of whether their associated cycles have completed. It SHALL exclude all unrecorded ends and use half-up whole-day rounding.

#### Scenario: Current cycle has completed bleeding
- **GIVEN** the latest period has an end date but no later actual start exists
- **WHEN** period-duration statistics are calculated
- **THEN** its inclusive bleeding duration is eligible even though its cycle is ongoing

#### Scenario: Recent ongoing period and older completed periods
- **GIVEN** the latest period has no end and seven older completed periods have durations 9, 3, 4, 5, 6, 7, and 8 days from oldest to newest
- **WHEN** Statistics calculates period duration
- **THEN** the ongoing period and oldest 9-day period are excluded
- **AND** the displayed mean is 6 days from the six most recent completed periods

### Requirement: Chart the six most recent completed cycles
The system SHALL display a bar chart of up to six most recent completed cycles with cycle dates, individual lengths in days, and a horizontal line at their arithmetic mean. It SHALL display only available actual intervals.

#### Scenario: Full chart
- **GIVEN** more than six completed cycles exist
- **WHEN** Statistics displays the chart
- **THEN** it contains the six most recent completed cycles in chronological order
- **AND** each bar identifies cycle dates and length, with a reference line for their arithmetic mean labeled using the displayed rounding convention

#### Scenario: Partial chart
- **GIVEN** one completed cycle exists
- **WHEN** Statistics displays the chart
- **THEN** exactly one actual cycle bar is shown with its average reference line and no artificial samples

#### Scenario: Accessible chart
- **WHEN** a user reads the chart using assistive technology
- **THEN** the cycle dates, lengths, and average are available without interpreting bar height or color

### Requirement: Display completed cycle history
The system SHALL list completed cycles newest first with cycle start, cycle end (the day before the next actual start), cycle length, menstrual start, recorded menstrual end, and inclusive menstrual duration when available.

#### Scenario: Completed cycle details
- **GIVEN** a period spans January 1–5 and the next actual period starts January 29
- **WHEN** the January 1 cycle is displayed
- **THEN** its cycle dates are January 1–28, its cycle length is 28 days, and its menstrual dates are January 1–5 with duration 5 days

#### Scenario: Sparse actual history
- **GIVEN** actual starts exist on January 1 and March 1, 2026 with no February record
- **WHEN** history is derived
- **THEN** one completed 59-day cycle is shown and no missing February period is invented

### Requirement: Identify the current cycle separately
The system SHALL separately display or clearly mark the latest actual cycle as ongoing, showing its current cycle day instead of a completed cycle length. An ongoing cycle SHALL not be confused with ongoing bleeding.

#### Scenario: Period ended but cycle continues
- **GIVEN** a January 1–5 period has no later actual start
- **WHEN** Statistics is viewed on January 10
- **THEN** its current cycle is ongoing at Cycle Day 10 while the associated period duration is 5 days

#### Scenario: Period still ongoing
- **GIVEN** the latest period has no recorded end
- **WHEN** its current cycle is displayed
- **THEN** the cycle day and ongoing bleeding status are shown without a fabricated end or completed-cycle length

### Requirement: Open Calendar editing from cycle history
The system SHALL navigate from a tapped cycle history item to Calendar with that cycle's associated actual period selected and its populated editor already open. Statistics SHALL not contain period editing controls or its own editor.

#### Scenario: Open a completed cycle for editing
- **GIVEN** a completed cycle history item is displayed in Statistics
- **WHEN** the user taps it
- **THEN** Calendar becomes the active tab, displays the associated period's start month, and selects its start date
- **AND** the period's existing start and end dates are already open in Calendar's editor without another tap

#### Scenario: Open the ongoing cycle for editing
- **GIVEN** the current ongoing cycle is displayed in Statistics
- **WHEN** the user taps it
- **THEN** Calendar opens the associated actual period's editor, preserving its recorded end or ongoing state

#### Scenario: Edit an older start
- **GIVEN** a Statistics history tap has opened the selected period's editor on Calendar
- **WHEN** the user saves a valid changed start there and returns to Statistics
- **THEN** affected adjacent cycle lengths, averages, chart bars, predictions, and calendar indicators reflect the resulting actual history

#### Scenario: Requested period no longer exists
- **GIVEN** the associated period was deleted after its history item was displayed
- **WHEN** the user taps that stale item
- **THEN** Calendar explains that the record is unavailable and remains usable without opening a blank editor or creating a record

#### Scenario: Statistics remains a read-only view
- **WHEN** Statistics is displayed
- **THEN** it shows chart/history information and navigation actions without inline date fields, period-editing sheets, or period save/delete actions

### Requirement: Explain insufficient data
The system SHALL show appropriate empty or partial states for unavailable statistics without substituting configured prediction settings or generating records.

#### Scenario: No recorded starts
- **WHEN** Statistics is viewed without history
- **THEN** it explains how to begin recording, shows zero completed cycles, and does not show fabricated averages or chart bars

#### Scenario: No completed bleeding durations
- **GIVEN** no period has a recorded end
- **WHEN** Statistics is viewed
- **THEN** average period duration is unavailable rather than defaulting to the configured duration

### Requirement: Recalculate statistics after every mutation
The system SHALL recalculate eligible samples, counts, chart values, and history after actual records are created, updated, or deleted. Configuration changes SHALL not alter actual-history statistics.

#### Scenario: Delete an intermediate period
- **WHEN** the user confirms deletion of an intermediate period
- **THEN** the surrounding actual starts form the resulting longer interval and all affected statistics reflect it

#### Scenario: Modify cycle settings
- **WHEN** the user changes the configured cycle length or period duration
- **THEN** actual-history summary cards and chart data remain derived from records alone
