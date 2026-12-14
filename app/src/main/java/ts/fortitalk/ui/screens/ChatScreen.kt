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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

data class ChatLine(val sender: String, val text: String, val timeMs: Long = 0)

private fun formatTime(ms: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = ms
    val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
    val m = cal.get(java.util.Calendar.MINUTE)
    return "%02d:%02d".format(h, m)
}

@Composable
fun ChatScreen(
    title: String,
    messages: List<ChatLine>,
    onSend: (String) -> Unit,
    onSendImage: (String) -> Unit = {},
    onBack: () -> Unit = {},
) {
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onSendImage(uri.toString())
    }
    Column(Modifier.fillMaxSize().background(C_BG).padding(horizontal = 16.dp, vertical = 12.dp)) {
        AppTopBar(title = title, subtitle = "${messages.size} messages", onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
        ) {
            if (messages.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.width(72.dp).height(72.dp).clip(CircleShape).background(C_CARD),
                        contentAlignment = Alignment.Center
                    ) { BasicText("💬", style = TextStyle(fontSize = 28.sp)) }
                    BasicText(
                        "No messages yet",
                        style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    BasicText("Say hello to start the conversation.", style = TextStyle(color = C_MUTED, fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp))
                }
            }
            messages.forEach { m ->
                val mine = m.sender == "You"
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (!mine) {
                        Avatar(m.sender, size = 36)
                    } else {
                        Spacer(Modifier.width(44.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                                          Column(Modifier.weight(1f)) {
                        Row(Modifier.padding(start = if (mine) 8.dp else 2.dp, bottom = 3.dp)) {
                            BasicText(
                                if (mine) "You" else m.sender,
                                style = TextStyle(color = if (mine) C_PRIMARY else C_ACCENT, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                            if (m.timeMs > 0) {
                                Spacer(Modifier.width(7.dp))
                                BasicText(formatTime(m.timeMs), style = TextStyle(color = C_MUTED, fontSize = 11.sp))
                            }
                        }
                        Box(
                            Modifier
                                .align(if (mine) Alignment.End else Alignment.Start)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 14.dp, topEnd = 14.dp,
                                        bottomStart = if (mine) 14.dp else 4.dp,
                                        bottomEnd = if (mine) 4.dp else 14.dp
                                    )
                                )
                                .background(if (mine) C_PRIMARY else C_CARD)
                                .border(1.dp, if (mine) C_PRIMARY else C_BORDER, RoundedCornerShape(14.dp))
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            BasicText(m.text, style = TextStyle(color = C_WHITE, fontSize = 15.sp))
                        }
                    }
                }
            }
        }
        error?.let {
            BasicText(it, style = TextStyle(color = C_DANGER, fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(C_CARD).border(1.dp, C_BORDER, CircleShape)
                    .clickable { imageLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) { BasicText("＋", style = TextStyle(color = C_WHITE, fontSize = 22.sp, fontWeight = FontWeight.Bold)) }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                if (draft.isEmpty()) BasicText("Message…", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = TextStyle(color = C_WHITE, fontSize = 15.sp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(C_PRIMARY).clickable {
                    val t = draft.trim()
                    if (t.isEmpty()) { error = "Type a message first." }
                    else if (t.length > 1000) { error = "Too long. Max 1000 characters." }
                    else { error = null; onSend(t); draft = "" }
                },
                contentAlignment = Alignment.Center
            ) { BasicText("➤", style = TextStyle(color = C_WHITE, fontSize = 18.sp)) }
        }
    }
}
