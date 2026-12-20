package com.patchgraph

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.patchgraph.ui.home.HomeScreen
import com.patchgraph.ui.lookup.LookupScreen
import com.patchgraph.ui.onboard.OnboardScreen
import com.patchgraph.ui.theme.PatchGraphTheme
import com.patchgraph.ui.workspace.WorkspaceScreen

object PatchGraphRoutes {
    const val HOME = "home"
    const val ONBOARD = "onboard"
    const val WORKSPACE_PATTERN = "workspace/{panelId}?targetPortId={targetPortId}"
    const val LOOKUP_PATTERN = "lookup/{panelId}/{portId}"

    fun workspace(panelId: String): String = "workspace/${Uri.encode(panelId)}"
    fun locate(panelId: String, portId: String): String =
        "${workspace(panelId)}?targetPortId=${Uri.encode(portId)}"

    fun lookup(panelId: String, portId: String): String =
        "lookup/${Uri.encode(panelId)}/${Uri.encode(portId)}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PatchGraphApplication).container
        setContent {
            PatchGraphTheme {
                PatchGraphNavHost(container = container)
            }
        }
    }
}

@Composable
private fun PatchGraphNavHost(container: AppContainer) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = PatchGraphRoutes.HOME
    ) {
        composable(PatchGraphRoutes.HOME) {
            HomeScreen(
                container = container,
                onNavigateToOnboard = {
                    navController.navigate(PatchGraphRoutes.ONBOARD)
                },
                onNavigateToWorkspace = { panelId ->
                    navController.navigate(PatchGraphRoutes.workspace(panelId))
                },
                onNavigateToLookup = { panelId, portId ->
                    navController.navigate(PatchGraphRoutes.lookup(panelId, portId))
                },
                onLocatePort = { panelId, portId ->
                    navController.navigate(PatchGraphRoutes.locate(panelId, portId))
                }
            )
        }

        composable(PatchGraphRoutes.ONBOARD) {
            OnboardScreen(
                container = container,
                onBack = { navController.popBackStack() },
                onPanelCreated = { panelId ->
                    navController.navigate(PatchGraphRoutes.workspace(panelId)) {
                        popUpTo(PatchGraphRoutes.HOME)
                    }
                }
            )
        }

        composable(
            route = PatchGraphRoutes.WORKSPACE_PATTERN,
            arguments = listOf(
                navArgument("panelId") { type = NavType.StringType },
                navArgument("targetPortId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val panelId = backStackEntry.arguments?.getString("panelId").orEmpty()
            WorkspaceScreen(
                container = container,
                panelId = panelId,
                targetPortId = backStackEntry.arguments?.getString("targetPortId"),
                onBack = { navController.popBackStack() },
                onPortClick = { pId, portId ->
                    navController.navigate(PatchGraphRoutes.lookup(pId, portId))
                }
            )
        }

        composable(
            route = PatchGraphRoutes.LOOKUP_PATTERN,
            arguments = listOf(
                navArgument("panelId") { type = NavType.StringType },
                navArgument("portId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val panelId = backStackEntry.arguments?.getString("panelId").orEmpty()
            val portId = backStackEntry.arguments?.getString("portId").orEmpty()
            LookupScreen(
                container = container,
                panelId = panelId,
                portId = portId,
                onBack = { navController.popBackStack() },
                onLocate = { navController.navigate(PatchGraphRoutes.locate(panelId, portId)) }
            )
        }
    }
}
