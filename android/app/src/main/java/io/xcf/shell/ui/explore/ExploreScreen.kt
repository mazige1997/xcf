@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.xcf.shell.data.RecommendItem
import io.xcf.shell.data.Ranking
import io.xcf.shell.data.ThemeItem
import io.xcf.shell.data.db.CachedRecipe
import io.xcf.shell.ui.components.RecipeCard
import io.xcf.shell.ui.components.SearchIcon
import io.xcf.shell.util.thumbnailUrl

private val TABS = listOf("榜单", "分类", "主题", "食材")

@Composable
fun ExploreScreen(
    factory: ViewModelProvider.Factory,
    onOpenDetail: (String, String, String) -> Unit,
) {
    val viewModel: ExploreViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rankings by viewModel.rankings.collectAsStateWithLifecycle()
    val rankingRecipes by viewModel.rankingRecipes.collectAsStateWithLifecycle()
    val categoryRecipes by viewModel.categoryRecipes.collectAsStateWithLifecycle()
    val ingredientRecipes by viewModel.ingredientRecipes.collectAsStateWithLifecycle()
    val themes by viewModel.themes.collectAsStateWithLifecycle()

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
                title = { Text("发现") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        // 外层 Scaffold 已消费 systemBars，内层不再重复，避免顶部双重留白。
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // 一级分类用 TabRow（官方 JetNews 做法），带下划线指示器，导航层级清晰。
            PrimaryScrollableTabRow(
                selectedTabIndex = tab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                TABS.forEachIndexed { index, label ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = {
                            Text(
                                label,
                                style = if (tab == index) MaterialTheme.typography.titleSmall
                                else MaterialTheme.typography.bodyMedium,
                            )
                        },
                    )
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
    rankings: List<Ranking>,
    recipes: List<RecommendItem>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onOpenDetail: (String, String, String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (rankings.isNotEmpty()) {
            // 榜单筛选：横滑封面卡片（对齐主流 App 的分类卡片样式），选中态用主色描边。
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rankings.forEach { ranking ->
                    val id = ranking.rankingListId.orEmpty()
                    val selected = id == selectedId
                    Card(
                        onClick = { onSelect(id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(Modifier.width(104.dp)) {
                            val cover = ranking.imageUrl
                            if (!cover.isNullOrEmpty()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(cover)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp),
                                )
                            } else {
                                // 榜单接口常不带封面图：用品牌渐变 + 榜单名首字占位，
                                // 避免纯色空白块（参考 Jetcaster 的 GradientScrim 渐变兜底）。
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    MaterialTheme.colorScheme.tertiary,
                                                ),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = ranking.name?.take(1).orEmpty().ifEmpty { "榜" },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                    )
                                }
                            }
                            Text(
                                text = ranking.name ?: "榜单",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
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
            leadingIcon = {
                Icon(
                    SearchIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(value) }),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        )
        Button(
            onClick = { onSearch(value) },
            modifier = Modifier.padding(horizontal = 12.dp),
        ) { Text("搜索") }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "热门推荐",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEach { word ->
                FilterChip(
                    selected = value == word,
                    onClick = { onValueChange(word); onSearch(word) },
                    label = { Text(word) },
                )
            }
        }
        RecipeGrid(recipes = recipes, onOpenDetail = onOpenDetail)
    }
}

@Composable
private fun ThemeTab(themes: List<ThemeItem>) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(themes, key = { it.themeId ?: it.name ?: it.hashCode().toString() }) { theme ->
            Card(
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(theme.imageUrl)
                            .crossfade(true)
                            .build(),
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
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(recipes, key = { it.recipeId ?: it.identification ?: it.hashCode().toString() }) { item ->
            val cached = CachedRecipe(
                id = item.recipeId ?: item.identification.orEmpty(),
                title = item.title.orEmpty(),
                author = item.author?.name.orEmpty(),
                imageUrl = thumbnailUrl(item),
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
