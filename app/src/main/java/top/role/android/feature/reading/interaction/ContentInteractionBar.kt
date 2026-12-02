package top.role.android.feature.reading.interaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun ContentInteractionBar(
    state: ContentInteractionUiState,
    canReport: Boolean,
    canBlockUser: Boolean,
    onLike: () -> Unit,
    onRate: (Double) -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    modifier: Modifier = Modifier,
) {

    var ratingMenuExpanded by remember {
        mutableStateOf(false)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {

        // MARK: - Like / Rating

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {

            if (state.showsLikes) {

                IconButton(
                    onClick = onLike,
                    enabled = state.canLike,
                ) {

                    Icon(
                        imageVector = if (state.myLiked) {
                            Icons.Filled.ThumbUp
                        } else {
                            Icons.Outlined.ThumbUp
                        },
                        contentDescription = "点赞",
                        tint = if (state.myLiked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }

            if (state.showsRatings) {

                androidx.compose.foundation.layout.Box {

                    IconButton(
                        onClick = {
                            ratingMenuExpanded = true
                        },
                        enabled = state.canRate,
                    ) {

                        Icon(
                            imageVector = if (state.myRating != null) {
                                Icons.Filled.Star
                            } else {
                                Icons.Outlined.Star
                            },
                            contentDescription = "评分",
                            tint = if (state.myRating != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }

                    DropdownMenu(
                        expanded = ratingMenuExpanded,
                        onDismissRequest = {
                            ratingMenuExpanded = false
                        },
                    ) {

                        val ratingOptions =
                            (1..state.ratingScale.toInt())
                                .map { it.toDouble() }

                        ratingOptions.forEach { value ->

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (state.myRating == value) {
                                            "★ $value 分（当前）"
                                        } else {
                                            "★ $value 分"
                                        },
                                    )
                                },
                                onClick = {
                                    ratingMenuExpanded = false
                                    onRate(value)
                                },
                            )
                        }
                    }
                }
            }
        }

        // MARK: - Report / Block

        Row {

            if (canReport) {

                IconButton(
                    onClick = onReport,
                ) {

                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = "举报",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (canBlockUser) {

                IconButton(
                    onClick = onBlock,
                ) {

                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = "屏蔽用户",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}