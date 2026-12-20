package io.xcf.shell.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface XcfDao {
    @Query("SELECT * FROM recipes ORDER BY position ASC")
    fun observeRecipes(): Flow<List<CachedRecipe>>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun recipeCount(): Int

    @Upsert
    suspend fun upsertRecipes(items: List<CachedRecipe>)

    @Query("DELETE FROM recipes")
    suspend fun clearRecipes()

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<Favorite>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    suspend fun favoriteExists(id: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    fun observeFavorite(id: String): Flow<Boolean>

    @Upsert
    suspend fun upsertFavorite(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun removeFavorite(id: String)

    @Query("SELECT * FROM search_history ORDER BY usedAt DESC LIMIT :limit")
    fun recentSearches(limit: Int): Flow<List<SearchHistory>>

    @Upsert
    suspend fun upsertSearch(entry: SearchHistory)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM details WHERE id = :id")
    suspend fun detail(id: String): CachedDetail?

    @Upsert
    suspend fun upsertDetail(detail: CachedDetail)

    @Query("DELETE FROM details")
    suspend fun clearDetails()
}
