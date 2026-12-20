package io.xcf.shell

import android.app.Application
import io.xcf.shell.data.AppContainer
import io.xcf.shell.data.AppContainerImpl

class XcfApplication : Application() {
    val container: AppContainer by lazy { AppContainerImpl(this) }
}
