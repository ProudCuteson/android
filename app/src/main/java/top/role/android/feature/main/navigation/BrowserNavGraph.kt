package top.role.android.feature.main.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

import top.role.android.app.navigation.InAppBrowserRoute
import top.role.android.ui.support.SupportConfig
import top.role.android.feature.browse.InAppBrowserScreen

fun NavGraphBuilder.inAppBrowserNavGraph(
    navController: NavHostController,
) {
    composable(
        route = InAppBrowserRoute.route,
        arguments = listOf(
            navArgument("title") {
                type = NavType.StringType
                defaultValue = ""
            },
            navArgument("url") {
                type = NavType.StringType
                defaultValue = ""
            },
        ),
    ) { backStackEntry ->

        val title = backStackEntry.arguments
            ?.getString("title")
            .orEmpty()

        val url = backStackEntry.arguments
            ?.getString("url")
            .orEmpty()

        InAppBrowserScreen(
            title = title,
            url = url,
            interactive = SupportConfig.isSupportUrl(url),
            onBack = {
                navController.popBackStack()
            },
        )
    }
}

// Help & Support

fun NavHostController.openSupport(
    url: String = SupportConfig.URL,
) {
    if (!SupportConfig.isSupportUrl(url)) return

    navigate(
        InAppBrowserRoute.create(
            title = "帮助与客服",
            url = url,
        )
    )
}