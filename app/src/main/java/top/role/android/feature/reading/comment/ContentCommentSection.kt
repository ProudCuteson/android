package top.role.android.feature.reading.comment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import coil3.compose.AsyncImage

@Composable
fun ContentCommentSection(
    modifier: Modifier = Modifier,
    state: ContentCommentUiState,
    commentCount: Double? = null,
    canComment: Boolean,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onReply: (ContentCommentItem) -> Unit,
    onCancelReply: () -> Unit,
    onLike: (ContentCommentItem) -> Unit,
    onDelete: (ContentCommentItem) -> Unit,
    onClearError: () -> Unit,
) {

    var deleteTarget by remember {
        mutableStateOf<ContentCommentItem?>(null)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

        // MARK: - Header

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Text(
                text = "评论",
                style = MaterialTheme.typography.titleMedium,
            )

            Text(
                text = "${(commentCount ?: state.comments.size.toDouble()).toInt()} 条",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalDivider()

        // MARK: - Loading

        if (state.isLoading && state.comments.isEmpty()) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // MARK: - Empty

        else if (state.comments.isEmpty()) {

            Text(
                text = "还没有评论，来发表第一条评论吧。",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        // MARK: - Comment List

        state.comments.forEach { comment ->

            CommentItemRow(
                comment = comment,
                isLiking = comment.id in state.likingCommentIds,
                isDeleting = comment.id in state.deletingCommentIds,
                onReply = {
                    onReply(comment)
                },
                onLike = {
                    onLike(comment)
                },
                onDelete = {
                    deleteTarget = comment
                },
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        // MARK: - Error

        state.errorMessage?.let { message ->

            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // MARK: - Reply Context

        state.replyingTo?.let { comment ->

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {

                    Column(
                        modifier = Modifier.weight(1f),
                    ) {

                        Text(
                            text = "回复 ${comment.authorName ?: "用户"}",
                            style = MaterialTheme.typography.labelLarge,
                        )

                        Text(
                            text = comment.content,
                            maxLines = 2,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TextButton(
                        onClick = onCancelReply,
                        enabled = !state.isSubmitting,
                    ) {
                        Text("取消")
                    }
                }
            }
        }

        // MARK: - Input

        if (canComment) {

            OutlinedTextField(
                value = state.inputText,
                onValueChange = onInputChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSubmitting,
                placeholder = {
                    Text(
                        if (state.replyingTo != null) {
                            "回复这条评论..."
                        } else {
                            "写下你的想法..."
                        }
                    )
                },
                minLines = 2,
                maxLines = 5,
                supportingText = {
                    Text("${state.inputText.length} 字")
                },
            )

            Button(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canSubmit &&
                        canComment,
            ) {

                if (state.isSubmitting) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )

                } else {

                    Text(
                        if (state.replyingTo != null) {
                            "发布回复"
                        } else {
                            "发表评论"
                        }
                    )
                }
            }

        } else {

            Text(
                text = "当前暂不支持评论。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // MARK: - Delete Confirmation

    deleteTarget?.let { comment ->

        AlertDialog(
            onDismissRequest = {
                deleteTarget = null
            },

            title = {
                Text("删除评论")
            },

            text = {
                Text("确定删除这条评论吗？删除后将不再显示。")
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        deleteTarget = null
                        onDelete(comment)
                    },
                    enabled = comment.id !in state.deletingCommentIds,
                ) {
                    Text("删除")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        deleteTarget = null
                    },
                ) {
                    Text("取消")
                }
            },
        )
    }
}

// MARK: - Comment Item

@Composable
private fun CommentItemRow(
    comment: ContentCommentItem,
    isLiking: Boolean,
    isDeleting: Boolean,
    onReply: () -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit,
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {

        // MARK: - Avatar

        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = comment.authorName
                        ?.firstOrNull()
                        ?.toString()
                        ?: "U",
                    style = MaterialTheme.typography.titleSmall,
                )

                if (!comment.authorAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = comment.authorAvatarUrl,
                        contentDescription = "评论用户头像",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                }
            }
        }

        // MARK: - Content

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {

                Text(
                    text = comment.authorName ?: "用户",
                    style = MaterialTheme.typography.labelLarge,
                )

                if (comment.kind == ContentCommentKind.system) {

                    Text(
                        text = "系统",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                if (isDeleting) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.5.dp,
                    )
                }
            }

            Text(
                text = if (comment.hidden) {
                    "该评论已隐藏"
                } else {
                    comment.content
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (comment.hidden) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )

            // MARK: - Actions

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {

                if (comment.kind == ContentCommentKind.user &&
                    !comment.hidden
                ) {

                    TextButton(
                        onClick = onReply,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 4.dp,
                            vertical = 0.dp,
                        ),
                    ) {
                        Text(
                            "回复",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }

                    TextButton(
                        onClick = onLike,
                        enabled = !isLiking,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 4.dp,
                            vertical = 0.dp,
                        ),
                    ) {

                        Text(
                            text = if (comment.myLiked) {
                                "♥ ${comment.likeCount.toInt()}"
                            } else {
                                "♡ ${comment.likeCount.toInt()}"
                            },
                            color = if (comment.myLiked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }

                if (comment.canDelete && !comment.hidden) {

                    TextButton(
                        onClick = onDelete,
                        enabled = !isDeleting,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 4.dp,
                            vertical = 0.dp,
                        ),
                    ) {
                        Text(
                            "删除",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}