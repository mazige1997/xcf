package io.xcf.shell.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.xcf.shell.data.DetailResult
import io.xcf.shell.data.XcfRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailViewModel(private val repository: XcfRepository) : ViewModel() {
    private val _detail = MutableStateFlow<DetailResult?>(null)
    val detail: StateFlow<DetailResult?> = _detail.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _copied = MutableStateFlow(false)
    val copied: StateFlow<Boolean> = _copied.asStateFlow()

    fun load(id: String, title: String, cover: String) {
        viewModelScope.launch {
            _loading.value = true
            _detail.value = runCatching { repository.detail(id, title, cover) }
                .getOrElse { DetailResult(status = "error", message = it.message ?: "详情加载失败") }
            _loading.value = false
        }
    }

    fun isFavorite(id: String) = repository.isFavorite(id)

    fun toggleFavorite(id: String, title: String, author: String, cover: String) {
        viewModelScope.launch {
            repository.toggleFavorite(id, title, author, cover)
        }
    }

    fun markCopied() {
        _copied.value = true
    }
}
