package ts.fortytwo.app

import android.app.Application
import ts.fortytwo.core.ActivityLog
import ts.fortytwo.di.AppContainer

class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ActivityLog.init(this)
        ActivityLog.info("APP", "App created.")
        container = AppContainer(this)
    }
}
