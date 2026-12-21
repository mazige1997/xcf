@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package io.xcf.shell.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

object LooseTextSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("LooseText", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String? {
        return when (val element = decoder.decodeSerializableValue(JsonElement.serializer())) {
            is JsonPrimitive -> element.content
            JsonNull -> null
            else -> null
        }
    }
}

@Serializable
data class Author(
    val name: String? = null,
    @Serializable(with = LooseTextSerializer::class)
    @SerialName("user_id")
    val userId: String? = null,
    val url: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
)

@Serializable
data class RecipeImage(
    val url: String? = null,
    @SerialName("url_pattern")
    val urlPattern: String? = null,
    val ident: String? = null,
)

@Serializable
data class RecommendItem(
    val identification: String? = null,
    @SerialName("title_1st")
    val title: String? = null,
    @SerialName("title_2nd")
    val title2: String? = null,
    @SerialName("title_3rd")
    val title3: String? = null,
    val label: String? = null,
    val url: String? = null,
    @SerialName("is_video_recipe")
    val isVideo: Boolean = false,
    @Serializable(with = LooseTextSerializer::class)
    @SerialName("n_collects")
    val collects: String? = null,
    val image: RecipeImage? = null,
    val author: Author? = null,
    @Serializable(with = LooseTextSerializer::class)
    @SerialName("recipe_id")
    val recipeId: String? = null,
)

@Serializable
data class RecommendResult(
    val status: String = "ok",
    val count: Int? = null,
    @SerialName("video_count")
    val videoCount: Int? = null,
    val items: List<RecommendItem> = emptyList(),
    @SerialName("cursor_next")
    val cursorNext: String? = null,
    @SerialName("has_more")
    val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class Ranking(
    val name: String? = null,
    @SerialName("ranking_list_id")
    val rankingListId: String? = null,
    val desc: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
)

@Serializable
data class RankingResult(
    val status: String = "ok",
    val count: Int? = null,
    val items: List<Ranking> = emptyList(),
)

@Serializable
data class ThemeItem(
    @SerialName("theme_id")
    val themeId: String? = null,
    val name: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    val desc: String? = null,
    val url: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
)

@Serializable
data class ThemeResult(
    val status: String = "ok",
    val count: Int? = null,
    val items: List<ThemeItem> = emptyList(),
    @SerialName("cursor_next")
    val cursorNext: String? = null,
    @SerialName("has_more")
    val hasMore: Boolean = false,
)

@Serializable
data class Ingredient(
    val name: String? = null,
    val amount: String? = null,
    val cat: String? = null,
)

@Serializable
data class CookingStep(
    val step: String? = null,
    val text: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
)

@Serializable
data class DetailResult(
    val status: String? = null,
    @Serializable(with = LooseTextSerializer::class)
    @SerialName("recipe_id")
    val recipeId: String? = null,
    val title: String? = null,
    val desc: String? = null,
    val author: Author? = null,
    @SerialName("cover_image")
    val coverImage: String? = null,
    @SerialName("video_url")
    val videoUrl: String? = null,
    @SerialName("video_ident")
    val videoIdent: String? = null,
    @SerialName("video_width")
    val videoWidth: Int? = null,
    @SerialName("video_height")
    val videoHeight: Int? = null,
    @SerialName("video_duration")
    val videoDuration: Double? = null,
    @SerialName("video_url_alt")
    val videoUrlAlt: String? = null,
    @SerialName("is_video")
    val isVideo: Boolean = false,
    val ingredients: List<Ingredient> = emptyList(),
    val instructions: List<CookingStep> = emptyList(),
    val tips: String? = null,
    val score: String? = null,
    val labels: List<String> = emptyList(),
    @SerialName("n_cooked")
    @Serializable(with = LooseTextSerializer::class)
    val nCooked: String? = null,
    @SerialName("n_collects")
    @Serializable(with = LooseTextSerializer::class)
    val nCollects: String? = null,
    @SerialName("n_comments")
    @Serializable(with = LooseTextSerializer::class)
    val nComments: String? = null,
    val message: String? = null,
)

fun DetailResult.isOk(): Boolean = status.isNullOrEmpty() || status == "ok"

data class PageResult(
    val cursor: String,
    val hasMore: Boolean,
)
