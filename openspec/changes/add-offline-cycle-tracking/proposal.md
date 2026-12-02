# Proposal: Offline Period Tracker

## Why

People need a private, dependable way to record menstrual dates and understand their cycle with minimal input and no account or connectivity. The app combines actual history with transparent, configurable estimates while clearly distinguishing predictions from recorded bleeding.

## What Changes

- Expand the existing tracking dashboard into Home, Calendar, Statistics, and Settings, accessible through a bottom bar with exactly four labeled tabs in that order. Launch directly into Home with default settings and an appropriate empty state.
- Provide one context-aware Home action with start/end date selection. Keep full period editing and confirmed deletion on Calendar; Statistics history taps navigate to Calendar with the selected cycle's associated period editor already open. Use inclusive end dates and complete-history validation.
- Show a compact monthly calendar with distinct recorded, predicted, fertile-window, ovulation, today, selection, and next-start indicators; actual records take priority.
- Calculate current cycle day, completed cycle history, independent recent cycle/period averages, and a six-cycle bar chart. Show the ongoing cycle separately and never fabricate missing history.
- Predict from exactly three locally configured values: period duration (5 days), cycle length (28 days), and luteal phase duration (14 days). Generate estimates from the first actual start; historical averages never overwrite configuration.
- Keep overdue cycles anchored to the last actual start; label estimates and uncertainty clearly and explain that estimated ovulation/fertility is neither medically confirmed nor reliable contraception.
- Store actual dates as `YYYY-MM-DD` and settings locally, preserving existing records through migration. Derive statistics and predictions dynamically and refresh every affected screen after changes.
- Use a minimalist pink/turquoise interface with accessible controls and non-color calendar cues. Keep all functionality offline, with no accounts, backend, networking, cloud sync/backup, analytics, or tracking.

## MVP Exclusions

No introductory setup flow; users record their first period on Home or Calendar and change parameters in Settings. No notifications/reminders, symptoms, moods, bleeding intensity, sexual activity, temperature, pregnancy tracking, medical recommendations, export/import, subscriptions, or monetization.

## Capabilities

### New Capabilities
- `home-overview`: Four-tab navigation, cycle overview, accessible progress, empty states, and the context-aware period action.
- `calendar-view`: Monthly exploration, date indicators, day details, and contextual period actions.
- `cycle-statistics`: Recent averages, six-cycle chart, completed and ongoing cycle history, and navigation to the selected period's preopened editor on Calendar.
- `cycle-settings`: Exactly three validated, persistent parameters with immediate effect on predictions.
- `period-history`: Actual period recording, inclusive date semantics, history validation, editing, deletion, and durable storage.
- `cycle-estimates`: Deterministic cycle calculations and configured calendar estimates, with overdue and uncertainty behavior.
- `local-data-privacy`: Offline operation and app-private local data without accounts, requests, tracking, or backup exposure.

### Modified Capabilities

None. These capabilities remain additions because no main specs have been published yet.

## Impact

- Reorganizes the single-module Compose/MVI tracking flow into feature/home, feature/calendar, feature/stats, and feature/settings, each with its own presentation contract and ViewModel. Shared repositories, validation, and calculations move into core packages; the full period editor belongs to feature/calendar/presentation/components/periodeditor.
- Provides theme and navigation through root Compose CompositionLocals and adds an app-owned four-tab bottom navigation shell with restorable destination state.
- Updates Room storage with a non-destructive migration from epoch-day dates to date strings plus a local settings record.
- Replaces the old average-based predictor and variability-expanded window with the exact configured formulas; a single start now supports prediction.
- Extends unit, Room migration, ViewModel, Compose, accessibility, and offline/privacy verification to the expanded product.
- Retains the completed baseline tasks as historical delivery evidence and adds unchecked tasks for the revised scope; planning completion does not mean the new implementation is complete.
