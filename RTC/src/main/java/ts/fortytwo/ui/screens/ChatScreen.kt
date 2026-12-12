package ts.fortytwo.ui.screens

import androidx.compose.foundation.background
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
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.RowSpacer
import ts.fortytwo.ui.SecondaryButton
import ts.fortytwo.ui.SimulatedEngineBanner
import ts.fortytwo.ui.VSpacer

data class ChatLine(
    val sender: String,
    val text: String,
    val timeMs: Long = 0,
)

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
    Column(
        Modifier
            .fillMaxSize()
            .background(C_BG)
            .padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText(title, style = TextStyle(color = C_WHITE, fontSize = 22.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        SecondaryButton("Back to server") { onBack() }
        VSpacer(8)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            if (messages.isEmpty()) {
                BasicText("No messages yet. Say hello.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
            }
            messages.forEach { m ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(C_CARD)
                        .padding(12.dp)
                ) {
                    BasicText(m.sender, style = TextStyle(color = C_ACCENT, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    BasicText(m.text, style = TextStyle(color = C_WHITE, fontSize = 15.sp), modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        error?.let {
            BasicText(it, style = TextStyle(color = ts.fortytwo.ui.C_DANGER, fontSize = 14.sp), modifier = Modifier.padding(top = 6.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(C_CARD)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                if (draft.isEmpty()) {
                    BasicText("Message…", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = TextStyle(color = C_WHITE, fontSize = 15.sp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            RowSpacer()
            PrimaryButton("Send") {
                val t = draft.trim()
                if (t.isEmpty()) {
                    error = "Type a message first."
                } else if (t.length > 1000) {
                    error = "Message is too long. Max 1000 characters."
                } else {
                    error = null
                    onSend(t)
                    draft = ""
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            SecondaryButton("Send image (demo)", Modifier.weight(1f)) { onSendImage("demo://image-1") }
        }
    }
}
