package ts.fortitalk.di

import android.content.Context
import ts.fortitalk.core.AppError
import ts.fortitalk.core.Outcome
import ts.fortitalk.engine.TsEngine
import ts.fortitalk.engine.demo.DemoEngine
import ts.fortitalk.engine.real.PocketTsEngine
import ts.fortitalk.engine.real.RealTs3Engine

object EngineFactory {
    fun create(id: String, context: Context? = null): Outcome<TsEngine> = when (id) {
        "demo" -> Outcome.Ok(DemoEngine())
        "pocketts" -> if (context == null) Outcome.Err(AppError.Validation("context required"))
            else Outcome.Ok(PocketTsEngine(context))
        "ts3j-real", "real" -> if (context == null) Outcome.Err(AppError.Validation("context required"))
            else Outcome.Ok(RealTs3Engine(context))
        else -> Outcome.Err(AppError.Unsupported("engine $id not supported"))
    }
}
