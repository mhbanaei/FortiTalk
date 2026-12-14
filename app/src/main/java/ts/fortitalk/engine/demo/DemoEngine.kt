package ts.fortitalk.engine.demo

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import ts.fortitalk.core.AppError
import ts.fortitalk.core.Outcome
import ts.fortitalk.engine.Capability
import ts.fortitalk.engine.Channel
import ts.fortitalk.engine.EngineInfo
import ts.fortitalk.engine.Member
import ts.fortitalk.engine.ServerState
import ts.fortitalk.engine.TsEngine
import ts.fortitalk.engine.event.TsEvent
import ts.fortitalk.engine.media.ChannelFile
import ts.fortitalk.engine.media.VideoKind
import ts.fortitalk.engine.media.VideoParticipant
import ts.fortitalk.engine.media.VoiceMode
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.ConnectParams
import ts.fortitalk.engine.model.MemberId
import ts.fortitalk.engine.model.MessageId
import ts.fortitalk.engine.permission.Perm
import ts.fortitalk.engine.permission.Permissions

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

    private var videoOwn: VideoParticipant? = null
    private var peersVideo: List<VideoParticipant> = listOf(
        VideoParticipant(MemberId(2), VideoKind.CAMERA),
        VideoParticipant(MemberId(3), VideoKind.SCREEN_SHARE),
    )

    override fun myPermissions(): Permissions = Permissions(
        setOf(Perm.MOVE, Perm.KICK, Perm.BAN, Perm.EDIT_CHANNEL, Perm.CREATE_CHANNEL, Perm.UPLOAD, Perm.DELETE_FILE)
    )

    override suspend fun connect(params: ConnectParams): Outcome<Unit> {
        if (params.host.contains("timeout")) {
            delay(8000)
            return Outcome.Err(AppError.Network("connection timeout"))
        }
        if (params.password == "wrong") return Outcome.Err(AppError.Auth("invalid password"))
        delay(500)
        val me = Member(MemberId(1), params.nickname.ifBlank { "You" }, ChannelId(1))
        _state.value = ServerState(
            status = ts.fortitalk.engine.ConnectionStatus.CONNECTED,
            serverName = "My Server",
            channels = DemoWorld.channels(),
            members = DemoWorld.members().filter { it.id != MemberId(1) } + me,
            myMemberId = MemberId(1),
            subscribedChannelIds = setOf(ChannelId(1))
        )
        return Outcome.Ok(Unit)
    }

    override suspend fun disconnect(): Outcome<Unit> {
        _state.value = ServerState()
        videoOwn = null
        return Outcome.Ok(Unit)
    }

    override suspend fun joinChannel(id: ChannelId): Outcome<Unit> {
        if (DemoWorld.channelName(id) == "drop") {
            delay(2000)
            _events.emit(TsEvent.ConnectionLost("channel dropped"))
            return Outcome.Err(AppError.Network("dropped"))
        }
        val s = _state.value
        _state.value = s.copy(
            subscribedChannelIds = s.subscribedChannelIds + id,
            members = s.members.map { if (it.id == MemberId(1)) it.copy(channelId = id) else it }
        )
        return Outcome.Ok(Unit)
    }

    override suspend fun sendMessage(channelId: ChannelId, text: String): Outcome<Unit> {
        _events.emit(
            TsEvent.Message(
                id = MessageId(System.currentTimeMillis()),
                channelId = channelId,
                senderId = MemberId(1),
                text = text,
                timestamp = System.currentTimeMillis()
            )
        )
        return Outcome.Ok(Unit)
    }

    override suspend fun sendPrivateMessage(memberId: MemberId, text: String): Outcome<Unit> {
        _events.emit(
            TsEvent.Message(
                id = MessageId(System.currentTimeMillis()),
                channelId = ChannelId(0),
                senderId = MemberId(1),
                text = "PM to ${memberId.raw}: $text",
                timestamp = System.currentTimeMillis()
            )
        )
        return Outcome.Ok(Unit)
    }

    override suspend fun poke(memberId: MemberId, message: String): Outcome<Unit> {
        _events.emit(TsEvent.Poke(MemberId(1), message.ifBlank { "Poke!" }))
        return Outcome.Ok(Unit)
    }

    override suspend fun sendImage(channelId: ChannelId, uri: String): Outcome<Unit> {
        _events.emit(
            TsEvent.Message(
                id = MessageId(System.currentTimeMillis()),
                channelId = channelId,
                senderId = MemberId(1),
                text = "[image] $uri",
                timestamp = System.currentTimeMillis()
            )
        )
        return Outcome.Ok(Unit)
    }

    override suspend fun setVoiceMode(mode: VoiceMode, thresholdDb: Int): Outcome<Unit> =
        Outcome.Ok(Unit.also { _events.tryEmit(TsEvent.ServerMessage("Voice: $mode @ ${thresholdDb}dB")) })

    override suspend fun setTalking(talking: Boolean): Outcome<Unit> {
        val s = _state.value
        _state.value = s.copy(members = s.members.map { if (it.id == MemberId(1)) it.copy(isTalking = talking) else it })
        return Outcome.Ok(Unit)
    }

    override suspend fun listChannelFiles(channelId: ChannelId, path: String): Outcome<List<ChannelFile>> =
        Outcome.Ok(
            listOf(
                ChannelFile("welcome.txt", "/welcome.txt", 2048),
                ChannelFile("shots", "/shots", 0, isDirectory = true),
                ChannelFile("map.png", "/shots/map.png", 512000),
            )
        )

    override suspend fun uploadFile(channelId: ChannelId, path: String, name: String, size: Long): Outcome<Unit> {
        _events.emit(TsEvent.TransferUpdated("up-$name", 0.5f))
        delay(300)
        _events.emit(TsEvent.TransferUpdated("up-$name", 1f))
        return Outcome.Ok(Unit)
    }

    override suspend fun downloadFile(channelId: ChannelId, path: String): Outcome<Unit> {
        _events.emit(TsEvent.TransferUpdated("down-$path", 1f))
        return Outcome.Ok(Unit)
    }

    override suspend fun deleteFile(channelId: ChannelId, path: String): Outcome<Unit> = Outcome.Ok(Unit)

    override suspend fun startVideo(kind: VideoKind): Outcome<Unit> {
        videoOwn = VideoParticipant(MemberId(1), kind, isSelf = true)
        _events.emit(TsEvent.VideoStarted(MemberId(1)))
        return Outcome.Ok(Unit)
    }

    override suspend fun stopVideo(kind: VideoKind): Outcome<Unit> {
        if (videoOwn?.kind == kind) videoOwn = null
        _events.emit(TsEvent.VideoStopped(MemberId(1)))
        return Outcome.Ok(Unit)
    }

    override fun videoParticipants(): List<VideoParticipant> =
        listOfNotNull(videoOwn) + peersVideo

    override suspend fun moveMember(memberId: MemberId, toChannel: ChannelId): Outcome<Unit> {
        val s = _state.value
        _state.value = s.copy(members = s.members.map { if (it.id == memberId) it.copy(channelId = toChannel) else it })
        _events.emit(TsEvent.MemberMoved(memberId, toChannel))
        return Outcome.Ok(Unit)
    }

    override suspend fun kickMember(memberId: MemberId, reason: String): Outcome<Unit> {
        val s = _state.value
        _state.value = s.copy(members = s.members.filterNot { it.id == memberId })
        _events.emit(TsEvent.Kicked(reason.ifBlank { "kicked" }))
        return Outcome.Ok(Unit)
    }

    override suspend fun banMember(memberId: MemberId, reason: String, minutes: Int): Outcome<Unit> {
        val s = _state.value
        _state.value = s.copy(members = s.members.filterNot { it.id == memberId })
        _events.emit(TsEvent.Banned(reason.ifBlank { "banned" }))
        return Outcome.Ok(Unit)
    }

    override suspend fun createChannel(name: String, parentId: ChannelId?): Outcome<Unit> {
        val s = _state.value
        val next = (s.channels.maxOfOrNull { it.id.raw } ?: 0) + 1
        _state.value = s.copy(channels = s.channels + Channel(ChannelId(next), name, parentId, 99))
        return Outcome.Ok(Unit)
    }

    override suspend fun renameChannel(id: ChannelId, name: String): Outcome<Unit> {
        val s = _state.value
        _state.value = s.copy(channels = s.channels.map { if (it.id == id) it.copy(name = name) else it })
        return Outcome.Ok(Unit)
    }

    override suspend fun deleteChannel(id: ChannelId): Outcome<Unit> {
        val s = _state.value
        _state.value = s.copy(channels = s.channels.filterNot { it.id == id })
        return Outcome.Ok(Unit)
    }
}
