package ts.fortitalk.engine.real

import android.content.Context
import com.github.manevolent.ts3j.api.TextMessageTargetMode
import com.github.manevolent.ts3j.audio.Microphone
import com.github.manevolent.ts3j.enums.CodecType
import com.github.manevolent.ts3j.event.ClientJoinEvent
import com.github.manevolent.ts3j.event.ClientLeaveEvent
import com.github.manevolent.ts3j.event.ClientMovedEvent
import com.github.manevolent.ts3j.event.ClientPokeEvent
import com.github.manevolent.ts3j.event.ClientUpdatedEvent
import com.github.manevolent.ts3j.event.ChannelCreateEvent
import com.github.manevolent.ts3j.event.ChannelDeletedEvent
import com.github.manevolent.ts3j.event.ChannelEditedEvent
import com.github.manevolent.ts3j.event.ClientChatComposingEvent
import com.github.manevolent.ts3j.event.TS3Listener
import com.github.manevolent.ts3j.event.TextMessageEvent
import com.github.manevolent.ts3j.identity.LocalIdentity
import com.github.manevolent.ts3j.protocol.packet.PacketBody0Voice
import com.github.manevolent.ts3j.protocol.socket.client.LocalTeamspeakClientSocket
import com.github.manevolent.ts3j.command.SingleCommand
import com.github.manevolent.ts3j.command.parameter.CommandSingleParameter
import com.github.manevolent.ts3j.protocol.ProtocolRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ts.fortitalk.core.ActivityLog
import ts.fortitalk.core.AppError
import ts.fortitalk.core.Outcome
import ts.fortitalk.engine.Channel
import ts.fortitalk.engine.ConnectionStatus
import ts.fortitalk.engine.EngineInfo
import ts.fortitalk.engine.Member
import ts.fortitalk.engine.ServerState
import ts.fortitalk.engine.TsEngine
import ts.fortitalk.engine.Capability
import ts.fortitalk.engine.event.ChannelInfo
import ts.fortitalk.engine.event.MemberInfo
import ts.fortitalk.engine.model.MessageId
import ts.fortitalk.engine.event.TsEvent
import ts.fortitalk.engine.media.ChannelFile
import ts.fortitalk.engine.media.VoiceMode
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.ConnectParams
import ts.fortitalk.engine.model.MemberId
import ts.fortitalk.engine.permission.Perm
import ts.fortitalk.engine.permission.Permissions
import ts.fortitalk.security.SecureStore
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Real TeamSpeak 3 protocol engine via ts3j.
 * Connects to real TS3/TS6 servers (voice, channels, chat, poke).
 * Files/video are not exposed by this library and return Unsupported cleanly.
 */
class RealTs3Engine(context: Context) : TsEngine {
    private val appContext = context.applicationContext
    private val store = SecureStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val info = EngineInfo(
        id = "ts3j-real",
        displayName = "FortiTalk Real (TS3 protocol)",
        isSimulated = false,
        supports = setOf(Capability.CONNECT, Capability.CHANNELS, Capability.CHAT, Capability.AUDIO, Capability.ADMIN)
    )

    private val _state = MutableStateFlow(ServerState())
    override val state: Flow<ServerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TsEvent>(extraBufferCapacity = 256)
    override val events: Flow<TsEvent> = _events.asSharedFlow()

    @Volatile private var client: LocalTeamspeakClientSocket? = null
    @Volatile private var myClientIdState: Int = 0
    @Volatile private var intentionalDisconnect: Boolean = false
    private val msgSeq = AtomicLong(1)
    private val players = ConcurrentHashMap<Int, AndroidOpusPlayer>()
    private val talkingClients = ConcurrentHashMap<Int, Boolean>()

    private val mic = AndroidOpusMic()
    @Volatile private var voiceMode: VoiceMode = VoiceMode.OFF
    @Volatile private var pushTalking: Boolean = false
    @Volatile private var thresholdDb: Int = -40

    /** Whether a connect is currently in progress (prevents duplicate connect calls). */
    @Volatile private var connectingInProgress: Boolean = false

    private fun identityKey(): String = "ts3j_identity"

    private fun loadOrCreateIdentity(): LocalIdentity {
        val saved = store.getString(identityKey())
        if (saved.isNotBlank()) {
            try {
                return LocalIdentity.read(saved.byteInputStream())
            } catch (_: Exception) {
            }
        }
        val id = LocalIdentity.generateNew(10)
        try {
            val baos = java.io.ByteArrayOutputStream()
            id.save(baos)
            store.putString(identityKey(), baos.toString(Charsets.UTF_8.name()))
        } catch (_: Exception) {
        }
        return id
    }

    private fun updateState(transform: (ServerState) -> ServerState) {
        _state.value = transform(_state.value)
    }

    private fun refreshLists() {
        val c = client ?: return
        scope.launch {
            try {
                val channels = c.listChannels().map { ch ->
                    Channel(
                        id = ChannelId(ch.id),
                        name = ch.name ?: "Channel ${ch.id}",
                        parentId = if (ch.parentChannelId == 0) null else ChannelId(ch.parentChannelId),
                        order = ch.order
                    )
                }
                val members = c.listClients().map { cl ->
                    Member(
                        id = MemberId(cl.id),
                        nickname = cl.nickname ?: "User ${cl.id}",
                        channelId = ChannelId(cl.channelId),
                        isTalking = talkingClients[cl.id] == true
                    )
                }
                val myId = c.clientId
                updateState {
                    it.copy(
                        status = ConnectionStatus.CONNECTED,
                        channels = channels,
                        members = members,
                        myMemberId = MemberId(myId)
                    )
                }
            } catch (e: Exception) {
                ActivityLog.error("ENGINE", "refreshLists FAILED ${e.javaClass.simpleName}: ${e.message ?: ""}")
                val msg = e.message ?: ""
                if (msg.contains("permission", ignoreCase = true)) {
                    _events.tryEmit(TsEvent.ServerMessage("This server hides its channel list. Ask an admin for permission, or try another server."))
                }
            }
        }
    }

    private fun playerFor(clientId: Int): AndroidOpusPlayer {
        return players.computeIfAbsent(clientId) {
            AndroidOpusPlayer { cid, talking ->
                val was = talkingClients[cid] == true
                if (was != talking) {
                    talkingClients[cid] = talking
                    updateState { st ->
                        st.copy(members = st.members.map { m ->
                            if (m.id.raw == cid) m.copy(isTalking = talking) else m
                        })
                    }
                }
            }.apply {
                setClient(clientId)
                start()
            }
        }
    }

    override suspend fun connect(params: ConnectParams): Outcome<Unit> = withContext(Dispatchers.IO) {
        // Prevent duplicate connect calls: if already connected or connecting, refuse.
        if (connectingInProgress) {
            return@withContext Outcome.Err(AppError.Unknown("Connection already in progress."))
        }
        val alreadyConnected = client != null && _state.value.status == ConnectionStatus.CONNECTED
        if (alreadyConnected) {
            disconnectInternal()
            // Small delay to let the old socket fully close.
            kotlinx.coroutines.delay(300)
        }
        connectingInProgress = true
        try {
            val c = LocalTeamspeakClientSocket()
            client = c
            c.setIdentity(loadOrCreateIdentity())
            c.setNickname(params.nickname)
            c.setHWID("FortiTalkAndroid")
            c.setMicrophone(object : Microphone {
                override fun isReady(): Boolean {
                    if (voiceMode == VoiceMode.OFF) return false
                    if (voiceMode == VoiceMode.PUSH_TO_TALK && !pushTalking) return false
                    return mic.isReady() || (voiceMode == VoiceMode.VOICE_ACTIVATION && mic.talking)
                }
                override fun getCodec(): CodecType = CodecType.OPUS_VOICE
                override fun provide(): ByteArray = if (isReady()) mic.provide() else ByteArray(0)
                override fun isMuted(): Boolean = voiceMode == VoiceMode.OFF || mic.muted
            })
            if (voiceMode != VoiceMode.OFF) mic.start()

            c.setVoiceHandler { pkt: PacketBody0Voice ->
                try {
                    val cid = pkt.clientId
                    val codec = pkt.codecType
                    if (codec == CodecType.OPUS_VOICE || codec == CodecType.OPUS_MUSIC) {
                        playerFor(cid).offer(pkt.codecData ?: ByteArray(0))
                    }
                } catch (_: Exception) {
                }
            }

            c.addListener(object : TS3Listener {
                override fun onTextMessage(e: TextMessageEvent) {
                    val mode = e.targetMode
                    val text = e.message ?: return
                    val invoker = e.invokerId
                    val sender = e.invokerName?.ifBlank { null } ?: _state.value.members.firstOrNull { it.id.raw == invoker }?.nickname ?: if (invoker == myClientIdState) "You" else "User $invoker"
                    val ts = System.currentTimeMillis()
                    ActivityLog.info("ENGINE", "onTextMessage mode=$mode invoker=$invoker target=${e.get("target")} len=${text.length}")
                    when (mode) {
                        TextMessageTargetMode.CHANNEL -> {
                            val tc = e.get("target")?.toIntOrNull() ?: 0
                            val chId = if (tc > 0) ChannelId(tc) else ChannelId(0)
                            _events.tryEmit(TsEvent.Message(MessageId(msgSeq.getAndIncrement()), chId, MemberId(invoker), text, ts))
                        }
                        TextMessageTargetMode.CLIENT -> {
                            _events.tryEmit(TsEvent.Message(MessageId(msgSeq.getAndIncrement()), ChannelId(0), MemberId(invoker), text, ts))
                        }
                        TextMessageTargetMode.SERVER -> {
                            _events.tryEmit(TsEvent.ServerMessage(text))
                        }
                        else -> {
                            _events.tryEmit(TsEvent.Message(MessageId(msgSeq.getAndIncrement()), ChannelId(0), MemberId(invoker), "$sender: $text", ts))
                        }
                    }
                }

                override fun onClientJoin(e: ClientJoinEvent) {
                    val info = MemberInfo(MemberId(e.clientId), e.clientNickname ?: "User", ChannelId(0))
                    _events.tryEmit(TsEvent.MemberJoined(info))
                    refreshLists()
                }

                override fun onClientLeave(e: ClientLeaveEvent) {
                    _events.tryEmit(TsEvent.MemberLeft(MemberId(e.clientId)))
                    talkingClients.remove(e.clientId)
                    updateState { st -> st.copy(members = st.members.filter { it.id.raw != e.clientId }) }
                }

                override fun onClientMoved(e: ClientMovedEvent) {
                    _events.tryEmit(TsEvent.MemberMoved(MemberId(e.clientId), ChannelId(e.targetChannelId)))
                    updateState { st ->
                        st.copy(members = st.members.map { m ->
                            if (m.id.raw == e.clientId) m.copy(channelId = ChannelId(e.targetChannelId)) else m
                        })
                    }
                }

                override fun onClientChanged(e: ClientUpdatedEvent) {
                    refreshLists()
                }

                override fun onChannelCreate(e: ChannelCreateEvent) {
                    _events.tryEmit(TsEvent.ChannelCreated(ChannelInfo(ChannelId(e.channelId), "Channel ${e.channelId}", null)))
                    refreshLists()
                }

                override fun onChannelDeleted(e: ChannelDeletedEvent) {
                    _events.tryEmit(TsEvent.ChannelDeleted(ChannelId(e.channelId)))
                    updateState { st -> st.copy(channels = st.channels.filter { it.id.raw != e.channelId }) }
                }

                override fun onChannelEdit(e: ChannelEditedEvent) {
                    refreshLists()
                }

                override fun onClientPoke(e: ClientPokeEvent) {
                    val invoker = if (e.invokerId > 0) e.invokerId else 0
                    val who = e.invokerName?.ifBlank { null } ?: _state.value.members.firstOrNull { it.id.raw == invoker }?.nickname ?: "Someone"
                    val raw = e.message ?: ""
                    ActivityLog.info("ENGINE", "onClientPoke invoker=$invoker who=$who len=${raw.length}")
                    _events.tryEmit(TsEvent.Poke(MemberId(invoker), if (raw.isBlank()) "$who poked you" else "$who poked you: $raw"))
                }

                override fun onChannelList(e: com.github.manevolent.ts3j.event.ChannelListEvent) {
                    refreshLists()
                }

                override fun onClientComposing(e: ClientChatComposingEvent) { }

                override fun onDisconnected(e: com.github.manevolent.ts3j.event.DisconnectedEvent) {
                    val reason = e.reasonMessage.ifBlank { "disconnected" }
                    if (intentionalDisconnect) {
                        ActivityLog.info("ENGINE", "Disconnected (intentional): $reason")
                    } else {
                        ActivityLog.error("ENGINE", "Disconnected: $reason")
                        _events.tryEmit(TsEvent.ConnectionLost(reason))
                    }
                    updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
                    stopAllAudio()
                }
            })

            intentionalDisconnect = false
            updateState { it.copy(status = ConnectionStatus.CONNECTING, serverName = params.host) }
            val addr = InetSocketAddress(params.host, if (params.port in 1..65535) params.port else 9987)
            val pw = params.password.ifBlank { null }
            c.connect(addr, pw, 15000L)
            c.subscribeAll()
            val realName = try {
                val cmd = SingleCommand("serverinfo", ProtocolRole.CLIENT)
                val resp: Iterable<com.github.manevolent.ts3j.command.SingleCommand> = c.executeCommand(cmd).get(5000)
                val first = resp.firstOrNull()
                val n: String? = first?.get("virtualserver_name")?.value
                n?.takeIf { it.isNotBlank() }
            } catch (_: Exception) { null }
            ActivityLog.info("ENGINE", "ts3j connected, fetching server info and lists")
            myClientIdState = c.clientId
            updateState { it.copy(status = ConnectionStatus.CONNECTED, serverName = realName ?: params.host, myMemberId = MemberId(c.clientId)) }
            ActivityLog.info("ENGINE", "my client id=${c.clientId}")
            refreshLists()
            connectingInProgress = false
            Outcome.Ok(Unit)
        } catch (e: Exception) {
            connectingInProgress = false
            updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
            _events.tryEmit(TsEvent.ConnectionLost(e.message ?: "connect failed"))
            Outcome.Err(AppError.Network(e.message ?: "connect failed", e))
        }
    }

    override suspend fun disconnect(): Outcome<Unit> = withContext(Dispatchers.IO) {
        disconnectInternal()
        connectingInProgress = false
        updateState { ServerState() }
        Outcome.Ok(Unit)
    }

    private fun stopAllAudio() {
        mic.stop()
        players.values.forEach { try { it.stop() } catch (_: Exception) {} }
        players.clear()
        talkingClients.clear()
    }

    private fun disconnectInternal() {
        intentionalDisconnect = true
        val c = client
        client = null
        try { c?.disconnect("bye") } catch (_: Exception) {}
        try { c?.close() } catch (_: Exception) {}
        stopAllAudio()
    }

    override suspend fun joinChannel(id: ChannelId): Outcome<Unit> = withContext(Dispatchers.IO) {
        ActivityLog.action("ENGINE", "joinChannel id=${id.raw}")
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            c.joinChannel(id.raw, null)
            myClientIdState = c.clientId
            // optimistic local move for myself
            val myId = c.clientId
            updateState { st -> st.copy(members = st.members.map { m -> if (m.id.raw == myId) m.copy(channelId = id) else m }) }
            Outcome.Ok(Unit)
        } catch (e: Exception) {
            Outcome.Err(AppError.Network(e.message ?: "join failed", e))
        }
    }

    override suspend fun sendMessage(channelId: ChannelId, text: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            c.sendChannelMessage(channelId.raw, text)
            ActivityLog.info("ENGINE", "sendMessage OK cid=${channelId.raw} len=${text.length}")
            Outcome.Ok(Unit)
        } catch (e: Exception) {
            ActivityLog.error("ENGINE", "sendMessage FAILED cid=${channelId.raw} ${e.message ?: ""}")
            _events.tryEmit(TsEvent.ServerMessage("Message failed to send: ${e.message ?: "network error"}"))
            ActivityLog.error("ENGINE", "sendPrivate FAILED ${e.message ?: ""}")
            _events.tryEmit(TsEvent.ServerMessage("Private message failed: ${e.message ?: "network error"}"))
            Outcome.Err(AppError.Network(e.message ?: "send failed", e))
        }
    }

    override suspend fun sendPrivateMessage(memberId: MemberId, text: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            c.sendPrivateMessage(memberId.raw, text)
            ActivityLog.info("ENGINE", "sendPrivate OK to=${memberId.raw} len=${text.length}")
            Outcome.Ok(Unit)
        } catch (e: Exception) {
            Outcome.Err(AppError.Network(e.message ?: "send failed", e))
        }
    }

    override suspend fun poke(memberId: MemberId, message: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            c.clientPoke(memberId.raw, message)
            ActivityLog.info("ENGINE", "poke OK to=${memberId.raw} len=${message.length}")
            Outcome.Ok(Unit)
        } catch (e: Exception) {
            ActivityLog.error("ENGINE", "poke FAILED ${e.message ?: ""}")
            _events.tryEmit(TsEvent.ServerMessage("Poke failed: ${e.message ?: "network error"}"))
            Outcome.Err(AppError.Network(e.message ?: "poke failed", e))
        }
    }

    override suspend fun sendImage(channelId: ChannelId, uri: String): Outcome<Unit> =
        Outcome.Err(AppError.Unsupported("Images are not supported by the TS3 protocol engine. Use chat text or channel files in the official client."))

    override suspend fun setVoiceMode(mode: VoiceMode, thresholdDb: Int): Outcome<Unit> {
        voiceMode = mode
        this.thresholdDb = thresholdDb
        mic.thresholdDb = thresholdDb
        mic.muted = (mode == VoiceMode.OFF)
        if (mode == VoiceMode.OFF) {
            pushTalking = false
            mic.talking
        } else {
            mic.start()
        }
        return Outcome.Ok(Unit)
    }

    override suspend fun setTalking(talking: Boolean): Outcome<Unit> {
        pushTalking = talking
        if (talking) mic.start()
        // reflect instantly for self indicator
        val myId = _state.value.myMemberId?.raw ?: client?.clientId ?: return Outcome.Ok(Unit)
        updateState { st -> st.copy(members = st.members.map { m -> if (m.id.raw == myId) m.copy(isTalking = talking) else m }) }
        return Outcome.Ok(Unit)
    }

    override fun myPermissions(): Permissions {
        // ts3j client role is a normal client; server decides. Optimistically allow admin
        // buttons; server will reject if not permitted. Safer for UX than hiding features.
        return Permissions(setOf(Perm.MOVE, Perm.KICK, Perm.BAN, Perm.EDIT_CHANNEL, Perm.CREATE_CHANNEL, Perm.UPLOAD, Perm.DELETE_FILE))
    }

    override suspend fun moveMember(memberId: MemberId, toChannel: ChannelId): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try { c.clientMove(memberId.raw, toChannel.raw, null); ActivityLog.info("ENGINE", "move OK"); _events.tryEmit(TsEvent.ServerMessage("Moved member to the channel.")); Outcome.Ok(Unit) } catch (e: Exception) { ActivityLog.error("ENGINE", "move FAILED ${e.message ?: ""}"); _events.tryEmit(TsEvent.ServerMessage("Move failed: ${e.message ?: "no permission"}")); Outcome.Err(AppError.Network(e.message ?: "move failed", e)) }
    }

    override suspend fun kickMember(memberId: MemberId, reason: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try { c.kick(listOf(memberId.raw), reason); ActivityLog.info("ENGINE", "kick OK"); _events.tryEmit(TsEvent.ServerMessage("Kicked member.")); Outcome.Ok(Unit) } catch (e: Exception) { ActivityLog.error("ENGINE", "kick FAILED ${e.message ?: ""}"); _events.tryEmit(TsEvent.ServerMessage("Kick failed: ${e.message ?: "no permission"}")); Outcome.Err(AppError.Network(e.message ?: "kick failed", e)) }
    }

    override suspend fun banMember(memberId: MemberId, reason: String, minutes: Int): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            val seconds = if (minutes <= 0) 0 else minutes * 60
            c.banClient(memberId.raw, seconds, reason)
            ActivityLog.info("ENGINE", "ban OK")
            _events.tryEmit(TsEvent.ServerMessage("Banned member."))
            Outcome.Ok(Unit)
        } catch (e: Exception) { ActivityLog.error("ENGINE", "ban FAILED ${e.message ?: ""}"); _events.tryEmit(TsEvent.ServerMessage("Ban failed: ${e.message ?: "no permission"}")); Outcome.Err(AppError.Network(e.message ?: "ban failed", e)) }
    }

    override suspend fun createChannel(name: String, parentId: ChannelId?): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            val cmd = SingleCommand("channelcreate", ProtocolRole.CLIENT)
            cmd.add(CommandSingleParameter("channel_name", name))
            if (parentId != null && parentId.raw != 0) cmd.add(CommandSingleParameter("cpid", parentId.raw.toString()))
            cmd.add(CommandSingleParameter("channel_flag_permanent", "1"))
            c.executeCommand(cmd).complete()
            refreshLists()
            Outcome.Ok(Unit)
        } catch (e: Exception) { Outcome.Err(AppError.Network(e.message ?: "create channel failed", e)) }
    }

    override suspend fun renameChannel(id: ChannelId, name: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            val cmd = SingleCommand("channeledit", ProtocolRole.CLIENT)
            cmd.add(CommandSingleParameter("cid", id.raw.toString()))
            cmd.add(CommandSingleParameter("channel_name", name))
            c.executeCommand(cmd).complete()
            refreshLists()
            Outcome.Ok(Unit)
        } catch (e: Exception) { Outcome.Err(AppError.Network(e.message ?: "rename failed", e)) }
    }

    override suspend fun deleteChannel(id: ChannelId): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
        try {
            val cmd = SingleCommand("channeldelete", ProtocolRole.CLIENT)
            cmd.add(CommandSingleParameter("cid", id.raw.toString()))
            cmd.add(CommandSingleParameter("force", "1"))
            c.executeCommand(cmd).complete()
            refreshLists()
            Outcome.Ok(Unit)
        } catch (e: Exception) { Outcome.Err(AppError.Network(e.message ?: "delete channel failed", e)) }
    }

    override suspend fun listChannelFiles(channelId: ChannelId, path: String): Outcome<List<ChannelFile>> =
        Outcome.Err(AppError.Unsupported("Channel files need the official client file transfer; not available in the TS3 engine yet."))

    override suspend fun uploadFile(channelId: ChannelId, path: String, name: String, size: Long): Outcome<Unit> =
        Outcome.Err(AppError.Unsupported("File upload is not available in the TS3 engine yet."))

    override suspend fun downloadFile(channelId: ChannelId, path: String): Outcome<Unit> =
        Outcome.Err(AppError.Unsupported("File download is not available in the TS3 engine yet."))

    override suspend fun deleteFile(channelId: ChannelId, path: String): Outcome<Unit> =
        Outcome.Err(AppError.Unsupported("File delete is not available in the TS3 engine yet."))

    override suspend fun startVideo(kind: ts.fortitalk.engine.media.VideoKind): Outcome<Unit> =
        Outcome.Err(AppError.Unsupported("Video is not part of the TeamSpeak 3 protocol. TS6 video needs the official TS6 engine."))

    override suspend fun stopVideo(kind: ts.fortitalk.engine.media.VideoKind): Outcome<Unit> = Outcome.Ok(Unit)
}
