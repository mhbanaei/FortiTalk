package ts.fortytwo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortytwo.engine.Channel
import ts.fortytwo.engine.Member
import ts.fortytwo.engine.media.ChannelFile
import ts.fortytwo.engine.media.VideoKind
import ts.fortytwo.engine.media.VideoParticipant
import ts.fortytwo.engine.model.ChannelId
import ts.fortytwo.engine.model.MemberId
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_DANGER
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.Chip
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.RowSpacer
import ts.fortytwo.ui.SecondaryButton
import ts.fortytwo.ui.SectionTitle
import ts.fortytwo.ui.SimulatedEngineBanner
import ts.fortytwo.ui.VSpacer

@Composable
fun FilesScreen(
    channelName: String,
    files: List<ChannelFile>,
    transfers: List<String>,
    canUpload: Boolean,
    canDelete: Boolean,
    onDownload: (ChannelFile) -> Unit,
    onDelete: (ChannelFile) -> Unit,
    onUploadDemo: () -> Unit,
    onBack: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText("Channel files", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        BasicText(channelName, style = TextStyle(color = C_MUTED, fontSize = 15.sp))
        SecondaryButton("Back") { onBack() }
        if (canUpload) {
            VSpacer(10)
            PrimaryButton("Upload file (demo)", Modifier.fillMaxWidth()) { onUploadDemo() }
        }
        SectionTitle("Files")
        if (files.isEmpty()) {
            BasicText("No files in this channel.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
        }
        files.forEach { f ->
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(C_CARD).padding(12.dp)
            ) {
                BasicText(if (f.isDirectory) "Folder  ${f.name}" else f.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.Medium))
                BasicText("${f.path}  •  ${f.sizeBytes} bytes", style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 2.dp))
                if (!f.isDirectory) {
                    Row(Modifier.padding(top = 8.dp)) {
                        SecondaryButton("Download") { onDownload(f) }
                        if (canDelete) {
                            RowSpacer()
                            Box(
                                Modifier.clip(RoundedCornerShape(12.dp)).background(C_CARD).clickable { onDelete(f) }.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) { BasicText("Delete", style = TextStyle(color = C_DANGER, fontSize = 15.sp)) }
                        }
                    }
                }
            }
        }
        if (transfers.isNotEmpty()) {
            SectionTitle("Transfers")
            transfers.forEach { t ->
                BasicText(t, style = TextStyle(color = C_ACCENT, fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun VideoScreen(
    participants: List<VideoParticipant>,
    memberNames: Map<MemberId, String>,
    onStartCamera: () -> Unit,
    onStartScreen: () -> Unit,
    onStopCamera: () -> Unit,
    onStopScreen: () -> Unit,
    onBack: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText("Video", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        BasicText("Camera and screen share are simulated in the demo engine.", style = TextStyle(color = C_MUTED, fontSize = 14.sp))
        SecondaryButton("Back") { onBack() }
        SectionTitle("Streams")
        if (participants.isEmpty()) {
            BasicText("Nobody is sharing video right now.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
        }
        participants.forEach { p ->
            val name = memberNames[p.memberId] ?: "Member ${p.memberId.raw}"
            val label = when (p.kind) {
                VideoKind.CAMERA -> "Camera"
                VideoKind.SCREEN_SHARE -> "Screen"
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(C_CARD).padding(14.dp)
            ) {
                BasicText("$name • $label" + if (p.isSelf) " (you)" else "", style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                Box(
                    Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(C_BG).padding(vertical = 36.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    BasicText("▶  $label preview (demo)", style = TextStyle(color = C_ACCENT, fontSize = 16.sp))
                }
            }
        }
        SectionTitle("Share yours")
        Row {
            PrimaryButton("Share camera", Modifier.weight(1f)) { onStartCamera() }
            RowSpacer()
            PrimaryButton("Share screen", Modifier.weight(1f)) { onStartScreen() }
        }
        VSpacer(8)
        Row {
            SecondaryButton("Stop camera", Modifier.weight(1f)) { onStopCamera() }
            RowSpacer()
            SecondaryButton("Stop screen", Modifier.weight(1f)) { onStopScreen() }
        }
    }
}

@Composable
fun MemberScreen(
    member: Member,
    channels: List<Channel>,
    canMove: Boolean,
    canKick: Boolean,
    canBan: Boolean,
    onSendPm: (String) -> Unit,
    onPoke: (String) -> Unit,
    onMove: (ChannelId) -> Unit,
    onKick: (String) -> Unit,
    onBan: (String, Int) -> Unit,
    onRenameChannel: (ChannelId, String) -> Unit = { _, _ -> },
    onDeleteChannel: (ChannelId) -> Unit = {},
    onCreateChannel: (String, ChannelId?) -> Unit = { _, _ -> },
    canEditChannel: Boolean = false,
    canCreateChannel: Boolean = false,
    onBack: () -> Unit = {},
) {
    var pmText by remember { mutableStateOf("") }
    var pokeText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var banMinutes by remember { mutableStateOf("60") }
    var newChannelName by remember { mutableStateOf("") }
    var renameText by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText(member.nickname, style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        SecondaryButton("Back") { onBack() }
        SectionTitle("Private message")
        LabeledField("Message", pmText, { pmText = it }, "Write a private message…")
        PrimaryButton("Send private message", Modifier.fillMaxWidth().padding(top = 10.dp)) {
            val t = pmText.trim()
            if (t.isNotEmpty()) { onSendPm(t); pmText = "" }
        }
        SectionTitle("Poke")
        LabeledField("Poke message", pokeText, { pokeText = it }, "Poke!")
        SecondaryButton("Send poke", Modifier.fillMaxWidth().padding(top = 10.dp)) {
            onPoke(pokeText.trim().ifBlank { "Poke!" })
            pokeText = ""
        }
        if (canMove || canKick || canBan) {
            SectionTitle("Admin actions")
            if (canMove) {
                BasicText("Move to channel", style = TextStyle(color = C_WHITE, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                channels.forEach { ch ->
                    SecondaryButton("Move to ${ch.name}", Modifier.fillMaxWidth().padding(top = 6.dp)) { onMove(ch.id) }
                }
            }
            LabeledField("Reason (for kick / ban)", reason, { reason = it }, "Optional")
            if (canKick) {
                Box(
                    Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(C_CARD).clickable { onKick(reason) }.padding(vertical = 12.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { BasicText("Kick", style = TextStyle(color = C_DANGER, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) }
            }
            if (canBan) {
                LabeledField("Ban length (minutes, 0 = forever)", banMinutes, { banMinutes = it.filter { c -> c.isDigit() } }, "60")
                Box(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(C_CARD).clickable { onBan(reason, banMinutes.toIntOrNull() ?: 60) }.padding(vertical = 12.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { BasicText("Ban", style = TextStyle(color = C_DANGER, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) }
            }
        }
        if (canEditChannel || canCreateChannel) {
            SectionTitle("Channels (admin)")
            if (canCreateChannel) {
                LabeledField("New channel name", newChannelName, { newChannelName = it }, "New channel")
                SecondaryButton("Create channel at top level", Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val n = newChannelName.trim()
                    if (n.isNotEmpty()) { onCreateChannel(n, null); newChannelName = "" }
                }
            }
            if (canEditChannel) {
                channels.forEach { ch ->
                    Column(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(C_CARD).padding(12.dp)
                    ) {
                        BasicText(ch.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.Medium))
                        LabeledField("Rename ${ch.name} to", renameText, { renameText = it }, "New name")
                        Row(Modifier.padding(top = 6.dp)) {
                            SecondaryButton("Rename", Modifier.weight(1f)) {
                                val n = renameText.trim()
                                if (n.isNotEmpty()) { onRenameChannel(ch.id, n); renameText = "" }
                            }
                            RowSpacer()
                            Box(
                                Modifier.clip(RoundedCornerShape(12.dp)).background(C_CARD).clickable { onDeleteChannel(ch.id) }.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) { BasicText("Delete", style = TextStyle(color = C_DANGER, fontSize = 15.sp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivateMessageScreen(
    memberName: String,
    messages: List<ChatLine>,
    onSend: (String) -> Unit,
    onPoke: (String) -> Unit,
    onBack: () -> Unit = {},
) {
    var pokeText by remember { mutableStateOf("Poke!") }
    Column(
        Modifier.fillMaxSize().background(C_BG).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText(memberName, style = TextStyle(color = C_WHITE, fontSize = 22.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        SecondaryButton("Back") { onBack() }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
        ) {
            messages.forEach { m ->
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(C_CARD).padding(12.dp)
                ) {
                    BasicText(m.sender, style = TextStyle(color = C_ACCENT, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    BasicText(m.text, style = TextStyle(color = C_WHITE, fontSize = 15.sp), modifier = Modifier.padding(top = 2.dp))
                }
            }
            if (messages.isEmpty()) {
                BasicText("No private messages yet.", style = TextStyle(color = C_MUTED, fontSize = 15.sp), modifier = Modifier.padding(top = 10.dp))
            }
        }
        LabeledField("Poke message", pokeText, { pokeText = it }, "Poke!")
        Row(Modifier.padding(top = 8.dp)) {
            SecondaryButton("Send poke", Modifier.weight(1f)) { onPoke(pokeText.ifBlank { "Poke!" }) }
        }
        var draft by remember { mutableStateOf("") }
        ChatInputRow(draft, { draft = it }) {
            val t = draft.trim()
            if (t.isNotEmpty()) { onSend(t); draft = "" }
        }
    }
}

@Composable
private fun ChatInputRow(value: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(C_CARD).padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) BasicText("Message…", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
            BasicTextField(value = value, onValueChange = onChange, textStyle = TextStyle(color = C_WHITE, fontSize = 15.sp), singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        RowSpacer()
        PrimaryButton("Send") { onSend() }
    }
}
