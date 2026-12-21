@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import io.xcf.shell.ui.components.Fullscreen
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import io.xcf.shell.data.CookingStep
import io.xcf.shell.data.DetailResult
import io.xcf.shell.data.Ingredient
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
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val copied by viewModel.copied.collectAsStateWithLifecycle()
    val favoriteFlow = remember(id) { viewModel.isFavorite(id) }
    val favorite by favoriteFlow.collectAsStateWithLifecycle(initialValue = false)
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
            showInlineFavorite = embedded,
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
                    title = {
                        Text(
                            text = title.ifEmpty { "食谱详情" },
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            contentWindowInsets = WindowInsets(0),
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
    showInlineFavorite: Boolean,
    fallbackTitle: String,
    fallbackCover: String,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
) {
    // 内联播放器与全屏播放器共享一个控制器，用于暂停/续播与进度继承。
    val videoController = remember { VideoController() }
    var fullscreenRequest by remember { mutableStateOf<FullscreenRequest?>(null) }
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
                Box {
                    AsyncImage(
                        model = current.coverImage ?: fallbackCover,
                        contentDescription = current.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.36f),
                                    ),
                                ),
                            ),
                    )
                }

                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = current.title ?: fallbackTitle,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        // 非嵌入模式下顶栏已有收藏入口，这里不再重复显示。
                        if (showInlineFavorite) {
                            IconButton(onClick = onFavorite) {
                                Icon(
                                    imageVector = if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "收藏",
                                    tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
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
                            text = "视频教程",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        key(videoUrl) {
                            VideoPlayer(
                                url = videoUrl,
                                videoWidth = current.videoWidth,
                                videoHeight = current.videoHeight,
                                controller = videoController,
                                onFullscreen = { position ->
                                    fullscreenRequest = FullscreenRequest(videoUrl, position.coerceAtLeast(0))
                                },
                            )
                        }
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
                            if (current.videoWidth != null && current.videoHeight != null) {
                                InfoRow("分辨率", "${current.videoWidth} × ${current.videoHeight}")
                            }
                            InfoRow("简介", current.desc ?: "暂无简介")
                            if (!current.score.isNullOrEmpty()) {
                                InfoRow("评分", current.score)
                            }
                            if (current.nCooked != null || current.nCollects != null) {
                                InfoRow(
                                    "做过 / 收藏",
                                    listOfNotNull(current.nCooked, current.nCollects).joinToString(" / "),
                                )
                            }
                            if (current.labels.isNotEmpty()) {
                                InfoRow("标签", current.labels.joinToString("、"))
                            }
                            if (!current.message.isNullOrEmpty()) {
                                InfoRow("备注", current.message)
                            }
                        }
                    }

                    if (current.ingredients.isNotEmpty()) {
                        Spacer(Modifier.height(20.dp))
                        SectionTitle("食材清单")
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                current.ingredients.forEach { ingredient ->
                                    IngredientRow(ingredient)
                                }
                            }
                        }
                    }

                    if (!current.tips.isNullOrEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        SectionTitle("小贴士")
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = current.tips,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    // 视频教程没有文字做法步骤；只有图文菜谱才展示步骤卡片。
                    if (!current.isVideo && current.instructions.isNotEmpty()) {
                        Spacer(Modifier.height(20.dp))
                        SectionTitle("做法步骤（${current.instructions.size}）")
                        Spacer(Modifier.height(8.dp))
                        current.instructions.forEach { step ->
                            StepCard(step = step)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }

    val activeRequest = fullscreenRequest
    if (activeRequest != null && activeRequest.url.isNotEmpty()) {
        FullscreenVideoDialog(
            request = activeRequest,
            onDismiss = { endedAt ->
                // 退出全屏时把进度交还给内联播放器，从同一位置继续播放。
                videoController.resumeInline(endedAt)
                fullscreenRequest = null
            },
        )
    }
}

/** 全屏请求：记录视频地址与进入全屏瞬间内联播放器的进度（毫秒）。 */
private data class FullscreenRequest(val url: String, val startPosition: Int)

/**
 * 内联播放器与全屏播放器共享的命令式控制器。
 * VideoView 是 Android View，无法用 Compose state 直接同步播放位置，
 * 因此把当前内联实例登记进来：进全屏前记录进度并暂停，退出时 seek 回该位置续播。
 */
private class VideoController {
    private var inlinePlayer: VideoView? = null

    fun registerInline(player: VideoView) {
        inlinePlayer = player
    }

    fun unregisterInline(player: VideoView) {
        if (inlinePlayer === player) inlinePlayer = null
    }

    /** 进入全屏：返回内联当前进度（毫秒），并暂停内联播放避免后台发声。 */
    fun pauseInlineForFullscreen(): Int {
        val player = inlinePlayer
        val position = try { player?.currentPosition ?: 0 } catch (_: Exception) { 0 }
        player?.pause()
        return position.coerceAtLeast(0)
    }

    /** 退出全屏：让内联播放器从指定位置继续播放。 */
    fun resumeInline(position: Int) {
        val player = inlinePlayer ?: return
        try {
            player.seekTo(position.coerceAtLeast(0))
            player.start()
        } catch (_: Exception) {
            // 播放器可能尚未 prepare 完成，忽略即可，onPrepared 会正常起播。
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun IngredientRow(ingredient: Ingredient) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = ingredient.name.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = ingredient.amount.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepCard(step: CookingStep) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(28.dp).height(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = step.step.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "步骤 ${step.step.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!step.text.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(text = step.text, style = MaterialTheme.typography.bodyMedium)
            }
            val imageUrl = step.imageUrl
            if (!imageUrl.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "步骤 ${step.step.orEmpty()} 配图",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                )
            }
        }
    }
}

@Composable
private fun VideoPlayer(
    url: String,
    videoWidth: Int?,
    videoHeight: Int?,
    controller: VideoController,
    onFullscreen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember(url) { VideoView(context) }
    DisposableEffect(url) {
        controller.registerInline(player)
        onDispose {
            player.stopPlayback()
            controller.unregisterInline(player)
        }
    }

    // 竖屏视频按视频宽高比计算高度并限制在合理区间，避免被压扁/裁剪；
    // 横屏或未知尺寸用固定 16:9 高度。
    val ratio = if (videoWidth != null && videoHeight != null && videoWidth > 0 && videoHeight > 0) {
        videoHeight.toFloat() / videoWidth
    } else {
        0.5625f
    }
    val playerHeight = (240.dp.value * ratio.coerceIn(0.5625f, 1.9f)).dp

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Black,
            modifier = Modifier.fillMaxWidth().height(playerHeight),
        ) {
            AndroidView(
                factory = {
                    player.apply {
                        // 用 setVideoURI 明确传 URI，避免 MediaPlayer 误走 ContentResolver
                        // 打开 https 地址而抛 FileNotFoundException（每次都打一大串堆栈）。
                        setVideoURI(Uri.parse(url))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVideoScalingMode(android.media.MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT)
                            mp.start()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(playerHeight),
            )
        }
        IconButton(
            onClick = { onFullscreen(controller.pauseInlineForFullscreen()) },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.55f)) {
                Icon(
                    imageVector = Fullscreen,
                    contentDescription = "全屏播放",
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun FullscreenVideoDialog(
    request: FullscreenRequest,
    onDismiss: (Int) -> Unit,
) {
    val context = LocalContext.current
    val player = remember(request.url) { VideoView(context) }
    // 只有当关闭回调真正触发时才把进度交还内联播放器；
    // DisposableEffect 仅负责释放资源，避免返回键 dismiss 与按钮 dismiss 各触发一次恢复。
    var dismissed by remember(request.url) { mutableStateOf(false) }

    fun closeWithPosition() {
        if (dismissed) return
        val position = try { player.currentPosition } catch (_: Exception) { 0 }
        dismissed = true
        onDismiss(position.coerceAtLeast(0))
    }

    Dialog(
        onDismissRequest = { closeWithPosition() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        DisposableEffect(request.url) {
            onDispose { player.stopPlayback() }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = {
                    player.apply {
                        setVideoURI(Uri.parse(request.url))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVideoScalingMode(android.media.MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT)
                            if (request.startPosition > 0) {
                                mp.seekTo(request.startPosition)
                            }
                            mp.start()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            IconButton(
                onClick = { closeWithPosition() },
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.55f)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "退出全屏",
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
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
