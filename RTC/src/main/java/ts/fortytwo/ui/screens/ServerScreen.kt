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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    fun matchesChannel(ch: Channel): Boolean {
        if (q.isEmpty()) return true
        val memberHit = state.members.any { it.channelId == ch.id && it.nickname.lowercase().contains(q) }
        return ch.name.lowercase().contains(q) || memberHit
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(C_BG)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        SimulatedEngineBanner()
        // Server header card
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF3B2A72), Color(0xFF1E2A4A))))
                .border(1.dp, Color(0xFF4A3F9E), RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(C_PRIMARY),
                    contentAlignment = Alignment.Center
                ) { BasicText("◆", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    BasicText(
                        state.serverName.ifBlank { "Server" },
                        style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    )
                    BasicText(
                        "${state.channels.size} channels · ${state.members.size} online",
                        style = TextStyle(color = Color(0xFFC9C9E8), fontSize = 13.sp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(C_ACCENT))
                    Spacer(Modifier.width(6.dp))
                    BasicText("Online", style = TextStyle(color = C_ACCENT, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
        // Search
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(50))
                .background(C_CARD)
                .border(1.dp, C_BORDER, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText("⌕", style = TextStyle(color = C_MUTED, fontSize = 18.sp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) BasicText("Search channels or people…", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        textStyle = TextStyle(color = C_WHITE, fontSize = 15.sp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.clickable { query = "" }.padding(start = 8.dp)) {
                        BasicText("✕", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
                    }
                }
            }
        }
        VoiceCard(voiceMode, isTalking, onVoiceMode, onPushToTalkChange)
        SectionTitle("Channels")
        val roots = state.channels.filter { it.parentId == null && matchesChannel(it) }.sortedBy { it.order }
        val orphans = state.channels.filter { ch -> ch.parentId != null && state.channels.none { it.id == ch.parentId } && matchesChannel(ch) }
        (roots + orphans).forEach { ch ->
            ChannelBlock(ch, state, myChannelId, 0, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            state.channels.filter { it.parentId == ch.id && matchesChannel(it) }.sortedBy { it.order }.forEach { child ->
                ChannelBlock(child, state, myChannelId, 1, onJoinChannel, onOpenChat, onOpenFiles, onOpenVideo, onOpenMember)
            }
        }
        if (state.channels.isEmpty()) {
            BasicText("No channels yet. Connect first.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
        } else if (roots.isEmpty() && orphans.isEmpty()) {
            BasicText("No results for \"$query\".", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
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
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(C_CARD)
            .border(1.dp, C_BORDER, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(if (isTalking) C_ACCENT else C_PRIMARY),
                contentAlignment = Alignment.Center
            ) { BasicText("🎙", style = TextStyle(color = C_WHITE, fontSize = 18.sp)) }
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
            .padding(start = (depth * 20).dp, top = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isMine) C_CARD else ts.fortytwo.ui.C_SURFACE)
            .border(1.dp, if (isMine) C_PRIMARY else C_BORDER, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { onJoinChannel(channel.id) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(C_BG),
                contentAlignment = Alignment.Center
            ) { BasicText("#", style = TextStyle(color = C_ACCENT, fontSize = 19.sp, fontWeight = FontWeight.Bold)) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                BasicText(channel.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                BasicText(
                    if (inChannel.isEmpty()) "Empty · tap to join" else "${inChannel.size} ${if (inChannel.size == 1) "person" else "people"} online",
                    style = TextStyle(color = C_MUTED, fontSize = 12.5.sp)
                )
            }
            if (isMine) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(C_PRIMARY).padding(horizontal = 11.dp, vertical = 6.dp)) {
                    BasicText("You are here", style = TextStyle(color = C_WHITE, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
                }
            } else {
                BasicText("Join ›", style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
            }
        }
        Row(Modifier.padding(top = 13.dp)) {
            ActionChip("💬 Chat", Modifier.weight(1f)) { onOpenChat(channel.id) }
            RowSpacer()
            ActionChip("📁 Files", Modifier.weight(1f)) { onOpenFiles(channel.id) }
            RowSpacer()
            ActionChip("🎥 Video", Modifier.weight(1f)) { onOpenVideo(channel.id) }
        }
        inChannel.forEach { member ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (member.isTalking) Color(0xFF1E3442) else Color.Transparent)
                    .clickable { onOpenMember(member) }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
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
                if (member.isTalking) {
                    BasicText("♪♪", style = TextStyle(color = C_ACCENT, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
                TalkingDot(member.isTalking)
            }
        }
    }
}

@Composable
private fun ActionChip(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(C_BG)
            .border(1.dp, C_BORDER, RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)) }
}
