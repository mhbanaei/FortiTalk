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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortitalk.data.db.FavoriteServerEntity
import ts.fortitalk.data.db.IdentityEntity
import ts.fortitalk.engine.media.VoiceMode
import ts.fortitalk.ui.AppTopBar
import ts.fortitalk.ui.C_ACCENT
import ts.fortitalk.ui.C_BG
import ts.fortitalk.ui.C_BORDER
import ts.fortitalk.ui.C_CARD
import ts.fortitalk.ui.C_DANGER
import ts.fortitalk.ui.C_MUTED
import ts.fortitalk.ui.C_PRIMARY
import ts.fortitalk.ui.C_WHITE
import ts.fortitalk.ui.Chip
import ts.fortitalk.ui.PrimaryButton
import ts.fortitalk.ui.RowSpacer
import ts.fortitalk.ui.SecondaryButton
import ts.fortitalk.ui.SectionTitle
import ts.fortitalk.ui.ToggleSwitch
import ts.fortitalk.ui.VSpacer

@Composable
fun FavoritesScreen(
    items: List<FavoriteServerEntity>,
    onConnect: (FavoriteServerEntity) -> Unit,
    onDelete: (FavoriteServerEntity) -> Unit,
    onBack: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar("Saved servers", "${items.size} saved", onBack)
        if (items.isEmpty()) {
            EmptyState("★", "No saved servers yet", "Save a server from Connect and it will show here.")
        }
        items.forEach { f ->
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.width(46.dp).height(46.dp).clip(RoundedCornerShape(12.dp)).background(C_PRIMARY),
                        contentAlignment = Alignment.Center
                    ) { BasicText("◆", style = TextStyle(color = C_WHITE, fontSize = 20.sp, fontWeight = FontWeight.Bold)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(f.name, style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                        BasicText("${f.host}:${f.port}", style = TextStyle(color = C_MUTED, fontSize = 13.sp))
                    }
                    BasicText("as ${f.nickname}", style = TextStyle(color = C_ACCENT, fontSize = 12.sp))
                }
                Row(Modifier.padding(top = 14.dp)) {
                    PrimaryButton("Connect", Modifier.weight(1f)) { onConnect(f) }
                    RowSpacer()
                    Box(
                        Modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(C_BG)
                            .clickable { onDelete(f) }.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) { BasicText("Remove", style = TextStyle(color = C_DANGER, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)) }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun IdentitiesScreen(
    items: List<IdentityEntity>,
    onUse: (IdentityEntity) -> Unit,
    onDelete: (IdentityEntity) -> Unit,
    onAdd: (String) -> Unit,
    onBack: () -> Unit = {},
) {
    var name by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar("Identities", "Encrypted on this phone", onBack)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C_CARD).padding(14.dp)
        ) {
            BasicText(
                "🔒 Identities and passwords are encrypted. They never leave your phone.",
                style = TextStyle(color = C_MUTED, fontSize = 13.sp)
            )
        }
        SectionTitle("New identity")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C_CARD)
                .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
        ) {
            LabeledField("Name", name, { name = it }, "e.g. My main account")
            PrimaryButton("Create identity", Modifier.fillMaxWidth()) {
                val n = name.trim()
                if (n.isNotEmpty()) { onAdd(n); name = "" }
            }
        }
        SectionTitle("Your identities")
        if (items.isEmpty()) EmptyState("👤", "No identities yet", "Create one above to reuse it on servers.")
        items.forEach { id ->
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp)).background(C_CARD)
                    .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.width(46.dp).height(46.dp).clip(CircleShape).background(C_PRIMARY),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            id.name.trim().firstOrNull()?.uppercase() ?: "?",
                            style = TextStyle(color = C_WHITE, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    BasicText(id.name, style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                }
                Row(Modifier.padding(top = 14.dp)) {
                    PrimaryButton("Use this identity", Modifier.weight(1f)) { onUse(id) }
                    RowSpacer()
                    Box(
                        Modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(C_BG)
                            .clickable { onDelete(id) }.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) { BasicText("Delete", style = TextStyle(color = C_DANGER, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)) }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun SettingsScreen(
    checkUpdates: Boolean,
    voiceMode: VoiceMode,
    thresholdDb: Int,
    onCheckUpdatesChange: (Boolean) -> Unit,
    onVoiceModeChange: (VoiceMode) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onOpenLog: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppTopBar("Settings", "", onBack)
        SectionTitle("Updates")
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText("Check for updates", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                    BasicText("Turn off to never check. No ads, no tracking.", style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 3.dp))
                }
                ToggleSwitch(checkUpdates, onCheckUpdatesChange)
            }
        }
        SectionTitle("Voice")
        SettingsCard {
            BasicText("How the microphone opens", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
            VSpacer(10)
            Row {
                Chip("Off", voiceMode == VoiceMode.OFF, { onVoiceModeChange(VoiceMode.OFF) }, Modifier.weight(1f))
                RowSpacer()
                Chip("Activation", voiceMode == VoiceMode.VOICE_ACTIVATION, { onVoiceModeChange(VoiceMode.VOICE_ACTIVATION) }, Modifier.weight(1f))
                RowSpacer()
                Chip("Hold to talk", voiceMode == VoiceMode.PUSH_TO_TALK, { onVoiceModeChange(VoiceMode.PUSH_TO_TALK) }, Modifier.weight(1f))
            }
            VSpacer(14)
            BasicText("Activation threshold: ${thresholdDb}dB", style = TextStyle(color = C_MUTED, fontSize = 14.sp))
            BasicText("Lower = more sensitive. Higher = needs a louder voice.", style = TextStyle(color = C_MUTED, fontSize = 12.sp), modifier = Modifier.padding(top = 2.dp))
            VSpacer(8)
            Row {
                listOf(-60, -50, -40, -30, -20).forEach { v ->
                    Chip(v.toString(), thresholdDb == v, { onThresholdChange(v) })
                    RowSpacer()
                }
            }
        }
        SectionTitle("Troubleshooting")
        SettingsCard {
            Column(Modifier.fillMaxWidth().clickable { onOpenLog() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText("📋", style = TextStyle(fontSize = 18.sp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText("Activity log", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                        BasicText("See and share everything the app did, for debugging.", style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 3.dp))
                    }
                    BasicText("›", style = TextStyle(color = C_MUTED, fontSize = 20.sp))
                }
            }
        }
        SectionTitle("About")
        SettingsCard {
            BasicText("FortiTalk", style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.Bold))
            BasicText(
                "An unofficial TeamSpeak client. Not affiliated with TeamSpeak Systems.",
                style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 4.dp)
            )
            BasicText(
                "FortiTalk keeps your data on this phone.",
                style = TextStyle(color = C_MUTED, fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C_CARD)
            .border(1.dp, C_BORDER, RoundedCornerShape(18.dp)).padding(16.dp)
    ) { content() }
}

@Composable
fun EmptyState(icon: String, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.width(72.dp).height(72.dp).clip(CircleShape).background(C_CARD),
            contentAlignment = Alignment.Center
        ) { BasicText(icon, style = TextStyle(fontSize = 28.sp)) }
        BasicText(title, style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(top = 14.dp))
        BasicText(body, style = TextStyle(color = C_MUTED, fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp, start = 24.dp, end = 24.dp))
    }
}
