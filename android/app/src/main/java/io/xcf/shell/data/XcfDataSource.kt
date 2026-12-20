package io.xcf.shell.data

import android.content.Context
import io.xcf.rust.XcfCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.UUID

class XcfDataSource(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }
    private val client = OkHttpClient()

    val engine: String by lazy {
        runCatching { XcfCore.engineVersion() }.getOrDefault("preview-mode")
    }

    val nativeAvailable: Boolean by lazy {
        runCatching { XcfCore.engineVersion() }.isSuccess
    }

    suspend fun recommend(cursor: String = "", size: Int = 20): RecommendResult = withContext(Dispatchers.IO) {
        if (!nativeAvailable) {
            val sample = readSample()
            if (cursor.isEmpty()) {
                sample
            } else {
                RecommendResult(status = "ok", items = emptyList(), hasMore = false)
            }
        } else {
            val url = XcfCore.recommendUrl(cursor, size)
            val raw = httpGet(url)
            json.decodeFromString<RecommendResult>(XcfCore.parseRecommend(raw))
        }
    }

    suspend fun detail(recipeId: String): DetailResult = withContext(Dispatchers.IO) {
        if (!nativeAvailable) {
            previewDetail(recipeId)
        } else {
            val url = XcfCore.detailUrl(recipeId)
            val raw = httpGet(url)
            json.decodeFromString<DetailResult>(XcfCore.parseDetail(raw))
        }
    }

    suspend fun search(keyword: String, cursor: String = "", size: Int = 20): RecommendResult =
        withContext(Dispatchers.IO) {
            if (!nativeAvailable) {
                val sample = readSample()
                val kw = keyword.trim()
                val matched = sample.items.filter { item ->
                    val text = listOfNotNull(
                        item.title, item.title2, item.title3, item.label,
                        item.author?.name, item.recipeId,
                    ).joinToString(" ")
                    text.contains(kw, ignoreCase = true)
                }
                RecommendResult(
                    status = "ok",
                    count = matched.size,
                    items = matched,
                    hasMore = false,
                )
            } else {
                val url = XcfCore.searchUrl(keyword, cursor, size)
                val raw = httpGet(url)
                json.decodeFromString<RecommendResult>(XcfCore.parseSearch(raw))
            }
        }

    suspend fun rankingRecipes(rankingListId: String, cursor: String = "", size: Int = 20): RecommendResult =
        withContext(Dispatchers.IO) {
            if (!nativeAvailable) RecommendResult(status = "ok", items = emptyList())
            else json.decodeFromString<RecommendResult>(
                XcfCore.parseRecipeCells(httpGet(XcfCore.rankingRecipesUrl(rankingListId, cursor, size)))
            )
        }

    suspend fun allRankings(): RankingResult = withContext(Dispatchers.IO) {
        if (!nativeAvailable) RankingResult(status = "ok", items = emptyList())
        else json.decodeFromString<RankingResult>(
            XcfCore.parseRankings(httpGet(XcfCore.allRankingsUrl()))
        )
    }

    suspend fun categoryRecipes(name: String, cursor: String = "", size: Int = 20): RecommendResult =
        withContext(Dispatchers.IO) {
            if (!nativeAvailable) RecommendResult(status = "ok", items = emptyList())
            else json.decodeFromString<RecommendResult>(
                XcfCore.parseRecipeCells(httpGet(XcfCore.categoryUrl(name, cursor, size)))
            )
        }

    suspend fun themes(cursor: String = "", size: Int = 20): ThemeResult =
        withContext(Dispatchers.IO) {
            if (!nativeAvailable) ThemeResult(status = "ok", items = emptyList())
            else json.decodeFromString<ThemeResult>(
                XcfCore.parseThemes(httpGet(XcfCore.themesUrl(cursor, size)))
            )
        }

    private fun readSample(): RecommendResult {
        val text = context.assets.open("recommend_sample.json").bufferedReader().use { it.readText() }
        return json.decodeFromString<RecommendResult>(text)
    }

    private fun previewDetail(recipeId: String): DetailResult {
        val item = readSample().items.firstOrNull { it.recipeId == recipeId }
            ?: return DetailResult(status = "error", message = "样例数据中未找到该食谱")
        return DetailResult(
            status = "ok",
            recipeId = item.recipeId,
            title = item.title,
            desc = "预览模式未请求真实视频地址；安装 libxcf_core.so 后由 Rust 引擎解析。",
            author = item.author,
            coverImage = item.image?.url,
            ingredients = listOf(
                Ingredient(name = "主料", amount = "适量", cat = "M"),
                Ingredient(name = "调味料", amount = "少许", cat = "M"),
            ),
            instructions = listOf(
                CookingStep(
                    step = "1",
                    text = "这是预览模式的示例步骤。安装 libxcf_core.so 后，Rust 引擎会解析真实的图文步骤与配图。",
                    imageUrl = item.image?.url,
                ),
                CookingStep(step = "2", text = "准备好食材，按照步骤操作即可完成。"),
            ),
            tips = "预览模式提示：真实食材、步骤和视频需安装原生引擎后加载。",
        )
    }

    private fun httpGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("X-XCF-PDID", UUID.randomUUID().toString().uppercase())
            .header("X-XCF-NETWORK", "2")
            .header("carrier", "UNKNOWN")
            .header("User-Agent", "okhttp/4.9.3")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return buildJsonObject {
                    put("__error__", "HTTP ${response.code}")
                    put("body", body)
                }.toString()
            }
            return body
        }
    }
}
