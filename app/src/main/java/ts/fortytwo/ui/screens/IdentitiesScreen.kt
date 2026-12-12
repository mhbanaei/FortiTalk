package ts.fortytwo.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ts.fortytwo.ui.SimulatedEngineBanner

@Composable
fun IdentitiesScreen(items: List<String>) {
    Column(Modifier.padding(16.dp)) {
        SimulatedEngineBanner()
        items.forEach { BasicText(text = it, modifier = Modifier.padding(4.dp)) }
    }
}