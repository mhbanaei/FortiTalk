package ts.fortytwo.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ts.fortytwo.data.db.FavoriteServerEntity
import ts.fortytwo.data.db.IdentityEntity
import ts.fortytwo.engine.media.VoiceMode
import ts.fortytwo.ui.C_BG
import ts.fortytwo.ui.C_CARD
import ts.fortytwo.ui.C_DANGER
import ts.fortytwo.ui.C_MUTED
import ts.fortytwo.ui.C_WHITE
import ts.fortytwo.ui.Chip
import ts.fortytwo.ui.PrimaryButton
import ts.fortytwo.ui.RowSpacer
import ts.fortytwo.ui.SecondaryButton
import ts.fortytwo.ui.SectionTitle
import ts.fortytwo.ui.SimulatedEngineBanner
import ts.fortytwo.ui.VSpacer

@Composable
fun FavoritesScreen(
    items: List<FavoriteServerEntity>,
    onConnect: (FavoriteServerEntity) -> Unit,
    onDelete: (FavoriteServerEntity) -> Unit,
    onBack: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText("Favorites", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        SecondaryButton("Back") { onBack() }
        if (items.isEmpty()) {
            BasicText("No favorites yet. Save a server from the Connect screen.", style = TextStyle(color = C_MUTED, fontSize = 15.sp), modifier = Modifier.padding(top = 12.dp))
        }
        items.forEach { f ->
            Column(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(C_CARD).padding(14.dp)
            ) {
                BasicText(f.name, style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                BasicText("${f.host}:${f.port}  •  ${f.nickname}", style = TextStyle(color = C_MUTED, fontSize = 14.sp), modifier = Modifier.padding(top = 2.dp))
                Row(Modifier.padding(top = 10.dp)) {
                    PrimaryButton("Connect", Modifier.weight(1f)) { onConnect(f) }
                    RowSpacer()
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(C_CARD).clickable { onDelete(f) }.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) { BasicText("Remove", style = TextStyle(color = C_DANGER, fontSize = 15.sp)) }
                }
            }
        }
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
    var name = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText("Identities", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        BasicText("Identities and passwords are encrypted on this phone. They never leave your phone.", style = TextStyle(color = C_MUTED, fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp))
        SecondaryButton("Back") { onBack() }
        LabeledField("New identity name", name.value, { name.value = it }, "e.g. My main account")
        PrimaryButton("Create identity", Modifier.fillMaxWidth().padding(top = 10.dp)) {
            val n = name.value.trim()
            if (n.isNotEmpty()) {
                onAdd(n)
                name.value = ""
            }
        }
        if (items.isEmpty()) {
            BasicText("No identities yet.", style = TextStyle(color = C_MUTED, fontSize = 15.sp), modifier = Modifier.padding(top = 14.dp))
        }
        items.forEach { id ->
            Column(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(C_CARD).padding(14.dp)
            ) {
                BasicText(id.name, style = TextStyle(color = C_WHITE, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                Row(Modifier.padding(top = 10.dp)) {
                    PrimaryButton("Use", Modifier.weight(1f)) { onUse(id) }
                    RowSpacer()
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(C_CARD).clickable { onDelete(id) }.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) { BasicText("Delete", style = TextStyle(color = C_DANGER, fontSize = 15.sp)) }
                }
            }
        }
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
    onBack: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(C_BG).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        SimulatedEngineBanner()
        BasicText("Settings", style = TextStyle(color = C_WHITE, fontSize = 24.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
        SecondaryButton("Back") { onBack() }
        SectionTitle("Updates")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C_CARD).padding(14.dp)) {
            BasicText("Check for updates", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
            BasicText("Turn this off to never check for updates. TS42 has no ads and no tracking.", style = TextStyle(color = C_MUTED, fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 10.dp)) {
                Chip("On", checkUpdates, { onCheckUpdatesChange(true) })
                RowSpacer()
                Chip("Off", !checkUpdates, { onCheckUpdatesChange(false) })
            }
        }
        SectionTitle("Voice")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C_CARD).padding(14.dp)) {
            BasicText("How the microphone opens", style = TextStyle(color = C_WHITE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
            Row(Modifier.padding(top = 10.dp)) {
                Chip("Off", voiceMode == VoiceMode.OFF, { onVoiceModeChange(VoiceMode.OFF) })
                RowSpacer()
                Chip("Activation", voiceMode == VoiceMode.VOICE_ACTIVATION, { onVoiceModeChange(VoiceMode.VOICE_ACTIVATION) })
                RowSpacer()
                Chip("Push to talk", voiceMode == VoiceMode.PUSH_TO_TALK, { onVoiceModeChange(VoiceMode.PUSH_TO_TALK) })
            }
            VSpacer(10)
            BasicText("Activation threshold: ${thresholdDb}dB", style = TextStyle(color = C_MUTED, fontSize = 14.sp))
            Row(Modifier.padding(top = 8.dp)) {
                listOf(-60, -50, -40, -30, -20).forEach { v ->
                    Chip(v.toString(), thresholdDb == v, { onThresholdChange(v) })
                    RowSpacer()
                }
            }
        }
        SectionTitle("About")
        BasicText(
            "TS42 is an unofficial client. It is not affiliated with TeamSpeak Systems.",
            style = TextStyle(color = C_MUTED, fontSize = 14.sp)
        )
        BasicText(
            "Demo engine is simulated. Real TeamSpeak 6 connections need a verified protocol library.",
            style = TextStyle(color = C_MUTED, fontSize = 14.sp),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
