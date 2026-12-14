package ts.fortitalk.engine

import kotlinx.coroutines.flow.Flow
import ts.fortitalk.core.Outcome
import ts.fortitalk.engine.event.TsEvent
import ts.fortitalk.engine.media.ChannelFile
import ts.fortitalk.engine.media.VideoKind
import ts.fortitalk.engine.media.VideoParticipant
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.ConnectParams
import ts.fortitalk.engine.model.MemberId

interface TsEngine {
    val info: EngineInfo
    val state: Flow<ServerState>
    val events: Flow<TsEvent>

    fun myPermissions(): ts.fortitalk.engine.permission.Permissions =
        ts.fortitalk.engine.permission.Permissions(emptySet())

    suspend fun connect(params: ConnectParams): Outcome<Unit>
    suspend fun disconnect(): Outcome<Unit>
    suspend fun joinChannel(id: ChannelId): Outcome<Unit>
    suspend fun sendMessage(channelId: ChannelId, text: String): Outcome<Unit>
    suspend fun sendPrivateMessage(memberId: MemberId, text: String): Outcome<Unit>
    suspend fun poke(memberId: MemberId, message: String): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun sendImage(channelId: ChannelId, uri: String): Outcome<Unit> = Outcome.Ok(Unit)

    suspend fun setVoiceMode(mode: ts.fortitalk.engine.media.VoiceMode, thresholdDb: Int): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun setTalking(talking: Boolean): Outcome<Unit> = Outcome.Ok(Unit)

    suspend fun listChannelFiles(channelId: ChannelId, path: String): Outcome<List<ChannelFile>> =
        Outcome.Ok(emptyList())
    suspend fun uploadFile(channelId: ChannelId, path: String, name: String, size: Long): Outcome<Unit> = Outcome.Ok(Unit)
    // Real file pick (content:// Uri as a string): PocketTsEngine overrides this.
    suspend fun uploadFromUri(channelId: ChannelId, uri: String): Outcome<Unit> =
        uploadFile(channelId, uri, uri.substringAfterLast('/'), 0)
    suspend fun downloadFile(channelId: ChannelId, path: String): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun deleteFile(channelId: ChannelId, path: String): Outcome<Unit> = Outcome.Ok(Unit)

    suspend fun startVideo(kind: VideoKind): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun stopVideo(kind: VideoKind): Outcome<Unit> = Outcome.Ok(Unit)
    fun videoParticipants(): List<VideoParticipant> = emptyList()

    suspend fun moveMember(memberId: MemberId, toChannel: ChannelId): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun kickMember(memberId: MemberId, reason: String): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun banMember(memberId: MemberId, reason: String, minutes: Int): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun createChannel(name: String, parentId: ChannelId?): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun renameChannel(id: ChannelId, name: String): Outcome<Unit> = Outcome.Ok(Unit)
    suspend fun deleteChannel(id: ChannelId): Outcome<Unit> = Outcome.Ok(Unit)
}
