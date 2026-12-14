package ts.fortitalk.ui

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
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
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

// PocketTS / WebTS palette: near-black background, grey cards, one blue accent.
val C_BG = Color(0xFF121212)
val C_SURFACE = Color(0xFF1E1F22)
val C_CARD = Color(0xFF2B2D31)
val C_CARD2 = Color(0xFF383A40)
val C_PRIMARY = Color(0xFF2563EB) // filled buttons and selected chips
val C_PRIMARY_DARK = Color(0xFF1D4ED8)
val C_GOLD = Color(0xFF00A8FC) // links, labels and warnings
val C_GOLD_LIGHT = Color(0xFFF2F3F5) // titles
val C_GOLD_DARK = Color(0xFF1A1B1E) // hairline separators
val C_ACCENT = Color(0xFF38BDF8) // secondary highlight
val C_LAPIS_LIGHT = Color(0xFF58A6FF)
val C_MUTED = Color(0xFF9AA1AA)
val C_FAINT = Color(0xFF8E9297)
val C_WHITE = Color(0xFFDBDEE1)
val C_DANGER = Color(0xFFEF4444)
val C_BORDER = Color(0x1AFFFFFF)
val C_TALKING = Color(0xFF22C55E) // green ring on a talking person

private val avatarColors = listOf(
    Color(0xFF3F4147), Color(0xFF43474D), Color(0xFF3A3D42),
    Color(0xFF45494F), Color(0xFF3C4045), Color(0xFF484C52),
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
            style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
            .background(Color(0xFF3B2222))
            .border(1.dp, Color(0xFF6E3333), RoundedCornerShape(14.dp))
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
            .border(if (talking) 2.dp else 0.dp, C_TALKING, CircleShape),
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
            .background(if (talking) C_TALKING else Color(0xFF4A4A55))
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
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color.White))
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
                color = if (selected) Color.White else C_WHITE, fontSize = 14.sp,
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
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        tabs.forEach { (route, iconLabel) ->
            val isSel = selected == route
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) C_CARD else Color.Transparent)
                    .clickable { onTab(route) }
                    .padding(vertical = 8.dp)
                    .semantics { role = Role.Tab; contentDescription = iconLabel.second },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    iconLabel.first,
                    style = TextStyle(
                        color = if (isSel) C_GOLD else C_MUTED, fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                )
                BasicText(
                    iconLabel.second,
                    style = TextStyle(
                        color = if (isSel) Color.White else C_MUTED, fontSize = 11.sp,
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

/** Flat hairline used where the old ornate strip was. */
@Composable
fun AchaemenidStrip(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(C_BORDER))
}

/**
 * The FortiTalk mark, drawn from the same geometry as the launcher icon
 * (res/drawable/ic_launcher_foreground.xml): a castellated speech bubble with a
 * voice waveform. Keeping one source of truth means the in-app logo and the
 * home-screen icon can never drift apart.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 108f
        fun u(v: Float) = v * s
        val bubble = Path().apply {
            moveTo(u(32f), u(44f))
            lineTo(u(34f), u(44f)); lineTo(u(34f), u(34f)); lineTo(u(43f), u(34f)); lineTo(u(43f), u(44f))
            lineTo(u(49f), u(44f)); lineTo(u(49f), u(34f)); lineTo(u(58f), u(34f)); lineTo(u(58f), u(44f))
            lineTo(u(64f), u(44f)); lineTo(u(64f), u(34f)); lineTo(u(73f), u(34f)); lineTo(u(73f), u(44f))
            lineTo(u(76f), u(44f))
            lineTo(u(76f), u(64f))
            arcTo(Rect(u(60f), u(56f), u(76f), u(72f)), 0f, 90f, false)
            lineTo(u(56f), u(72f))
            lineTo(u(46f), u(81f))
            lineTo(u(46f), u(72f))
            lineTo(u(40f), u(72f))
            arcTo(Rect(u(32f), u(56f), u(48f), u(72f)), 90f, 90f, false)
            close()
        }
        drawPath(bubble, Color(0xFFF2C14E))
        drawRect(Color(0xFF0F172A), topLeft = Offset(u(43.5f), u(53f)), size = Size(u(5f), u(10f)))
        drawRect(Color(0xFF0F172A), topLeft = Offset(u(51.5f), u(49f)), size = Size(u(5f), u(18f)))
        drawRect(Color(0xFF0F172A), topLeft = Offset(u(59.5f), u(53f)), size = Size(u(5f), u(10f)))
    }
}

/**
 * In-app notice bar. Every engine failure, kick, ban and poke is funnelled into
 * one nullable String; before this existed those messages were written to the
 * activity log and then dropped, so failures looked like the app doing nothing.
 */
@Composable
fun NoticeBanner(text: String?, modifier: Modifier = Modifier, onDismiss: () -> Unit) {
    if (text.isNullOrBlank()) return
    LaunchedEffect(text) {
        delay(6000)
        onDismiss()
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(C_CARD2)
            .border(1.dp, C_BORDER, RoundedCornerShape(14.dp))
            .clickable { onDismiss() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText("!", style = TextStyle(color = C_DANGER, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold))
        Spacer(Modifier.width(10.dp))
        BasicText(
            text,
            style = TextStyle(color = C_WHITE, fontSize = 13.5.sp),
            modifier = Modifier.weight(1f)
        )
    }
}
