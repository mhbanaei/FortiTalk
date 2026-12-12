package ts.fortytwo.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ts.fortytwo.ui.SimulatedEngineBanner

@Composable
fun ChatScreen(messages: List<String>) {
    Column(Modifier.padding(16.dp)) {
        SimulatedEngineBanner()
        messages.forEach { BasicText(text = it, modifier = Modifier.padding(2.dp)) }
    }
}