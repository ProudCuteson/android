package top.role.android.feature.main.navigation

import android.widget.Toast

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

import top.role.android.app.navigation.DocDetailRoute
import top.role.android.app.navigation.EventDetailRoute
import top.role.android.app.navigation.MembershipRoute
import top.role.android.app.navigation.PdfReaderRoute
import top.role.android.app.navigation.SpaceDetailRoute

import top.role.android.feature.event.components.EventMediaGallery
import top.role.android.app.navigation.MarketOrderDetailRoute
import top.role.android.feature.event.detail.EventDetailScreen
import top.role.android.feature.event.detail.EventDetailViewModel
import top.role.android.feature.event.detail.EventDetailViewModelFactory

fun NavGraphBuilder.eventNavGraph(
    navController: NavHostController,
    dependencies: MainNavigationDependencies,
    onLogin: () -> Unit,
) {

    // Event Detail

    composable(
        route = EventDetailRoute.route,

        arguments = listOf(
            navArgument(EventDetailRoute.publishIdArg) {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->

        val publishId = backStackEntry.arguments
            ?.getString(EventDetailRoute.publishIdArg)
            ?: return@composable

        val context = LocalContext.current

        val factory = remember(
            publishId,
            dependencies.eventDetailRepository,
            dependencies.assetRepository,
        ) {
            EventDetailViewModelFactory(
                publishId = publishId,
                repository = dependencies.eventDetailRepository,
                assetRepository = dependencies.assetRepository,
            )
        }

        val eventViewModel: EventDetailViewModel =
            viewModel(
                key = "event-detail:$publishId",
                factory = factory,
            )

        // Event Detail State

        val state by eventViewModel
            .uiState
            .collectAsStateWithLifecycle()

        // Registration State

        val registrationState by eventViewModel
            .registrationState
            .collectAsStateWithLifecycle()

        LaunchedEffect(registrationState.paymentOrderId) {
            val orderId = registrationState.paymentOrderId
                ?: return@LaunchedEffect

            eventViewModel.consumePaymentOrder()

            if (
                navController.currentBackStackEntry ==
                backStackEntry
            ) {
                navController.navigate(
                    MarketOrderDetailRoute.create(
                        orderId = orderId,
                    )
                )
            }
        }

        // PDF State

        val pdfState by eventViewModel
            .pdfState
            .collectAsStateWithLifecycle()

        // PDF Error Feedback

        LaunchedEffect(pdfState.errorMessage) {

            val message = pdfState.errorMessage

            if (message != null) {

                if (
                    navController.currentBackStackEntry ==
                    backStackEntry
                ) {
                    Toast.makeText(
                        context,
                        message,
                        Toast.LENGTH_SHORT,
                    ).show()
                }

                eventViewModel.clearPdfError()
            }
        }

        // Event Detail Screen

        EventDetailScreen(
            state = state,

            registrationState = registrationState,

            onRetry = eventViewModel::retry,

            onLogin = onLogin,

            // Registration

            onRetryRegistration =
                eventViewModel::retryRegistration,

            onSubmitRegistration =
                eventViewModel::submitRegistration,

            onCancelRegistration =
                eventViewModel::cancelRegistration,

            onClearRegistrationMessage =
                eventViewModel::clearRegistrationMessage,

            onOpenRegistrationOrder =
                eventViewModel::openRegistrationOrder,

            // Space

            onSpaceClick = { spaceId ->

                navController.navigate(
                    SpaceDetailRoute.create(
                        type = "space",
                        id = spaceId,
                    )
                )
            },

            // Membership

            onMembershipClick = { spaceId ->

                navController.navigate(
                    MembershipRoute.create(
                        spaceId = spaceId,
                    )
                )
            },


            // Reference

            onReferenceClick = { reference ->

                when (reference.targetType) {

                    "doc" -> {

                        navController.navigate(
                            DocDetailRoute.create(
                                docId = reference.targetId,
                            )
                        )
                    }

                    "fileAsset" -> {

                        val title = reference.label
                            ?.takeIf { it.isNotBlank() }
                            ?: "PDF 文件"

                        eventViewModel.openPdf(
                            assetId = reference.targetId,

                            onSuccess = { delivery ->

                                if (
                                    navController.currentBackStackEntry ==
                                    backStackEntry
                                ) {
                                    navController.navigate(
                                        PdfReaderRoute.create(
                                            title = title,
                                            url = delivery.url,
                                            assetId = delivery.assetId,
                                        )
                                    )
                                }
                            },
                        )
                    }
                }
            },

            // Media

            mediaContent = { images ->

                EventMediaGallery(
                    images = images,
                    imageRepository = dependencies.imageRepository,
                )
            },
        )
    }
}