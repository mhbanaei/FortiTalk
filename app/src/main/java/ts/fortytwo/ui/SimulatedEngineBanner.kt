package ts.fortytwo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SimulatedEngineBanner(modifier: Modifier = Modifier) {
    BasicText(
        text = "DEMO / SIMULATED ENGINE - not a real TeamSpeak connection. Protocol unverified.",
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFFFC107))
            .padding(8.dp),
        style = TextStyle(color = Color(0xFF000000), fontSize = 12.sp)
    )
}