package ts.fortitalk.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

interface DispatcherProvider {
    val main: CoroutineDispatcher
    val default: CoroutineDispatcher
    val io: CoroutineDispatcher
    val immediate: CoroutineDispatcher
}

class DefaultDispatcherProvider : DispatcherProvider {
    override val main get() = Dispatchers.Main
    override val default get() = Dispatchers.Default
    override val io get() = Dispatchers.IO
    override val immediate get() = Dispatchers.Main.immediate
}