package com.ca.periodtracker.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.ca.periodtracker.core.navigation.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppNavigationViewModel(private val saved: SavedStateHandle) : ViewModel(), Navigator {
    private val mutableState = MutableStateFlow(NavigationState(
        tab = saved.get<String>("tab")?.let(MainTab::valueOf) ?: MainTab.Home,
        editRequest = saved.get<Long>("edit.period")?.let { CalendarEditRequest(it, saved["edit.token"] ?: 0L) },
    ))
    override val state = mutableState.asStateFlow()
    override fun navigate(tab: MainTab) {
        if (state.value.tab != tab) setState(NavigationState(tab))
    }
    override fun editPeriod(periodId: Long) {
        val token = (saved.get<Long>("request.sequence") ?: 0L) + 1
        saved["request.sequence"] = token
        setState(NavigationState(MainTab.Calendar, CalendarEditRequest(periodId, token)))
    }
    override fun consumeEditRequest(token: Long) {
        if (state.value.editRequest?.token == token) setState(state.value.copy(editRequest = null))
    }
    override fun back() { navigate(MainTab.Home) }
    private fun setState(state: NavigationState) {
        saved["tab"] = state.tab.name
        saved["edit.period"] = state.editRequest?.periodId
        saved["edit.token"] = state.editRequest?.token
        mutableState.value = state
    }
}
