package io.xcf.shell.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.xcf.shell.data.XcfRepository
import kotlinx.coroutines.launch

class FavoritesViewModel(private val repository: XcfRepository) : ViewModel() {
    val favorites = repository.favorites

    fun remove(id: String) {
        viewModelScope.launch { repository.removeFavorite(id) }
    }
}
