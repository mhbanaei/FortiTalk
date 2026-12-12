package ts.fortytwo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortytwo.core.Outcome
import ts.fortytwo.core.Validation
import ts.fortytwo.engine.link.TeamSpeakLinkParser
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_PRIMARY
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.PrimaryButton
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
            .padding(20.dp)
    ) {
        SimulatedEngineBanner()
        VSpacer(16)
        BasicText("TS42", style = TextStyle(color = C_WHITE, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold))
        BasicText(
            "Join a TeamSpeak 6 server",
            style = TextStyle(color = C_MUTED, fontSize = 15.sp),
            modifier = Modifier.padding(top = 4.dp)
        )
        if (joinLink.isNotBlank()) {
            BasicText(
                "Invite link: $joinLink",
                style = TextStyle(color = C_PRIMARY, fontSize = 13.sp),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        SectionTitle("Server")
        LabeledField("Server address", host, { host = it }, "demo.example.com")
        LabeledField("Port", portText, { portText = it.filter { c -> c.isDigit() } }, "9987")
        SectionTitle("You")
        LabeledField("Nickname", nickname, { nickname = it }, "User")
        LabeledField(
            "Server password (optional)",
            password,
            { password = it },
            "Optional",
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
        )
        Row(Modifier.padding(top = 6.dp)) {
            ChipSmall(if (showPassword) "Hide password" else "Show password") { showPassword = !showPassword }
        }
        error?.let {
            BasicText(
                it,
                style = TextStyle(color = ts.fortytwo.ui.C_DANGER, fontSize = 14.sp),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        VSpacer(16)
        PrimaryButton("Connect", Modifier.fillMaxWidth()) {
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
                val okHost = (h as Outcome.Ok).value
                val okPort = (p as Outcome.Ok).value
                val okNick = (n as Outcome.Ok).value
                onConnect(okHost, okPort, okNick, password)
            }
        }
        VSpacer(10)
        Row(Modifier.fillMaxWidth()) {
            SecondaryButton("Favorites", Modifier.weight(1f)) { onOpenFavorites() }
            Spacer(Modifier.padding(horizontal = 4.dp))
            SecondaryButton("Identities", Modifier.weight(1f)) { onOpenIdentities() }
            Spacer(Modifier.padding(horizontal = 4.dp))
            SecondaryButton("Settings", Modifier.weight(1f)) { onOpenSettings() }
        }
        VSpacer(10)
        BasicText(
            "No ads. No tracking. Saved passwords stay on this phone.",
            style = TextStyle(color = C_MUTED, fontSize = 13.sp)
        )
        SectionTitle("Save this server")
        LabeledField("Favorite name", favoriteName, { favoriteName = it }, "My server")
        SecondaryButton("Save to Favorites", Modifier.fillMaxWidth()) {
            val h = Validation.validateHost(host.trim())
            val p = Validation.validatePort(portText)
            val n = Validation.validateNickname(nickname)
            if (h is Outcome.Ok && p is Outcome.Ok && n is Outcome.Ok) {
                onSaveFavorite(favoriteName.ifBlank { "My server" }, h.value, p.value, n.value, password)
            } else {
                error = "Fix the fields above, then save."
            }
        }
        VSpacer(10)
        SecondaryButton("Open demo chat", Modifier.fillMaxWidth()) { onOpenChat() }
    }
}

@Composable
private fun ChipSmall(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(C_CARD)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .clickable(onClick = onClick)
    ) {
        BasicText(text, style = TextStyle(color = C_WHITE, fontSize = 13.sp))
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
    BasicText(
        label,
        style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
    )
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(C_CARD)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        if (value.isEmpty()) {
            BasicText(placeholder, style = TextStyle(color = C_MUTED, fontSize = 16.sp))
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
