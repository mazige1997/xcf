package io.xcf.shell.data

import android.content.Context
import io.xcf.shell.data.db.XcfDatabase

interface AppContainer {
    val repository: XcfRepository
    val settings: SettingsStore
}

class AppContainerImpl(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    private val database by lazy { XcfDatabase.build(appContext) }

    override val repository by lazy {
        XcfRepository(XcfDataSource(appContext), database.recipeDao())
    }

    override val settings by lazy {
        SettingsStore(appContext)
    }
}
