@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.xcf.shell.data.db.CachedRecipe
import io.xcf.shell.ui.components.RecipeCard

@Composable
fun FavoritesScreen(
    factory: ViewModelProvider.Factory,
    onOpenDetail: (String, String, String) -> Unit,
) {
    val viewModel: FavoritesViewModel = viewModel(factory = factory)
    val favorites by viewModel.favorites.collectAsStateWithLifecycle(initialValue = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的收藏") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text("还没有收藏的食谱", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(favorites, key = { it.id }) { favorite ->
                    // 复用首页卡片，收藏页只额外叠一个删除入口，保持视觉与交互一致。
                    val cached = CachedRecipe(
                        id = favorite.id,
                        title = favorite.title,
                        author = favorite.author,
                        imageUrl = favorite.imageUrl,
                        video = false,
                        sourceUrl = "",
                        collects = "",
                        position = 0L,
                        fetchedAt = favorite.addedAt,
                    )
                    Box {
                        RecipeCard(
                            recipe = cached,
                            onClick = { onOpenDetail(favorite.id, favorite.title, favorite.imageUrl) },
                        )
                        IconButton(
                            onClick = { viewModel.remove(favorite.id) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "取消收藏",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
