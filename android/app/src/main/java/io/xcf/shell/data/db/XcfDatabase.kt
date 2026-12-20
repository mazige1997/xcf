package io.xcf.shell.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CachedRecipe::class, Favorite::class, SearchHistory::class, CachedDetail::class],
    version = 1,
    exportSchema = false,
)
abstract class XcfDatabase : RoomDatabase() {
    abstract fun recipeDao(): XcfDao
}
