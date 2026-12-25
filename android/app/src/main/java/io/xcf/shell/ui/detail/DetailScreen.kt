@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui.detail

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Person
import io.xcf.shell.ui.components.FastForward
import io.xcf.shell.ui.components.Fullscreen
import io.xcf.shell.ui.components.Pause
import io.xcf.shell.ui.components.Replay
import io.xcf.shell.ui.components.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.compose.ContentFrame
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.xcf.shell.data.CookingStep
import io.xcf.shell.data.DetailResult
import io.xcf.shell.data.Ingredient
import io.xcf.shell.data.isOk
import io.xcf.shell.util.stepThumbUrl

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
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(current.coverImage ?: fallbackCover)
                            .crossfade(true)
                            .build(),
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
                                    fullscreenRequest = FullscreenRequest(videoUrl, position.coerceAtLeast(0L))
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
                    // 作者行：参考 JetNews 的 PostMetadata（头像 + 作者名 + 副信息），
                    // 评分以星级徽章形式突出，避免把作者/简介/评分平铺成单调的键值列表。
                    val author = current.author
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val avatar = author?.imageUrl
                        if (!avatar.isNullOrEmpty()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(avatar)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(40.dp).clip(CircleShape),
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = author?.name ?: "未知作者",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "作者",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val score = current.score
                        if (!score.isNullOrEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = score,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    val desc = current.desc
                    if (!desc.isNullOrEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // 做过 / 收藏数据用 chip 行展示，参考主流菜谱 App 的社交数据条。
                    val stats = buildList {
                        current.nCooked?.let { add("做过 $it") }
                        current.nCollects?.let { add("收藏 $it") }
                    }
                    if (stats.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            stats.forEach { label ->
                                AssistChip(
                                    onClick = {},
                                    enabled = false,
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }

                    if (current.labels.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            current.labels.forEach { tag ->
                                AssistChip(
                                    onClick = {},
                                    enabled = false,
                                    label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        disabledLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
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
            coverUrl = detail?.coverImage ?: fallbackCover,
            onDismiss = { endedAt ->
                // 退出全屏时把进度交还给内联播放器，从同一位置继续播放。
                videoController.resumeInline(endedAt)
                fullscreenRequest = null
            },
        )
    }
}

/** 全屏请求：记录视频地址与进入全屏瞬间内联播放器的进度（毫秒）。 */
private data class FullscreenRequest(val url: String, val startPosition: Long)

/**
 * 内联播放器与全屏播放器共享的命令式控制器。
 * 登记当前内联 ExoPlayer 实例：进全屏前记录进度并暂停，退出时 seek 回该位置续播。
 */
private class VideoController {
    private var inlinePlayer: ExoPlayer? = null

    fun registerInline(player: ExoPlayer) {
        inlinePlayer = player
    }

    fun unregisterInline(player: ExoPlayer) {
        if (inlinePlayer === player) inlinePlayer = null
    }

    /** 进入全屏：返回内联当前进度（毫秒），并暂停内联播放避免后台发声。 */
    fun pauseInlineForFullscreen(): Long {
        val player = inlinePlayer
        val position = try { player?.currentPosition ?: 0L } catch (_: Exception) { 0L }
        player?.pause()
        return position.coerceAtLeast(0L)
    }

    /** 退出全屏：让内联播放器从指定位置继续播放。 */
    fun resumeInline(position: Long) {
        val player = inlinePlayer ?: return
        try {
            player.seekTo(position.coerceAtLeast(0L))
            player.play()
        } catch (_: Exception) {
            // 播放器可能尚未就绪，忽略即可。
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
                    text = "第 ${step.step.orEmpty()} 步",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!step.text.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                // 把 API 文本里的段内换行与连续空格规整为单空格，合并成单一段落。
                // 原因：TextAlign.Justify 对每个「段落」的最后一行都不生效，
                // 原文含 \n 会把「做法：」「1，…」「2，…」拆成多段，导致每段末行参差；
                // 合并后只有真正最后一行左对齐，其余行两端对齐（印刷/官方示例惯例）。
                val body = remember(step.text) {
                    step.text!!
                        .replace(Regex("[ \t]*\r?\n[ \t]*"), " ")
                        .replace(Regex("[ \t]{2,}"), " ")
                        .trim()
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                    textAlign = TextAlign.Justify,
                )
            }
            val imageUrl = step.imageUrl
            if (!imageUrl.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                StepImage(imageUrl = imageUrl, stepNumber = step.step.orEmpty())
            }
        }
    }
}

/**
 * 创建一个按 URL 缓存的 ExoPlayer。ExoPlayer 默认使用 MediaCodec 硬件解码，
 * 遵循官方 Jetcaster 示例的 ExoPlayer.Builder 写法。
 */
@OptIn(UnstableApi::class)
@Composable
private fun rememberExoPlayer(url: String, startPosition: Long = 0L): ExoPlayer {
    val context = LocalContext.current
    return remember(url) {
        ExoPlayer.Builder(context)
            .setVideoScalingMode(C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(url)))
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
                if (startPosition > 0L) seekTo(startPosition)
                prepare()
            }
    }
}

/**
 * 观察 ExoPlayer 的播放状态。ExoPlayer 的 isPlaying 不是 Compose state，
 * 需通过 Player.Listener 转成 mutableStateOf 才能驱动图标切换（官方 Jetcaster 亦如此）。
 */
@Composable
private fun rememberIsPlaying(player: ExoPlayer): Boolean {
    var isPlaying by remember(player) { mutableStateOf(player.isPlaying) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return isPlaying
}

/** 快进/回退步长：与官方 Jetcaster PlayerButtons 一致（10 秒）。 */
private const val SEEK_STEP_MS = 10_000L

/**
 * 播放控制条：播放/暂停 + 后退 10 秒 + 前进 10 秒。
 * 逻辑对齐官方 Jetcaster 的 PlayerButtons；seek 边界裁剪到 [0, duration]。
 */
@Composable
private fun PlaybackControls(
    player: ExoPlayer,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(onClick = {
            val pos = (player.currentPosition - SEEK_STEP_MS).coerceAtLeast(0L)
            player.seekTo(pos)
        }) {
            Icon(Replay, contentDescription = "后退10秒", tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(20.dp))
        IconButton(onClick = {
            if (isPlaying) player.pause() else player.play()
        }) {
            Icon(
                imageVector = if (isPlaying) Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.width(20.dp))
        IconButton(onClick = {
            val duration = player.duration
            val target = player.currentPosition + SEEK_STEP_MS
            player.seekTo(if (duration > 0) target.coerceAtMost(duration) else target)
        }) {
            Icon(FastForward, contentDescription = "前进10秒", tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(
    url: String,
    videoWidth: Int?,
    videoHeight: Int?,
    controller: VideoController,
    onFullscreen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = rememberExoPlayer(url)
    DisposableEffect(url) {
        controller.registerInline(player)
        onDispose {
            player.release()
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
    val isPlaying = rememberIsPlaying(player)

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Black,
            modifier = Modifier.fillMaxWidth().height(playerHeight),
        ) {
            Box {
                ContentFrame(
                    player = player,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(playerHeight),
                )
                // 底部半透明控制条：播放/暂停 + 后退10秒 + 前进10秒。
                PlaybackControls(
                    player = player,
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(vertical = 4.dp),
                )
            }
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
private fun FullscreenVideoDialog(
    request: FullscreenRequest,
    coverUrl: String,
    onDismiss: (Long) -> Unit,
) {
    val player = rememberExoPlayer(request.url, request.startPosition)
    val context = LocalContext.current
    // 默认 ContentScale.Fit 完整保留竖屏画面（字幕/步骤文字不被裁切）；
    // 用户可点右上角切换 ContentScale.Crop 铺满屏幕（官方推荐的交互式缩放切换）。
    var isCrop by remember(request.url) { mutableStateOf(false) }
    // 只有当关闭回调真正触发时才把进度交还内联播放器；
    // DisposableEffect 仅负责释放资源，避免返回键 dismiss 与按钮 dismiss 各触发一次恢复。
    var dismissed by remember(request.url) { mutableStateOf(false) }

    fun closeWithPosition() {
        if (dismissed) return
        val position = try { player.currentPosition } catch (_: Exception) { 0L }
        dismissed = true
        onDismiss(position.coerceAtLeast(0L))
    }

    Dialog(
        onDismissRequest = { closeWithPosition() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        // 全屏沉浸：隐藏状态栏/导航栏，退出时恢复原来的可见性与滑出行为（官方 ImmersiveVideoPlayer 做法）。
        DisposableEffect(view) {
            val window = view.context.findActivity()?.window
            if (window == null) {
                onDispose {}
            } else {
                val controller = WindowCompat.getInsetsController(window, view)
                val previousBehavior = controller.systemBarsBehavior
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                onDispose {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    controller.systemBarsBehavior = previousBehavior
                }
            }
        }
        DisposableEffect(request.url) {
            onDispose { player.release() }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            // 毛玻璃背景：复用封面缩略图 + GPU 模糊 + 暗色遮罩，不额外创建解码器、不占双份解码内存；
            // API 31 以下 Compose blur 自动退化为暗化封面背景，同样干净协调。
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(stepThumbUrl(coverUrl, 360))
                        .size(360)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(radius = 28.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                )
            }
            // ContentFrame 内部用 resizeWithContentScale 按真实视频宽高比（含像素宽高比）测量 SurfaceView，
            // 并居中放置，避免 SurfaceView 被强制拉成屏幕比例导致画面拉伸变形。
            ContentFrame(
                player = player,
                contentScale = if (isCrop) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            val isPlaying = rememberIsPlaying(player)
            PlaybackControls(
                player = player,
                isPlaying = isPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(vertical = 12.dp),
            )
            IconButton(
                onClick = { closeWithPosition() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp),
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
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp)
                    .clickable { isCrop = !isCrop },
            ) {
                Text(
                    text = if (isCrop) "适应屏幕" else "铺满屏幕",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * 步骤图：默认以小图（缩略尺寸、限制高度）展示，点击切换为原图（自适应高度、可查看细节），
 * 再次点击恢复小图。参考主流菜谱/图库 App 的「点图放大 / 再点还原」交互。
 */
@Composable
private fun StepImage(imageUrl: String, stepNumber: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    // 小图走缩略图 URL 减少下载与解码开销；原图用 Rust 解析出的 800w 版本。
    val smallUrl = remember(imageUrl) { stepThumbUrl(imageUrl) }
    val modelUrl = if (expanded) imageUrl else smallUrl
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
            ) { expanded = !expanded },
    ) {
        Box {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "步骤 $stepNumber 配图，点击${if (expanded) "查看小图" else "查看大图"}",
                contentScale = if (expanded) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (expanded) 480.dp else 132.dp),
            )
            // 右下角 small/big 状态提示：放在角落避免遮挡图片主体内容。
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.padding(8.dp).align(Alignment.BottomEnd),
            ) {
                Text(
                    text = if (expanded) "点击还原" else "点击放大",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
