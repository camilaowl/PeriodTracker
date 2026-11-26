# Spec Delta

## Purpose

Protect sensitive menstrual history by keeping every core function and stored record on the user's device without accounts, networking, or backups.

## ADDED Requirements

### Requirement: Operate fully offline
The system SHALL provide period entry, history, cycle calculations, and estimates without an internet connection.

#### Scenario: Use with no connectivity
- **GIVEN** the device has no Wi-Fi or mobile data connection
- **WHEN** the user records or reviews period information
- **THEN** every core feature remains available and behaves the same as when connectivity exists

#### Scenario: First launch offline
- **GIVEN** the app has never been opened and the device is offline
- **WHEN** the user launches the app
- **THEN** the user can begin recording periods without sign-in, activation, or downloaded content

### Requirement: Make no network requests
The system SHALL neither request Android network permissions nor initiate network communication for application behavior, telemetry, advertising, or data synchronization.

#### Scenario: Installed application permissions
- **WHEN** the installed application's declared permissions are inspected
- **THEN** no internet or network-state permission is present

#### Scenario: Use any feature
- **WHEN** the user interacts with any tracking or insight feature
- **THEN** the app does not transmit period data or other usage data to a remote service

### Requirement: Store period data only in private local storage
The system SHALL keep period records and derived cycle information in app-private storage accessible without an account.

#### Scenario: Save sensitive data
- **WHEN** the user saves or edits a period entry
- **THEN** the information is persisted only in the app's private on-device data area

#### Scenario: Clear application data
- **GIVEN** period records exist
- **WHEN** the user clears the app's data or uninstalls it
- **THEN** the app retains no independently synchronized copy from which to restore those records

### Requirement: Exclude health records from backup and transfer
The system SHALL disable Android cloud backup and device-transfer extraction for the app's private data.

#### Scenario: Android backup evaluates the app
- **GIVEN** period records exist on the device
- **WHEN** Android performs cloud backup or device-transfer extraction
- **THEN** the app's period records and local database are excluded

#### Scenario: Reinstall after removal
- **GIVEN** the user uninstalled the app after recording period data
- **WHEN** the user installs it again
- **THEN** no prior period record is automatically restored by the app or Android backup
