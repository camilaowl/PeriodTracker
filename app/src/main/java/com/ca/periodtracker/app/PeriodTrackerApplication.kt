package com.ca.periodtracker.app

import android.app.Application

/** One set of local repositories and the date source for every activity incarnation. */
class PeriodTrackerApplication : Application() {
    val container by lazy { AppContainer(this) }
}
