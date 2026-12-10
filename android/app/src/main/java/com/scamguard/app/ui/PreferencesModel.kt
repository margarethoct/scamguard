package com.scamguard.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scamguard.app.data.Appearance
import com.scamguard.app.data.ScanRepository
import com.scamguard.app.data.PreferenceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PreferencesModel(app: Application) : AndroidViewModel(app) {
    private val repository = PreferenceRepository(app)
    val settings = repository.values.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun finishIntroduction() { viewModelScope.launch { repository.welcome() } }
    fun setAppearance(value: Appearance) { viewModelScope.launch { repository.appearance(value) } }
    fun setHistory(enabled: Boolean) { viewModelScope.launch { ScanRepository.from(getApplication<Application>()).setEnabled(enabled) } }
}
