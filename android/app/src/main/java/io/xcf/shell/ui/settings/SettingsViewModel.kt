package io.xcf.shell.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.xcf.shell.data.SettingsStore
import io.xcf.shell.data.ThemeMode
import io.xcf.shell.data.XcfRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: XcfRepository,
    private val settings: SettingsStore,
) : ViewModel() {
    val themeMode = settings.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeMode.SYSTEM,
    )

    val showJank = settings.showJank.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false,
    )

    val engine: String = repository.engine
    val nativeAvailable: Boolean = repository.nativeAvailable

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setShowJank(enabled: Boolean) {
        viewModelScope.launch { settings.setShowJank(enabled) }
    }

    fun clearCache() {
        viewModelScope.launch { repository.clearCache() }
    }
}
