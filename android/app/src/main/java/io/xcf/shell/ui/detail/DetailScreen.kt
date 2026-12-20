@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import io.xcf.shell.data.DetailResult
import io.xcf.shell.data.isOk

@Composable
fun DetailScreen(
    factory: ViewModelProvider.Factory,
    id: String,
    title: String,
    cover: String,
    onBack: () -> Unit,
    embedded: Boolean = false,
) {
    val viewModel: DetailViewModel = viewModel(factory = factory)
    val detail by viewModel.detail.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val copied by viewModel.copied.collectAsState()
    val favoriteFlow = remember(id) { viewModel.isFavorite(id) }
    val favorite by favoriteFlow.collectAsState(initial = false)
    val context = LocalContext.current

    LaunchedEffect(id) {
        viewModel.load(id, title, cover)
    }

    val onToggleFavorite: () -> Unit = {
        viewModel.toggleFavorite(
            id = id,
            title = title.ifEmpty { detail?.title.orEmpty() },
            author = detail?.author?.name.orEmpty(),
            cover = detail?.coverImage ?: cover,
        )
    }

    val body: @Composable (Modifier) -> Unit = { modifier ->
        DetailBody(
            modifier = modifier,
            detail = detail,
            loading = loading,
            copied = copied,
            favorite = favorite,
            fallbackTitle = title,
            fallbackCover = cover,
            onFavorite = onToggleFavorite,
            onCopy = {
                val url = detail?.videoUrl ?: detail?.videoUrlAlt
                if (!url.isNullOrEmpty()) {
                    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    manager.setPrimaryClip(ClipData.newPlainText("xcf video url", url))
                    viewModel.markCopied()
                }
            },
            onOpen = {
                val url = detail?.videoUrl ?: detail?.videoUrlAlt
                if (!url.isNullOrEmpty()) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            },
        )
    }

    if (embedded) {
        body(Modifier.fillMaxSize())
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title.ifEmpty { "食谱详情" }) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "收藏",
                                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                )
            },
        ) { padding ->
            body(Modifier.padding(padding).fillMaxSize())
        }
    }
}

@Composable
private fun DetailBody(
    modifier: Modifier = Modifier,
    detail: DetailResult?,
    loading: Boolean,
    copied: Boolean,
    favorite: Boolean,
    fallbackTitle: String,
    fallbackCover: String,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        if (loading) {
            Box(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        val current = detail
        if (!loading && current != null) {
            if (!current.isOk()) {
                Text(
                    text = "详情加载失败：${current.message ?: "未知错误"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(20.dp),
                )
            } else {
                AsyncImage(
                    model = current.coverImage ?: fallbackCover,
                    contentDescription = current.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )

                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = current.title ?: fallbackTitle,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onFavorite) {
                            Icon(
                                imageVector = if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "收藏",
                                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    val duration = current.videoDuration
                    if (duration != null && duration > 0.0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "时长 ${duration.toLong()}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    val videoUrl = current.videoUrl ?: current.videoUrlAlt
                    if (!videoUrl.isNullOrEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "视频教程 · Rust 引擎解析",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        key(videoUrl) { VideoPlayer(url = videoUrl) }
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Button(onClick = onCopy) {
                                Text(if (copied) "已复制" else "复制地址")
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = onOpen) {
                                Text("浏览器打开")
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            InfoRow("作者", current.author?.name ?: "未知")
                            InfoRow("食谱 ID", current.recipeId.orEmpty())
                            if (current.videoWidth != null && current.videoHeight != null) {
                                InfoRow("分辨率", "${current.videoWidth} × ${current.videoHeight}")
                            }
                            InfoRow("简介", current.desc ?: "暂无简介")
                            if (!current.message.isNullOrEmpty()) {
                                InfoRow("备注", current.message)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlayer(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember { VideoView(context) }
    DisposableEffect(url) {
        onDispose { player.stopPlayback() }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Black,
        modifier = modifier.fillMaxWidth().height(240.dp),
    ) {
        AndroidView(
            factory = {
                player.apply {
                    setVideoPath(url)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        mp.start()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(240.dp),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
