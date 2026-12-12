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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortytwo.core.Outcome
import ts.fortytwo.core.Validation
import ts.fortytwo.ui.AppCard
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_DANGER
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_PRIMARY
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.RowSpacer
import ts.fortytwo.ui.SecondaryButton
import ts.fortytwo.ui.SectionTitle
import ts.fortytwo.ui.SimulatedEngineBanner
import ts.fortytwo.ui.VSpacer

@Composable
fun ConnectScreen(
    joinLink: String = "",
    initialHost: String = "demo.example.com",
    initialPort: Int = 9987,
    initialNickname: String = "User",
    onConnect: (String, Int, String, String) -> Unit,
    onSaveFavorite: (name: String, host: String, port: Int, nickname: String, password: String) -> Unit = { _, _, _, _, _ -> },
    onOpenFavorites: () -> Unit = {},
    onOpenIdentities: () -> Unit = {},
    onOpenChat: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    var host by remember { mutableStateOf(initialHost) }
    var portText by remember { mutableStateOf(initialPort.toString()) }
    var nickname by remember { mutableStateOf(initialNickname) }
    var password by remember { mutableStateOf("") }
    var favoriteName by remember { mutableStateOf("My server") }
    var error by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(C_BG)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        SimulatedEngineBanner()
        // Hero card
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(C_PRIMARY, C_ACCENT)))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(C_WHITE.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) { BasicText("42", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    BasicText("TS42", style = TextStyle(color = C_WHITE, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold))
                    BasicText("TeamSpeak 6 client", style = TextStyle(color = C_WHITE.copy(alpha = 0.85f), fontSize = 14.sp))
                }
            }
            BasicText(
                "Join a server, talk, chat, and share — all in one place.",
                style = TextStyle(color = C_WHITE.copy(alpha = 0.9f), fontSize = 14.sp),
                modifier = Modifier.padding(top = 14.dp)
            )
        }
        VSpacer(6)
        if (joinLink.isNotBlank()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(C_CARD)
                    .padding(12.dp)
            ) {
                BasicText("Invite: $joinLink", style = TextStyle(color = C_ACCENT, fontSize = 13.sp))
            }
        }
        SectionTitle("Server")
        AppCard {
            LabeledField("Server address", host, { host = it }, "demo.example.com")
            LabeledField("Port", portText, { portText = it.filter { c -> c.isDigit() } }, "9987")
        }
        SectionTitle("Your identity")
        AppCard {
            LabeledField("Nickname", nickname, { nickname = it }, "User")
            LabeledField(
                "Server password · optional",
                password,
                { password = it },
                "No password",
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
            )
            Row(Modifier.padding(top = 10.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(C_BG)
                        .clickable { showPassword = !showPassword }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        if (showPassword) "Hide password" else "Show password",
                        style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
        error?.let {
            BasicText(it, style = TextStyle(color = C_DANGER, fontSize = 14.sp), modifier = Modifier.padding(top = 10.dp))
        }
        VSpacer(18)
        PrimaryButton("Connect to server", Modifier.fillMaxWidth()) {
            val h = Validation.validateHost(host.trim())
            val p = Validation.validatePort(portText)
            val n = Validation.validateNickname(nickname)
            error = when {
                h is Outcome.Err -> "Check the server address."
                p is Outcome.Err -> "Check the port. Use 1 to 65535."
                n is Outcome.Err -> "Nickname must be 3 to 30 characters."
                else -> null
            }
            if (error == null) {
                onConnect((h as Outcome.Ok).value, (p as Outcome.Ok).value, (n as Outcome.Ok).value, password)
            }
        }
        VSpacer(10)
        Row(Modifier.fillMaxWidth()) {
            SecondaryButton("Saved servers", Modifier.weight(1f)) { onOpenFavorites() }
            RowSpacer()
            SecondaryButton("Identities", Modifier.weight(1f)) { onOpenIdentities() }
        }
        VSpacer(18)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(C_CARD)
                .padding(14.dp)
        ) {
            BasicText(
                "🛡  No ads. No tracking. Passwords stay encrypted on this phone.",
                style = TextStyle(color = C_MUTED, fontSize = 13.sp)
            )
        }
        SectionTitle("Save for later")
        AppCard {
            LabeledField("Favorite name", favoriteName, { favoriteName = it }, "My server")
            VSpacer(6)
            SecondaryButton("Save to favorites", Modifier.fillMaxWidth()) {
                val h = Validation.validateHost(host.trim())
                val p = Validation.validatePort(portText)
                val n = Validation.validateNickname(nickname)
                if (h is Outcome.Ok && p is Outcome.Ok && n is Outcome.Ok) {
                    onSaveFavorite(favoriteName.ifBlank { "My server" }, h.value, p.value, n.value, password)
                    error = null
                } else {
                    error = "Fix the fields above, then save."
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    Column(Modifier.padding(bottom = 12.dp)) {
        BasicText(
            label,
            style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(bottom = 7.dp)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(C_BG)
                .border(1.dp, ts.fortytwo.ui.C_BORDER, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 15.dp)
        ) {
            if (value.isEmpty()) {
                BasicText(placeholder, style = TextStyle(color = ts.fortytwo.ui.C_FAINT, fontSize = 16.sp))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = C_WHITE, fontSize = 16.sp),
                visualTransformation = visualTransformation,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
