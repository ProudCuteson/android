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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import coil3.compose.AsyncImage

@Composable
fun ContentCommentSection(
    modifier: Modifier = Modifier,
    state: ContentCommentUiState,
    commentCount: Double? = null,
    canComment: Boolean,
    showComments: Boolean = true,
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

    var replyFocusRequest by remember {
        mutableIntStateOf(0)
    }

    val focusManager = LocalFocusManager.current

    val keyboardController =
        LocalSoftwareKeyboardController.current

    if (!canComment && !showComments) {
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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

            if (showComments && commentCount != null) {

                Text(
                    text = "${commentCount.toLong()} 条",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // MARK: - Composer

        if (canComment) {

            CommentComposer(
                state = state,
                replyFocusRequest = replyFocusRequest,
                onInputChange = onInputChange,
                onCancelReply = onCancelReply,
                onSubmit = {

                    focusManager.clearFocus()
                    keyboardController?.hide()

                    onSubmit()
                },
            )
        }

        // MARK: - Error

        state.errorMessage?.let { message ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {

                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = onClearError,
                ) {
                    Text(
                        text = "关闭",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        // MARK: - Comment List

        if (showComments) {

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            when {

                state.isLoading &&
                        state.comments.isEmpty() -> {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }

                state.comments.isEmpty() &&
                        state.errorMessage == null -> {

                    Text(
                        text = if (canComment) {
                            "还没有评论，来发表第一条评论吧。"
                        } else {
                            "暂无评论。"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            state.comments.forEachIndexed { index, comment ->

                androidx.compose.runtime.key(comment.id) {

                    CommentItemRow(
                        comment = comment,
                        canReply = canComment &&
                                !state.isSubmitting,
                        isLiking =
                            comment.id in state.likingCommentIds,
                        isDeleting =
                            comment.id in state.deletingCommentIds,
                        onReply = {

                            onReply(comment)

                            replyFocusRequest++
                        },
                        onLike = {
                            onLike(comment)
                        },
                        onDelete = {
                            deleteTarget = comment
                        },
                    )
                }

                if (index < state.comments.lastIndex) {

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }

    // MARK: - Delete Confirmation

    if (showComments) {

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
                        enabled =
                            comment.id !in state.deletingCommentIds,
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
}

// MARK: - Comment Composer

@Composable
private fun CommentComposer(
    state: ContentCommentUiState,
    replyFocusRequest: Int,
    onInputChange: (String) -> Unit,
    onCancelReply: () -> Unit,
    onSubmit: () -> Unit,
) {

    val focusRequester = remember {
        FocusRequester()
    }

    val bringIntoViewRequester = remember {
        BringIntoViewRequester()
    }

    val keyboardController =
        LocalSoftwareKeyboardController.current

    var isFocused by remember {
        mutableStateOf(false)
    }

    val density = LocalDensity.current

    val imeBottom =
        WindowInsets.ime.getBottom(density)

    // MARK: - Reply Focus

    LaunchedEffect(replyFocusRequest) {

        if (
            replyFocusRequest > 0 &&
            state.replyingTo != null &&
            !state.isSubmitting
        ) {

            focusRequester.requestFocus()

            keyboardController?.show()

            bringIntoViewRequester.bringIntoView()
        }
    }

    // MARK: - Keyboard Avoidance

    LaunchedEffect(
        isFocused,
        imeBottom,
    ) {

        if (isFocused) {

            bringIntoViewRequester.bringIntoView()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {

        // MARK: - Reply Context

        state.replyingTo?.let { comment ->

            Surface(
                color =
                    MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 12.dp,
                            vertical = 6.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {

                        Text(
                            text = "回复 ${comment.authorName ?: "用户"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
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
                        contentPadding = PaddingValues(
                            horizontal = 6.dp,
                        ),
                    ) {

                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }

        // MARK: - Input

        OutlinedTextField(
            value = state.inputText,
            onValueChange = onInputChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged {
                    isFocused = it.isFocused
                },
            enabled = !state.isSubmitting,
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = MaterialTheme.shapes.medium,
            placeholder = {

                Text(
                    text = if (state.replyingTo != null) {
                        "回复这条评论..."
                    } else {
                        "写下你的想法..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            minLines = 2,
            maxLines = 5,
        )

        // MARK: - Submit Row

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {

            Text(
                text = "${state.inputText.length} 字",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = onSubmit,
                enabled = state.canSubmit,
            ) {

                if (state.isSubmitting) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )

                } else {

                    Text(
                        text = if (state.replyingTo != null) {
                            "发布回复"
                        } else {
                            "发表评论"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

// MARK: - Comment Item

@Composable
private fun CommentItemRow(
    comment: ContentCommentItem,
    canReply: Boolean,
    isLiking: Boolean,
    isDeleting: Boolean,
    onReply: () -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit,
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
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

                if (
                    comment.kind == ContentCommentKind.user &&
                    !comment.hidden
                ) {

                    // MARK: - Reply

                    if (canReply) {

                        TextButton(
                            onClick = onReply,
                            contentPadding = PaddingValues(
                                horizontal = 4.dp,
                                vertical = 0.dp,
                            ),
                        ) {

                            Text(
                                text = "回复",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }

                    // MARK: - Like

                    val likeColor = if (comment.myLiked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    TextButton(
                        onClick = onLike,
                        enabled = !isLiking,
                        contentPadding = PaddingValues(
                            horizontal = 4.dp,
                            vertical = 0.dp,
                        ),
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {

                            Icon(
                                imageVector = if (comment.myLiked) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = if (comment.myLiked) {
                                    "取消点赞"
                                } else {
                                    "点赞评论"
                                },
                                modifier = Modifier.size(16.dp),
                                tint = likeColor,
                            )

                            Text(
                                text = comment.likeCount.toLong().toString(),
                                color = likeColor,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                // MARK: - Delete

                if (comment.canDelete && !comment.hidden) {

                    TextButton(
                        onClick = onDelete,
                        enabled = !isDeleting,
                        contentPadding = PaddingValues(
                            horizontal = 4.dp,
                            vertical = 0.dp,
                        ),
                    ) {

                        Text(
                            text = "删除",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}