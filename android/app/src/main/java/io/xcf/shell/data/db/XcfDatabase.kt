package io.xcf.shell.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CachedRecipe::class, Favorite::class, SearchHistory::class, CachedDetail::class],
    version = 2,
    exportSchema = false,
)
abstract class XcfDatabase : RoomDatabase() {
    abstract fun recipeDao(): XcfDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE details ADD COLUMN ingredientsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE details ADD COLUMN instructionsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE details ADD COLUMN tips TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE details ADD COLUMN score TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): XcfDatabase = Room
            .databaseBuilder(context.applicationContext, XcfDatabase::class.java, "xcf.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }
}
