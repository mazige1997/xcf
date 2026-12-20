package io.xcf.shell.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class CachedRecipe(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val imageUrl: String,
    val video: Boolean,
    val sourceUrl: String,
    val collects: String,
    val position: Long,
    val fetchedAt: Long,
)

@Entity(tableName = "favorites")
data class Favorite(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val imageUrl: String,
    val addedAt: Long,
)

@Entity(tableName = "search_history")
data class SearchHistory(
    @PrimaryKey val keyword: String,
    val usedAt: Long,
)

@Entity(tableName = "details")
data class CachedDetail(
    @PrimaryKey val id: String,
    val title: String,
    val desc: String,
    val author: String,
    val cover: String,
    val videoUrl: String,
    val width: Int,
    val height: Int,
    val duration: Double,
    val savedAt: Long,
    val ingredientsJson: String = "",
    val instructionsJson: String = "",
    val tips: String = "",
    val score: String = "",
)
