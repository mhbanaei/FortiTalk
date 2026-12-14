package ts.fortitalk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortitalk.core.ActivityEntry
import ts.fortitalk.ui.AppTopBar
import ts.fortitalk.ui.C_ACCENT
import ts.fortitalk.ui.C_BG
import ts.fortitalk.ui.C_BORDER
import ts.fortitalk.ui.C_CARD
import ts.fortitalk.ui.C_DANGER
import ts.fortitalk.ui.C_GOLD
import ts.fortitalk.ui.C_MUTED
import ts.fortitalk.ui.C_WHITE
import ts.fortitalk.ui.DangerButton
import ts.fortitalk.ui.SecondaryButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogScreen(
    entries: List<ActivityEntry>,
    onClear: () -> Unit,
    onBack: () -> Unit = {},
) {
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar("Activity log", "${entries.size} entries · saved on this phone", onBack)
        Column(
            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(C_CARD)
                .border(1.dp, C_BORDER, RoundedCornerShape(14.dp)).padding(14.dp)
        ) {
            BasicText(
                "Every action in the app is saved here: connect, join channel, send message, errors. Share this file with the developer to debug a problem. Passwords are never saved.",
                style = TextStyle(color = C_MUTED, fontSize = 13.sp)
            )
        }
        if (entries.isEmpty()) {
            BasicText("No log entries yet.", style = TextStyle(color = C_MUTED, fontSize = 15.sp), modifier = Modifier.padding(top = 20.dp))
        }
        entries.forEach { e ->
            val color = when (e.level) {
                "ERROR" -> C_DANGER
                "WARN" -> C_GOLD
                "ACTION" -> C_ACCENT
                else -> C_MUTED
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(C_CARD).padding(10.dp)
            ) {
                Row {
                    BasicText(fmt.format(Date(e.timeMs)), style = TextStyle(color = C_MUTED, fontSize = 11.sp, fontFamily = FontFamily.Monospace))
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    BasicText(e.level, style = TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    BasicText(e.tag, style = TextStyle(color = C_WHITE, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                }
                BasicText(e.message, style = TextStyle(color = C_WHITE, fontSize = 13.sp), modifier = Modifier.padding(top = 3.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        DangerButton("Clear log", Modifier.fillMaxWidth()) { onClear() }
        Spacer(Modifier.height(20.dp))
    }
}
