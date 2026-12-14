package ts.fortitalk.app

import android.app.Application
import ts.fortitalk.core.ActivityLog
import ts.fortitalk.di.AppContainer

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
