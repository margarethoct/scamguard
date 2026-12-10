package com.scamguard.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scamguard.app.data.BreachQuery
import com.scamguard.app.data.BreachRepository
import com.scamguard.app.data.BreachResult
import com.scamguard.app.data.ExternalResult
import com.scamguard.app.data.SecurityRepository
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class OnlineInput(val value: String, val domain: Boolean, val row: Deferred<Long?>)

sealed interface CheckState {
    data object Idle : CheckState
    data object Loading : CheckState
    data class UrlOrDomain(val result: ExternalResult) : CheckState
    data class Password(val result: BreachResult) : CheckState
}

class ExternalCheckModel : ViewModel() {
    private val api = SecurityRepository.instance
    var input: OnlineInput? = null
    var attempts = 0
        private set
    val state = MutableStateFlow<CheckState>(CheckState.Idle)

    fun runOnline(save: suspend (Long, ExternalResult) -> Unit) {
        val request = input ?: return
        if (state.value == CheckState.Loading || attempts >= 2) return
        attempts++
        state.value = CheckState.Loading
        viewModelScope.launch {
            val result = api.inspect(request.value, request.domain)
            state.value = CheckState.UrlOrDomain(result)
            request.row.await()?.let { save(it, result) }
        }
    }

    fun runBreach(query: BreachQuery) {
        if (state.value != CheckState.Idle) return
        state.value = CheckState.Loading
        viewModelScope.launch {
            state.value = CheckState.Password(BreachRepository().check(query))
        }
    }
}
