package top.role.android.feature.main.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

import top.role.android.app.navigation.DocDetailRoute
import top.role.android.app.navigation.EntityDetailRoute
import top.role.android.core.preferences.DocReadingPreset
import top.role.android.core.auth.AuthState
import top.role.android.app.navigation.CreditsRoute

import top.role.android.feature.reading.DocDetailScreen
import top.role.android.feature.reading.DocDetailViewModel
import top.role.android.feature.reading.DocDetailViewModelFactory
import top.role.android.feature.reading.ContentEngagementSection

import top.role.android.feature.reading.interaction.ContentInteractionTarget
import top.role.android.feature.reading.interaction.ContentInteractionTargetType
import top.role.android.feature.reading.interaction.ContentInteractionViewModel
import top.role.android.feature.reading.interaction.ContentInteractionViewModelFactory

import top.role.android.feature.reading.report.ContentReportViewModel
import top.role.android.feature.reading.report.ContentReportViewModelFactory

import top.role.android.feature.reading.block.ContentBlockViewModel
import top.role.android.feature.reading.block.ContentBlockViewModelFactory

import top.role.android.feature.reading.reward.ContentRewardViewModel
import top.role.android.feature.reading.reward.ContentRewardViewModelFactory

import top.role.android.feature.reading.comment.ContentCommentViewModel
import top.role.android.feature.reading.comment.ContentCommentViewModelFactory

fun NavGraphBuilder.docDetailNavGraph(
    navController: NavHostController,
    dependencies: MainNavigationDependencies,
    docReadingPreset: DocReadingPreset,
) {

    composable(
        route = DocDetailRoute.route,
        arguments = listOf(
            navArgument(DocDetailRoute.docIdArg) {
                type = NavType.StringType
            },
            navArgument(DocDetailRoute.topicIdArg) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { backStackEntry ->

        // MARK: - Route Arguments

        val docId = backStackEntry.arguments
            ?.getString(DocDetailRoute.docIdArg)
            .orEmpty()

        val topicId = backStackEntry.arguments
            ?.getString(DocDetailRoute.topicIdArg)

        // MARK: - Document

        val docViewModel: DocDetailViewModel = viewModel(
            key = "doc:$docId:${topicId.orEmpty()}",
            factory = DocDetailViewModelFactory(
                docId = docId,
                topicId = topicId,
                repository = dependencies.docDetailRepository,
            ),
        )

        val docDetailState by
        docViewModel.uiState.collectAsStateWithLifecycle()

        val detail = docDetailState.detail

        // MARK: - Report

        val reportViewModel: ContentReportViewModel = viewModel(
            key = "doc-report:$docId",
            factory = ContentReportViewModelFactory(
                docId = docId,
                repository = dependencies.contentEngagement.reportRepository,
            ),
        )

        val reportState by
        reportViewModel.uiState.collectAsStateWithLifecycle()

        // MARK: - Document Screen

        if (detail == null) {

            DocDetailScreen(
                state = docDetailState,
                docReadingPreset = docReadingPreset,
                onSpaceClick = {
                    docDetailState.detail?.space?.let { space ->
                        navController.navigate(
                            EntityDetailRoute.create(
                                type = "space",
                                id = space.id,
                            ),
                        )
                    }
                },
            )

        } else {

            // MARK: - Target

            val target = ContentInteractionTarget(
                targetType = ContentInteractionTargetType.doc,
                targetId = docId,
                spaceId = detail.space?.id,
                topicId = topicId,
            )

            // MARK: - Interaction

            val interactionViewModel: ContentInteractionViewModel =
                viewModel(
                    key = "doc-interaction:$docId:${topicId.orEmpty()}",
                    factory = ContentInteractionViewModelFactory(
                        target = target,
                        repository = dependencies.contentEngagement.interactionRepository,
                    ),
                )

            val interactionState by
            interactionViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(interactionState) {
                val context = interactionState.state?.context

                println(
                    "DOC_INTERACTION: " +
                            "loading=${interactionState.isLoading}, " +
                            "error=${interactionState.errorMessage}, " +
                            "state=${interactionState.state != null}, " +
                            "likesEnabled=${context?.interaction?.likesEnabled}, " +
                            "showLikes=${context?.interaction?.showLikes}, " +
                            "canLike=${interactionState.state?.capabilities?.canLike}"
                )
            }

            // MARK: - Block

            val blockViewModel: ContentBlockViewModel = viewModel(
                key = "doc-block:${detail.userId}",
                factory = ContentBlockViewModelFactory(
                    userId = detail.userId,
                    sourceType = "doc",
                    sourceId = docId,
                    repository = dependencies.contentEngagement.blockRepository,
                ),
            )

            val blockState by
            blockViewModel.uiState.collectAsStateWithLifecycle()

            // MARK: - Reward

            val rewardViewModel: ContentRewardViewModel = viewModel(
                key = "doc-reward:$docId:${topicId.orEmpty()}",
                factory = ContentRewardViewModelFactory(
                    target = target,
                    repository = dependencies.contentEngagement.rewardRepository,
                ),
            )

            val rewardState by
            rewardViewModel.uiState.collectAsStateWithLifecycle()

            // Publish ID comes from Interaction State.

            val publishId =
                interactionState.state?.context?.publishId

            LaunchedEffect(publishId) {
                if (!publishId.isNullOrBlank()) {
                    rewardViewModel.observePanel(publishId)
                } else {
                    rewardViewModel.clearPanel()
                }
            }

            // MARK: - Comment

            val commentViewModel: ContentCommentViewModel = viewModel(
                key = "doc-comment:$docId:${topicId.orEmpty()}",
                factory = ContentCommentViewModelFactory(
                    target = target,
                    repository = dependencies.contentEngagement.commentRepository,
                ),
            )

            val commentState by
            commentViewModel.uiState.collectAsStateWithLifecycle()

            // MARK: - Permissions

            // 当前已认证的远端用户身份。
            // 不使用 SessionStorage 中的持久化身份。
            val currentUserId =
                (dependencies.authState as? AuthState.SignedIn)
                    ?.userId

            // Report / Block 不依赖 InteractionState。

            val canReport = currentUserId != null

            val canBlockUser = currentUserId != null &&
                currentUserId != detail.userId

            // Interaction Permissions 保持原有逻辑。

            val interactionConfig =
                interactionState.state?.context?.interaction

            val capabilities =
                interactionState.state?.capabilities

            // MARK: - Comment Permissions

            val commentsEnabled =
                interactionConfig?.commentsEnabled == true

            val showComments =
                interactionConfig?.showComments == true

            val canComment =
                commentsEnabled && capabilities?.canComment == true

            // MARK: - Observe Comments

            LaunchedEffect(
                publishId,
                showComments,
            ) {

                commentViewModel.cancel()

                if (
                    !publishId.isNullOrBlank() &&
                    showComments
                ) {

                    commentViewModel.observeComments()
                }
            }

            // MARK: - Reply Permission

            LaunchedEffect(canComment) {

                if (!canComment) {

                    commentViewModel.cancelReply()
                }
            }

            // MARK: - Screen

            DocDetailScreen(
                state = docDetailState,
                docReadingPreset = docReadingPreset,

                onSpaceClick = {
                    docDetailState.detail?.space?.let { space ->
                        navController.navigate(
                            EntityDetailRoute.create(
                                type = "space",
                                id = space.id,
                            ),
                        )
                    }
                },

                engagementContent = {

                    ContentEngagementSection(

                        // MARK: - States

                        interactionState = interactionState,
                        reportState = reportState,
                        blockState = blockState,
                        rewardState = rewardState,
                        commentState = commentState,

                        // MARK: - Permissions

                        canReport = canReport,
                        canBlockUser = canBlockUser,
                        canComment = canComment,
                        showComments = showComments,

                        // MARK: - Interaction

                        onLike = {
                            interactionViewModel.toggleLike()
                        },

                        onRate = { value ->
                            interactionViewModel.setRating(value)
                        },

                        // MARK: - Report

                        onReport = { reason, description ->
                            reportViewModel.submit(
                                reason = reason,
                                description = description,
                            )
                        },

                        onReportDismiss = {
                            reportViewModel.clearError()
                        },

                        // MARK: - Block

                        onBlock = {
                            blockViewModel.blockUser()
                        },

                        onBlockDismiss = {
                            blockViewModel.clearError()
                        },

                        onBlocked = {
                            navController.popBackStack()
                        },

                        // MARK: - Reward

                        onSelectPreset = { presetKey ->
                            rewardViewModel.selectPreset(presetKey)
                        },

                        onConfirmReward = {
                            rewardViewModel.sendReward()
                        },

                        onClearRewardResult = {
                            rewardViewModel.clearActionResult()
                        },

                        onPurchaseCredits = {
                            navController.navigate(CreditsRoute.route)
                        },

                        // MARK: - Comment

                        onCommentInputChange = { text ->
                            commentViewModel.updateInputText(text)
                        },

                        onSubmitComment = {
                            commentViewModel.submitComment()
                        },

                        onReply = { comment ->
                            commentViewModel.replyTo(comment)
                        },

                        onCancelReply = {
                            commentViewModel.cancelReply()
                        },

                        onCommentLike = { comment ->
                            commentViewModel.toggleCommentLike(comment)
                        },

                        onDeleteComment = { comment ->
                            commentViewModel.deleteComment(comment)
                        },

                        onClearCommentError = {
                            commentViewModel.clearError()
                        },
                    )
                },
            )
        }
    }
}
