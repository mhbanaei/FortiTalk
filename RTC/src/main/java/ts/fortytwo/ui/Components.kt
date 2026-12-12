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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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

// Achaemenid palette: dark stone, lapis lazuli, gold, turquoise glaze
val C_BG = Color(0xFF12100C)
val C_SURFACE = Color(0xFF1B1812)
val C_CARD = Color(0xFF262019)
val C_CARD2 = Color(0xFF332A1D)
val C_PRIMARY = Color(0xFF1E3A8A) // lapis lazuli
val C_PRIMARY_DARK = Color(0xFF16265E)
val C_GOLD = Color(0xFFC9A227)
val C_GOLD_LIGHT = Color(0xFFE8C766)
val C_GOLD_DARK = Color(0xFF8A6D1B)
val C_ACCENT = Color(0xFF2EC4B6) // Persian turquoise
val C_LAPIS_LIGHT = Color(0xFF3B5BDB)
val C_MUTED = Color(0xFFB8A88A)
val C_FAINT = Color(0xFF8A7D63)
val C_WHITE = Color(0xFFF5EEDD)
val C_DANGER = Color(0xFFE07A5F)
val C_BORDER = Color(0xFF4A3F2A)

private val avatarColors = listOf(
    Color(0xFF1E3A8A), Color(0xFF2EC4B6), Color(0xFFB7791F),
    Color(0xFF7A3B2E), Color(0xFF3E6B48), Color(0xFF5B4A8A),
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
            style = TextStyle(color = C_GOLD_LIGHT, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
            .border(1.dp, C_GOLD_DARK, RoundedCornerShape(18.dp))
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
            .background(if (talking) C_GOLD else Color(0xFF4A4A66))
    )
}

@Composable
fun ToggleSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(50))
            .background(if (checked) C_GOLD else C_CARD2)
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
                    .border(if (isSel) 1.dp else 0.dp, C_GOLD_DARK, RoundedCornerShape(12.dp))
                    .clickable { onTab(route) }
                    .padding(vertical = 8.dp)
                    .semantics { role = Role.Tab; contentDescription = iconLabel.second },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    iconLabel.first,
                    style = TextStyle(
                        color = if (isSel) C_GOLD_LIGHT else C_MUTED, fontSize = 20.sp,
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

@Composable
fun AchaemenidStrip(modifier: Modifier = Modifier) {
    // Stepped merlon (crenellation) pattern from Persepolis palace walls.
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().height(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(18) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(6.dp).height(3.dp).background(C_GOLD_DARK))
                Box(Modifier.width(10.dp).height(3.dp).background(C_GOLD))
                Box(Modifier.width(14.dp).height(4.dp).background(C_GOLD_DARK))
                Box(Modifier.width(18.dp).height(3.dp).background(C_BORDER))
            }
        }
    }
}

@Composable
fun FaravaharMark(modifier: Modifier = Modifier, tint: Color = C_GOLD) {
    Canvas(modifier.size(width = 170.dp, height = 46.dp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.42f
        val dark = Color(0xFF12100C)
        // Wings: solid, flat, tapered feather bands (like carved relief)
        fun wingBand(side: Float, yTop: Float, len: Float, thick: Float) {
            val x0 = cx + side * w * 0.055f
            val x1 = cx + side * len
            val path = Path().apply {
                moveTo(x0, yTop)
                lineTo(x1, yTop + thick * 0.45f)
                lineTo(x1 - side * w * 0.03f, yTop + thick)
                lineTo(x0, yTop + thick)
                close()
            }
            drawPath(path, color = tint)
        }
        for (side in listOf(-1f, 1f)) {
            wingBand(side, cy - h * 0.20f, w * 0.465f, h * 0.16f)
            wingBand(side, cy - h * 0.02f, w * 0.425f, h * 0.15f)
            wingBand(side, cy + h * 0.16f, w * 0.375f, h * 0.14f)
        }
        // Head disk
        drawCircle(color = tint, radius = h * 0.17f, center = Offset(cx, cy))
        drawCircle(color = dark, radius = h * 0.08f, center = Offset(cx, cy))
        // Body ring
        drawCircle(color = tint, radius = h * 0.14f, center = Offset(cx, cy + h * 0.30f), style = Stroke(width = 2.4f))
        // Tail feathers: short vertical strokes under ring
        for (i in -2..2) {
            val x = cx + i * w * 0.026f
            drawLine(color = tint, start = Offset(x, cy + h * 0.48f), end = Offset(x, cy + h * 0.68f), strokeWidth = 2.4f)
        }
    }
}
