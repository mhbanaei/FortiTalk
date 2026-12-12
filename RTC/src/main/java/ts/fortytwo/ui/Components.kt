package ts.fortytwo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val C_BG = Color(0xFF0F0F1A)
val C_SURFACE = Color(0xFF171728)
val C_CARD = Color(0xFF202038)
val C_CARD2 = Color(0xFF2A2A48)
val C_PRIMARY = Color(0xFF7C5CFF)
val C_PRIMARY_DARK = Color(0xFF5B3DF0)
val C_ACCENT = Color(0xFF3ED6C5)
val C_MUTED = Color(0xFF9A9AB3)
val C_FAINT = Color(0xFF6E6E8C)
val C_WHITE = Color(0xFFF2F2F7)
val C_DANGER = Color(0xFFFF6B6B)
val C_BORDER = Color(0xFF333357)

private val avatarColors = listOf(
    Color(0xFF7C5CFF), Color(0xFF2FA8A0), Color(0xFFE07A3F),
    Color(0xFF4A90E2), Color(0xFFD65D8F), Color(0xFF7FB069),
)

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) C_PRIMARY else C_CARD)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text,
            style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        )
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(C_CARD)
            .border(1.dp, C_BORDER, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text,
            style = TextStyle(color = C_WHITE, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        )
    }
}

@Composable
fun DangerButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF3A2233))
            .border(1.dp, Color(0xFF6E3348), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(text, style = TextStyle(color = C_DANGER, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun SectionTitle(text: String) {
    BasicText(
        text.uppercase(),
        style = TextStyle(color = C_FAINT, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)
    )
}

@Composable
fun AppTopBar(title: String, subtitle: String = "", onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(C_CARD)
                    .clickable(onClick = onBack)
                    .semantics { role = Role.Button; contentDescription = "Back" },
                contentAlignment = Alignment.Center
            ) {
                BasicText("‹", style = TextStyle(color = C_WHITE, fontSize = 26.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = TextStyle(color = C_WHITE, fontSize = 22.sp, fontWeight = FontWeight.Bold))
            if (subtitle.isNotEmpty()) {
                BasicText(subtitle, style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(C_CARD)
            .border(1.dp, C_BORDER, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) { content() }
}

@Composable
fun Avatar(name: String, talking: Boolean = false, size: Int = 40) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
    val color = avatarColors[(name.hashCode() and Int.MAX_VALUE) % avatarColors.size]
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (talking) 2.dp else 0.dp, C_ACCENT, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            initial,
            style = TextStyle(color = C_WHITE, fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun TalkingDot(talking: Boolean) {
    Box(
        Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(if (talking) C_ACCENT else Color(0xFF4A4A66))
    )
}

@Composable
fun ToggleSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(50))
            .background(if (checked) C_PRIMARY else C_CARD2)
            .clickable { onChange(!checked) }
            .padding(3.dp)
            .semantics { role = Role.Switch; contentDescription = "Toggle" },
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(C_WHITE))
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) C_PRIMARY else C_CARD)
            .border(1.dp, if (selected) C_PRIMARY else C_BORDER, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .semantics { role = Role.Button; contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text,
            style = TextStyle(
                color = C_WHITE, fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
fun MainTabBar(selected: String, onTab: (String) -> Unit) {
    val tabs = listOf(
        "connect" to ("⌂" to "Connect"),
        "server" to ("#" to "Server"),
        "chat" to ("✦" to "Chat"),
        "favorites" to ("★" to "Saved"),
        "settings" to ("⚙" to "Settings"),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(C_SURFACE)
            .border(width = 0.dp, color = Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        tabs.forEach { (route, iconLabel) ->
            val isSel = selected == route
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) C_CARD2 else Color.Transparent)
                    .clickable { onTab(route) }
                    .padding(vertical = 8.dp)
                    .semantics { role = Role.Tab; contentDescription = iconLabel.second },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    iconLabel.first,
                    style = TextStyle(
                        color = if (isSel) C_ACCENT else C_MUTED, fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                )
                BasicText(
                    iconLabel.second,
                    style = TextStyle(
                        color = if (isSel) C_WHITE else C_MUTED, fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun RowSpacer() { Spacer(Modifier.width(8.dp)) }

@Composable
fun VSpacer(h: Int = 12) { Spacer(Modifier.height(h.dp)) }
