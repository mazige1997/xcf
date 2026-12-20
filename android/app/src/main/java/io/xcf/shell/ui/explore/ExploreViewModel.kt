package io.xcf.shell.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.xcf.shell.data.Ranking
import io.xcf.shell.data.RecommendItem
import io.xcf.shell.data.ThemeItem
import io.xcf.shell.data.XcfRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExploreUiState(
    val loading: Boolean = false,
    val message: String? = null,
)

class ExploreViewModel(private val repository: XcfRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private val _rankings = MutableStateFlow<List<Ranking>>(emptyList())
    val rankings: StateFlow<List<Ranking>> = _rankings.asStateFlow()

    private val _rankingRecipes = MutableStateFlow<List<RecommendItem>>(emptyList())
    val rankingRecipes: StateFlow<List<RecommendItem>> = _rankingRecipes.asStateFlow()

    private val _categoryRecipes = MutableStateFlow<List<RecommendItem>>(emptyList())
    val categoryRecipes: StateFlow<List<RecommendItem>> = _categoryRecipes.asStateFlow()

    private val _ingredientRecipes = MutableStateFlow<List<RecommendItem>>(emptyList())
    val ingredientRecipes: StateFlow<List<RecommendItem>> = _ingredientRecipes.asStateFlow()

    private val _themes = MutableStateFlow<List<ThemeItem>>(emptyList())
    val themes: StateFlow<List<ThemeItem>> = _themes.asStateFlow()

    val nativeAvailable: Boolean get() = repository.nativeAvailable

    fun loadRankings() {
        viewModelScope.launch {
            _uiState.value = ExploreUiState(loading = true)
            runCatching { repository.exploreRankings() }
                .onSuccess { list ->
                    _rankings.value = list
                    _uiState.value = ExploreUiState(
                        message = if (list.isEmpty()) "暂无榜单数据（需安装原生引擎）" else null
                    )
                    if (list.isNotEmpty()) loadRankingRecipes(list.first().rankingListId.orEmpty())
                }
                .onFailure { _uiState.value = ExploreUiState(message = it.message ?: "加载失败") }
        }
    }

    fun loadRankingRecipes(rankingListId: String) {
        if (rankingListId.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.exploreRankingRecipes(rankingListId) }
                .onSuccess { _rankingRecipes.value = it }
                .onFailure { _uiState.value = ExploreUiState(message = it.message ?: "加载失败") }
        }
    }

    fun loadCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _uiState.value = ExploreUiState(loading = true)
            runCatching { repository.exploreCategory(name.trim()) }
                .onSuccess { list ->
                    _categoryRecipes.value = list
                    _uiState.value = ExploreUiState(
                        message = if (list.isEmpty()) "没有找到相关分类食谱" else null
                    )
                }
                .onFailure { _uiState.value = ExploreUiState(message = it.message ?: "加载失败") }
        }
    }

    fun loadIngredients(keyword: String) {
        if (keyword.isBlank()) return
        viewModelScope.launch {
            _uiState.value = ExploreUiState(loading = true)
            runCatching { repository.exploreIngredients(keyword.trim()) }
                .onSuccess { list ->
                    _ingredientRecipes.value = list
                    _uiState.value = ExploreUiState(
                        message = if (list.isEmpty()) "没有找到相关食谱" else null
                    )
                }
                .onFailure { _uiState.value = ExploreUiState(message = it.message ?: "加载失败") }
        }
    }

    fun loadThemes() {
        viewModelScope.launch {
            _uiState.value = ExploreUiState(loading = true)
            runCatching { repository.exploreThemes() }
                .onSuccess { list ->
                    _themes.value = list
                    _uiState.value = ExploreUiState(
                        message = if (list.isEmpty()) "暂无主题数据（需安装原生引擎）" else null
                    )
                }
                .onFailure { _uiState.value = ExploreUiState(message = it.message ?: "加载失败") }
        }
    }
}
