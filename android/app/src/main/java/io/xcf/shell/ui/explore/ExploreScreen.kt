@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.explore

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import io.xcf.shell.data.RecommendItem
import io.xcf.shell.data.db.CachedRecipe
import io.xcf.shell.ui.components.RecipeCard

@Composable
fun ExploreScreen(
    factory: ViewModelProvider.Factory,
    onOpenDetail: (String, String, String) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: ExploreViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val rankings by viewModel.rankings.collectAsState()
    val rankingRecipes by viewModel.rankingRecipes.collectAsState()
    val categoryRecipes by viewModel.categoryRecipes.collectAsState()
    val ingredientRecipes by viewModel.ingredientRecipes.collectAsState()
    val themes by viewModel.themes.collectAsState()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedRanking by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryInput by rememberSaveable { mutableStateOf("家常菜") }
    var ingredientInput by rememberSaveable { mutableStateOf("排骨") }

    LaunchedEffect(Unit) {
        viewModel.loadRankings()
        viewModel.loadThemes()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("探索 · 更多接口") },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                listOf("榜单", "分类", "主题", "食材").forEachIndexed { index, label ->
                    FilterChip(
                        selected = tab == index,
                        onClick = { tab = index },
                        label = { Text(label) },
                    )
                    Spacer(Modifier.width(8.dp))
                }
            }

            if (uiState.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            when (tab) {
                0 -> RankingTab(
                    rankings = rankings,
                    recipes = rankingRecipes,
                    selectedId = selectedRanking,
                    onSelect = { id ->
                        selectedRanking = id
                        viewModel.loadRankingRecipes(id)
                    },
                    onOpenDetail = onOpenDetail,
                )
                1 -> SearchTab(
                    label = "按分类找食谱",
                    value = categoryInput,
                    suggestions = listOf("家常菜", "早餐", "晚餐", "快手菜", "川菜"),
                    recipes = categoryRecipes,
                    onValueChange = { categoryInput = it },
                    onSearch = { viewModel.loadCategory(it) },
                    onOpenDetail = onOpenDetail,
                )
                2 -> ThemeTab(themes = themes)
                3 -> SearchTab(
                    label = "按食材找食谱",
                    value = ingredientInput,
                    suggestions = listOf("排骨", "鸡翅", "豆腐", "鸡蛋", "牛肉"),
                    recipes = ingredientRecipes,
                    onValueChange = { ingredientInput = it },
                    onSearch = { viewModel.loadIngredients(it) },
                    onOpenDetail = onOpenDetail,
                )
            }

            uiState.message?.let { msg ->
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RankingTab(
    rankings: List<io.xcf.shell.data.Ranking>,
    recipes: List<RecommendItem>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onOpenDetail: (String, String, String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            rankings.forEach { ranking ->
                val id = ranking.rankingListId.orEmpty()
                FilterChip(
                    selected = id == selectedId,
                    onClick = { onSelect(id) },
                    label = { Text(ranking.name ?: "榜单") },
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        RecipeGrid(recipes = recipes, onOpenDetail = onOpenDetail)
    }
}

@Composable
private fun SearchTab(
    label: String,
    value: String,
    suggestions: List<String>,
    recipes: List<RecommendItem>,
    onValueChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onOpenDetail: (String, String, String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            label = { Text(label) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(value) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Button(
            onClick = { onSearch(value) },
            modifier = Modifier.padding(horizontal = 12.dp),
        ) { Text("搜索") }
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            suggestions.forEach { word ->
                FilterChip(
                    selected = value == word,
                    onClick = { onValueChange(word); onSearch(word) },
                    label = { Text(word) },
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        RecipeGrid(recipes = recipes, onOpenDetail = onOpenDetail)
    }
}

@Composable
private fun ThemeTab(themes: List<io.xcf.shell.data.ThemeItem>) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(themes, key = { it.themeId ?: it.name ?: it.hashCode().toString() }) { theme ->
            Card(
                modifier = Modifier.clickable { /* 主题详情可用浏览器打开 url */ },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column {
                    AsyncImage(
                        model = theme.imageUrl,
                        contentDescription = theme.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            text = theme.name ?: "主题",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeGrid(
    recipes: List<RecommendItem>,
    onOpenDetail: (String, String, String) -> Unit,
) {
    if (recipes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无内容", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(recipes, key = { it.recipeId ?: it.identification ?: it.hashCode().toString() }) { item ->
            val cached = CachedRecipe(
                id = item.recipeId ?: item.identification.orEmpty(),
                title = item.title.orEmpty(),
                author = item.author?.name.orEmpty(),
                imageUrl = item.image?.url.orEmpty(),
                video = item.isVideo,
                sourceUrl = item.url.orEmpty(),
                collects = item.collects.orEmpty(),
                position = 0L,
                fetchedAt = 0L,
            )
            RecipeCard(
                recipe = cached,
                onClick = {
                    onOpenDetail(cached.id, cached.title, cached.imageUrl)
                },
            )
        }
    }
}
