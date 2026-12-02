package com.ca.periodtracker.app

import com.ca.periodtracker.core.domain.CurrentDateSource
import org.koin.dsl.module

val appModule = module {
    single { CurrentDateSource() }
}
