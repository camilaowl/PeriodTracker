# Spec Delta

## Purpose

Provide a reliable local history of period start and end dates that the user can maintain as the source for cycle insights.

## ADDED Requirements

### Requirement: Record a period
The system SHALL let the user save a period with a required start date and an optional end date, using calendar dates without time-of-day semantics.

#### Scenario: Save a completed period
- **GIVEN** the user selects a start date and an end date on or after it
- **WHEN** the user saves the entry
- **THEN** the system stores the completed period and displays it in history

#### Scenario: Save an ongoing period
- **GIVEN** the user selects a start date and leaves the end date unset
- **WHEN** the user saves the entry
- **THEN** the system stores the period as ongoing and displays that state in history

#### Scenario: Finish an ongoing period
- **GIVEN** an ongoing period exists
- **WHEN** the user records a valid end date for it
- **THEN** the system updates the same entry to a completed period

### Requirement: Validate period dates
The system SHALL reject period entries whose dates are impossible, future-dated, overlapping, or inconsistent with the user's existing history.

#### Scenario: End precedes start
- **WHEN** the user attempts to save an end date before the start date
- **THEN** the system keeps the form open, explains the error, and does not change history

#### Scenario: Future date
- **WHEN** the user attempts to save a start or end date after the device's current local date
- **THEN** the system explains that future period dates cannot be recorded and does not change history

#### Scenario: Overlapping entries
- **GIVEN** a saved period already covers one or more selected dates
- **WHEN** the user attempts to save another period that overlaps it
- **THEN** the system explains the conflict and does not change history

#### Scenario: Second ongoing period
- **GIVEN** an ongoing period already exists
- **WHEN** the user attempts to save another ongoing period
- **THEN** the system directs the user to finish or edit the existing entry and does not create a second ongoing period

### Requirement: Maintain period history
The system SHALL let the user review, edit, and delete saved period entries while preserving validation across the resulting history.

#### Scenario: Review history
- **GIVEN** one or more periods are saved
- **WHEN** the user opens period history
- **THEN** the system lists entries newest first with start date, end date or ongoing status, and bleeding duration when known

#### Scenario: Edit an entry
- **GIVEN** a saved period exists
- **WHEN** the user saves valid changes to its dates
- **THEN** the system updates that entry and refreshes all derived cycle information

#### Scenario: Invalid edit
- **GIVEN** a saved period exists
- **WHEN** the user attempts an edit that would make the history invalid
- **THEN** the system explains the error and preserves the last valid entry

#### Scenario: Delete an entry
- **GIVEN** a saved period exists
- **WHEN** the user confirms deletion
- **THEN** the system removes that entry and refreshes all derived cycle information

### Requirement: Preserve history across app restarts
The system SHALL retain valid period entries after the app process or device is restarted.

#### Scenario: Reopen the app
- **GIVEN** the user previously saved period entries
- **WHEN** the app is opened in a later session
- **THEN** the same entries are available without requiring an account or network connection
