package com.taher.wallpaper.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val s by vm.settings.collectAsState()
            TaherTheme(dark = s.darkTheme) { AppRoot(vm) }
        }
    }
}

object Route {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val COLLECTIONS = "collections"
    const val SETTINGS = "settings"
    const val PREVIEW = "preview/{id}"
    fun preview(id: Long) = "preview/$id"
}

@Composable
private fun AppRoot(vm: MainViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.events.collect { snack.showSnackbar(it) } }

    val tabs = listOf(
        Triple(Route.HOME, "Home", Icons.Filled.Home),
        Triple(Route.LIBRARY, "My Wallpapers", Icons.Filled.Wallpaper),
        Triple(Route.COLLECTIONS, "Collections", Icons.Filled.Collections),
        Triple(Route.SETTINGS, "Settings", Icons.Filled.Settings)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (tabs.any { it.first == current }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                    tabs.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = current == route,
                            onClick = {
                                nav.navigate(route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(
            navController = nav,
            startDestination = Route.HOME,
            modifier = Modifier.padding(pad).statusBarsPadding()
        ) {
            composable(Route.HOME) {
                HomeScreen(vm, onOpen = { nav.navigate(Route.preview(it)) })
            }
            composable(Route.LIBRARY) {
                LibraryScreen(vm, onOpen = { nav.navigate(Route.preview(it)) })
            }
            composable(Route.COLLECTIONS) { CollectionsScreen(vm) }
            composable(Route.SETTINGS) { SettingsScreen(vm) }
            composable(
                Route.PREVIEW,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { back ->
                PreviewScreen(
                    vm,
                    id = back.arguments!!.getLong("id"),
                    onBack = { nav.popBackStack() }
                )
            }
        }
    }
}
