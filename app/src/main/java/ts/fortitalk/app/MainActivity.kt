package ts.fortitalk.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ts.fortitalk.core.ActivityLog
import ts.fortitalk.core.Outcome
import ts.fortitalk.engine.ConnectionStatus
import ts.fortitalk.engine.ServerState
import ts.fortitalk.engine.event.TsEvent
import ts.fortitalk.engine.link.TeamSpeakLinkParser
import ts.fortitalk.engine.media.ChannelFile
import ts.fortitalk.engine.media.VideoKind
import ts.fortitalk.engine.media.VoiceMode
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.ConnectParams
import ts.fortitalk.engine.model.MemberId
import ts.fortitalk.ui.MainTabBar
import ts.fortitalk.ui.NoticeBanner
import ts.fortitalk.ui.SecondaryButton
import ts.fortitalk.ui.screens.ChatLine
import ts.fortitalk.ui.screens.ChatScreen
import ts.fortitalk.ui.screens.ConnectScreen
import ts.fortitalk.ui.screens.FavoritesScreen
import ts.fortitalk.ui.screens.FilesScreen
import ts.fortitalk.ui.screens.IdentitiesScreen
import ts.fortitalk.ui.screens.MemberScreen
import ts.fortitalk.ui.screens.PrivateMessageScreen
import ts.fortitalk.ui.screens.ServerScreen
import ts.fortitalk.ui.screens.ServerUiState
import ts.fortitalk.ui.screens.LogScreen
import ts.fortitalk.ui.screens.SettingsScreen
import ts.fortitalk.ui.screens.VideoScreen

class MainActivity : ComponentActivity() {
    private var inviteUri: Uri? = null
    private var inviteVersion by mutableStateOf(0)
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inviteUri = intent.data
        requestRuntimePermissions()
        setContent { AppNav(inviteUri?.toString() ?: "", inviteVersion) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        inviteUri = intent.data
        inviteVersion++
        requestRuntimePermissions()
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.RECORD_AUDIO)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.CAMERA)
        if (needed.isNotEmpty()) permLauncher.launch(needed.toTypedArray())
    }
}

private object SessionState {
    val chatByChannel = mutableMapOf<Int, MutableList<ChatLine>>()
    val pmByMember = mutableMapOf<Int, MutableList<ChatLine>>()
    val notice = MutableStateFlow<String?>(null)
}

@Composable
private fun AppNav(inviteLink: String, inviteVersion: Int) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val container = (context.applicationContext as App).container
    val scope = rememberCoroutineScope()
    val engine = container.engine

    val favorites by container.favoritesRepository.observeAll().collectAsState(initial = emptyList())
    val identities by container.identitiesRepository.observeAll().collectAsState(initial = emptyList())
    val serverState by engine.state.collectAsState(initial = ServerState())
    val transfers by container.transferRepository.observeAll().collectAsState(initial = emptyList())
    val logEntries by ActivityLog.entries.collectAsState(initial = emptyList())
    val notice by SessionState.notice.collectAsState(initial = null)

    var voiceMode by remember { mutableStateOf(container.settingsRepository.getVoiceMode()) }
    var thresholdDb by remember { mutableStateOf(container.settingsRepository.getVoiceThresholdDb()) }
    var checkUpdates by remember { mutableStateOf(container.settingsRepository.isCheckForUpdates()) }
    var isTalking by remember { mutableStateOf(false) }
    var chatTick by remember { mutableStateOf(0) }
    var filesByChannel by remember { mutableStateOf<Map<Int, List<ChannelFile>>>(emptyMap()) }
    var videoTick by remember { mutableStateOf(0) }
    var currentChannelId by remember { mutableStateOf(ChannelId(container.settingsRepository.getLastChannelId())) }

    fun linesFor(channelId: Int): List<ChatLine> {
        @Suppress("UNUSED_EXPRESSION") chatTick
        return SessionState.chatByChannel[channelId].orEmpty().toList()
    }
    fun pmLinesFor(memberId: Int): List<ChatLine> {
        @Suppress("UNUSED_EXPRESSION") chatTick
        return SessionState.pmByMember[memberId].orEmpty().toList()
    }

    LaunchedEffect(Unit) {
        engine.events.collect { ev ->
            when (ev) {
                is TsEvent.Message -> {
                    val sender = if (ev.senderId == serverState.myMemberId) "You" else serverState.members.firstOrNull { it.id == ev.senderId }?.nickname ?: "Member ${ev.senderId.raw}"
                    val line = ChatLine(sender, ev.text, ev.timestamp)
                    if (ev.channelId.raw == 0) {
                        val key = ev.text.removePrefix("PM to ").substringBefore(":").toIntOrNull() ?: ev.senderId.raw
                        SessionState.pmByMember.getOrPut(key) { mutableListOf() }.add(line)
                    } else {
                        SessionState.chatByChannel.getOrPut(ev.channelId.raw) { mutableListOf() }.add(line)
                        scope.launch { container.chatRepository.append(ev.channelId.raw, ev.senderId.raw, sender, ev.text) }
                    }
                    ActivityLog.info("CHAT", "Message received in channel ${ev.channelId.raw} from $sender (${ev.text.length} chars)")
                    chatTick++
                }
                is TsEvent.Poke -> { val who = serverState.members.firstOrNull { it.id == ev.fromId }?.nickname ?: "Someone"; ActivityLog.info("EVENT", "Poke received from $who: ${ev.message.take(60)}"); SessionState.notice.value = ev.message.ifBlank { "$who poked you" }; chatTick++ }
                is TsEvent.TransferUpdated -> scope.launch { container.transferRepository.updateProgress(ev.transferId, ev.progress, if (ev.progress >= 1f) "done" else "running") }
                is TsEvent.Kicked -> { ActivityLog.warn("EVENT", "Kicked: ${ev.reason}"); SessionState.notice.value = "Kicked: ${ev.reason}" }
                is TsEvent.Banned -> { ActivityLog.warn("EVENT", "Banned: ${ev.reason}"); SessionState.notice.value = "Banned: ${ev.reason}" }
                is TsEvent.ServerMessage -> { ActivityLog.warn("EVENT", "Server message: ${ev.text.take(200)}"); SessionState.notice.value = ev.text }
                is TsEvent.ConnectionLost -> { ActivityLog.error("EVENT", "Connection lost: ${ev.reason}"); SessionState.notice.value = "Connection lost: ${ev.reason}" }
                is TsEvent.VideoStarted, is TsEvent.VideoStopped -> videoTick++
                else -> Unit
            }
        }
    }

    LaunchedEffect(serverState.status) {
        // No fake seed messages. Chat stays empty on a real server.
    }

    fun doConnect(host: String, port: Int, nick: String, password: String) {
        scope.launch {
            container.settingsRepository.setLastHost(host)
            container.settingsRepository.setLastPort(port)
            container.settingsRepository.setLastNickname(nick)
            container.settingsRepository.setIdentityPassword("$host:$port:$nick", password)
            ActivityLog.action("CONNECT", "Tap Connect: $host:$port nick=$nick" + if (password.isNotBlank()) " with password" else " no password")
            when (val r = engine.connect(ConnectParams(host, port, nick, password))) {
                is Outcome.Ok -> { ActivityLog.info("CONNECT", "Connected to $host:$port as $nick"); engine.setVoiceMode(voiceMode, thresholdDb); nav.navigate("server") { popUpTo("connect") { inclusive = false } } }
                is Outcome.Err -> {
                    ActivityLog.error("CONNECT", "Connect FAILED $host:$port nick=$nick error=${r.error}")
                    if (r.error.toString().contains("already in progress", ignoreCase = true)) {
                        SessionState.notice.value = "Already connected. Tap Disconnect first, or use the Saved tab to switch servers."
                    } else {
                        SessionState.notice.value = "Could not connect. Check the address, port, and password."
                    }
                }
            }
        }
    }

    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: "connect"
    val selectedTab = when {
        route.startsWith("chat") || route.startsWith("pm") -> "chat"
        route.startsWith("server") || route.startsWith("files") || route.startsWith("video") || route.startsWith("member") -> "server"
        route.startsWith("favorites") || route.startsWith("identities") -> "favorites"
        route.startsWith("settings") || route.startsWith("log") -> "settings"
        else -> "connect"
    }
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
    NavHost(navController = nav, startDestination = "connect") {
        composable("connect") {
            val parsed = remember(inviteLink, inviteVersion) { TeamSpeakLinkParser.parse(inviteLink) }
            ConnectScreen(
                joinLink = inviteLink,
                initialHost = parsed?.host ?: container.settingsRepository.getLastHost(),
                initialPort = parsed?.port ?: container.settingsRepository.getLastPort(),
                initialNickname = parsed?.nickname?.ifBlank { null } ?: container.settingsRepository.getLastNickname(),
                savedServers = favorites,
                onQuickConnect = { f -> doConnect(f.host, f.port, f.nickname, container.favoritesRepository.decryptPassword(f)) },
                onConnect = { h, p, n, pw -> doConnect(h, p, n, pw) },
                onSaveFavorite = { name, h, p, n, pw -> scope.launch { container.favoritesRepository.add(name, h, p, n, pw); SessionState.notice.value = "Saved." } },
                onOpenFavorites = { nav.navigate("favorites") },
                onOpenIdentities = { nav.navigate("identities") },
                onOpenChat = { nav.navigate("chat/${currentChannelId.raw}") },
                onOpenSettings = { nav.navigate("settings") },
            )
        }
        composable("favorites") {
            FavoritesScreen(items = favorites, onConnect = { f -> scope.launch { container.favoritesRepository.touch(f.id) }; doConnect(f.host, f.port, f.nickname, container.favoritesRepository.decryptPassword(f)) }, onDelete = { f -> scope.launch { container.favoritesRepository.remove(f.id) } }, onBack = { nav.popBackStack() })
        }
        composable("identities") {
            IdentitiesScreen(items = identities, onUse = { id -> scope.launch { val blob = container.identitiesRepository.decrypt(id); container.settingsRepository.setLastNickname(blob.ifBlank { id.name }) }; nav.navigate("connect") { popUpTo("connect") { inclusive = true } } }, onDelete = { id -> scope.launch { container.identitiesRepository.delete(id) } }, onAdd = { name -> scope.launch { container.identitiesRepository.create(name, name) } }, onBack = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(checkUpdates = checkUpdates, voiceMode = voiceMode, thresholdDb = thresholdDb, onCheckUpdatesChange = { v -> checkUpdates = v; container.settingsRepository.setCheckForUpdates(v); ActivityLog.action("SETTINGS", "Check updates = $v") }, onVoiceModeChange = { m -> voiceMode = m; container.settingsRepository.setVoiceMode(m); ActivityLog.action("SETTINGS", "Voice mode = $m"); scope.launch { engine.setVoiceMode(m, thresholdDb) } }, onThresholdChange = { db -> thresholdDb = db; container.settingsRepository.setVoiceThresholdDb(db); ActivityLog.action("SETTINGS", "Voice threshold = ${db}dB"); scope.launch { engine.setVoiceMode(voiceMode, db) } }, onOpenLog = { nav.navigate("log") }, onBack = { nav.popBackStack() })
        }
        composable("server") {
            val perms = engine.myPermissions()
            val meTalking = serverState.members.firstOrNull { it.id.raw == serverState.myMemberId?.raw }?.isTalking ?: isTalking
            ServerScreen(
                state = ServerUiState(serverName = serverState.serverName, channels = serverState.channels, members = serverState.members, myMemberId = serverState.myMemberId?.raw ?: 1, canAdmin = perms.canMove() || perms.canKick() || perms.canBan(), status = serverState.status),
                voiceMode = voiceMode, isTalking = meTalking,
                onOpenConnect = { nav.navigate("connect") { popUpTo("connect") { inclusive = true }; launchSingleTop = true } },
                onJoinChannel = { ch -> currentChannelId = ch; container.settingsRepository.setLastChannelId(ch.raw); ActivityLog.action("CHANNEL", "Join channel id=${ch.raw}"); scope.launch { engine.joinChannel(ch) } },
                onOpenChat = { ch -> currentChannelId = ch; ActivityLog.action("NAV", "Open chat channel ${ch.raw}"); nav.navigate("chat/${ch.raw}") },
                onOpenFiles = { ch -> currentChannelId = ch; ActivityLog.action("NAV", "Open files channel ${ch.raw}"); scope.launch { val r = engine.listChannelFiles(ch, "/"); if (r is Outcome.Ok) filesByChannel = filesByChannel + (ch.raw to r.value) else { ActivityLog.warn("FILES", "listChannelFiles failed: $r"); SessionState.notice.value = "Channel files are not available in the TS3 engine yet." } }; nav.navigate("files/${ch.raw}") },
                onOpenVideo = { ch -> currentChannelId = ch; ActivityLog.action("NAV", "Open video channel ${ch.raw}"); SessionState.notice.value = "Video needs the official client. It is not in the TS3 protocol."; nav.navigate("video/${ch.raw}") },
                onOpenMember = { m -> nav.navigate("member/${m.id.raw}") },
                onVoiceMode = { m -> voiceMode = m; container.settingsRepository.setVoiceMode(m); ActivityLog.action("VOICE", "Voice mode = $m"); scope.launch { engine.setVoiceMode(m, thresholdDb) }; if (m == VoiceMode.OFF) { isTalking = false; scope.launch { engine.setTalking(false) } } },
                onPushToTalkChange = { talking -> isTalking = talking; ActivityLog.action("VOICE", "Push-to-talk = $talking"); scope.launch { engine.setTalking(talking) } },
                onDisconnect = { ActivityLog.action("CONNECT", "Disconnect tap"); scope.launch { engine.disconnect(); ActivityLog.info("CONNECT", "Disconnected"); nav.navigate("connect") { popUpTo(0) { inclusive = true } } } },
            )
        }
        composable("chat/{channelId}", arguments = listOf(navArgument("channelId") { type = NavType.IntType })) { entry ->
            val cid = entry.arguments?.getInt("channelId") ?: currentChannelId.raw
            val channel = serverState.channels.firstOrNull { it.id.raw == cid }
            ChatScreen(title = "# ${channel?.name ?: "Channel $cid"}", messages = linesFor(cid), onSend = { text -> ActivityLog.action("CHAT", "Send channel message cid=$cid len=${text.length}"); scope.launch { val r = engine.sendMessage(ChannelId(cid), text); if (r is Outcome.Err) { ActivityLog.warn("CHAT", "sendMessage failed: ${r.error}"); SessionState.notice.value = "Message failed to send." } } }, onSendImage = { uri -> ActivityLog.action("CHAT", "Send image cid=$cid"); scope.launch { val r = engine.sendImage(ChannelId(cid), uri); if (r is Outcome.Err) { ActivityLog.warn("CHAT", "sendImage failed: ${r.error}"); SessionState.notice.value = "Could not send image." } } }, onBack = { nav.navigate("server") { popUpTo("server") { inclusive = false } } })
        }
        composable("files/{channelId}", arguments = listOf(navArgument("channelId") { type = NavType.IntType })) { entry ->
            val cid = entry.arguments?.getInt("channelId") ?: currentChannelId.raw
            val channel = serverState.channels.firstOrNull { it.id.raw == cid }
            val perms = engine.myPermissions()
            FilesScreen(channelName = channel?.name ?: "Channel $cid", files = filesByChannel[cid].orEmpty(), transfers = transfers.map { "${it.name}: ${(it.progress * 100).toInt()}% (${it.status})" }, canUpload = perms.canUploadTo(ChannelId(cid)), canDelete = perms.canDeleteFile(ChannelId(cid)), onDownload = { f -> ActivityLog.action("FILES", "Download ${f.path}"); scope.launch { container.transferRepository.create("down-${f.path}", f.name, f.path, f.sizeBytes); val r = engine.downloadFile(ChannelId(cid), f.path); if (r is Outcome.Err) SessionState.notice.value = "Download failed." } }, onDelete = { f -> ActivityLog.action("FILES", "Delete ${f.path}"); scope.launch { engine.deleteFile(ChannelId(cid), f.path) } }, onUploadDemo = { ActivityLog.warn("FILES", "upload called without a picked file") }, onPickUpload = { uri -> ActivityLog.action("FILES", "Upload picked cid=$cid"); scope.launch { val r = engine.uploadFromUri(ChannelId(cid), uri); if (r is Outcome.Err) SessionState.notice.value = "Upload failed." else { val lr = engine.listChannelFiles(ChannelId(cid), "/"); if (lr is Outcome.Ok) filesByChannel = filesByChannel + (cid to lr.value) } } }, onBack = { nav.popBackStack() })
        }
        composable("video/{channelId}", arguments = listOf(navArgument("channelId") { type = NavType.IntType })) { entry ->
            @Suppress("UNUSED_EXPRESSION") videoTick
            VideoScreen(participants = engine.videoParticipants(), memberNames = serverState.members.associate { it.id to it.nickname }, onStartCamera = { scope.launch { val r = engine.startVideo(VideoKind.CAMERA); if (r is Outcome.Err) SessionState.notice.value = r.error.toString(); videoTick++ } }, onStartScreen = { scope.launch { val r = engine.startVideo(VideoKind.SCREEN_SHARE); if (r is Outcome.Err) SessionState.notice.value = r.error.toString(); videoTick++ } }, onStopCamera = { scope.launch { engine.stopVideo(VideoKind.CAMERA); videoTick++ } }, onStopScreen = { scope.launch { engine.stopVideo(VideoKind.SCREEN_SHARE); videoTick++ } }, onBack = { nav.popBackStack() })
        }
        composable("member/{memberId}", arguments = listOf(navArgument("memberId") { type = NavType.IntType })) { entry ->
            val mid = entry.arguments?.getInt("memberId") ?: 0
            val member = serverState.members.firstOrNull { it.id.raw == mid }
            val perms = engine.myPermissions()
            if (member == null) {
                Column(Modifier.padding(16.dp)) { BasicText("Member not found."); SecondaryButton("Back") { nav.popBackStack() } }
            } else {
                MemberScreen(member = member, channels = serverState.channels, canMove = perms.canMove(), canKick = perms.canKick(), canBan = perms.canBan(), canEditChannel = perms.canEditChannel(member.channelId), canCreateChannel = true, onSendPm = { text -> scope.launch { engine.sendPrivateMessage(member.id, text); SessionState.pmByMember.getOrPut(member.id.raw) { mutableListOf() }.add(ChatLine("You", text)); container.chatRepository.append(0, member.id.raw, member.nickname, text, isPrivate = true); chatTick++ } }, onPoke = { msg -> ActivityLog.action("POKE", "Poke member ${member.id.raw} len=${msg.length}"); scope.launch { engine.poke(member.id, msg) } }, onMove = { to -> ActivityLog.action("ADMIN", "Move member ${member.id.raw} to channel ${to.raw}"); scope.launch { engine.moveMember(member.id, to) } }, onKick = { reason -> ActivityLog.action("ADMIN", "Kick member ${member.id.raw} reason=${reason.take(80)}"); scope.launch { engine.kickMember(member.id, reason) } }, onBan = { reason, minutes -> ActivityLog.action("ADMIN", "Ban member ${member.id.raw} minutes=$minutes reason=${reason.take(80)}"); scope.launch { engine.banMember(member.id, reason, minutes.coerceIn(0, 525600)) } }, onRenameChannel = { ch, name -> scope.launch { val v = ts.fortitalk.core.Validation.validateChannelName(name); if (v is Outcome.Ok) engine.renameChannel(ch, v.value) } }, onDeleteChannel = { ch -> scope.launch { engine.deleteChannel(ch) } }, onCreateChannel = { name, parent -> scope.launch { val v = ts.fortitalk.core.Validation.validateChannelName(name); if (v is Outcome.Ok) engine.createChannel(v.value, parent) } }, onBack = { nav.popBackStack() })
            }
        }
        composable("log") {
            LogScreen(entries = logEntries, onClear = { ActivityLog.clear() }, onBack = { nav.popBackStack() })
        }
        composable("pm/{memberId}", arguments = listOf(navArgument("memberId") { type = NavType.IntType })) { entry ->
            val mid = entry.arguments?.getInt("memberId") ?: 0
            val member = serverState.members.firstOrNull { it.id.raw == mid }
            PrivateMessageScreen(memberName = member?.nickname ?: "Member $mid", messages = pmLinesFor(mid), onSend = { text -> ActivityLog.action("PM", "Send private to member $mid len=${text.length}"); scope.launch { engine.sendPrivateMessage(MemberId(mid), text); SessionState.pmByMember.getOrPut(mid) { mutableListOf() }.add(ChatLine("You", text)); chatTick++ } }, onPoke = { msg -> scope.launch { engine.poke(MemberId(mid), msg) } }, onBack = { nav.popBackStack() })
        }
    }
        }
        NoticeBanner(notice) { SessionState.notice.value = null }
        MainTabBar(selectedTab) { tab -> ActivityLog.action("NAV", "Tab tap: $tab")
            when (tab) {
                "connect" -> nav.navigate("connect") { popUpTo("connect") { inclusive = true }; launchSingleTop = true }
                "server" -> nav.navigate("server") { popUpTo("connect") { inclusive = false }; launchSingleTop = true }
                "chat" -> nav.navigate("chat/${currentChannelId.raw}") { launchSingleTop = true }
                "favorites" -> nav.navigate("favorites") { launchSingleTop = true }
                "settings" -> nav.navigate("settings") { launchSingleTop = true }
            }
        }
    }

    LaunchedEffect(inviteVersion) {
        if (inviteLink.isNotBlank() && TeamSpeakLinkParser.parse(inviteLink) != null) nav.navigate("connect") { popUpTo("connect") { inclusive = true } }
    }
}
