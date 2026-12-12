package ts.fortytwo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortytwo.engine.Channel
import ts.fortytwo.engine.Member
import ts.fortytwo.engine.media.VoiceMode
import ts.fortytwo.engine.model.ChannelId
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_MUTED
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
            .padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText(
            state.serverName.ifBlank { "Server" },
            style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(top = 12.dp)
        )
        BasicText(
            "Tap a channel to join it. Tap a person to message, poke, or use admin actions.",
            style = TextStyle(color = C_MUTED, fontSize = 14.sp),
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        VoiceBar(voiceMode, isTalking, onVoiceMode, onPushToTalkChange)

        SectionTitle("Channels")
        val roots = state.channels.filter { it.parentId == null }.sortedBy { it.order }
        val orphans = state.channels.filter { ch ->
            ch.parentId != null && state.channels.none { it.id == ch.parentId }
        }
        (roots + orphans).forEach { ch ->
            ChannelRow(ch, state, myChannelId, depth = 0, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            state.channels.filter { it.parentId == ch.id }.sortedBy { it.order }.forEach { child ->
                ChannelRow(child, state, myChannelId, depth = 1, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            }
        }
        if (state.channels.isEmpty()) {
            BasicText("No channels yet. Connect first.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
        }

        VSpacer(16)
        SecondaryButton("Disconnect", Modifier.fillMaxWidth()) { onDisconnect() }
    }
}

@Composable
private fun VoiceBar(
    voiceMode: VoiceMode,
    isTalking: Boolean,
    onVoiceMode: (VoiceMode) -> Unit,
    onPushToTalkChange: (Boolean) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C_CARD)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TalkingDot(isTalking)
            RowSpacer()
            BasicText(
                when (voiceMode) {
                    VoiceMode.PUSH_TO_TALK -> if (isTalking) "Talking — release to stop" else "Push to talk"
                    VoiceMode.VOICE_ACTIVATION -> if (isTalking) "Talking (voice activation)" else "Voice activation"
                    VoiceMode.OFF -> "Voice is off"
                },
                style = TextStyle(color = C_WHITE, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            )
        }
        VSpacer(10)
        Row {
            Chip("Off", voiceMode == VoiceMode.OFF, { onVoiceMode(VoiceMode.OFF) })
            RowSpacer()
            Chip("Voice activation", voiceMode == VoiceMode.VOICE_ACTIVATION, { onVoiceMode(VoiceMode.VOICE_ACTIVATION) })
            RowSpacer()
            Chip("Push to talk", voiceMode == VoiceMode.PUSH_TO_TALK, { onVoiceMode(VoiceMode.PUSH_TO_TALK) })
        }
        if (voiceMode == VoiceMode.PUSH_TO_TALK) {
            VSpacer(10)
            PrimaryButton(if (isTalking) "Release — stop talking" else "Hold to talk", Modifier.fillMaxWidth()) {
                onPushToTalkChange(!isTalking)
            }
        }
    }
}

@Composable
private fun ChannelRow(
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
            .padding(start = (depth * 18).dp, top = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isMine) C_CARD else ts.fortytwo.ui.C_BG)
            .padding(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { onJoinChannel(channel.id) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                if (channel.parentId == null) "#  " else "— ",
                style = TextStyle(color = C_ACCENT, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            )
            BasicText(
                channel.name + if (isMine) "  • you are here" else "",
                style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f)
            )
            BasicText(
                "${inChannel.size}",
                style = TextStyle(color = C_MUTED, fontSize = 14.sp)
            )
        }
        Row(Modifier.padding(top = 8.dp)) {
            SmallAction("Chat") { onOpenChat(channel.id) }
            RowSpacer()
            SmallAction("Files") { onOpenFiles(channel.id) }
            RowSpacer()
            SmallAction("Video") { onOpenVideo(channel.id) }
        }
        inChannel.forEach { member ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 8.dp)
                    .clickable { onOpenMember(member) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                TalkingDot(member.isTalking)
                RowSpacer()
                BasicText(
                    member.nickname + if (member.id.raw == state.myMemberId) " (you)" else "",
                    style = TextStyle(color = if (member.isTalking) C_ACCENT else C_WHITE, fontSize = 15.sp)
                )
            }
        }
    }
}

@Composable
private fun SmallAction(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(C_CARD)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 13.sp))
    }
}
