package ts.fortytwo.engine

import kotlinx.coroutines.flow.Flow
import ts.fortytwo.core.Outcome
import ts.fortytwo.engine.event.TsEvent
import ts.fortytwo.engine.model.ChannelId
import ts.fortytwo.engine.model.ConnectParams
import ts.fortytwo.engine.model.MemberId

interface TsEngine {
    val info: EngineInfo
    val state: Flow<ServerState>
    val events: Flow<TsEvent>

    suspend fun connect(params: ConnectParams): Outcome<Unit>
    suspend fun disconnect(): Outcome<Unit>
    suspend fun joinChannel(id: ChannelId): Outcome<Unit>
    suspend fun sendMessage(channelId: ChannelId, text: String): Outcome<Unit>
    suspend fun sendPrivateMessage(memberId: MemberId, text: String): Outcome<Unit>
}