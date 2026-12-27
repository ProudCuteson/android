package top.role.android.feature.main.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import top.role.android.core.auth.AuthState
import top.role.android.app.navigation.BountyDetailRoute
import top.role.android.app.navigation.BountyListRoute
import top.role.android.core.model.bounty.MobileBountyListMode
import top.role.android.feature.bounty.BountyListScreen
import top.role.android.feature.bounty.BountyListViewModel
import top.role.android.feature.bounty.BountyListViewModelFactory
import top.role.android.feature.bounty.detail.BountyDetailScreen
import top.role.android.feature.bounty.detail.BountyDetailViewModel
import top.role.android.feature.bounty.detail.BountyDetailViewModelFactory

fun NavGraphBuilder.bountyNavGraph(
    navController: NavHostController,
    dependencies: MainNavigationDependencies,
    onLogin: () -> Unit,
    onRetryAuth: () -> Unit,
    onReSignIn: () -> Unit,
) {
    /*
     * ================================================================
     * Bounty List
     * ================================================================
     */
    composable(
        route = BountyListRoute.route,
        arguments = listOf(
            navArgument(BountyListRoute.modeArg) {
                type = NavType.StringType
            }
        ),
    ) { backStackEntry ->

        val mode = MobileBountyListMode.fromValue(
            backStackEntry.arguments?.getString(
                BountyListRoute.modeArg
            )
        )

        val factory = remember(
            mode,
            dependencies.bountyListRepository,
        ) {
            BountyListViewModelFactory(
                mode = mode,
                repository = dependencies.bountyListRepository,
            )
        }

        val bountyViewModel: BountyListViewModel = viewModel(
            key = "bounty-list:${mode.value}",
            factory = factory,
        )

        LaunchedEffect(
            bountyViewModel,
            dependencies.authState,
            dependencies.remoteOnline,
        ) {
            if (
                dependencies.authState is AuthState.SignedIn &&
                dependencies.remoteOnline
            ) {
                bountyViewModel.start()
            } else {
                bountyViewModel.stop()
            }
        }

        BountyListScreen(
            viewModel = bountyViewModel,
            authState = dependencies.authState,
            onLogin = onLogin,
            onRetryAuth = onRetryAuth,
            onReSignIn = onReSignIn,
            onModeChange = { targetMode ->
                if (targetMode != mode) {
                    navController.navigate(
                        BountyListRoute.create(
                            mode = targetMode
                        )
                    )
                }
            },
            onBountyClick = { bountyId ->
                navController.navigate(
                    BountyDetailRoute.create(
                        bountyId = bountyId
                    )
                )
            },
            onLoadMore = bountyViewModel::loadMore,
            onRetry = bountyViewModel::retry,
        )
    }

    /*
     * ================================================================
     * Bounty Detail
     * ================================================================
     */
    composable(
        route = BountyDetailRoute.route,
        arguments = listOf(
            navArgument(BountyDetailRoute.bountyIdArg) {
                type = NavType.StringType
            }
        ),
    ) { backStackEntry ->

        val bountyId = backStackEntry.arguments
            ?.getString(BountyDetailRoute.bountyIdArg)
            ?: return@composable

        val factory = remember(
            bountyId,
            dependencies.bountyDetailRepository,
        ) {
            BountyDetailViewModelFactory(
                bountyId = bountyId,
                repository = dependencies.bountyDetailRepository,
            )
        }

        val bountyViewModel: BountyDetailViewModel = viewModel(
            key = "bounty-detail:$bountyId",
            factory = factory,
        )

        LaunchedEffect(
            bountyViewModel,
            dependencies.authState,
            dependencies.remoteOnline,
        ) {
            if (
                dependencies.authState is AuthState.SignedIn &&
                dependencies.remoteOnline
            ) {
                bountyViewModel.start()
            } else {
                bountyViewModel.stop()
            }
        }

        val uriHandler = LocalUriHandler.current

        BountyDetailScreen(
            viewModel = bountyViewModel,
            authState = dependencies.authState,
            onLogin = onLogin,
            onRetryAuth = onRetryAuth,
            onReSignIn = onReSignIn,
            onRetry = bountyViewModel::retry,
            onTake = bountyViewModel::take,
            onOpenWeb = {
                uriHandler.openUri(
                    "https://role.top/dashboard/bounty/$bountyId/submissions"
                )
            },
        )
    }
}