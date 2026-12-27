package top.role.android.feature.main.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import top.role.android.core.auth.AuthState
import top.role.android.app.navigation.SurveyDetailRoute
import top.role.android.app.navigation.SurveyListRoute
import top.role.android.core.model.survey.MobileSurveyListMode
import top.role.android.feature.survey.SurveyListScreen
import top.role.android.feature.survey.SurveyListViewModel
import top.role.android.feature.survey.SurveyListViewModelFactory
import top.role.android.feature.survey.detail.SurveyDetailScreen
import top.role.android.feature.survey.detail.SurveyDetailViewModel
import top.role.android.feature.survey.detail.SurveyDetailViewModelFactory

fun NavGraphBuilder.surveyNavGraph(
    navController: NavHostController,
    dependencies: MainNavigationDependencies,
    onLogin: () -> Unit,
    onRetryAuth: () -> Unit,
    onReSignIn: () -> Unit,
) {
    /*
     * ================================================================
     * Survey List
     * ================================================================
     */
    composable(
        route = SurveyListRoute.route,
        arguments = listOf(
            navArgument(SurveyListRoute.modeArg) {
                type = NavType.StringType
            }
        ),
    ) { backStackEntry ->

        val mode = MobileSurveyListMode.fromValue(
            backStackEntry.arguments?.getString(
                SurveyListRoute.modeArg
            )
        )

        val factory = remember(
            mode,
            dependencies.surveyListRepository,
        ) {
            SurveyListViewModelFactory(
                mode = mode,
                repository = dependencies.surveyListRepository,
            )
        }

        val viewModel: SurveyListViewModel = viewModel(
            key = "survey-list:${mode.value}",
            factory = factory,
        )

        LaunchedEffect(
            dependencies.authState,
            dependencies.remoteOnline,
        ) {
            if (
                dependencies.authState is AuthState.SignedIn &&
                dependencies.remoteOnline
            ) {
                viewModel.start()
            } else {
                viewModel.stop()
            }
        }

        SurveyListScreen(
            viewModel = viewModel,
            authState = dependencies.authState,
            onLogin = onLogin,
            onRetryAuth = onRetryAuth,
            onReSignIn = onReSignIn,

            onModeChange = { targetMode ->
                if (targetMode != mode) {
                    navController.navigate(
                        SurveyListRoute.create(
                            mode = targetMode,
                        )
                    ) {
                        popUpTo(SurveyListRoute.route) {
                            inclusive = true
                        }
                    }
                }
            },

            onSurveyClick = { surveyId ->
                navController.navigate(
                    SurveyDetailRoute.create(
                        surveyId = surveyId,
                    )
                )
            },

            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
        )
    }

    /*
     * ================================================================
     * Survey Detail
     * ================================================================
     */
    composable(
        route = SurveyDetailRoute.route,
        arguments = listOf(
            navArgument(SurveyDetailRoute.surveyIdArg) {
                type = NavType.StringType
            }
        ),
    ) { backStackEntry ->

        val surveyId = backStackEntry.arguments
            ?.getString(SurveyDetailRoute.surveyIdArg)
            ?: return@composable

        val factory = remember(
            surveyId,
            dependencies.surveyDetailRepository,
        ) {
            SurveyDetailViewModelFactory(
                surveyId = surveyId,
                repository = dependencies.surveyDetailRepository,
            )
        }

        val viewModel: SurveyDetailViewModel = viewModel(
            key = "survey-detail:$surveyId",
            factory = factory,
        )

        LaunchedEffect(
            dependencies.authState,
            dependencies.remoteOnline,
        ) {
            if (
                dependencies.authState is AuthState.SignedIn &&
                dependencies.remoteOnline
            ) {
                viewModel.start()
            } else {
                viewModel.stop()
            }
        }

        SurveyDetailScreen(
            viewModel = viewModel,
            authState = dependencies.authState,
            onLogin = onLogin,
            onRetryAuth = onRetryAuth,
            onReSignIn = onReSignIn,
            onAnswerChange = viewModel::updateAnswer,
            onPrevious = viewModel::previousGroup,
            onNext = viewModel::nextGroup,
            onSubmit = viewModel::submit,
            onRetry = viewModel::retry,
        )
    }
}