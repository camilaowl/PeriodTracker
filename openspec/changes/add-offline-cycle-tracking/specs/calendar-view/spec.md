# Spec Delta

## Purpose

Let users explore actual menstrual history and clearly labeled estimates on a compact monthly calendar and maintain records from selected-day details.

## ADDED Requirements

### Requirement: Navigate a monthly calendar
The system SHALL display an interactive monthly calendar with previous/next month navigation and a Today shortcut. Today's date SHALL be selected on the first Calendar visit.

#### Scenario: Initial calendar view
- **WHEN** Calendar is first opened
- **THEN** the current month is displayed, today is selected, and its summary is visible below the calendar

#### Scenario: Browse and return
- **GIVEN** the user has browsed another month
- **WHEN** the user selects Today
- **THEN** the current month is displayed and today's date is selected

#### Scenario: Navigate a year boundary
- **WHEN** the user advances from December to the next month or returns from January to the previous month
- **THEN** the month and year change correctly and the calendar displays the actual dates for that month

### Requirement: Distinguish calendar indicators
The system SHALL distinguish recorded menstrual days (solid pink), predicted menstrual days (light pink), estimated fertile days (light turquoise), estimated ovulation (turquoise outline or dedicated indicator), today, selected day, and predicted next period start (dedicated start indicator).

#### Scenario: Estimate indicators
- **GIVEN** a January 1, 2026 start and default settings
- **WHEN** January and February are viewed
- **THEN** January 9–15 carry estimated fertile indicators, January 14 has an ovulation indicator, and January 29–February 2 carry predicted menstrual indicators
- **AND** January 29 has the predicted-start indicator

#### Scenario: Multiple attributes on one date
- **GIVEN** today is selected and also has a period or prediction indicator
- **WHEN** the date is rendered
- **THEN** today and selection are independently recognizable alongside its applicable period status

### Requirement: Prioritize actual records
The system SHALL prioritize actual menstrual intervals over conflicting prediction indicators, keep predicted dates out of actual history, and render an ongoing period only from its recorded start through today without inventing an end date.

#### Scenario: Actual record overlaps an estimate
- **GIVEN** a date has both an actual menstrual record and a derived prediction
- **WHEN** the calendar renders that date
- **THEN** its primary menstrual indicator and day details identify actual menstruation
- **AND** no conflicting estimate is presented as a confirmed record

#### Scenario: Open-ended record
- **GIVEN** an ongoing period started three days ago
- **WHEN** Calendar is viewed
- **THEN** its dates through today show ongoing menstruation
- **AND** dates after today are not marked as actual bleeding and the stored end stays absent

### Requirement: Explain selected-day details
The system SHALL open a bottom sheet when a day is tapped, containing its date, cycle day when available, menstrual status, and applicable prediction information. It SHALL also show a compact selected-day summary and relevant cycle information below the calendar.

#### Scenario: Date inside a completed cycle
- **GIVEN** actual starts exist on January 1 and January 29
- **WHEN** the user taps January 28
- **THEN** the sheet shows January 28 and Cycle Day 28 for the cycle beginning January 1

#### Scenario: Date before all actual history
- **WHEN** the user selects a date before the earliest recorded start
- **THEN** its date and known status are shown without inventing a cycle day

#### Scenario: Estimated future date
- **WHEN** the user taps a predicted date
- **THEN** the sheet identifies its prediction as estimated and includes applicable uncertainty and fertility limitations
- **AND** it does not treat a predicted start as an actual cycle boundary

### Requirement: Offer only relevant record actions
The system SHALL offer record start, record end, edit period dates, or delete period according to the selected date and existing records. Actual recording SHALL be unavailable for future dates; selected past dates SHALL prefill the corresponding recording action.

#### Scenario: Unrecorded past date
- **GIVEN** no ongoing period conflicts with a start on the selected past date
- **WHEN** its details are opened
- **THEN** Record period start is available with that date preselected
- **AND** saving still validates the complete history

#### Scenario: Finish an ongoing period
- **GIVEN** an ongoing period exists and the selected date is between its start and today
- **WHEN** the user chooses Record period end
- **THEN** the editor targets that ongoing record with the selected inclusive end date

#### Scenario: Existing record
- **WHEN** a date belonging to an actual period is selected
- **THEN** its associated period can be edited or deleted
- **AND** editing allows changes to both start and end dates, including an unrecorded end where valid

#### Scenario: Future date
- **WHEN** the user selects a date after today
- **THEN** details and predictions remain viewable
- **AND** actual period recording is unavailable

#### Scenario: Conflicting active period
- **GIVEN** a period remains ongoing
- **WHEN** the user attempts to record a later period start
- **THEN** the flow requires resolving the existing end date before the new start can be saved
- **AND** it does not silently close that period

### Requirement: Confirm deletion
The system SHALL require explicit confirmation before deleting a period from Calendar and SHALL preserve records when deletion is canceled.

#### Scenario: Delete canceled
- **WHEN** the user requests deletion and then cancels
- **THEN** the period, calendar indicators, and calculations remain unchanged

#### Scenario: Delete confirmed
- **WHEN** the user confirms deletion
- **THEN** the period is removed and affected indicators, day details, Home, and Statistics are recalculated

### Requirement: Preopen a period requested from Statistics
The system SHALL handle a Statistics history edit request by selecting Calendar, resolving the requested actual period, displaying and selecting its start date, and opening its populated editor. It SHALL apply each request once and keep ordinary Calendar visits independent of consumed requests.

#### Scenario: Calendar already has another selection
- **GIVEN** Calendar previously displayed a different date or period
- **WHEN** a Statistics history item requests editing an existing period
- **THEN** the existing Calendar tab displays the requested period's start month and selected start date
- **AND** its full start/end editor opens with that period's actual dates instead of the previous selection

#### Scenario: Dismiss and revisit Calendar
- **GIVEN** a Statistics request opened a period editor and the user dismissed or saved it
- **WHEN** the UI recomposes or the user leaves and returns through the Calendar tab
- **THEN** the consumed request does not reopen the editor

#### Scenario: Tap the same history item again
- **GIVEN** a previous edit request for a period was consumed
- **WHEN** the user explicitly taps that period's history item again in Statistics
- **THEN** a new request opens the populated editor again

#### Scenario: Recreate while editor is open
- **GIVEN** a valid requested period editor is still open
- **WHEN** the app is recreated
- **THEN** the editor's appropriate in-progress state is restored without duplicating the request or changing stored records

#### Scenario: Missing requested record
- **WHEN** the requested actual period cannot be found in current history
- **THEN** Calendar shows an unavailable-record message and remains usable without inventing an entry

### Requirement: Provide a compact accessible legend
The system SHALL show a calendar color legend and pair color states with shapes, symbols, text, or accessible descriptions. Below-calendar information SHALL focus on the selected day without repeating the full Home overview.

#### Scenario: Calendar without color cues
- **WHEN** a user explores dates using assistive technology or without distinguishing colors
- **THEN** recorded, predicted, fertile, ovulation, today, selected, and predicted-start states remain distinguishable
- **AND** the legend explains those states

### Requirement: Keep projections anchored to actual history
The system SHALL display only the latest actual cycle's estimated ovulation/fertile window and its next predicted period. It SHALL not populate browsed months with recursively invented cycles.

#### Scenario: Browse far beyond the next prediction
- **GIVEN** no new actual start has been recorded
- **WHEN** the user browses later months
- **THEN** no additional repeated menstrual or fertile predictions are fabricated
- **AND** the original passed prediction, where displayed, is marked uncertain
