package ts.fortytwo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import ts.fortytwo.engine.model.ConnectParams
import ts.fortytwo.ui.screens.ChatScreen
import ts.fortytwo.ui.screens.ConnectScreen
import ts.fortytwo.ui.screens.FavoritesScreen
import ts.fortytwo.ui.screens.IdentitiesScreen
import ts.fortytwo.ui.screens.ServerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppNav() }
    }
}

@Composable
private fun AppNav() {
    val nav = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val container = (context.applicationContext as App).container
    val scope = rememberCoroutineScope()
    val favorites by container.favoritesRepository.observeAll().collectAsState(initial = emptyList())
    val identities by container.identitiesRepository.observeAll().collectAsState(initial = emptyList())
    val serverState by container.engine.state.collectAsState(initial = ts.fortytwo.engine.ServerState())

    NavHost(navController = nav, startDestination = "connect") {
        composable("connect") {
            ConnectScreen(onConnect = { host, port, nick, password ->
                scope.launch {
                    container.engine.connect(ConnectParams(host, port, nick, password))
                    nav.navigate("server")
                }
            })
        }
        composable("favorites") {
            FavoritesScreen(items = favorites.map { "${it.name} ${it.host}:${it.port}" })
        }
        composable("identities") {
            IdentitiesScreen(items = identities.map { it.name })
        }
        composable("server") {
            ServerScreen(
                channels = serverState.channels.map { it.name },
                members = serverState.members.map { it.nickname }
            )
        }
        composable("chat") {
            ChatScreen(messages = emptyList())
        }
    }
}