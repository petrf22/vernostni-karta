package io.github.petrf22.vernostnikarta.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.petrf22.vernostnikarta.share.PendingShareOwner
import io.github.petrf22.vernostnikarta.share.ShareCodec
import io.github.petrf22.vernostnikarta.ui.detail.DetailScreen
import io.github.petrf22.vernostnikarta.ui.edit.EditScreen
import io.github.petrf22.vernostnikarta.ui.list.CardListScreen
import io.github.petrf22.vernostnikarta.ui.scan.ScanScreen
import io.github.petrf22.vernostnikarta.ui.settings.SettingsScreen
import io.github.petrf22.vernostnikarta.ui.share.ReceiveScreen
import io.github.petrf22.vernostnikarta.ui.share.ShareScreen

object Routes {
    const val LIST = "list"
    const val SCAN = "scan"
    const val SETTINGS = "settings"
    const val DETAIL = "detail/{id}"
    const val EDIT = "edit/{id}?code={code}&format={format}"
    const val SHARE = "share/{ids}"
    const val RECEIVE = "receive?code={code}&file={file}"

    fun detail(id: Long) = "detail/$id"
    fun edit(id: Long, code: String = "", format: String = "") =
        "edit/$id?code=${Uri.encode(code)}&format=${Uri.encode(format)}"
    fun share(ids: Collection<Long>) = "share/${ids.joinToString(",")}"

    fun receiveCode(code: String) = "receive?code=${Uri.encode(code)}"

    /** @param id of a file in AppContainer.pendingShares */
    fun receiveFile(id: String) = "receive?file=${Uri.encode(id)}"
}

/**
 * @param requestedRoute a route to jump to: a received file, or ADB in debug builds (see MainActivity)
 */
@Composable
fun AppNavigation(requestedRoute: String? = null, onRouteConsumed: () -> Unit = {}) {
    val navController = rememberNavController()

    LaunchedEffect(requestedRoute) {
        if (requestedRoute != null) {
            runCatching { navController.navigate(requestedRoute) { launchSingleTop = true } }
            onRouteConsumed()
        }
    }

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            CardListScreen(
                onAdd = { navController.navigate(Routes.SCAN) },
                onOpen = { navController.navigate(Routes.detail(it)) },
                onShare = { navController.navigate(Routes.share(it)) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SCAN) {
            ScanScreen(
                onBack = { navController.popBackStack() },
                onResult = { code, format ->
                    val route = if (ShareCodec.isShareCode(code, format)) {
                        Routes.receiveCode(code)
                    } else {
                        Routes.edit(0, code, format)
                    }
                    navController.navigate(route) {
                        popUpTo(Routes.SCAN) { inclusive = true }
                    }
                },
                onManual = {
                    navController.navigate(Routes.edit(0)) {
                        popUpTo(Routes.SCAN) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(
                navArgument("id") { type = NavType.LongType },
                navArgument("code") { type = NavType.StringType; defaultValue = "" },
                navArgument("format") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val args = entry.arguments
            EditScreen(
                cardId = args?.getLong("id") ?: 0L,
                initialCode = args?.getString("code").orEmpty(),
                initialFormat = args?.getString("format").orEmpty(),
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            DetailScreen(
                cardId = id,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.edit(id)) },
                onShare = { navController.navigate(Routes.share(listOf(id))) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onReceive = { navController.navigate(Routes.receiveFile(it)) },
            )
        }
        composable(
            route = Routes.SHARE,
            arguments = listOf(navArgument("ids") { type = NavType.StringType }),
        ) { entry ->
            ShareScreen(
                cardIds = entry.arguments?.getString("ids").orEmpty().split(',').mapNotNull { it.toLongOrNull() }.toSet(),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.RECEIVE,
            arguments = listOf(
                navArgument("code") { type = NavType.StringType; defaultValue = "" },
                navArgument("file") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val fileId = entry.arguments?.getString("file").orEmpty()
            val shares = appContainer().pendingShares
            LaunchedEffect(fileId) { ViewModelProvider(entry)[PendingShareOwner::class.java].own(shares, fileId) }
            ReceiveScreen(
                code = entry.arguments?.getString("code").orEmpty(),
                fileId = fileId,
                onBack = { navController.popBackStack() },
                onAdded = { navController.popBackStack(Routes.LIST, inclusive = false) },
            )
        }
    }
}
