package ts.fortytwo.di

import ts.fortytwo.core.AppError
import ts.fortytwo.core.Outcome
import ts.fortytwo.engine.TsEngine
import ts.fortytwo.engine.demo.DemoEngine

object EngineFactory {
    fun create(id: String): Outcome<TsEngine> = when (id) {
        "demo" -> Outcome.Ok(DemoEngine())
        else -> Outcome.Err(AppError.Unsupported("engine $id not supported"))
    }
}