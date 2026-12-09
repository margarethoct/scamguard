package com.scamguard.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scamguard.app.data.HealthRepository
import com.scamguard.app.data.ServiceStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ConnectionState {
    data object LocalAccessDenied : ConnectionState
    data object Idle : ConnectionState
    data object Checking : ConnectionState
    data class Result(val status: ServiceStatus) : ConnectionState
}

class ConnectionViewModel(
    private val repository: HealthRepository = HealthRepository.instance
) : ViewModel() {
    private val mutableState = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    val state = mutableState.asStateFlow()

    fun localAccessDenied() {
        mutableState.value = ConnectionState.LocalAccessDenied
    }

    fun check() {
        if (mutableState.value == ConnectionState.Checking) return
        mutableState.value = ConnectionState.Checking
        viewModelScope.launch {
            mutableState.value = ConnectionState.Result(repository.check())
        }
    }
}
