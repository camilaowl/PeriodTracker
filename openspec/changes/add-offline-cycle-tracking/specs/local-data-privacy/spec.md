# Spec Delta

## Purpose

Keep all menstrual records, configuration, and application behavior on the device, with every core screen available offline and no remote copies or tracking paths.

## ADDED Requirements

### Requirement: Operate fully offline
The system SHALL provide Home, Calendar, Statistics, Settings, actual period maintenance, and all calculations without any network connection, including on first launch.

#### Scenario: First launch offline
- **GIVEN** the app has never been opened and the device is offline
- **WHEN** it launches
- **THEN** Home and all other tabs are available immediately using local default settings
- **AND** the user can record a period without sign-in, activation, downloaded content, or an introductory setup flow

#### Scenario: Complete core flow offline
- **GIVEN** no Wi-Fi or mobile data is available
- **WHEN** the user records, finishes, edits, or deletes a period, browses Calendar and Statistics, or modifies Settings
- **THEN** every core function behaves as it would with connectivity

### Requirement: Make no network requests
The system SHALL neither request Android internet or network-state permissions nor initiate network communication for any application behavior. It SHALL have no backend, account/authentication flow, cloud synchronization, analytics, advertising, or third-party tracking.

#### Scenario: Installed permissions
- **WHEN** the merged release manifest or installed application permissions are inspected
- **THEN** no internet or network-state permission is present

#### Scenario: Use any destination
- **WHEN** the user interacts with any screen or period editor
- **THEN** no menstrual data, settings, usage data, or diagnostics are transmitted to a remote service

### Requirement: Persist only actual records and configuration locally
The system SHALL keep actual menstrual records and the three configured values in app-private on-device storage. Cycle information, statistics, and predictions SHALL be derived dynamically rather than stored as separate persistent entities.

#### Scenario: Save records and settings
- **WHEN** the user saves valid actual dates or configured values
- **THEN** they are persisted only in the app's private on-device data area

#### Scenario: View a prediction
- **WHEN** the application calculates a predicted period or fertile window
- **THEN** that result does not create or change any actual menstrual record or persistent prediction entity

#### Scenario: Clear data or uninstall
- **GIVEN** actual records and custom settings exist
- **WHEN** the user clears app data or uninstalls the app
- **THEN** the app retains no independently synchronized copy from which to restore them

### Requirement: Exclude private data from backup and transfer
The system SHALL disable Android cloud backup and device-transfer extraction for its private data, including the period database and user settings.

#### Scenario: Backup or transfer evaluates the app
- **GIVEN** actual records and settings exist
- **WHEN** Android performs cloud backup or device-transfer extraction
- **THEN** all app-private records and settings are excluded

#### Scenario: Reinstall after removal
- **GIVEN** the app was uninstalled after recording periods and changing settings
- **WHEN** the user reinstalls and launches it
- **THEN** no prior records or custom values are restored and the app opens Home with local defaults and empty history

### Requirement: Keep the initial feature scope minimal
The system SHALL omit notifications/reminders, symptom/mood/intensity/sexual-activity/temperature/pregnancy tracking, medical recommendations, data export/import, subscriptions, and monetization from the initial version.

#### Scenario: Inspect available product actions
- **WHEN** the user explores all four destinations and their sheets
- **THEN** only period maintenance, cycle/calendar information, statistics, and the three settings are offered
- **AND** no excluded feature or additional configuration flow is exposed
