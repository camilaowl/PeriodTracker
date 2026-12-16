---
name: compose-data
description: >-
  Connect Compose features to existing Kotlin domain models, repository flows, suspend operations, Room and DataStore. Use when tracing UI data, mapping storage results or deciding where validation and persistence belong.
---

# Compose data

Follow the [working agreement](../compose/SKILL.md#working-agreement) and [verification](../compose/SKILL.md#verification). Start with the displayed value or user action. Inspect the repository interface, implementation and DI binding before deciding data work is needed. If the current API provides the requested behavior, limit changes to presentation.

## Locate the source of truth

| Period Tracker module | Use it for |
| --- | --- |
| `:core-domain` | Models, repository interfaces, `GetTwoWeeksDayInfo`, `CycleCalculator`, `PeriodRecordValidator` and `CurrentDateSource`. Check both `com.ca.domain` and `com.ca.periodtracker.core.domain`. |
| `:core-data` | `CalendarRepositoryImpl` and `SettingsRepositoryImpl` coordinate reads, writes and storage. `com.ca.di.dataModule` binds repository interfaces. |
| `:core-database` | Room 3 database, `PeriodDao`, entity mapping, provider, migrations and `databaseModule`. |
| `:core-datastore` | `Preferencies`, existing keys, preference defaults and `dataStoreModule`. |
| `:app` | Presentation, resources and application wiring. ViewModels consume domain operations. |

## Select an existing operation

- For ongoing data, use the appropriate repository flow, such as `currentCycle()`, `prediction()`, `observePeriods()` or `userPreferencies()`. For a one-time read or write, use the matching suspend method. Check its implementation for availability. Keep the project's actual method names.
- Reuse domain calculations and validation. For example, the injected use case `getTwoWeeksDayInfo(dateSource.today)` combines records, preferences and the current date. Avoid recalculating those days in a calendar item or starting a separate clock. Preserve local calendar dates, time-zone conversions and the distinction between recorded and estimated values.
- Shape results in the [ViewModel's state pipeline](../compose-architecture/SKILL.md#generate-the-viewmodel). Combine independently changing data, use the appropriate initial values and let a successful write propagate through observation. Keep one-time writes out of flow transformations and composable bodies.
- Keep business decisions out of formatting code. Preserve absent data, validation errors and storage failures as distinct outcomes. Keep existing exception and cancellation behavior. Do not silently replace a failure with an empty list, a zero or a new record.

## If the request reaches storage

- Follow `CalendarRepositoryImpl.save` for validation and transaction ownership. Preserve ID handling and the existing `withWriteTransaction` boundary. Keep entity conversions near storage. Do not expose DAOs or database entities to composables.
- For settings, follow `SettingsRepositoryImpl` into `Preferencies`. Reuse the injected DataStore instance and existing keys, defaults and write operations. Check the observation after an edit. Do not create a second store per screen.
- Treat schema, migration, persistence-format and public contract changes as separate decisions requiring the approved scope. Never reset storage to satisfy a UI task.
- In a multiplatform project, verify the existing storage APIs across the configured targets. Keep paths, drivers and host construction in the appropriate [platform source sets](../compose-platform/SKILL.md). If the project already uses paging or a network layer, preserve its cache, cancellation, refresh and failure behavior. Keep transport types out of Content.
