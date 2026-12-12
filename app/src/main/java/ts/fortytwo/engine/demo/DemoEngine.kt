package ts.fortytwo.engine.demo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import ts.fortytwo.core.AppError
import ts.fortytwo.core.Outcome
import ts.fortytwo.engine.Capability
import ts.fortytwo.engine.EngineInfo
import ts.fortytwo.engine.ServerState
import ts.fortytwo.engine.TsEngine
import ts.fortytwo.engine.event.TsEvent
import ts.fortytwo.engine.model.ChannelId
import ts.fortytwo.engine.model.ConnectParams
import ts.fortytwo.engine.model.MemberId
import java.util.Random

class DemoEngine : TsEngine {
    override val info = EngineInfo(
        id = "demo",
        displayName = "Demo engine",
        isSimulated = true,
        supports = setOf(Capability.CONNECT, Capability.CHANNELS, Capability.CHAT, Capability.FILES, Capability.VIDEO, Capability.AUDIO, Capability.ADMIN)
    )

    private val _state = MutableStateFlow(ServerState())
    override val state: Flow<ServerState> = _state

    private val _events = MutableSharedFlow<TsEvent>(extraBufferCapacity = 64)
    override val events: Flow<TsEvent> = _events

    private val rng = Random(42)

    override suspend fun connect(params: ConnectParams): Outcome<Unit> {
        if (params.host.contains("timeout")) {
            kotlinx.coroutines.delay(8000)
            return Outcome.Err(AppError.Network("connection timeout"))
        }
        if (params.password == "wrong") {
            return Outcome.Err(AppError.Auth("invalid password"))
        }
        kotlinx.coroutines.delay(500)
        _state.value = ServerState(
            status = ts.fortytwo.engine.ConnectionStatus.CONNECTED,
            serverName = "Demo Server",
            channels = DemoWorld.channels(),
            members = DemoWorld.members(),
            myMemberId = MemberId(1)
        )
        return Outcome.Ok(Unit)
    }

    override suspend fun disconnect(): Outcome<Unit> {
        _state.value = ServerState()
        return Outcome.Ok(Unit)
    }

    override suspend fun joinChannel(id: ChannelId): Outcome<Unit> {
        if (DemoWorld.channelName(id) == "drop") {
            kotlinx.coroutines.delay(2000)
            _events.emit(TsEvent.ConnectionLost("channel dropped"))
            return Outcome.Err(AppError.Network("dropped"))
        }
        _state.value = _state.value.copy(subscribedChannelIds = _state.value.subscribedChannelIds + id)
        return Outcome.Ok(Unit)
    }

    override suspend fun sendMessage(channelId: ChannelId, text: String): Outcome<Unit> {
        val msg = TsEvent.Message(
            id = ts.fortytwo.engine.model.MessageId(System.currentTimeMillis()),
            channelId = channelId,
            senderId = MemberId(1),
            text = text,
            timestamp = System.currentTimeMillis()
        )
        _events.emit(msg)
        return Outcome.Ok(Unit)
    }

    override suspend fun sendPrivateMessage(memberId: MemberId, text: String): Outcome<Unit> {
        return Outcome.Ok(Unit)
    }
}