# Spec Delta

## Purpose

Turn recorded period starts into understandable cycle statistics and cautious calendar estimates without presenting them as confirmed biological events.

## ADDED Requirements

### Requirement: Calculate cycle lengths
The system SHALL define a cycle length as the number of calendar days from one recorded period start date to the next recorded period start date.

#### Scenario: Consecutive period starts
- **GIVEN** two periods start on January 1 and January 29
- **WHEN** the system derives cycle history
- **THEN** it records a cycle length of 28 days

#### Scenario: History changes
- **GIVEN** derived cycle lengths are displayed
- **WHEN** the user adds, edits, or deletes a period entry
- **THEN** the system recalculates the cycle lengths from the resulting chronological start dates

### Requirement: Show the recent average cycle length
The system SHALL show the rounded arithmetic mean of up to the six most recent derived cycle lengths and disclose how many cycles contributed to it.

#### Scenario: More than six cycles are available
- **GIVEN** at least seven derived cycle lengths are available
- **WHEN** the average is calculated
- **THEN** the system uses only the six most recent cycle lengths

#### Scenario: Fewer than six cycles are available
- **GIVEN** between one and five derived cycle lengths are available
- **WHEN** the average is calculated
- **THEN** the system uses every available cycle and labels the result with that sample count

#### Scenario: No completed cycle interval
- **GIVEN** fewer than two period start dates are recorded
- **WHEN** the user views cycle insights
- **THEN** the system explains that another period start is needed and does not display an average cycle length

### Requirement: Estimate the next period start
The system SHALL estimate the next period start by adding the rounded recent average cycle length to the most recent recorded period start date.

#### Scenario: Next start is in the future
- **GIVEN** an average cycle length and latest period start are available
- **WHEN** the calculated date is today or later
- **THEN** the system displays that date as an estimated next period start

#### Scenario: Estimated start has passed
- **GIVEN** the calculated next period start is before today and no newer period has been recorded
- **WHEN** the user views cycle insights
- **THEN** the system marks the estimate as passed or late and does not invent a subsequent cycle start

#### Scenario: Insufficient history
- **GIVEN** no derived cycle length is available
- **WHEN** the user views cycle insights
- **THEN** the system does not predict the next period and explains what history is needed

### Requirement: Estimate ovulation from period history
The system SHALL present calendar-derived ovulation only as an estimate calculated 14 days before the estimated next period start.

#### Scenario: Ovulation estimate is available
- **GIVEN** an estimated next period start is available
- **WHEN** the user views cycle insights
- **THEN** the system displays the date 14 calendar days earlier as the estimated ovulation date

#### Scenario: Ovulation estimate is unavailable
- **GIVEN** the next period start cannot be estimated
- **WHEN** the user views cycle insights
- **THEN** the system does not display an ovulation date and explains that more period history is required

### Requirement: Show a possible fertile window
The system SHALL show a possible fertile window that accounts for sperm and egg viability plus the observed variation in the recent cycle lengths used for prediction.

#### Scenario: Stable or single-interval history
- **GIVEN** recent cycle lengths are available
- **WHEN** the system calculates the possible fertile window
- **THEN** the window starts five days before the earliest ovulation estimate and ends one day after the latest ovulation estimate derived from those cycle lengths

#### Scenario: Variable cycle history
- **GIVEN** the longest recent cycle differs from the shortest recent cycle
- **WHEN** the system calculates the possible fertile window
- **THEN** the displayed window expands from the earliest date implied by the shortest cycle through the latest date implied by the longest cycle

#### Scenario: No prediction history
- **GIVEN** no derived cycle length is available
- **WHEN** the user views cycle insights
- **THEN** the system does not display a possible fertile window

### Requirement: Communicate prediction limits
The system SHALL clearly state that period-date estimates cannot confirm ovulation and must not be used for contraception or medical diagnosis.

#### Scenario: Estimates are displayed
- **WHEN** the user views a next-period, ovulation, or possible-fertile-window estimate
- **THEN** the estimate is visibly labeled and accompanied by the limitation and safety notice

#### Scenario: Limited history
- **GIVEN** fewer than three derived cycle lengths contributed to an estimate
- **WHEN** the user views cycle insights
- **THEN** the system identifies the estimate as based on limited history

#### Scenario: Highly variable history
- **GIVEN** the recent longest cycle exceeds the recent shortest cycle by more than seven days
- **WHEN** the user views cycle insights
- **THEN** the system highlights that variable cycles make calendar estimates less reliable

#### Scenario: Calendar day status
- **WHEN** the system presents dates outside the possible fertile window
- **THEN** it does not label those dates as safe, infertile, or pregnancy-free
