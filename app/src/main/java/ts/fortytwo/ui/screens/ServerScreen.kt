package ts.fortytwo.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortytwo.engine.Channel
import ts.fortytwo.engine.Member
import ts.fortytwo.engine.media.VoiceMode
import ts.fortytwo.engine.model.ChannelId
import ts.fortytwo.ui.AppTopBar
import ts.fortytwo.ui.Avatar
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_BORDER
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_PRIMARY
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.Chip
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.RowSpacer
import ts.fortytwo.ui.SecondaryButton
import ts.fortytwo.ui.SectionTitle
import ts.fortytwo.ui.SimulatedEngineBanner
import ts.fortytwo.ui.TalkingDot
import ts.fortytwo.ui.VSpacer

data class ServerUiState(
    val serverName: String,
    val channels: List<Channel>,
    val members: List<Member>,
    val myMemberId: Int,
    val canAdmin: Boolean = false,
)

@Composable
fun ServerScreen(
    state: ServerUiState,
    voiceMode: VoiceMode = VoiceMode.OFF,
    isTalking: Boolean = false,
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
    Column(
        Modifier
            .fillMaxSize()
            .background(C_BG)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        SimulatedEngineBanner()
        AppTopBar(
            title = state.serverName.ifBlank { "Server" },
            subtitle = "${state.channels.size} channels · ${state.members.size} online"
        )
        VoiceCard(voiceMode, isTalking, onVoiceMode, onPushToTalkChange)
        SectionTitle("Channels")
        val roots = state.channels.filter { it.parentId == null }.sortedBy { it.order }
        val orphans = state.channels.filter { ch -> ch.parentId != null && state.channels.none { it.id == ch.parentId } }
        (roots + orphans).forEach { ch ->
            ChannelBlock(ch, state, myChannelId, 0, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            state.channels.filter { it.parentId == ch.id }.sortedBy { it.order }.forEach { child ->
                ChannelBlock(child, state, myChannelId, 1, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            }
        }
        if (state.channels.isEmpty()) {
            BasicText("No channels yet. Connect first.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
        }
        VSpacer(18)
        SecondaryButton("Disconnect", Modifier.fillMaxWidth()) { onDisconnect() }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun VoiceCard(voiceMode: VoiceMode, isTalking: Boolean, onVoiceMode: (VoiceMode) -> Unit, onPushToTalkChange: (Boolean) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(C_CARD)
            .border(1.dp, C_BORDER, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(if (isTalking) C_ACCENT else C_PRIMARY),
                contentAlignment = Alignment.Center
            ) {
                BasicText("🎙", style = TextStyle(color = C_WHITE, fontSize = 18.sp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(
                    when (voiceMode) {
                        VoiceMode.PUSH_TO_TALK -> if (isTalking) "You are talking" else "Push to talk"
                        VoiceMode.VOICE_ACTIVATION -> if (isTalking) "Talking now" else "Voice activation"
                        VoiceMode.OFF -> "Voice is off"
                    },
                    style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    when (voiceMode) {
                        VoiceMode.PUSH_TO_TALK -> "Press and release the big button"
                        VoiceMode.VOICE_ACTIVATION -> "Mic opens when you speak"
                        VoiceMode.OFF -> "Turn on voice to talk with others"
                    },
                    style = TextStyle(color = C_MUTED, fontSize = 13.sp)
                )
            }
            TalkingDot(isTalking)
        }
        VSpacer(12)
        Row {
            Chip("Off", voiceMode == VoiceMode.OFF, { onVoiceMode(VoiceMode.OFF) }, Modifier.weight(1f))
            RowSpacer()
            Chip("Activation", voiceMode == VoiceMode.VOICE_ACTIVATION, { onVoiceMode(VoiceMode.VOICE_ACTIVATION) }, Modifier.weight(1f))
            RowSpacer()
            Chip("Hold to talk", voiceMode == VoiceMode.PUSH_TO_TALK, { onVoiceMode(VoiceMode.PUSH_TO_TALK) }, Modifier.weight(1f))
        }
        if (voiceMode == VoiceMode.PUSH_TO_TALK) {
            VSpacer(12)
            PrimaryButton(if (isTalking) "Release — stop talking" else "Hold to talk", Modifier.fillMaxWidth()) {
                onPushToTalkChange(!isTalking)
            }
        }
    }
}

@Composable
private fun ChannelBlock(
    channel: Channel,
    state: ServerUiState,
    myChannelId: ChannelId?,
    depth: Int,
    onJoinChannel: (ChannelId) -> Unit,
    onOpenChat: (ChannelId) -> Unit,
    onOpenFiles: (ChannelId) -> Unit,
    onOpenVideo: (ChannelId) -> Unit,
    onOpenMember: (Member) -> Unit,
) {
    val inChannel = state.members.filter { it.channelId == channel.id }
    val isMine = myChannelId == channel.id
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = (depth * 20).dp, top = 8.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isMine) C_CARD else Color(0xFF171728))
            .border(1.dp, if (isMine) C_PRIMARY else C_BORDER, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { onJoinChannel(channel.id) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(C_BG),
                contentAlignment = Alignment.Center
            ) {
                BasicText("#", style = TextStyle(color = C_ACCENT, fontSize = 18.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                BasicText(channel.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                BasicText(
                    if (inChannel.isEmpty()) "Empty" else "${inChannel.size} ${if (inChannel.size == 1) "person" else "people"}",
                    style = TextStyle(color = C_MUTED, fontSize = 12.sp)
                )
            }
            if (isMine) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(C_PRIMARY).padding(horizontal = 10.dp, vertical = 5.dp)
                ) { BasicText("You", style = TextStyle(color = C_WHITE, fontSize = 12.sp, fontWeight = FontWeight.Bold)) }
            }
        }
        Row(Modifier.padding(top = 12.dp)) {
            ActionChip("💬  Chat", Modifier.weight(1f)) { onOpenChat(channel.id) }
            RowSpacer()
            ActionChip("📁  Files", Modifier.weight(1f)) { onOpenFiles(channel.id) }
            RowSpacer()
            ActionChip("🎥  Video", Modifier.weight(1f)) { onOpenVideo(channel.id) }
        }
        inChannel.forEach { member ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMember(member) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(member.nickname, talking = member.isTalking, size = 36)
                Spacer(Modifier.width(10.dp))
                BasicText(
                    member.nickname + if (member.id.raw == state.myMemberId) "  ·  you" else "",
                    style = TextStyle(
                        color = if (member.isTalking) C_ACCENT else C_WHITE, fontSize = 15.sp,
                        fontWeight = if (member.isTalking) FontWeight.Bold else FontWeight.Normal
                    ),
                    modifier = Modifier.weight(1f)
                )
                TalkingDot(member.isTalking)
            }
        }
    }
}

@Composable
private fun ActionChip(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(C_BG)
            .border(1.dp, C_BORDER, RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
    }
}
