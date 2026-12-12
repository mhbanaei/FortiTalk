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
import ts.fortytwo.data.db.FavoriteServerEntity
import ts.fortytwo.ui.C_ACCENT
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_BORDER
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_DANGER
import ts.fortytwo.ui.C_FAINT
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_PRIMARY
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.ToggleSwitch
import ts.fortytwo.ui.VSpacer
import ts.fortytwo.ui.AchaemenidStrip
import ts.fortytwo.ui.FaravaharMark

@Composable
fun ConnectScreen(
    joinLink: String = "",
    initialHost: String = "",
    initialPort: Int = 9987,
    initialNickname: String = "",
    savedServers: List<FavoriteServerEntity> = emptyList(),
    onQuickConnect: (FavoriteServerEntity) -> Unit = {},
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
    var error by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var saveServer by remember { mutableStateOf(true) }

    fun tryConnect() {
        val h = Validation.validateHost(host.trim())
        val p = Validation.validatePort(portText)
        val n = Validation.validateNickname(nickname)
        error = when {
            h is Outcome.Err -> "Server address is not correct. Example: ts.example.com"
            p is Outcome.Err -> "Port is not correct. Leave it on 9987 if you are not sure."
            n is Outcome.Err -> "Please write a nickname with 3 to 30 letters."
            else -> null
        }
        if (error == null) {
            val okHost = (h as Outcome.Ok).value
            val okPort = (p as Outcome.Ok).value
            val okNick = (n as Outcome.Ok).value
            if (saveServer) {
                onSaveFavorite(okHost, okHost, okPort, okNick, password)
            }
            onConnect(okHost, okPort, okNick, password)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(C_BG)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Simple header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(C_PRIMARY, C_ACCENT))),
                contentAlignment = Alignment.Center
            ) {
                BasicText("42", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                BasicText("Welcome to TS42", style = TextStyle(color = ts.fortytwo.ui.C_GOLD_LIGHT, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold))
                BasicText("Talk with your friends, easily.", style = TextStyle(color = C_MUTED, fontSize = 15.sp))
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { FaravaharMark() }
        AchaemenidStrip(Modifier.padding(top = 10.dp))

        if (joinLink.isNotBlank()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                BasicText("You opened an invite link. Just press Connect.", style = TextStyle(color = C_ACCENT, fontSize = 14.sp))
            }
        }

        VSpacer(22)
        BasicText("Join a server", style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold))

        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(C_CARD)
                .border(1.dp, C_BORDER, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            LabeledField("Server address", host, { host = it }, "ts.example.com")
            LabeledField("Your nickname", nickname, { nickname = it }, "Your name")
            LabeledField(
                "Password · if the server has one",
                password,
                { password = it },
                "No password needed",
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(C_BG)
                        .clickable { showPassword = !showPassword }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    BasicText(if (showPassword) "Hide password" else "Show password", style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(C_BG)
                        .clickable { showAdvanced = !showAdvanced }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    BasicText(if (showAdvanced) "Hide port" else "Port settings", style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                }
            }
            if (showAdvanced) {
                LabeledField("Port", portText, { portText = it.filter { c -> c.isDigit() } }, "9987")
                BasicText("Most servers use port 9987.", style = TextStyle(color = C_FAINT, fontSize = 12.sp))
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToggleSwitch(saveServer) { saveServer = it }
                Spacer(Modifier.width(12.dp))
                Column {
                    BasicText("Save this server", style = TextStyle(color = C_WHITE, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                    BasicText("So you can join again with one tap.", style = TextStyle(color = C_MUTED, fontSize = 13.sp))
                }
            }
        }

        error?.let {
            BasicText(it, style = TextStyle(color = C_DANGER, fontSize = 14.sp), modifier = Modifier.padding(top = 12.dp))
        }

        VSpacer(16)
        PrimaryButton("Connect", Modifier.fillMaxWidth()) { tryConnect() }
        BasicText(
            "No ads · No tracking · Your password stays on this phone",
            style = TextStyle(color = C_MUTED, fontSize = 12.5.sp),
            modifier = Modifier.padding(top = 10.dp)
        )

        if (savedServers.isNotEmpty()) {
            BasicText(
                "Your saved servers",
                style = TextStyle(color = C_WHITE, fontSize = 19.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 26.dp, bottom = 4.dp)
            )
            BasicText("Tap one to join quickly.", style = TextStyle(color = C_MUTED, fontSize = 14.sp))
            savedServers.forEach { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(C_CARD)
                        .border(1.dp, C_BORDER, RoundedCornerShape(16.dp))
                        .clickable { onQuickConnect(f) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(C_PRIMARY),
                        contentAlignment = Alignment.Center
                    ) { BasicText("◆", style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold)) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(f.name, style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                        BasicText(f.host, style = TextStyle(color = C_MUTED, fontSize = 13.sp))
                    }
                    BasicText("Join ›", style = TextStyle(color = C_ACCENT, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(C_ACCENT))
            Spacer(Modifier.width(8.dp))
            BasicText("This build uses the built-in TS42 engine.", style = TextStyle(color = C_FAINT, fontSize = 12.sp))
        }
        Spacer(Modifier.height(20.dp))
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
    Column(Modifier.padding(bottom = 14.dp)) {
        BasicText(
            label,
            style = TextStyle(color = C_MUTED, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(bottom = 7.dp)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(C_BG)
                .border(1.dp, C_BORDER, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 17.dp)
        ) {
            if (value.isEmpty()) {
                BasicText(placeholder, style = TextStyle(color = C_FAINT, fontSize = 16.sp))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = C_WHITE, fontSize = 17.sp),
                visualTransformation = visualTransformation,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
