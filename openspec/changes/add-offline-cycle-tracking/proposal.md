# Proposal

## Why

People need a private, dependable way to record period dates and understand their cycle without creating an account or sending sensitive health data off-device. The app should turn that history into transparent estimates while making clear that period dates alone cannot confirm ovulation or provide contraception guidance.

## What Changes

- Replace the sample screen with an offline period tracker that lets the user record, edit, and delete period start and end dates and review their history.
- Persist all period data locally on the device and prevent network access and cloud backup of the health records.
- Calculate cycle lengths from consecutive period start dates and show an average based on recent usable cycles.
- Estimate the next period start, an ovulation date, and a possible fertile window from the recorded cycle history.
- Label all predictions as estimates, expose insufficient or variable-history states, and state that the estimates must not be used as contraception or medical diagnosis.
- Add automated coverage for date validation, cycle calculations, prediction boundaries, persistence, privacy configuration, and the main Compose flows.

## Capabilities

### New Capabilities
- `period-history`: Record, validate, edit, delete, persist, and display period start and end dates.
- `cycle-estimates`: Derive cycle statistics and clearly qualified next-period, ovulation, and possible-fertile-window estimates from period history.
- `local-data-privacy`: Keep sensitive period records usable offline and confined to local app storage without network or cloud-backup exposure.

### Modified Capabilities

None.

## Impact

- Replaces the placeholder `MainActivity` experience with a Compose-based tracking and history flow.
- Adds local persistence and presentation/domain layers to the currently minimal app module.
- Changes Android application and backup configuration to enforce the offline-only privacy boundary.
- Adds local unit tests and Android/Compose integration tests; no remote API or account system is introduced.
