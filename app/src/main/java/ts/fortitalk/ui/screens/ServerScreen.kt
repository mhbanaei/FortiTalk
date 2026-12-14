package ts.fortitalk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortitalk.engine.Channel
import ts.fortitalk.engine.ConnectionStatus
import ts.fortitalk.engine.Member
import ts.fortitalk.engine.media.VoiceMode
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.ui.Avatar
import ts.fortitalk.ui.C_ACCENT
import ts.fortitalk.ui.C_BG
import ts.fortitalk.ui.C_BORDER
import ts.fortitalk.ui.C_CARD
import ts.fortitalk.ui.C_GOLD
import ts.fortitalk.ui.C_GOLD_LIGHT
import ts.fortitalk.ui.C_FAINT
import ts.fortitalk.ui.C_MUTED
import ts.fortitalk.ui.C_PRIMARY
import ts.fortitalk.ui.C_WHITE
import ts.fortitalk.ui.Chip
import ts.fortitalk.ui.PrimaryButton
import ts.fortitalk.ui.RowSpacer
import ts.fortitalk.ui.SecondaryButton
import ts.fortitalk.ui.TalkingDot
import ts.fortitalk.ui.VSpacer
import ts.fortitalk.ui.AchaemenidStrip

data class ServerUiState(
    val serverName: String,
    val channels: List<Channel>,
    val members: List<Member>,
    val myMemberId: Int,
    val canAdmin: Boolean = false,
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
)

@Composable
fun ServerScreen(
    state: ServerUiState,
    voiceMode: VoiceMode = VoiceMode.OFF,
    isTalking: Boolean = false,
    onOpenConnect: () -> Unit = {},
    onJoinChannel: (ChannelId) -> Unit,
    onOpenChat: (ChannelId) -> Unit,
    onOpenFiles: (ChannelId) -> Unit,
    onOpenVideo: (ChannelId) -> Unit,
    onOpenMember: (Member) -> Unit,
    onVoiceMode: (VoiceMode) -> Unit,
    onPushToTalkChange: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
) {
    val myChannelId = state.members.firstOrNull { it.id.raw == state.myMemberId }?.channelId
    val connected = state.status == ConnectionStatus.CONNECTED
    val connecting = state.status == ConnectionStatus.CONNECTING || state.status == ConnectionStatus.RECONNECTING
    val statusText = when {
        connected -> "Connected · ${state.members.size} people here"
        connecting -> "Connecting…"
        else -> "Not connected"
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(C_BG)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(C_PRIMARY),
                contentAlignment = Alignment.Center
            ) { BasicText("◆", style = TextStyle(color = C_WHITE, fontSize = 22.sp, fontWeight = FontWeight.Bold)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(state.serverName.ifBlank { "Your server" }, style = TextStyle(color = ts.fortitalk.ui.C_GOLD_LIGHT, fontSize = 21.sp, fontWeight = FontWeight.Bold))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Box(
                        Modifier.size(9.dp).clip(CircleShape)
                            .background(if (connected) C_ACCENT else if (connecting) C_GOLD else ts.fortitalk.ui.C_DANGER)
                    )
                    Spacer(Modifier.width(6.dp))
                    BasicText(statusText, style = TextStyle(color = C_MUTED, fontSize = 13.sp))
                }
            }
        }

        Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(1.dp).background(C_BORDER))
        VSpacer(16)

        if (!connected) {
            // Nothing has been joined yet: do not pretend there is a live session.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(20.dp)).padding(18.dp)
            ) {
                BasicText(
                    if (connecting) "Still connecting…" else "You are not on a server",
                    style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    if (connecting) {
                        "Hold on while FortiTalk finishes the handshake with the server."
                    } else {
                        "Enter a server address on the Connect tab to see channels, people and voice controls."
                    },
                    style = TextStyle(color = C_MUTED, fontSize = 13.5.sp),
                    modifier = Modifier.padding(top = 4.dp)
                )
                VSpacer(14)
                PrimaryButton(if (connecting) "Back to Connect" else "Go to Connect", Modifier.fillMaxWidth()) { onOpenConnect() }
            }
            Spacer(Modifier.height(20.dp))
            return@Column
        }

        VoiceCardSimple(voiceMode, isTalking, onVoiceMode, onPushToTalkChange)

        // TS3-style tree header
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText("Channels", style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
            BasicText(
                "${state.channels.size} chan · ${state.members.size} people",
                style = TextStyle(color = C_MUTED, fontSize = 12.sp)
            )
        }
        if (state.channels.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(16.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(16.dp)).padding(16.dp)
            ) {
                BasicText("No channels visible.", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                BasicText(
                    "This server does not let new users see the channel list. Ask an admin for permission, join by invite link, or try another server.",
                    style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp)
                )
            }
        } else {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ts.fortitalk.ui.C_SURFACE)
                    .border(1.dp, C_BORDER, RoundedCornerShape(16.dp)).padding(vertical = 6.dp)
            ) {
                var collapsed by remember { mutableStateOf<Set<ChannelId>>(emptySet()) }
                @Composable
                fun renderChannel(channel: Channel, depth: Int) {
                    val isCollapsed = collapsed.contains(channel.id)
                    val hasChildren = state.channels.any { it.parentId == channel.id }
                    val inChannel = state.members.filter { it.channelId == channel.id }
                    val isMine = myChannelId == channel.id
                    val prefix = "    ".repeat(depth)
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                onJoinChannel(channel.id)
                                onOpenChat(channel.id)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(if (prefix.isEmpty()) "" else prefix, style = TextStyle(color = C_FAINT, fontSize = 13.sp))
                        Box(
                            Modifier.size(24.dp).clickable(enabled = hasChildren) {
                                collapsed = if (isCollapsed) collapsed - channel.id else collapsed + channel.id
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                if (!hasChildren) "·" else if (isCollapsed) "▸" else "▾",
                                style = TextStyle(color = if (hasChildren) C_GOLD else C_FAINT, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(C_BG),
                            contentAlignment = Alignment.Center
                        ) { BasicText("#", style = TextStyle(color = C_ACCENT, fontSize = 17.sp, fontWeight = FontWeight.Bold)) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            BasicText(
                                channel.name,
                                style = TextStyle(
                                    color = if (isMine) C_GOLD_LIGHT else C_WHITE,
                                    fontSize = 15.5.sp,
                                    fontWeight = if (isMine) FontWeight.Bold else FontWeight.SemiBold
                                )
                            )
                            BasicText(
                                when {
                                    isMine -> "You are here"
                                    inChannel.isEmpty() -> "Empty"
                                    else -> "${inChannel.size} here"
                                },
                                style = TextStyle(color = C_MUTED, fontSize = 12.sp)
                            )
                        }
                        if (isMine) {
                            Box(Modifier.clip(RoundedCornerShape(50)).background(C_PRIMARY).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                BasicText("YOU", style = TextStyle(color = C_WHITE, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        // quick actions like TS3 context entries (always visible, small)
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(C_CARD)
                                .clickable { onOpenChat(channel.id) },
                            contentAlignment = Alignment.Center
                        ) { BasicText("💬", style = TextStyle(fontSize = 14.sp)) }
                    }
                    if (!isCollapsed) {
                        // users under this channel (TS3 style)
                        inChannel.forEach { member ->
                            Row(
                                Modifier.fillMaxWidth().padding(start = (14 + depth * 18).dp, end = 10.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (member.isTalking) Color(0xFF1E3442) else Color.Transparent)
                                    .clickable { onOpenMember(member) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText("└ ", style = TextStyle(color = C_FAINT, fontSize = 13.sp))
                                Avatar(member.nickname, talking = member.isTalking, size = 32)
                                Spacer(Modifier.width(9.dp))
                                BasicText(
                                    member.nickname + if (member.id.raw == state.myMemberId) " (you)" else "",
                                    style = TextStyle(
                                        color = if (member.isTalking) C_ACCENT else C_WHITE,
                                        fontSize = 14.5.sp,
                                        fontWeight = if (member.isTalking) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (member.isTalking) BasicText("♪♪  ", style = TextStyle(color = C_ACCENT, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                TalkingDot(member.isTalking)
                            }
                        }
                        // small action row for this channel: Files / Video (TS3 has these in channel menu)
                        Row(Modifier.padding(start = (38 + depth * 18).dp, top = 4.dp, bottom = 4.dp, end = 10.dp)) {
                            TinyAction("Files", Modifier.weight(1f)) { onOpenFiles(channel.id) }
                            RowSpacer()
                            TinyAction("Video", Modifier.weight(1f)) { onOpenVideo(channel.id) }
                        }
                        // children
                        state.channels.filter { it.parentId == channel.id }.sortedBy { it.order }.forEach { child ->
                            renderChannel(child, depth + 1)
                        }
                    }
                }
                val roots = state.channels.filter { it.parentId == null }.sortedBy { it.order }
                val orphans = state.channels.filter { ch -> ch.parentId != null && state.channels.none { it.id == ch.parentId } }
                (roots + orphans).forEach { ch -> renderChannel(ch, 0) }
            }
            BasicText(
                "Tap ▾ to fold a channel. Tap a channel to join and chat. Tap a person for message, poke and admin actions.",
                style = TextStyle(color = C_MUTED, fontSize = 12.sp), modifier = Modifier.padding(top = 8.dp)
            )
        }

        VSpacer(18)
        SecondaryButton("Leave server", Modifier.fillMaxWidth()) { onDisconnect() }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun VoiceCardSimple(voiceMode: VoiceMode, isTalking: Boolean, onVoiceMode: (VoiceMode) -> Unit, onPushToTalkChange: (Boolean) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(C_CARD)
            .border(1.dp, if (isTalking) C_ACCENT else C_BORDER, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (isTalking) C_ACCENT else C_PRIMARY),
                contentAlignment = Alignment.Center
            ) { BasicText("🎙", style = TextStyle(color = C_WHITE, fontSize = 22.sp)) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                BasicText(
                    when (voiceMode) {
                        VoiceMode.OFF -> "Your microphone is off"
                        VoiceMode.VOICE_ACTIVATION -> if (isTalking) "You are talking" else "Just start talking"
                        VoiceMode.PUSH_TO_TALK -> if (isTalking) "You are talking" else "Press the button to talk"
                    },
                    style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    when (voiceMode) {
                        VoiceMode.OFF -> "Tap Voice on to talk with others."
                        VoiceMode.VOICE_ACTIVATION -> "The mic opens by itself when you speak."
                        VoiceMode.PUSH_TO_TALK -> "Hold the button, talk, then let go."
                    },
                    style = TextStyle(color = C_MUTED, fontSize = 13.5.sp)
                )
            }
            TalkingDot(isTalking)
        }
        VSpacer(14)
        Row {
            Chip("Voice off", voiceMode == VoiceMode.OFF, { onVoiceMode(VoiceMode.OFF) }, Modifier.weight(1f))
            RowSpacer()
            Chip("Auto voice", voiceMode == VoiceMode.VOICE_ACTIVATION, { onVoiceMode(VoiceMode.VOICE_ACTIVATION) }, Modifier.weight(1f))
            RowSpacer()
            Chip("Hold button", voiceMode == VoiceMode.PUSH_TO_TALK, { onVoiceMode(VoiceMode.PUSH_TO_TALK) }, Modifier.weight(1f))
        }
        if (voiceMode == VoiceMode.PUSH_TO_TALK) {
            VSpacer(14)
            PrimaryButton(if (isTalking) "Let go — stop" else "Hold to talk", Modifier.fillMaxWidth()) {
                onPushToTalkChange(!isTalking)
            }
        }
        if (voiceMode == VoiceMode.OFF) {
            VSpacer(14)
            PrimaryButton("Turn voice on", Modifier.fillMaxWidth()) { onVoiceMode(VoiceMode.VOICE_ACTIVATION) }
        }
    }
}

@Composable
private fun TinyAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(36.dp).clip(RoundedCornerShape(50)).background(C_BG)
            .border(1.dp, C_BORDER, RoundedCornerShape(50)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)) }
}
