package ts.fortytwo.di

import android.content.Context
import ts.fortytwo.core.Clock
import ts.fortytwo.core.DispatcherProvider
import ts.fortytwo.core.Logger
import ts.fortytwo.core.SystemClock
import ts.fortytwo.core.DefaultDispatcherProvider
import ts.fortytwo.engine.TsEngine

class AppContainer(private val context: Context) {
    val clock: Clock = SystemClock()
    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
    val logger: Logger = Logger(clock)
    val engine: TsEngine = when (val r = EngineFactory.create("demo")) {
        is ts.fortytwo.core.Outcome.Ok -> r.value
        is ts.fortytwo.core.Outcome.Err -> throw IllegalStateException(r.error.toString())
    }
}