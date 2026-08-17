package social.frontpage.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SiteStore.init(applicationContext)
        WatchedStore.init(applicationContext)
        ThemeManager.init(applicationContext)
        ChanApi.appPrefs = getSharedPreferences("chan", MODE_PRIVATE)
        enableEdgeToEdge()
        setContent {
            ThemeManager.updateSystemDark(androidx.compose.foundation.isSystemInDarkTheme())
            FrontpageTheme {
                AppRoot()
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("boards", "Boards", Icons.Filled.GridView),
    Tab("watched", "Watched", Icons.Filled.Visibility),
    Tab("settings", "Settings", Icons.Filled.Settings),
)

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    Scaffold(
        containerColor = FP.Bg,
        bottomBar = {
            if (tabs.any { it.route == route }) {
                FloatingNavBar(currentRoute = route) { tab ->
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") { HomeScreen(nav) }
            composable("boards") { BoardsScreen(nav) }
            composable("watched") { WatchedScreen(nav) }
            composable("settings") { SettingsScreen(nav) }
            composable("catalog/{board}") { entry ->
                CatalogScreen(nav, entry.arguments?.getString("board").orEmpty())
            }
            composable("thread/{siteId}/{board}/{no}") { entry ->
                ChanThreadScreen(
                    nav,
                    entry.arguments?.getString("siteId").orEmpty(),
                    entry.arguments?.getString("board").orEmpty(),
                    entry.arguments?.getString("no")?.toLongOrNull() ?: 0L,
                )
            }
            composable("compose/{board}/{resto}") { entry ->
                PostFormScreen(
                    nav,
                    entry.arguments?.getString("board").orEmpty(),
                    entry.arguments?.getString("resto")?.toLongOrNull().takeIf { it != 0L },
                )
            }
        }
    }
}

/** Floating pill nav bar in the bottomBar slot: reserves space, never overlaps. */
@Composable
private fun FloatingNavBar(currentRoute: String?, onSelect: (Tab) -> Unit) {
    val haptics = rememberHaptics()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(FP.Panel)
            .border(0.5.dp, FP.Border, RoundedCornerShape(50))
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptics.tap()
                        onSelect(tab)
                    }
                    .padding(vertical = 6.dp),
            ) {
                Icon(
                    tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) FP.Blue else FP.Meta,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    tab.label,
                    color = if (selected) FP.Blue else FP.Meta,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
