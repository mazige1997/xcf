@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.home

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.xcf.shell.data.db.CachedRecipe
import io.xcf.shell.data.db.SearchHistory
import io.xcf.shell.ui.components.RecipeCard
import io.xcf.shell.ui.detail.DetailScreen

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun HomeScreen(
    factory: ViewModelProvider.Factory,
    onOpenDetail: (String, String, String) -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val recipes by viewModel.recipes.collectAsStateWithLifecycle(initialValue = emptyList())
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle(initialValue = emptyList())
    val searching by viewModel.searching.collectAsStateWithLifecycle(initialValue = false)
    val history by viewModel.recentSearches.collectAsStateWithLifecycle(initialValue = emptyList())

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }

    val activity = LocalContext.current as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val twoPane = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    val filtered = remember(recipes, searchResults, searching, query, tab) {
        val keyword = query.trim()
        val source = if (keyword.isNotEmpty() && searchResults.isNotEmpty()) searchResults else recipes
        source.filter { recipe ->
            val matchesTab = tab != 1 || recipe.video
            val matchesQuery = if (keyword.isNotEmpty() && searchResults.isNotEmpty()) {
                true
            } else {
                keyword.isEmpty() ||
                    recipe.title.contains(keyword, ignoreCase = true) ||
                    recipe.author.contains(keyword, ignoreCase = true) ||
                    recipe.sourceUrl.contains(keyword, ignoreCase = true) ||
                    recipe.id.contains(keyword, ignoreCase = true)
            }
            matchesTab && matchesQuery
        }
    }
    val selected = filtered.firstOrNull { it.id == selectedId }

    val feed: @Composable (Modifier) -> Unit = { modifier ->
        Feed(
            modifier = modifier,
            uiState = uiState,
            query = query,
            history = history,
            filtered = filtered,
            searching = searching,
            tab = tab,
            onTabChange = { tab = it },
            onQueryChange = viewModel::setQuery,
            onCommitSearch = viewModel::commitSearch,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            onOpen = { recipe ->
                if (twoPane) {
                    selectedId = recipe.id
                } else {
                    onOpenDetail(recipe.id, recipe.title, recipe.imageUrl)
                }
            },
        )
    }

    if (twoPane && selected != null) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                feed(Modifier.fillMaxSize())
            }
            Box(Modifier.weight(1.2f)) {
                DetailScreen(
                    factory = factory,
                    id = selected.id,
                    title = selected.title,
                    cover = selected.imageUrl,
                    onBack = { selectedId = null },
                    embedded = true,
                )
            }
        }
    } else {
        feed(Modifier.fillMaxSize())
    }
}

@Composable
private fun Feed(
    uiState: HomeUiState,
    query: String,
    history: List<SearchHistory>,
    filtered: List<CachedRecipe>,
    searching: Boolean,
    tab: Int,
    onTabChange: (Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onCommitSearch: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (CachedRecipe) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 首页不再显示顶部「下厨房 · 推荐」标题栏；搜索框直接作为首屏入口。
    // 底部导航由外层 Scaffold 提供，这里只处理状态栏内边距，避免双重留白。
    Column(
        // 系统栏内边距由外层 Scaffold/NavRail 统一处理，避免手机模式双重留白。
        modifier = modifier.fillMaxSize(),
    ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "搜索",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                placeholder = { Text("搜索菜名 / 食材 / 作者") },
                trailingIcon = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "刷新",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onCommitSearch() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            )

            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                ) {
                    history.take(6).forEach { entry ->
                        FilterChip(
                            selected = query == entry.keyword,
                            onClick = {
                                onQueryChange(entry.keyword)
                                onCommitSearch()
                            },
                            label = { Text(entry.keyword) },
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }

            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { onTabChange(0) },
                    label = { Text("全部") },
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = tab == 1,
                    onClick = { onTabChange(1) },
                    label = { Text("视频") },
                )
            }

            uiState.error?.let { error ->
                Text(
                    text = "$error（点击重试）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clickable { onRefresh() },
                )
            }

            if ((uiState.refreshing || searching) && filtered.isEmpty()) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            if (!uiState.refreshing && !searching && filtered.isEmpty() && uiState.error == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (query.trim().isEmpty()) "暂无推荐内容" else "未找到相关食谱",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val gridState = rememberLazyGridState()
            val shouldLoadMore by remember(filtered.size, uiState.hasMore) {
                derivedStateOf {
                    // 没有更多数据时不再触发加载，避免无意义的状态更新与重组。
                    uiState.hasMore && filtered.isNotEmpty() &&
                        (gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= filtered.size - 3
                }
            }
            LaunchedEffect(shouldLoadMore) {
                if (shouldLoadMore) onLoadMore()
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(filtered, key = { it.id }) { recipe ->
                    RecipeCard(recipe = recipe, onClick = { onOpen(recipe) })
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                searching -> "搜索中…"
                                query.trim().isNotEmpty() && filtered.isNotEmpty() -> "共找到 ${filtered.size} 个结果"
                                uiState.loading -> "加载中…"
                                uiState.hasMore -> "加载更多"
                                else -> "没有更多了"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onLoadMore() },
                        )
                    }
                }
            }
    }
}
