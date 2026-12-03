package top.role.android.feature.reading.interaction

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ThumbUp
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.util.Locale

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
        verticalAlignment = Alignment.CenterVertically,
    ) {

        // MARK: - Like / Rating

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            // MARK: - Like

            if (state.showsLikes) {

                InteractionAction(
                    imageVector = if (state.myLiked) {
                        Icons.Filled.ThumbUp
                    } else {
                        Icons.Outlined.ThumbUp
                    },
                    contentDescription = if (state.myLiked) {
                        "取消点赞"
                    } else {
                        "点赞"
                    },
                    selected = state.myLiked,
                    enabled = state.canLike,
                    text = if (state.showsLikeCount) {
                        state.likeCount.toLong().toString()
                    } else {
                        null
                    },
                    onClick = onLike,
                )
            }

            // MARK: - Rating

            if (state.showsRatings) {

                Box {

                    InteractionAction(
                        imageVector = if (state.myRating != null) {
                            Icons.Filled.Star
                        } else {
                            Icons.Outlined.Star
                        },
                        contentDescription = "评分",
                        selected = state.myRating != null,
                        enabled = state.canRate,
                        text = if (
                            state.showsRatingStats &&
                            state.ratingAvg != null
                        ) {
                            formatRatingStats(
                                ratingAvg = state.ratingAvg,
                                ratingScale = state.ratingScale,
                            )
                        } else {
                            null
                        },
                        onClick = {
                            ratingMenuExpanded = true
                        },
                    )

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
                                            "★ ${value.toInt()} 分（当前）"
                                        } else {
                                            "★ ${value.toInt()} 分"
                                        },
                                    )
                                },
                                onClick = {
                                    ratingMenuExpanded = false
                                    onRate(value)
                                },
                                enabled = state.canRate,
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

// MARK: - Interaction Action

@Composable
private fun InteractionAction(
    imageVector: ImageVector,
    contentDescription: String,
    selected: Boolean,
    enabled: Boolean,
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            space = 4.dp,
            alignment = Alignment.CenterHorizontally,
        ),
    ) {

        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = color,
        )

        if (text != null) {

            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// MARK: - Rating Format

private fun formatRatingStats(
    ratingAvg: Double?,
    ratingScale: Double,
): String? {

    val average = ratingAvg ?: return null

    return String.format(
        Locale.ROOT,
        "%.1f(%d)",
        average,
        ratingScale.toInt(),
    )
}