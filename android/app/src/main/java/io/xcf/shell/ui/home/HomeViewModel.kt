package io.xcf.shell.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.xcf.shell.data.XcfRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val cursor: String = "",
    val hasMore: Boolean = false,
)

class HomeViewModel(private val repository: XcfRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val recipes = repository.recipes
    val searchResults = repository.searchResults
    val searching = repository.searching
    val recentSearches = repository.recentSearches()

    init {
        refresh()
    }

    fun refresh() {
        if (_uiState.value.loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, refreshing = true, error = null) }
            runCatching { repository.refresh("", 20) }
                .onSuccess { page -> _uiState.update { it.copy(cursor = page.cursor, hasMore = page.hasMore) } }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "加载失败") } }
            _uiState.update { it.copy(loading = false, refreshing = false) }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.loading || !state.hasMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            runCatching { repository.refresh(state.cursor, 20) }
                .onSuccess { page -> _uiState.update { it.copy(cursor = page.cursor, hasMore = page.hasMore) } }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "加载更多失败") } }
            _uiState.update { it.copy(loading = false) }
        }
    }

    fun setQuery(value: String) {
        _query.value = value
        if (value.trim().isEmpty()) repository.clearSearch()
    }

    fun commitSearch() {
        val keyword = _query.value.trim()
        if (keyword.isEmpty()) {
            repository.clearSearch()
            return
        }
        viewModelScope.launch {
            repository.beginSearch()
            runCatching { repository.search(keyword) }
                .onSuccess { repository.rememberSearch(keyword) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "搜索失败") } }
        }
    }
}
