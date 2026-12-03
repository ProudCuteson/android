
package top.role.android.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.feature.reading.interaction.ContentInteractionBar
import top.role.android.feature.reading.interaction.ContentInteractionUiState

import top.role.android.feature.reading.report.ContentReportUiState
import top.role.android.feature.reading.report.ContentReportSheet
import top.role.android.feature.reading.report.MobileReportReason

import top.role.android.feature.reading.block.ContentBlockUiState
import top.role.android.feature.reading.block.BlockUserDialog

import top.role.android.feature.reading.reward.ContentRewardUiState
import top.role.android.feature.reading.reward.ContentRewardSection

import top.role.android.feature.reading.comment.ContentCommentUiState
import top.role.android.feature.reading.comment.ContentCommentItem
import top.role.android.feature.reading.comment.ContentCommentSection

@Composable
fun ContentEngagementSection(

    // MARK: - States

    interactionState: ContentInteractionUiState,
    reportState: ContentReportUiState,
    blockState: ContentBlockUiState,
    rewardState: ContentRewardUiState,
    commentState: ContentCommentUiState,

    // MARK: - Permissions

    canReport: Boolean,
    canBlockUser: Boolean,
    canComment: Boolean,
    showComments: Boolean,

    // MARK: - Interaction

    onLike: () -> Unit,
    onRate: (Double) -> Unit,

    // MARK: - Report

    onReport: (
        MobileReportReason,
        String?,
    ) -> Unit,

    onReportDismiss: () -> Unit,

    // MARK: - Block

    onBlock: () -> Unit,
    onBlockDismiss: () -> Unit,
    onBlocked: () -> Unit,

    // MARK: - Reward

    onSelectPreset: (String) -> Unit,
    onConfirmReward: () -> Unit,
    onClearRewardResult: () -> Unit,
    onPurchaseCredits: (() -> Unit)? = null,

    // MARK: - Comment

    onCommentInputChange: (String) -> Unit,
    onSubmitComment: () -> Unit,
    onReply: (ContentCommentItem) -> Unit,
    onCancelReply: () -> Unit,
    onCommentLike: (ContentCommentItem) -> Unit,
    onDeleteComment: (ContentCommentItem) -> Unit,
    onClearCommentError: () -> Unit,

    ) {

    var showReportSheet by remember {
        mutableStateOf(false)
    }

    var showBlockDialog by remember {
        mutableStateOf(false)
    }

    // MARK: - Report Success

    LaunchedEffect(reportState.isSubmitted) {
        if (reportState.isSubmitted) {
            showReportSheet = false
            onReportDismiss()
        }
    }

    // MARK: - Block Success

    LaunchedEffect(blockState.isBlocked) {
        if (blockState.isBlocked) {
            showBlockDialog = false
            onBlocked()
        }
    }

    // MARK: - Engagement Content

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {

        // MARK: - First Row: Interaction

        ContentInteractionBar(
            state = interactionState,
            canReport = canReport,
            canBlockUser = canBlockUser,
            onLike = onLike,
            onRate = onRate,
            onReport = {
                showReportSheet = true
            },
            onBlock = {
                showBlockDialog = true
            },
        )

        // MARK: - Second Row: Reward

        ContentRewardSection(
            state = rewardState,
            onSelectPreset = onSelectPreset,
            onConfirmReward = onConfirmReward,
            onClearResult = onClearRewardResult,
            onPurchaseCredits = onPurchaseCredits,
        )

        // MARK: - Third Row: Comment

        if (canComment || showComments) {

            ContentCommentSection(
                state = commentState,
                commentCount = interactionState.state?.summary?.commentCount,
                canComment = canComment,
                showComments = showComments,
                onInputChange = onCommentInputChange,
                onSubmit = onSubmitComment,
                onReply = onReply,
                onCancelReply = onCancelReply,
                onLike = onCommentLike,
                onDelete = onDeleteComment,
                onClearError = onClearCommentError,
            )
        }

    }

    // MARK: - Report Sheet

    if (showReportSheet) {

        ContentReportSheet(
            submitting = reportState.isSubmitting,
            errorMessage = reportState.errorMessage,
            onSubmit = { reason, description ->
                onReport(reason, description)
            },
            onDismiss = {
                showReportSheet = false
                onReportDismiss()
            },
        )
    }

    // MARK: - Block Dialog

    if (showBlockDialog) {

        BlockUserDialog(
            isBlocking = blockState.isBlocking,
            errorMessage = blockState.errorMessage,
            onConfirm = onBlock,
            onDismiss = {
                showBlockDialog = false
                onBlockDismiss()
            },
        )
    }
}