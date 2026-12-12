package ts.fortytwo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val C_BG = Color(0xFF141423)
val C_CARD = Color(0xFF23233A)
val C_PRIMARY = Color(0xFF7C5CFF)
val C_ACCENT = Color(0xFF4FD1C5)
val C_MUTED = Color(0xFF9A9AB3)
val C_WHITE = Color(0xFFF2F2F7)
val C_DANGER = Color(0xFFFF6B6B)

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) C_PRIMARY else C_CARD)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 16.dp)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(C_CARD)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 14.dp)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 15.sp, fontWeight = FontWeight.Medium))
    }
}

@Composable
fun SectionTitle(text: String) {
    BasicText(
        text,
        style = TextStyle(color = C_ACCENT, fontSize = 13.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C_CARD)
            .padding(16.dp)
    ) { content() }
}

@Composable
fun TalkingDot(talking: Boolean) {
    Box(
        Modifier
            .size(10.dp)
            .clip(RoundedCornerShape(50))
            .background(if (talking) C_ACCENT else Color.Transparent)
    )
}

@Composable
fun RowSpacer() { Spacer(Modifier.width(8.dp)) }

@Composable
fun VSpacer(h: Int = 12) { Spacer(Modifier.height(h.dp)) }

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) C_PRIMARY else C_CARD)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 14.sp, fontWeight = FontWeight.Medium))
    }
}
