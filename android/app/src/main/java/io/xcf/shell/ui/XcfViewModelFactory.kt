package io.xcf.shell.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.xcf.shell.data.AppContainer
import io.xcf.shell.ui.detail.DetailViewModel
import io.xcf.shell.ui.explore.ExploreViewModel
import io.xcf.shell.ui.favorites.FavoritesViewModel
import io.xcf.shell.ui.home.HomeViewModel
import io.xcf.shell.ui.settings.SettingsViewModel

class XcfViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(container.repository) as T
            modelClass.isAssignableFrom(DetailViewModel::class.java) ->
                DetailViewModel(container.repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container.repository, container.settings) as T
            modelClass.isAssignableFrom(FavoritesViewModel::class.java) ->
                FavoritesViewModel(container.repository) as T
            modelClass.isAssignableFrom(ExploreViewModel::class.java) ->
                ExploreViewModel(container.repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
