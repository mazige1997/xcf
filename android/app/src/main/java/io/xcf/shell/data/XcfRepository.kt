package io.xcf.shell.data

import io.xcf.shell.data.db.CachedDetail
import io.xcf.shell.data.db.CachedRecipe
import io.xcf.shell.data.db.Favorite
import io.xcf.shell.data.db.SearchHistory
import io.xcf.shell.data.db.XcfDao
import io.xcf.shell.util.thumbnailUrl
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class XcfRepository(
    private val source: XcfDataSource,
    private val dao: XcfDao,
) {
    private val cacheJson = Json { ignoreUnknownKeys = true }

    val engine: String get() = source.engine
    val nativeAvailable: Boolean get() = source.nativeAvailable

    val recipes: Flow<List<CachedRecipe>> = dao.observeRecipes()
    val favorites: Flow<List<Favorite>> = dao.observeFavorites()

    private val _searchResults = MutableStateFlow<List<CachedRecipe>>(emptyList())
    val searchResults: StateFlow<List<CachedRecipe>> = _searchResults.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    val searchEngineMode: String get() = if (source.nativeAvailable) "Rust 服务端搜索" else "本地样例搜索"

    fun isFavorite(id: String): Flow<Boolean> = dao.observeFavorite(id)

    fun recentSearches(limit: Int = 8): Flow<List<SearchHistory>> = dao.recentSearches(limit)

    suspend fun refresh(cursor: String = "", size: Int = 20): PageResult {
        val result = source.recommend(cursor, size)
        if (result.status.isNotEmpty() && result.status != "ok") {
            throw IllegalStateException(result.message ?: result.status)
        }

        val offset = if (cursor.isEmpty()) 0 else dao.recipeCount()
        if (cursor.isEmpty()) dao.clearRecipes()

        val now = System.currentTimeMillis()
        dao.upsertRecipes(
            result.items.mapIndexed { index, item ->
                CachedRecipe(
                    id = item.recipeId ?: item.identification ?: "item-$offset-$index",
                    title = item.title.orEmpty(),
                    author = item.author?.name.orEmpty(),
                    imageUrl = thumbnailUrl(item),
                    video = item.isVideo,
                    sourceUrl = item.url.orEmpty(),
                    collects = item.collects.orEmpty(),
                    position = (offset + index).toLong(),
                    fetchedAt = now,
                )
            },
        )

        return PageResult(result.cursorNext.orEmpty(), result.hasMore)
    }

    suspend fun search(keyword: String): Int {
        val result = source.search(keyword)
        if (result.status.isNotEmpty() && result.status != "ok") {
            throw IllegalStateException(result.message ?: result.status)
        }
        val now = System.currentTimeMillis()
        _searching.value = false
        _searchResults.value = result.items.mapIndexed { index, item ->
            CachedRecipe(
                id = item.recipeId ?: item.identification ?: "search-$index",
                title = item.title.orEmpty(),
                author = item.author?.name.orEmpty(),
                imageUrl = thumbnailUrl(item),
                video = item.isVideo,
                sourceUrl = item.url.orEmpty(),
                collects = item.collects.orEmpty(),
                position = index.toLong(),
                fetchedAt = now,
            )
        }
        return _searchResults.value.size
    }

    fun beginSearch() {
        _searching.value = true
    }

    fun clearSearch() {
        _searching.value = false
        _searchResults.value = emptyList()
    }

    suspend fun detail(id: String, fallbackTitle: String, fallbackCover: String): DetailResult {
        // 优先走网络；只有网络失败/返回异常时才读本地缓存，避免每帧无谓的数据库查询。
        val remote = try {
            source.detail(id)
        } catch (e: Exception) {
            null
        }

        if (remote != null && remote.isOk()) {
            dao.upsertDetail(
                CachedDetail(
                    id = id,
                    title = remote.title.orEmpty(),
                    desc = remote.desc.orEmpty(),
                    author = remote.author?.name.orEmpty(),
                    cover = remote.coverImage.orEmpty(),
                    videoUrl = remote.videoUrl.orEmpty().ifEmpty { remote.videoUrlAlt.orEmpty() },
                    width = remote.videoWidth ?: 0,
                    height = remote.videoHeight ?: 0,
                    duration = remote.videoDuration ?: 0.0,
                    savedAt = System.currentTimeMillis(),
                    ingredientsJson = runCatching { cacheJson.encodeToString(remote.ingredients) }.getOrDefault("[]"),
                    instructionsJson = runCatching { cacheJson.encodeToString(remote.instructions) }.getOrDefault("[]"),
                    tips = remote.tips.orEmpty(),
                    score = remote.score.orEmpty(),
                ),
            )
            return remote
        }

        val cached = dao.detail(id)
        if (cached != null) {
            return DetailResult(
                status = "ok",
                recipeId = cached.id,
                title = cached.title.ifEmpty { fallbackTitle },
                desc = cached.desc,
                author = cached.author.takeIf { it.isNotEmpty() }?.let { Author(name = it) },
                coverImage = cached.cover.ifEmpty { fallbackCover },
                videoUrl = cached.videoUrl,
                videoWidth = cached.width.takeIf { it > 0 },
                videoHeight = cached.height.takeIf { it > 0 },
                videoDuration = cached.duration.takeIf { it > 0.0 },
                ingredients = runCatching {
                    cacheJson.decodeFromString<List<Ingredient>>(cached.ingredientsJson)
                }.getOrDefault(emptyList()),
                instructions = runCatching {
                    cacheJson.decodeFromString<List<CookingStep>>(cached.instructionsJson)
                }.getOrDefault(emptyList()),
                tips = cached.tips.ifEmpty { null },
                score = cached.score.ifEmpty { null },
                message = "离线缓存",
            )
        }

        return remote ?: DetailResult(status = "error", message = "详情加载失败")
    }

    suspend fun toggleFavorite(id: String, title: String, author: String, imageUrl: String) {
        if (dao.favoriteExists(id)) {
            dao.removeFavorite(id)
        } else {
            dao.upsertFavorite(
                Favorite(
                    id = id,
                    title = title,
                    author = author,
                    imageUrl = imageUrl,
                    addedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun removeFavorite(id: String) = dao.removeFavorite(id)

    suspend fun rememberSearch(keyword: String) {
        val value = keyword.trim()
        if (value.isEmpty()) return
        dao.upsertSearch(SearchHistory(keyword = value, usedAt = System.currentTimeMillis()))
    }

    suspend fun exploreRankingRecipes(rankingListId: String): List<RecommendItem> =
        source.rankingRecipes(rankingListId).items

    suspend fun exploreRankings(): List<Ranking> = source.allRankings().items

    suspend fun exploreCategory(name: String): List<RecommendItem> =
        source.categoryRecipes(name).items

    suspend fun exploreIngredients(keyword: String): List<RecommendItem> =
        source.search(keyword).items

    suspend fun exploreThemes(): List<ThemeItem> = source.themes().items

    suspend fun clearCache() {
        dao.clearRecipes()
        dao.clearDetails()
        dao.clearSearchHistory()
    }
}
