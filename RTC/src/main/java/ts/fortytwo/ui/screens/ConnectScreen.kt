package ts.fortytwo.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ts.fortytwo.ui.SimulatedEngineBanner

@Composable
fun ConnectScreen(onConnect: (String, Int, String, String) -> Unit) {
    val host = remember { mutableStateOf("demo.example.com") }
    val port = remember { mutableStateOf("9987") }
    val nick = remember { mutableStateOf("User") }
    val password = remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp)) {
        SimulatedEngineBanner()
        BasicTextField(value = host.value, onValueChange = { host.value = it }, modifier = Modifier.padding(4.dp))
        BasicTextField(value = port.value, onValueChange = { port.value = it }, modifier = Modifier.padding(4.dp))
        BasicTextField(value = nick.value, onValueChange = { nick.value = it }, modifier = Modifier.padding(4.dp))
        BasicTextField(value = password.value, onValueChange = { password.value = it }, modifier = Modifier.padding(4.dp))
    }
}