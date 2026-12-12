package ts.fortytwo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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
    NavHost(navController = nav, startDestination = "connect") {
        composable("connect") { ConnectScreen(onConnect = { _, _, _, _ -> }) }
        composable("favorites") { FavoritesScreen(items = emptyList()) }
        composable("identities") { IdentitiesScreen(items = emptyList()) }
        composable("server") { ServerScreen(channels = emptyList(), members = emptyList()) }
        composable("chat") { ChatScreen(messages = emptyList()) }
    }
}