# Spec Delta

## Purpose

Maintain actual menstrual period dates as the durable source of truth for every screen while validating the entire history and allowing corrections without invented records.

## ADDED Requirements

### Requirement: Record minimal date-only periods
The system SHALL store each actual menstrual period with a unique identifier, required start date, and nullable inclusive end date. Persistent dates SHALL use YYYY-MM-DD without time-of-day or timezone semantics; a null end SHALL mean the end has not been recorded.

#### Scenario: Save a completed period
- **WHEN** the user confirms valid start and end dates
- **THEN** one identified period is saved with exactly those dates and is available to Home, Calendar, and Statistics

#### Scenario: Save an ongoing period
- **WHEN** the user confirms a valid start without an end
- **THEN** the period is stored as ongoing with a null end rather than a configured or predicted end

#### Scenario: Finish an ongoing period
- **GIVEN** an ongoing period exists
- **WHEN** the user confirms a valid last bleeding date
- **THEN** that same record is updated with an inclusive end and keeps its identifier

### Requirement: Reject future or reversed dates
The system SHALL reject actual starts or ends after today's local date and reject ends before starts. Future dates SHALL be unavailable in actual-record date pickers, and mutation validation SHALL enforce the same rules.

#### Scenario: End before start
- **WHEN** the user submits an end before the selected start
- **THEN** the editor stays open with an error, entered values remain available for correction, and stored history is unchanged

#### Scenario: Future start or end
- **WHEN** a future start or end is submitted by any recording or editing flow
- **THEN** the value is rejected and stored history is unchanged

#### Scenario: Current day and same-day interval
- **WHEN** the user saves today as both start and end without another conflicting record
- **THEN** the period is accepted as a one-day actual period

### Requirement: Reject duplicate starts and overlapping intervals
The system SHALL reject duplicate actual start dates and any shared bleeding day between records, treating both period boundaries as inclusive. A candidate edit SHALL exclude its own record from conflict checks but SHALL validate against every other record.

#### Scenario: Duplicate start
- **GIVEN** a saved record starts January 1
- **WHEN** another record with a January 1 start is submitted
- **THEN** it is rejected without modifying either record

#### Scenario: Shared inclusive boundary
- **GIVEN** one period spans January 1–5
- **WHEN** another period spanning January 5–8 is submitted
- **THEN** the overlap on January 5 is rejected

#### Scenario: Adjacent non-overlapping records
- **GIVEN** one completed period spans January 1–5
- **WHEN** another otherwise valid period starts January 6
- **THEN** it is accepted because no bleeding day is shared

#### Scenario: Edit without self-conflict
- **WHEN** a saved period's valid dates are resubmitted unchanged
- **THEN** its own dates do not cause a duplicate or overlap rejection

### Requirement: Allow only the latest period to remain ongoing
The system SHALL permit at most one null end, belonging to the most recent actual start. A new later period SHALL require explicit resolution of any ongoing earlier period's end before it can be saved; the system SHALL never silently close the earlier period.

#### Scenario: Second ongoing period
- **GIVEN** an ongoing period exists
- **WHEN** another ongoing period is submitted
- **THEN** no second record is saved and the user is directed to resolve the existing end

#### Scenario: Later completed period while an earlier one is ongoing
- **GIVEN** a January 1 period has no end
- **WHEN** a January 29–February 2 period is submitted
- **THEN** saving is blocked until the earlier end is explicitly recorded before January 29

#### Scenario: Historical period made ongoing
- **GIVEN** an older period and a later actual start exist
- **WHEN** the user removes the older period's end
- **THEN** the invalid resulting history is rejected

#### Scenario: Backdated completed insertion before an ongoing period
- **GIVEN** the latest period is ongoing
- **WHEN** an earlier completed period with no overlap is submitted
- **THEN** the earlier period is accepted and the latest record remains the only ongoing period

#### Scenario: Resolve and then start
- **GIVEN** an earlier ongoing period exists
- **WHEN** the user records its valid end and confirms a later non-overlapping start
- **THEN** the end and new start are saved as actual user-confirmed dates rather than inferred dates

### Requirement: Edit both period dates
The system SHALL let users view and modify a period's start and end in Calendar's editor. Statistics history SHALL navigate to that editor for the associated period. Valid edits SHALL retain its identifier and trigger recomputation of all affected cycles, statistics, estimates, and indicators.

#### Scenario: Edit historical start and end
- **WHEN** the user saves valid changes to both dates of a historical period
- **THEN** the same record reflects the changes and adjacent cycle intervals update from resulting actual starts

#### Scenario: Invalid reordered history
- **WHEN** an edit would create future dates, duplicate starts, overlap, or an ongoing record before another record
- **THEN** it is rejected and the last valid history remains intact

### Requirement: Confirm record deletion
The system SHALL require explicit user confirmation before deleting an actual period and SHALL refresh every derived value after a successful deletion.

#### Scenario: Cancel deletion
- **WHEN** the user dismisses or cancels a deletion confirmation
- **THEN** no actual or derived data changes

#### Scenario: Delete an intermediate record
- **WHEN** deletion of an intermediate period is confirmed
- **THEN** it is removed and its neighboring remaining starts determine the new completed interval

#### Scenario: Delete the only record
- **WHEN** deletion of the only actual period is confirmed
- **THEN** history becomes empty, predictions disappear, and appropriate empty states are displayed

### Requirement: Apply mutations consistently
The system SHALL validate and save each mutation against a consistent current history, preserving the complete last valid state on validation or storage failure. Successful writes SHALL propagate to all affected screens without a restart.

#### Scenario: Two conflicting saves
- **WHEN** competing saves would create duplicate or overlapping periods or multiple ongoing periods
- **THEN** the resulting stored history still satisfies all validation rules and a conflicting save is rejected

#### Scenario: Storage failure
- **WHEN** a record save fails
- **THEN** the user receives a relevant error, the editor remains available, and no partial invalid history is committed

### Requirement: Preserve actual history across restarts and upgrades
The system SHALL retain actual records without connectivity across app/process/device restarts and schema upgrades, preserving identifiers, exact local dates, and nullable end dates.

#### Scenario: Reopen offline
- **GIVEN** actual records were saved
- **WHEN** the app is reopened offline after a process or device restart
- **THEN** the same actual records are available without an account

#### Scenario: Upgrade existing date storage
- **GIVEN** records exist in the earlier application's date representation
- **WHEN** the revised application upgrades local storage
- **THEN** every identifier, actual calendar date, and missing end remains unchanged in meaning
- **AND** no history is cleared, shifted, or replaced by prediction values
