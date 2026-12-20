package io.xcf.shell.data

import android.content.Context
import androidx.room.Room
import io.xcf.shell.data.db.XcfDatabase

interface AppContainer {
    val repository: XcfRepository
    val settings: SettingsStore
}

class AppContainerImpl(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    private val database by lazy {
        Room.databaseBuilder(appContext, XcfDatabase::class.java, "xcf.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    override val repository by lazy {
        XcfRepository(XcfDataSource(appContext), database.recipeDao())
    }

    override val settings by lazy {
        SettingsStore(appContext)
    }
}
