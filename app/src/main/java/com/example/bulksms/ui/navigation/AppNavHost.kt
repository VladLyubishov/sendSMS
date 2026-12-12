package com.example.bulksms.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.bulksms.AppContainer
import com.example.bulksms.ui.components.RequestInitialPermissions
import com.example.bulksms.ui.screens.ContactsPickerScreen
import com.example.bulksms.ui.screens.GroupDetailScreen
import com.example.bulksms.ui.screens.GroupsScreen
import com.example.bulksms.ui.screens.HistoryScreen
import com.example.bulksms.ui.screens.SendScreen
import com.example.bulksms.ui.screens.SettingsScreen
import com.example.bulksms.ui.screens.TemplatesScreen

private const val SEND_ROUTE = "send?groupId={groupId}"
private const val SEND_START_ROUTE = "send?groupId=-1"
private const val GROUPS_ROUTE = "groups"
private const val GROUP_DETAIL_ROUTE = "groups/{groupId}"
private const val CONTACTS_ROUTE = "groups/{groupId}/contacts"
private const val TEMPLATES_ROUTE = "templates"
private const val HISTORY_ROUTE = "history"
private const val SETTINGS_ROUTE = "settings"

private data class TopLevelDestination(
    val route: String,
    val navigateRoute: String,
    val label: String,
    val icon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(SEND_ROUTE, SEND_START_ROUTE, "Отправить", Icons.AutoMirrored.Filled.Send),
    TopLevelDestination(GROUPS_ROUTE, GROUPS_ROUTE, "Группы", Icons.Default.Person),
    TopLevelDestination(TEMPLATES_ROUTE, TEMPLATES_ROUTE, "Шаблоны", Icons.Default.Email),
    TopLevelDestination(HISTORY_ROUTE, HISTORY_ROUTE, "История", Icons.Default.DateRange),
    TopLevelDestination(SETTINGS_ROUTE, SETTINGS_ROUTE, "Настройки", Icons.Default.Settings)
)

@Composable
fun AppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val destinations = remember { topLevelDestinations }
    val showBottomBar = destinations.any { it.route == currentRoute }

    RequestInitialPermissions()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                if (currentRoute == destination.route) return@NavigationBarItem
                                navController.navigate(destination.navigateRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = SEND_START_ROUTE,
            modifier = Modifier.padding(padding)
        ) {
            composable(
                route = SEND_ROUTE,
                arguments = listOf(
                    navArgument("groupId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                SendScreen()
            }

            composable(GROUPS_ROUTE) {
                GroupsScreen(
                    onOpenGroup = { groupId ->
                        navController.navigate("groups/$groupId")
                    }
                )
            }

            composable(
                route = GROUP_DETAIL_ROUTE,
                arguments = listOf(navArgument("groupId") { type = NavType.LongType })
            ) {
                GroupDetailScreen(
                    onBack = { navController.popBackStack() },
                    onAddContacts = { groupId ->
                        navController.navigate("groups/$groupId/contacts")
                    },
                    onSendToGroup = { groupId ->
                        navController.navigate("send?groupId=$groupId")
                    }
                )
            }

            composable(
                route = CONTACTS_ROUTE,
                arguments = listOf(navArgument("groupId") { type = NavType.LongType })
            ) {
                ContactsPickerScreen(onBack = { navController.popBackStack() })
            }

            composable(TEMPLATES_ROUTE) {
                TemplatesScreen()
            }

            composable(HISTORY_ROUTE) {
                HistoryScreen()
            }

            composable(SETTINGS_ROUTE) {
                SettingsScreen()
            }
        }
    }
}
