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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import ts.fortitalk.engine.Channel
import ts.fortitalk.engine.Member
import ts.fortitalk.engine.media.ChannelFile
import ts.fortitalk.engine.media.VideoKind
import ts.fortitalk.engine.media.VideoParticipant
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.MemberId
import ts.fortitalk.ui.AppTopBar
import ts.fortitalk.ui.Avatar
import ts.fortitalk.ui.C_ACCENT
import ts.fortitalk.ui.C_BG
import ts.fortitalk.ui.C_BORDER
import ts.fortitalk.ui.C_CARD
import ts.fortitalk.ui.C_DANGER
import ts.fortitalk.ui.C_MUTED
import ts.fortitalk.ui.C_PRIMARY
import ts.fortitalk.ui.C_WHITE
import ts.fortitalk.ui.DangerButton
import ts.fortitalk.ui.PrimaryButton
import ts.fortitalk.ui.RowSpacer
import ts.fortitalk.ui.SecondaryButton
import ts.fortitalk.ui.SectionTitle
import ts.fortitalk.ui.VSpacer

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}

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
    onPickUpload: (String) -> Unit = { _ -> onUploadDemo() },
) {
    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickUpload(uri.toString())
    }
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar("Channel files", channelName, onBack)
        if (canUpload) {
            PrimaryButton("⬆  Upload file", Modifier.fillMaxWidth()) { uploadLauncher.launch("*/*") }
            VSpacer(6)
        }
        SectionTitle("Files in this channel")
        if (files.isEmpty()) EmptyState("📁", "No files here", "Files shared in this channel will appear here.")
        files.forEach { f ->
            Column(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(16.dp)).padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C_BG),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(if (f.isDirectory) "📂" else "📄", style = TextStyle(fontSize = 20.sp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(f.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                        BasicText(
                            if (f.isDirectory) "Folder" else formatSize(f.sizeBytes),
                            style = TextStyle(color = C_MUTED, fontSize = 13.sp)
                        )
                    }
                }
                if (!f.isDirectory) {
                    Row(Modifier.padding(top = 12.dp)) {
                        SecondaryButton("⬇  Download", Modifier.weight(1f)) { onDownload(f) }
                        if (canDelete) {
                            RowSpacer()
                            Box(
                                Modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(C_BG)
                                    .clickable { onDelete(f) }.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) { BasicText("Delete", style = TextStyle(color = C_DANGER, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)) }
                        }
                    }
                }
            }
        }
        if (transfers.isNotEmpty()) {
            SectionTitle("Transfers")
            transfers.forEach { t ->
                Box(
                    Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(C_CARD).padding(12.dp)
                ) { BasicText(t, style = TextStyle(color = C_ACCENT, fontSize = 14.sp)) }
            }
        }
        Spacer(Modifier.height(20.dp))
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
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar("Video", "Camera & screen share", onBack)
        if (participants.isEmpty()) EmptyState("🎥", "No video right now", "Start your camera or screen share below.")
        participants.forEach { p ->
            val name = memberNames[p.memberId] ?: "Member ${p.memberId.raw}"
            val label = when (p.kind) { VideoKind.CAMERA -> "Camera"; VideoKind.SCREEN_SHARE -> "Screen" }
            val icon = when (p.kind) { VideoKind.CAMERA -> "🎥"; VideoKind.SCREEN_SHARE -> "🖥" }
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(14.dp)
            ) {
                Box(
                    Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2A2A4D), Color(0xFF171728)))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(icon, style = TextStyle(fontSize = 36.sp))
                        BasicText("$label preview", style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp))
                    }
                }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(name, size = 36)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(name + if (p.isSelf) " (you)" else "", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                        BasicText(label, style = TextStyle(color = C_ACCENT, fontSize = 13.sp))
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF3A2233)).padding(horizontal = 10.dp, vertical = 5.dp)
                    ) { BasicText("● LIVE", style = TextStyle(color = C_DANGER, fontSize = 11.sp, fontWeight = FontWeight.Bold)) }
                }
            }
        }
        SectionTitle("Share yours")
        Row {
            PrimaryButton("🎥 Camera", Modifier.weight(1f)) { onStartCamera() }
            RowSpacer()
            PrimaryButton("🖥 Screen", Modifier.weight(1f)) { onStartScreen() }
        }
        VSpacer(8)
        Row {
            SecondaryButton("Stop camera", Modifier.weight(1f)) { onStopCamera() }
            RowSpacer()
            SecondaryButton("Stop screen", Modifier.weight(1f)) { onStopScreen() }
        }
        Spacer(Modifier.height(20.dp))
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
    val channelName = channels.firstOrNull { it.id == member.channelId }?.name ?: "Unknown"
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar(member.nickname, "In $channelName", onBack)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(member.nickname, talking = member.isTalking, size = 56)
            Spacer(Modifier.width(14.dp))
            Column {
                BasicText(member.nickname, style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                BasicText(if (member.isTalking) "Talking now" else "Online", style = TextStyle(color = if (member.isTalking) C_ACCENT else C_MUTED, fontSize = 14.sp))
            }
        }
        SectionTitle("Message")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C_CARD)
                .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
        ) {
            LabeledField("Private message", pmText, { pmText = it }, "Write to ${member.nickname}…")
            PrimaryButton("Send private message", Modifier.fillMaxWidth()) {
                val t = pmText.trim()
                if (t.isNotEmpty()) { onSendPm(t); pmText = "" }
            }
            VSpacer(14)
            LabeledField("Poke message", pokeText, { pokeText = it }, "Poke!")
            SecondaryButton("Send poke", Modifier.fillMaxWidth()) {
                onPoke(pokeText.trim().ifBlank { "Poke!" })
                pokeText = ""
            }
        }
        if (canMove || canKick || canBan) {
            SectionTitle("Admin actions")
            if (canMove) {
                BasicText("Move to channel", style = TextStyle(color = C_WHITE, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                channels.forEach { ch ->
                    SecondaryButton("Move to ${ch.name}", Modifier.fillMaxWidth().padding(top = 6.dp)) { onMove(ch.id) }
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
            ) {
                LabeledField("Reason · for kick / ban", reason, { reason = it }, "Optional")
                if (canKick) {
                    DangerButton("Kick ${member.nickname}", Modifier.fillMaxWidth()) { onKick(reason) }
                    VSpacer(8)
                }
                if (canBan) {
                    LabeledField("Ban length · minutes (0 = forever)", banMinutes, { banMinutes = it.filter { c -> c.isDigit() } }, "60")
                    DangerButton("Ban ${member.nickname}", Modifier.fillMaxWidth()) { onBan(reason, banMinutes.toIntOrNull() ?: 60) }
                }
            }
        }
        if (canEditChannel || canCreateChannel) {
            SectionTitle("Manage channels")
            if (canCreateChannel) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C_CARD)
                        .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
                ) {
                    LabeledField("New channel name", newChannelName, { newChannelName = it }, "New channel")
                    SecondaryButton("Create channel", Modifier.fillMaxWidth()) {
                        val n = newChannelName.trim()
                        if (n.isNotEmpty()) { onCreateChannel(n, null); newChannelName = "" }
                    }
                }
            }
            if (canEditChannel) {
                channels.forEach { ch ->
                    Column(
                        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(C_CARD)
                            .border(1.dp, C_BORDER, RoundedCornerShape(16.dp)).padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicText("#", style = TextStyle(color = C_ACCENT, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                            Spacer(Modifier.width(8.dp))
                            BasicText(ch.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.Medium))
                        }
                        LabeledField("Rename to", renameText, { renameText = it }, "New name")
                        Row {
                            SecondaryButton("Rename", Modifier.weight(1f)) {
                                val n = renameText.trim()
                                if (n.isNotEmpty()) { onRenameChannel(ch.id, n); renameText = "" }
                            }
                            RowSpacer()
                            Box(
                                Modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(C_BG)
                                    .clickable { onDeleteChannel(ch.id) }.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) { BasicText("Delete", style = TextStyle(color = C_DANGER, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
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
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(C_BG).padding(horizontal = 16.dp, vertical = 12.dp)) {
        AppTopBar(memberName, "Private conversation", onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if (messages.isEmpty()) {
                BasicText("No private messages yet.", style = TextStyle(color = C_MUTED, fontSize = 15.sp), modifier = Modifier.padding(top = 16.dp))
            }
            messages.forEach { m ->
                val mine = m.sender == "You"
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.Top) {
                    if (!mine) Avatar(m.sender, size = 34) else Spacer(Modifier.width(42.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(m.sender, style = TextStyle(color = if (mine) C_PRIMARY else C_ACCENT, fontSize = 12.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 3.dp))
                        Box(
                            Modifier.align(if (mine) Alignment.End else Alignment.Start)
                                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = if (mine) 14.dp else 4.dp, bottomEnd = if (mine) 4.dp else 14.dp))
                                .background(if (mine) C_PRIMARY else C_CARD)
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) { BasicText(m.text, style = TextStyle(color = C_WHITE, fontSize = 15.sp)) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Box(Modifier.weight(1f)) {
                LabeledField("Poke message", pokeText, { pokeText = it }, "Poke!")
            }
            Column(Modifier.padding(start = 8.dp, top = 26.dp)) {
                SecondaryButton("Poke") { onPoke(pokeText.ifBlank { "Poke!" }) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                if (draft.isEmpty()) BasicText("Message…", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
                BasicTextField(value = draft, onValueChange = { draft = it }, textStyle = TextStyle(color = C_WHITE, fontSize = 15.sp), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(C_PRIMARY).clickable {
                    val t = draft.trim()
                    if (t.isNotEmpty()) { onSend(t); draft = "" }
                },
                contentAlignment = Alignment.Center
            ) { BasicText("➤", style = TextStyle(color = C_WHITE, fontSize = 18.sp)) }
        }
    }
}
