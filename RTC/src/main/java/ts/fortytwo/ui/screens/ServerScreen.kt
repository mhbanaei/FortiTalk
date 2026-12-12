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
import ts.fortytwo.engine.Channel
import ts.fortytwo.engine.Member
import ts.fortytwo.engine.media.VoiceMode
import ts.fortytwo.engine.model.ChannelId
import ts.fortytwo.ui.Avatar
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_BORDER
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_FAINT
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_PRIMARY
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.Chip
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.RowSpacer
import ts.fortytwo.ui.SecondaryButton
import ts.fortytwo.ui.TalkingDot
import ts.fortytwo.ui.VSpacer
import ts.fortytwo.ui.AchaemenidStrip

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
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(C_PRIMARY),
                contentAlignment = Alignment.Center
            ) { BasicText("◆", style = TextStyle(color = C_WHITE, fontSize = 22.sp, fontWeight = FontWeight.Bold)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(state.serverName.ifBlank { "Your server" }, style = TextStyle(color = ts.fortytwo.ui.C_GOLD_LIGHT, fontSize = 21.sp, fontWeight = FontWeight.Bold))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(C_ACCENT))
                    Spacer(Modifier.width(6.dp))
                    BasicText("Connected · ${state.members.size} people here", style = TextStyle(color = C_MUTED, fontSize = 13.sp))
                }
            }
        }

        AchaemenidStrip(Modifier.padding(top = 12.dp))
        VSpacer(16)
        VoiceCardSimple(voiceMode, isTalking, onVoiceMode, onPushToTalkChange)

        BasicText("Channels", style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 20.dp, bottom = 2.dp))
        BasicText("Tap a channel to join it and start chatting.", style = TextStyle(color = C_MUTED, fontSize = 14.sp))

        val roots = state.channels.filter { it.parentId == null }.sortedBy { it.order }
        val orphans = state.channels.filter { ch -> ch.parentId != null && state.channels.none { it.id == ch.parentId } }
        (roots + orphans).forEach { ch ->
            ChannelRowSimple(ch, state, myChannelId, 0, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            state.channels.filter { it.parentId == ch.id }.sortedBy { it.order }.forEach { child ->
                ChannelRowSimple(child, state, myChannelId, 1, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            }
        }
        if (state.channels.isEmpty()) {
            BasicText("No channels found.", style = TextStyle(color = C_MUTED, fontSize = 15.sp), modifier = Modifier.padding(top = 12.dp))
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
private fun ChannelRowSimple(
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
            .padding(start = (depth * 18).dp, top = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isMine) C_CARD else ts.fortytwo.ui.C_SURFACE)
            .border(1.dp, if (isMine) C_PRIMARY else C_BORDER, RoundedCornerShape(18.dp))
            .clickable {
                onJoinChannel(channel.id)
                onOpenChat(channel.id)
            }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C_BG),
                contentAlignment = Alignment.Center
            ) { BasicText("#", style = TextStyle(color = C_ACCENT, fontSize = 22.sp, fontWeight = FontWeight.Bold)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(channel.name, style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                BasicText(
                    when {
                        isMine -> "You are here · ${inChannel.size} people"
                        inChannel.isEmpty() -> "Empty · tap to join"
                        else -> "${inChannel.size} ${if (inChannel.size == 1) "person" else "people"} here"
                    },
                    style = TextStyle(color = C_MUTED, fontSize = 13.sp)
                )
            }
            BasicText("›", style = TextStyle(color = C_FAINT, fontSize = 26.sp, fontWeight = FontWeight.Bold))
        }
        // members
        if (inChannel.isNotEmpty()) {
            Column(Modifier.padding(top = 10.dp)) {
                inChannel.forEach { member ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (member.isTalking) Color(0xFF1E3442) else Color.Transparent)
                            .clickable { onOpenMember(member) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(member.nickname, talking = member.isTalking, size = 38)
                        Spacer(Modifier.width(11.dp))
                        BasicText(
                            member.nickname + if (member.id.raw == state.myMemberId) " (you)" else "",
                            style = TextStyle(
                                color = if (member.isTalking) C_ACCENT else C_WHITE, fontSize = 15.5.sp,
                                fontWeight = if (member.isTalking) FontWeight.Bold else FontWeight.Normal
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (member.isTalking) BasicText("♪♪", style = TextStyle(color = C_ACCENT, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        TalkingDot(member.isTalking)
                    }
                }
            }
        }
        Row(Modifier.padding(top = 12.dp)) {
            BigAction("💬  Chat", Modifier.weight(1f)) { onOpenChat(channel.id) }
            RowSpacer()
            BigAction("📁  Files", Modifier.weight(1f)) { onOpenFiles(channel.id) }
            RowSpacer()
            BigAction("🎥  Video", Modifier.weight(1f)) { onOpenVideo(channel.id) }
        }
    }
}

@Composable
private fun BigAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(C_BG)
            .border(1.dp, C_BORDER, RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)) }
}
