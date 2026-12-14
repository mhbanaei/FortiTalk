package ts.fortitalk.engine.real

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import io.github.korppujauho.pocketts.proto.ChannelEdits
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.proto.Command
import io.github.korppujauho.pocketts.proto.Commands
import io.github.korppujauho.pocketts.proto.Crypto
import io.github.korppujauho.pocketts.proto.FileTransfer
import io.github.korppujauho.pocketts.proto.Identity
import io.github.korppujauho.pocketts.proto.Pictures
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.proto.TsClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CompletableDeferred
import ts.fortitalk.core.ActivityLog
import ts.fortitalk.core.AppError
import ts.fortitalk.core.Outcome
import ts.fortitalk.engine.Capability
import ts.fortitalk.engine.Channel
import ts.fortitalk.engine.ConnectionStatus
import ts.fortitalk.engine.EngineInfo
import ts.fortitalk.engine.Member
import ts.fortitalk.engine.ServerState
import ts.fortitalk.engine.TsEngine
import ts.fortitalk.engine.event.ChannelInfo
import ts.fortitalk.engine.event.MemberInfo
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
import ts.fortitalk.security.SecureStore
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Real TeamSpeak 3/6 protocol engine, based on the PocketTS `tsproto` client
 * (vendored in thirdparty/tsproto, GPL-3.0 — see LICENSE-PocketTS-GPL3.txt).
 * Handles channels, chat, voice (Opus via Android MediaCodec), admin actions
 * and channel files. Video streaming (WebRTC) is not ported yet.
 *
 * Message text and passwords are never written to the activity log — lengths only.
 */
class PocketTsEngine(context: Context) : TsEngine, TsClient.Listener {
    private val appContext = context.applicationContext
    private val store = SecureStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val info = EngineInfo(
        id = "pocketts",
        displayName = "FortiTalk Real (PocketTS protocol)",
        isSimulated = false,
        supports = setOf(
            Capability.CONNECT, Capability.CHANNELS, Capability.CHAT,
            Capability.AUDIO, Capability.ADMIN, Capability.FILES
        )
    )

    private val _state = MutableStateFlow(ServerState())
    override val state: Flow<ServerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TsEvent>(extraBufferCapacity = 256)
    override val events: Flow<TsEvent> = _events.asSharedFlow()

    private val model = ServerModel()
    private val chat = Chat()
    @Volatile private var client: TsClient? = null
    @Volatile private var files: FileTransfer? = null

    @Volatile private var intentionalDisconnect = false
    @Volatile private var connectingInProgress = false
    @Volatile private var connectDeferred: CompletableDeferred<Outcome<Unit>>? = null
    @Volatile private var lastHost = ""

    private val pendingAdmin = ConcurrentHashMap<String, CompletableDeferred<Outcome<Unit>>>()
    private val pendingJoin = ConcurrentHashMap<String, CompletableDeferred<Outcome<Unit>>>()
    private val adminSeq = AtomicInteger(0)
    private val joinSeq = AtomicInteger(0)
    private val msgSeq = AtomicLong(1)

    private val players = ConcurrentHashMap<Int, AndroidOpusPlayer>()
    private val talkingClients = ConcurrentHashMap<Int, Boolean>()
    private val mic = AndroidOpusMic()
    @Volatile private var voiceMode: VoiceMode = VoiceMode.OFF
    @Volatile private var pushTalking = false
    // Mirrors the "am I transmitting?" state that the voice loop last published,
    // so the local mic indicator flips exactly when audio actually goes out.
    @Volatile private var lastSelfTalking = false
    @Volatile private var thresholdDb = -40
    @Volatile private var voiceJob: kotlinx.coroutines.Job? = null
    @Volatile private var wasSendingVoice = false

    // ---------- identity ----------

    private fun loadOrCreateIdentity(): Identity {
        val saved = store.getString("pocketts_identity")
        if (saved.isNotBlank()) {
            try {
                return Identity.import(saved)
            } catch (_: Exception) {
                ActivityLog.warn("ENGINE", "saved pocketts identity unreadable, making a new one")
            }
        }
        val id = Identity.generate(securityLevel = 8)
        try {
            store.putString("pocketts_identity", id.export())
        } catch (_: Exception) {
        }
        ActivityLog.info("ENGINE", "new pocketts identity created and saved")
        return id
    }

    // ---------- state publishing ----------

    private fun updateState(transform: (ServerState) -> ServerState) {
        _state.value = transform(_state.value)
    }

    private fun publish(status: ConnectionStatus = _state.value.status) {
        val channels = ArrayList<Channel>()
        fun walk(nodes: List<ServerModel.Node>, parentId: ChannelId?) {
            nodes.forEachIndexed { index, node ->
                val ch = node.channel
                channels.add(
                    Channel(
                        id = ChannelId(ch.id),
                        name = ch.displayName,
                        parentId = parentId,
                        order = index
                    )
                )
                walk(node.children, ChannelId(ch.id))
            }
        }
        walk(model.tree(), null)
        val members = model.clients.values.filter { it.type == 0 }.map { cl ->
            Member(
                id = MemberId(cl.id),
                nickname = cl.nickname,
                channelId = ChannelId(cl.channel),
                isTalking = talkingClients[cl.id] == true || cl.talking ||
                    (
                        cl.id == model.ownClientId && when (voiceMode) {
                            VoiceMode.PUSH_TO_TALK -> pushTalking
                            VoiceMode.VOICE_ACTIVATION -> mic.talking
                            VoiceMode.OFF -> false
                        }
                        )
            )
        }
        updateState {
            it.copy(
                status = status,
                serverName = model.serverName.ifBlank { lastHost },
                channels = channels,
                members = members,
                myMemberId = if (model.ownClientId > 0) MemberId(model.ownClientId) else it.myMemberId,
                subscribedChannelIds = channels.map { c -> c.id }.toSet()
            )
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

    private fun stopAllAudio() {
        voiceJob?.cancel()
        voiceJob = null
        wasSendingVoice = false
        try { mic.stop() } catch (_: Exception) {}
        players.values.forEach { try { it.stop() } catch (_: Exception) {} }
        players.clear()
        talkingClients.clear()
    }

    private fun startVoiceLoop() {
        voiceJob?.cancel()
        wasSendingVoice = false
        voiceJob = scope.launch {
            while (isActive) {
                val c = client
                if (c != null && c.state == TsClient.State.CONNECTED) {
                    val shouldTalk = when (voiceMode) {
                        VoiceMode.OFF -> false
                        VoiceMode.PUSH_TO_TALK -> pushTalking
                        VoiceMode.VOICE_ACTIVATION -> mic.talking
                    }
                    if (shouldTalk != lastSelfTalking) {
                        lastSelfTalking = shouldTalk
                        val myId = model.ownClientId
                        if (myId > 0) {
                            updateState { st ->
                                st.copy(members = st.members.map { m ->
                                    if (m.id.raw == myId) m.copy(isTalking = shouldTalk) else m
                                })
                            }
                        }
                    }
                    if (shouldTalk && !mic.muted) {
                        val frame = mic.provide()
                        if (frame.isNotEmpty()) {
                            val codec = model.ownChannel?.codec ?: 4
                            c.sendVoice(codec, frame)
                            wasSendingVoice = true
                        }
                    } else if (wasSendingVoice) {
                        val codec = model.ownChannel?.codec ?: 4
                        c.sendVoiceStop(codec)
                        wasSendingVoice = false
                    }
                }
                delay(8)
            }
        }
    }

    // ---------- TsClient.Listener ----------

    override fun onConnected(clientId: Int) {
        ActivityLog.info("ENGINE", "pocketts connected, my client id=$clientId")
        val c = client ?: return
        // Quiet lists first (as PocketTS does): group icons + server variables.
        // Refusals for these are not shown to the user.
        listOf("servergrouplist", "channelgrouplist", "servergetvariables").forEachIndexed { i, cmd ->
            c.sendCommand(Commands.build(cmd, "return_code" to "quiet-$i"))
        }
        if (voiceMode != VoiceMode.OFF) mic.start()
        startVoiceLoop()
        connectingInProgress = false
        publish(ConnectionStatus.CONNECTED)
        connectDeferred?.complete(Outcome.Ok(Unit))
        connectDeferred = null
    }

    override fun onCommand(cmd: Command) {
        // File transfers wait for answers on their own commands: feed them first.
        files?.onCommand(cmd)

        when (cmd.name) {
            "channellistfinished" -> client?.sendCommand("channelsubscribeall")
            "notifychannelcreated" -> client?.sendCommand(
                Commands.build("channelsubscribe", "cid" to cmd["cid"])
            )
            "error" -> handleError(cmd)
        }

        // PocketTS order: chat first (a move's line needs where they were), then the model.
        val result = try {
            chat.handle(cmd, model)
        } catch (_: Exception) {
            null
        }
        val changed = try {
            model.apply(cmd)
        } catch (_: Exception) {
            false
        }

        handleChatResult(result)
        handleMemberEvents(cmd)

        if (changed || result?.message != null || result?.changed?.isNotEmpty() == true) {
            if (_state.value.status == ConnectionStatus.CONNECTED) publish()
        }
    }

    private fun handleError(cmd: Command) {
        val id = cmd["id"] ?: return
        if (id == "0") {
            val rc = cmd["return_code"]
            if (rc != null) {
                pendingAdmin.remove(rc)?.complete(Outcome.Ok(Unit))
                pendingJoin.remove(rc)?.complete(Outcome.Ok(Unit))
            }
            return
        }
        val rc = cmd["return_code"]
        val msg = cmd["msg"].orEmpty()
        ActivityLog.warn("ENGINE", "server error id=$id rc=$rc msg=${msg.take(120)}")
        if (rc != null) {
            pendingAdmin.remove(rc)?.complete(Outcome.Err(AppError.Network(msg.ifBlank { "refused by server ($id)" })))
            pendingJoin.remove(rc)?.complete(Outcome.Err(AppError.Network(msg.ifBlank { "join refused ($id)" })))
        }
        val quiet = rc != null && (rc.startsWith("ft-") || rc.startsWith("quiet-") ||
            rc.startsWith("admin-") || rc.startsWith("join-"))
        if (!quiet && _state.value.status == ConnectionStatus.CONNECTED && msg.isNotBlank()) {
            _events.tryEmit(TsEvent.ServerMessage(msg))
        }
    }

    private fun handleChatResult(result: Chat.Result?) {
        if (result == null) return
        result.poke?.let { poke ->
            ActivityLog.info("ENGINE", "onClientPoke invoker=${poke.fromId} len=${poke.text.length}")
            val text = if (poke.text.isBlank()) "${poke.fromName} poked you" else "${poke.fromName} poked you: ${poke.text}"
            _events.tryEmit(TsEvent.Poke(MemberId(poke.fromId), text))
        }
        val (key, entry) = result.message ?: return
        if (entry.event != null) return // join/leave line, not a chat message
        when (key) {
            is Chat.Key.Channel -> {
                _events.tryEmit(
                    TsEvent.Message(
                        MessageId(msgSeq.getAndIncrement()),
                        ChannelId(key.id),
                        MemberId(entry.senderId),
                        entry.text,
                        entry.time
                    )
                )
            }
            is Chat.Key.Private -> {
                _events.tryEmit(
                    TsEvent.Message(
                        MessageId(msgSeq.getAndIncrement()),
                        ChannelId(0),
                        MemberId(entry.senderId),
                        entry.text,
                        entry.time
                    )
                )
            }
        }
    }

    private fun handleMemberEvents(cmd: Command) {
        when (cmd.name) {
            "notifycliententerview" -> for (g in cmd.groups) {
                val id = g["clid"]?.toIntOrNull() ?: continue
                val nick = g["client_nickname"] ?: "User $id"
                val cid = g["ctid"]?.toIntOrNull() ?: 0
                _events.tryEmit(TsEvent.MemberJoined(MemberInfo(MemberId(id), nick, ChannelId(cid))))
            }
            "notifyclientleftview" -> for (g in cmd.groups) {
                val id = g["clid"]?.toIntOrNull() ?: continue
                talkingClients.remove(id)
                _events.tryEmit(TsEvent.MemberLeft(MemberId(id)))
            }
            "notifyclientmoved" -> for (g in cmd.groups) {
                val id = g["clid"]?.toIntOrNull() ?: continue
                val cid = g["ctid"]?.toIntOrNull() ?: 0
                _events.tryEmit(TsEvent.MemberMoved(MemberId(id), ChannelId(cid)))
            }
            "notifychannelcreated" -> for (g in cmd.groups) {
                val id = g["cid"]?.toIntOrNull() ?: continue
                val name = g["channel_name"] ?: "Channel $id"
                val parent = g["cpid"]?.toIntOrNull()
                _events.tryEmit(
                    TsEvent.ChannelCreated(
                        ChannelInfo(ChannelId(id), name, if (parent == null || parent == 0) null else ChannelId(parent))
                    )
                )
            }
            "notifychanneledited" -> for (g in cmd.groups) {
                val id = g["cid"]?.toIntOrNull() ?: continue
                val name = g["channel_name"] ?: model.channels[id]?.displayName ?: "Channel $id"
                _events.tryEmit(TsEvent.ChannelUpdated(ChannelInfo(ChannelId(id), name, null)))
            }
            "notifychanneldeleted" -> for (g in cmd.groups) {
                val id = g["cid"]?.toIntOrNull() ?: continue
                _events.tryEmit(TsEvent.ChannelDeleted(ChannelId(id)))
            }
        }
    }

    override fun onVoice(voice: TsClient.Voice) {
        if (voice.clientId == model.ownClientId) return
        if (voice.codec == 4 || voice.codec == 5) {
            try {
                playerFor(voice.clientId).offer(voice.data)
            } catch (_: Exception) {
            }
        }
    }

    override fun onDisconnected(reason: String?) {
        ActivityLog.info("ENGINE", "pocketts disconnected reason=${reason ?: "intentional"} intentional=$intentionalDisconnect")
        files?.onDisconnected()
        files = null
        val deferred = connectDeferred
        connectDeferred = null
        connectingInProgress = false
        stopAllAudio()
        if (deferred != null && !deferred.isCompleted) {
            deferred.complete(
                Outcome.Err(AppError.Network(reason ?: client?.end?.name ?: "connection closed"))
            )
        }
        if (!intentionalDisconnect) {
            val text = reason ?: "Connection lost."
            _events.tryEmit(TsEvent.ConnectionLost(text))
            updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
        } else {
            updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
        }
    }

    // ---------- connect / disconnect ----------

    override suspend fun connect(params: ConnectParams): Outcome<Unit> = withContext(Dispatchers.IO) {
        if (connectingInProgress) {
            return@withContext Outcome.Err(AppError.Unknown("Connection already in progress."))
        }
        val alreadyConnected = client != null && _state.value.status == ConnectionStatus.CONNECTED
        if (alreadyConnected) {
            disconnectInternal()
            delay(400)
        }
        connectingInProgress = true
        intentionalDisconnect = false
        lastHost = params.host
        model.clear()
        chat.clear()
        try {
            val identity = loadOrCreateIdentity()
            val deferred = CompletableDeferred<Outcome<Unit>>()
            connectDeferred = deferred
            val c = TsClient(this@PocketTsEngine) { line ->
                ActivityLog.info("PROTO", line.take(200))
            }
            client = c
            files = FileTransfer(c)
            updateState { it.copy(status = ConnectionStatus.CONNECTING, serverName = params.host) }
            c.connect(
                TsClient.Options(
                    host = params.host,
                    port = if (params.port in 1..65535) params.port else 9987,
                    identity = identity,
                    nickname = params.nickname,
                    serverPassword = params.password
                )
            )
            val result = withTimeoutOrNull(30_000) { deferred.await() }
            connectingInProgress = false
            when (result) {
                is Outcome.Ok -> {
                    ActivityLog.info("ENGINE", "pocketts connect OK to ${params.host}:${params.port}")
                    if (voiceMode != VoiceMode.OFF) mic.start()
                    startVoiceLoop()
                    publish(ConnectionStatus.CONNECTED)
                    Outcome.Ok(Unit)
                }
                is Outcome.Err -> {
                    ActivityLog.error("ENGINE", "pocketts connect FAILED ${params.host}:${params.port} ${result.error}")
                    updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
                    result
                }
                null -> {
                    ActivityLog.error("ENGINE", "pocketts connect timed out to ${params.host}:${params.port}")
                    disconnectInternal()
                    updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
                    Outcome.Err(AppError.Network("Connection timed out. Check the address, port and password."))
                }
            }
        } catch (e: Exception) {
            connectingInProgress = false
            connectDeferred = null
            updateState { it.copy(status = ConnectionStatus.DISCONNECTED) }
            ActivityLog.error("ENGINE", "pocketts connect FAILED ${e.message ?: ""}")
            _events.tryEmit(TsEvent.ConnectionLost(e.message ?: "connect failed"))
            Outcome.Err(AppError.Network(e.message ?: "connect failed", e))
        }
    }

    override suspend fun disconnect(): Outcome<Unit> = withContext(Dispatchers.IO) {
        disconnectInternal()
        connectingInProgress = false
        connectsClear()
        updateState { ServerState() }
        Outcome.Ok(Unit)
    }

    private fun connectsClear() {
        model.clear()
        chat.clear()
    }

    private fun disconnectInternal() {
        intentionalDisconnect = true
        val c = client
        client = null
        val deferred = connectDeferred
        connectDeferred = null
        if (deferred != null && !deferred.isCompleted) {
            deferred.complete(Outcome.Err(AppError.Network("disconnected")))
        }
        try { files?.onDisconnected() } catch (_: Exception) {}
        files = null
        try { c?.disconnect("leaving") } catch (_: Exception) {}
        stopAllAudio()
    }

    // ---------- helpers for admin/join waiting ----------

    private suspend fun sendAndWait(
        pending: ConcurrentHashMap<String, CompletableDeferred<Outcome<Unit>>>,
        code: String,
        command: String
    ): Outcome<Unit> {
        val c = client ?: return Outcome.Err(AppError.Network("not connected"))
        val deferred = CompletableDeferred<Outcome<Unit>>()
        pending[code] = deferred
        c.sendCommand(command)
        val result = withTimeoutOrNull(10_000) { deferred.await() }
        pending.remove(code)
        return result ?: Outcome.Err(AppError.Network("the server did not answer"))
    }

    private fun notConnected(): Outcome.Err = Outcome.Err(AppError.Network("not connected"))

    private fun sendAdmin(command: String): DeferredOutcome = DeferredOutcome(command)

    private class DeferredOutcome(val command: String)

    private suspend fun adminCommand(build: (String) -> String): Outcome<Unit> {
        if (client == null) return notConnected()
        val code = "admin-${adminSeq.incrementAndGet()}"
        return sendAndWait(pendingAdmin, code, build(code))
    }

    // ---------- channels / chat / admin ----------

    override suspend fun joinChannel(id: ChannelId): Outcome<Unit> = withContext(Dispatchers.IO) {
        ActivityLog.action("ENGINE", "joinChannel id=${id.raw}")
        val c = client ?: return@withContext notConnected()
        val code = "join-${joinSeq.incrementAndGet()}"
        val command = Commands.build(
            "clientmove",
            "cid" to id.raw,
            "clid" to c.clientId,
            "cpw" to Crypto.hashPassword("").ifEmpty { null },
            "return_code" to code
        )
        val result = sendAndWait(pendingJoin, code, command)
        if (result is Outcome.Ok) {
            publish()
        }
        result
    }

    override suspend fun sendMessage(channelId: ChannelId, text: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext notConnected()
        if (text.isBlank()) return@withContext Outcome.Ok(Unit)
        c.sendCommand(
            Commands.build("sendtextmessage", "targetmode" to 2, "target" to channelId.raw, "msg" to text)
        )
        ActivityLog.info("ENGINE", "sendMessage sent cid=${channelId.raw} len=${text.length}")
        Outcome.Ok(Unit)
    }

    override suspend fun sendPrivateMessage(memberId: MemberId, text: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext notConnected()
        if (text.isBlank()) return@withContext Outcome.Ok(Unit)
        val uid = try {
            model.clients[memberId.raw]?.uid
        } catch (_: Exception) {
            null
        }
        if (!uid.isNullOrEmpty()) {
            chat.sendingPrivate(memberId.raw, uid)
        }
        c.sendCommand(
            Commands.build("sendtextmessage", "targetmode" to 1, "target" to memberId.raw, "msg" to text)
        )
        ActivityLog.info("ENGINE", "sendPrivate sent to=${memberId.raw} len=${text.length}")
        Outcome.Ok(Unit)
    }

    override suspend fun poke(memberId: MemberId, message: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val c = client ?: return@withContext notConnected()
        c.sendCommand(
            Commands.build("clientpoke", "clid" to memberId.raw, "msg" to message.trim().take(100))
        )
        ActivityLog.info("ENGINE", "poke sent to=${memberId.raw} len=${message.length}")
        Outcome.Ok(Unit)
    }

    override suspend fun moveMember(memberId: MemberId, toChannel: ChannelId): Outcome<Unit> = withContext(Dispatchers.IO) {
        val result = adminCommand { code ->
            Commands.build(
                "clientmove", "clid" to memberId.raw, "cid" to toChannel.raw,
                "return_code" to code
            )
        }
        when (result) {
            is Outcome.Ok -> {
                ActivityLog.info("ENGINE", "move OK")
                _events.tryEmit(TsEvent.ServerMessage("Moved member to the channel."))
            }
            is Outcome.Err -> {
                ActivityLog.error("ENGINE", "move FAILED ${result.error}")
                _events.tryEmit(TsEvent.ServerMessage("Move failed: no permission"))
            }
        }
        result
    }

    override suspend fun kickMember(memberId: MemberId, reason: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val result = adminCommand { code ->
            Commands.build(
                "clientkick", "clid" to memberId.raw, "reasonid" to 5,
                "reasonmsg" to reason.trim().take(200).ifEmpty { null },
                "return_code" to code
            )
        }
        when (result) {
            is Outcome.Ok -> {
                ActivityLog.info("ENGINE", "kick OK")
                _events.tryEmit(TsEvent.ServerMessage("Kicked member."))
            }
            is Outcome.Err -> {
                ActivityLog.error("ENGINE", "kick FAILED ${result.error}")
                _events.tryEmit(TsEvent.ServerMessage("Kick failed: no permission"))
            }
        }
        result
    }

    override suspend fun banMember(memberId: MemberId, reason: String, minutes: Int): Outcome<Unit> = withContext(Dispatchers.IO) {
        val seconds = if (minutes <= 0) 0L else minutes * 60L
        val result = adminCommand { code ->
            Commands.build(
                "banclient", "clid" to memberId.raw, "time" to seconds,
                "banreason" to reason.trim().take(200).ifEmpty { null },
                "return_code" to code
            )
        }
        when (result) {
            is Outcome.Ok -> {
                ActivityLog.info("ENGINE", "ban OK")
                _events.tryEmit(TsEvent.ServerMessage("Banned member."))
            }
            is Outcome.Err -> {
                ActivityLog.error("ENGINE", "ban FAILED ${result.error}")
                _events.tryEmit(TsEvent.ServerMessage("Ban failed: no permission"))
            }
        }
        result
    }

    override suspend fun createChannel(name: String, parentId: ChannelId?): Outcome<Unit> = withContext(Dispatchers.IO) {
        val edit = ChannelEdits.create(
            ChannelEdits.Settings(
                name = name,
                parent = parentId?.raw ?: 0,
                after = -1
            )
        )
        val result = adminCommand { code ->
            Commands.build(edit.name, *edit.params.toTypedArray(), "return_code" to code)
        }
        if (result is Outcome.Err) {
            ActivityLog.error("ENGINE", "createChannel FAILED ${result.error}")
        }
        result
    }

    override suspend fun renameChannel(id: ChannelId, name: String): Outcome<Unit> = withContext(Dispatchers.IO) {
        val ch = model.channels[id.raw]
            ?: return@withContext Outcome.Err(AppError.Network("channel not found"))
        val settings = ChannelEdits.settingsOf(ch).copy(name = name)
        val edits = ChannelEdits.edit(ch, settings)
        if (edits.isEmpty()) return@withContext Outcome.Ok(Unit)
        val edit = edits.first()
        val result = adminCommand { code ->
            Commands.build(edit.name, *edit.params.toTypedArray(), "return_code" to code)
        }
        if (result is Outcome.Err) {
            ActivityLog.error("ENGINE", "renameChannel FAILED ${result.error}")
        }
        result
    }

    override suspend fun deleteChannel(id: ChannelId): Outcome<Unit> = withContext(Dispatchers.IO) {
        val ch = model.channels[id.raw]
            ?: return@withContext Outcome.Err(AppError.Network("channel not found"))
        val edit = ChannelEdits.delete(ch)
        val result = adminCommand { code ->
            Commands.build(edit.name, *edit.params.toTypedArray(), "return_code" to code)
        }
        if (result is Outcome.Err) {
            ActivityLog.error("ENGINE", "deleteChannel FAILED ${result.error}")
        }
        result
    }

    // ---------- voice mode ----------

    override suspend fun setVoiceMode(mode: VoiceMode, thresholdDb: Int): Outcome<Unit> {
        voiceMode = mode
        this.thresholdDb = thresholdDb
        mic.thresholdDb = thresholdDb
        mic.muted = (mode == VoiceMode.OFF)
        if (mode == VoiceMode.OFF) {
            pushTalking = false
            client?.let { c ->
                if (wasSendingVoice) c.sendVoiceStop(model.ownChannel?.codec ?: 4)
            }
            wasSendingVoice = false
        } else {
            mic.start()
        }
        return Outcome.Ok(Unit)
    }

    override suspend fun setTalking(talking: Boolean): Outcome<Unit> {
        pushTalking = talking
        if (talking) mic.start()
        val myId = _state.value.myMemberId?.raw ?: client?.clientId ?: return Outcome.Ok(Unit)
        updateState { st ->
            st.copy(members = st.members.map { m -> if (m.id.raw == myId) m.copy(isTalking = talking) else m })
        }
        return Outcome.Ok(Unit)
    }

    override fun myPermissions(): Permissions {
        // Same choice as the ts3j engine: show the admin buttons, the server decides.
        return Permissions(
            setOf(
                Perm.MOVE, Perm.KICK, Perm.BAN, Perm.EDIT_CHANNEL,
                Perm.CREATE_CHANNEL, Perm.UPLOAD, Perm.DELETE_FILE
            )
        )
    }

    // ---------- files ----------

    override suspend fun listChannelFiles(channelId: ChannelId, path: String): Outcome<List<ChannelFile>> =
        withContext(Dispatchers.IO) {
            val ft = files ?: return@withContext notConnectedList()
            try {
                val entries = ft.list(channelId.raw, path)
                val base = if (path == "/") "" else path.trimEnd('/')
                Outcome.Ok(
                    entries.map { e ->
                        ChannelFile(
                            name = e.name,
                            path = "$base/${e.name}",
                            sizeBytes = e.size,
                            isDirectory = e.folder
                        )
                    }
                )
            } catch (e: FileTransfer.Error) {
                ActivityLog.error("FILES", "list FAILED cid=${channelId.raw} path=$path code=${e.code} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(fileErrorText(e)))
            } catch (e: Exception) {
                ActivityLog.error("FILES", "list FAILED cid=${channelId.raw} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(e.message ?: "could not list files", e))
            }
        }

    private fun notConnectedList(): Outcome.Err =
        Outcome.Err(AppError.Network("not connected"))

    private fun fileErrorText(e: FileTransfer.Error): String = when (e.code) {
        FileTransfer.NO_PERMISSION -> "No permission to do that in this channel."
        FileTransfer.FILE_NOT_FOUND -> "That file was not found."
        FileTransfer.WRONG_PASSWORD -> "Wrong channel password."
        FileTransfer.FILE_EXISTS -> "A file with that name already exists."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "File transfer failed."
    }

    private fun safeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.', '_')
        return cleaned.ifBlank { "file" }
    }

    override suspend fun uploadFile(channelId: ChannelId, path: String, name: String, size: Long): Outcome<Unit> =
        withContext(Dispatchers.IO) {
            val ft = files ?: return@withContext Outcome.Err(AppError.Network("not connected"))
            try {
                when {
                    path.startsWith("content://") -> {
                        uploadFromUriInternal(ft, channelId.raw, Uri.parse(path), safeFileName(name))
                    }
                    else -> {
                        val local = File(path)
                        if (!local.isFile) {
                            return@withContext Outcome.Err(
                                AppError.Unsupported("No file data for this upload. Pick a real file from the Files screen.")
                            )
                        }
                        val target = if (path.startsWith("/")) path else "/" + safeFileName(name)
                        ft.upload(channelId.raw, target, local.inputStream(), local.length(), overwrite = true, progress = { done, total ->
                            if (total > 0) {
                                _events.tryEmit(TsEvent.TransferUpdated("up-$target", (done.toFloat() / total).coerceIn(0f, 1f)))
                            }
                        })
                        ActivityLog.info("FILES", "upload OK cid=${channelId.raw} name=$name size=${local.length()}")
                        Outcome.Ok(Unit)
                    }
                }
            } catch (e: FileTransfer.Error) {
                ActivityLog.error("FILES", "upload FAILED code=${e.code} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(fileErrorText(e)))
            } catch (e: Exception) {
                ActivityLog.error("FILES", "upload FAILED ${e.message ?: ""}")
                Outcome.Err(AppError.Network(e.message ?: "upload failed", e))
            }
        }

    override suspend fun uploadFromUri(channelId: ChannelId, uri: String): Outcome<Unit> =
        withContext(Dispatchers.IO) {
            val ft = files ?: return@withContext Outcome.Err(AppError.Network("not connected"))
            try {
                val parsed = Uri.parse(uri)
                val displayName = queryDisplayName(parsed) ?: safeFileName(uri)
                uploadFromUriInternal(ft, channelId.raw, parsed, safeFileName(displayName))
            } catch (e: FileTransfer.Error) {
                ActivityLog.error("FILES", "uploadFromUri FAILED code=${e.code} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(fileErrorText(e)))
            } catch (e: Exception) {
                ActivityLog.error("FILES", "uploadFromUri FAILED ${e.message ?: ""}")
                Outcome.Err(AppError.Network(e.message ?: "upload failed", e))
            }
        }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun uploadFromUriInternal(ft: FileTransfer, cid: Int, uri: Uri, safeName: String): Outcome<Unit> {
        val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return Outcome.Err(AppError.Network("could not read the picked file"))
        if (bytes.size > 25 * 1024 * 1024) {
            return Outcome.Err(AppError.Network("file is too big (25 MB max)"))
        }
        val target = "/$safeName"
        ft.upload(cid, target, bytes, overwrite = true)
        ActivityLog.info("FILES", "upload OK cid=$cid name=$safeName size=${bytes.size}")
        _events.tryEmit(TsEvent.TransferUpdated("up-$target", 1f))
        return Outcome.Ok(Unit)
    }

    override suspend fun downloadFile(channelId: ChannelId, path: String): Outcome<Unit> =
        withContext(Dispatchers.IO) {
            val ft = files ?: return@withContext Outcome.Err(AppError.Network("not connected"))
            try {
                val dir = File(appContext.cacheDir, "fortitalk_downloads").apply { mkdirs() }
                val outFile = File(dir, safeFileName(path))
                val transferId = "down-$path"
                outFile.outputStream().use { out ->
                    ft.download(channelId.raw, path, out, progress = { done, total ->
                        if (total > 0) {
                            _events.tryEmit(TsEvent.TransferUpdated(transferId, (done.toFloat() / total).coerceIn(0f, 1f)))
                        }
                    })
                }
                ActivityLog.info("FILES", "download OK cid=${channelId.raw} path=$path size=${outFile.length()}")
                _events.tryEmit(TsEvent.TransferUpdated(transferId, 1f))
                Outcome.Ok(Unit)
            } catch (e: FileTransfer.Error) {
                ActivityLog.error("FILES", "download FAILED code=${e.code} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(fileErrorText(e)))
            } catch (e: Exception) {
                ActivityLog.error("FILES", "download FAILED ${e.message ?: ""}")
                Outcome.Err(AppError.Network(e.message ?: "download failed", e))
            }
        }

    override suspend fun deleteFile(channelId: ChannelId, path: String): Outcome<Unit> =
        withContext(Dispatchers.IO) {
            val ft = files ?: return@withContext Outcome.Err(AppError.Network("not connected"))
            try {
                ft.delete(channelId.raw, path)
                ActivityLog.info("FILES", "delete OK cid=${channelId.raw} path=$path")
                Outcome.Ok(Unit)
            } catch (e: FileTransfer.Error) {
                ActivityLog.error("FILES", "delete FAILED code=${e.code} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(fileErrorText(e)))
            } catch (e: Exception) {
                ActivityLog.error("FILES", "delete FAILED ${e.message ?: ""}")
                Outcome.Err(AppError.Network(e.message ?: "delete failed", e))
            }
        }

    // ---------- images in chat ----------

    override suspend fun sendImage(channelId: ChannelId, uri: String): Outcome<Unit> =
        withContext(Dispatchers.IO) {
            val c = client ?: return@withContext Outcome.Err(AppError.Network("not connected"))
            val ft = files ?: return@withContext Outcome.Err(AppError.Network("not connected"))
            try {
                val parsed = Uri.parse(uri)
                val bytes = appContext.contentResolver.openInputStream(parsed)?.use { it.readBytes() }
                    ?: return@withContext Outcome.Err(AppError.Network("could not read that image"))
                if (bytes.size > Pictures.PICTURE_UPLOAD_MAX_BYTES) {
                    return@withContext Outcome.Err(AppError.Network("image is too big"))
                }
                val type = Pictures.type(bytes)
                    ?: return@withContext Outcome.Err(AppError.Unsupported("that file is not a supported image"))
                val random = UUID.randomUUID().toString().replace("-", "").take(8)
                val name = Pictures.pictureName(type, random)
                try {
                    ft.createDirectory(channelId.raw, Pictures.PICTURE_FOLDER)
                } catch (_: Exception) {
                    // folder may already exist; the upload below decides
                }
                val target = "${Pictures.PICTURE_FOLDER}/$name"
                ft.upload(channelId.raw, target, bytes, overwrite = false)
                c.sendCommand(
                    Commands.build(
                        "sendtextmessage", "targetmode" to 2, "target" to channelId.raw,
                        "msg" to Pictures.pictureMessage(name, channelId.raw)
                    )
                )
                ActivityLog.info("FILES", "image sent cid=${channelId.raw} type=${type.ext} size=${bytes.size}")
                _events.tryEmit(TsEvent.TransferUpdated("img-$name", 1f))
                Outcome.Ok(Unit)
            } catch (e: FileTransfer.Error) {
                ActivityLog.error("FILES", "sendImage FAILED code=${e.code} ${e.message ?: ""}")
                Outcome.Err(AppError.Network(fileErrorText(e)))
            } catch (e: Exception) {
                ActivityLog.error("FILES", "sendImage FAILED ${e.message ?: ""}")
                Outcome.Err(AppError.Network(e.message ?: "could not send image", e))
            }
        }

    // ---------- video (not ported yet) ----------

    override suspend fun startVideo(kind: VideoKind): Outcome<Unit> =
        Outcome.Err(AppError.Unsupported("Video streaming is not in this engine yet. Voice, chat and files work."))

    override suspend fun stopVideo(kind: VideoKind): Outcome<Unit> = Outcome.Ok(Unit)

    override fun videoParticipants(): List<VideoParticipant> = emptyList()
}
