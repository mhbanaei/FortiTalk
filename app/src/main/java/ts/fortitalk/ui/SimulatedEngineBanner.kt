package ts.fortitalk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SimulatedEngineBanner(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2E2410))
            .border(1.dp, Color(0xFF7A5A18), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFFC94D))
        )
        Spacer(Modifier.width(9.dp))
        BasicText(
            "Demo engine — not a real TeamSpeak connection",
            style = TextStyle(color = Color(0xFFFFD98A), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f)
        )
        BasicText(
            "SIMULATED",
            style = TextStyle(color = Color(0xFFFFC94D), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        )
    }
}
