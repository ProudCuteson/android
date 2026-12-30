package top.role.android.feature.space.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import top.role.android.core.model.space.MobileSpaceDetail
import top.role.android.core.model.space.MobileSpaceViewer
import top.role.android.core.ui.imageviewer.PreviewableImage

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SpaceDetailHeader(
    space: MobileSpaceDetail,
    viewer: MobileSpaceViewer,
    modifier: Modifier = Modifier,
    onMembershipClick: () -> Unit = {},
    onServiceClick: () -> Unit = {},
    isFollowPending: Boolean,
    followError: String?,
    onToggleFollow: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = 20.dp,
                bottom = 8.dp,
            ),
    ) {
        SpaceIdentityRow(
            space = space,
        )

        followError?.let { message ->
            Text(
                text = message,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        space.description
            ?.takeIf { it.isNotBlank() }
            ?.let { description ->
                Text(
                    text = description,
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

        if (space.tags.isNotEmpty()) {
            SpaceTags(
                tags = space.tags,
                modifier = Modifier.padding(top = 14.dp),
            )
        }

        // 当前访问者的成员身份

        if (viewer.isMember || viewer.isManager) {
            Text(
                text = if (viewer.isManager) {
                    "空间管理者"
                } else {
                    "空间成员"
                },

                modifier = Modifier.padding(top = 6.dp),

                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // 会员与服务入口

        val showMembershipButton =
            space.membershipEnabled &&
                    !viewer.isManager

        val showServiceButton =
            space.membershipEnabled &&
                    (viewer.isManager || viewer.isMember)

// Space Actions

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),

            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {

            OutlinedButton(
                onClick = onToggleFollow,
                enabled = !isFollowPending,
            ) {
                Text(
                    text = when {
                        isFollowPending -> "处理中"
                        space.following -> "已关注"
                        else -> "关注"
                    },
                )
            }

            if (showMembershipButton) {
                OutlinedButton(
                    onClick = onMembershipClick,
                ) {
                    Text(
                        text = if (viewer.isMember) {
                            "会员中心"
                        } else {
                            "开通会员"
                        },
                    )
                }
            }

            if (showServiceButton) {
                OutlinedButton(
                    onClick = onServiceClick,
                ) {
                    Text(
                        text = if (viewer.isManager) {
                            "服务管理"
                        } else {
                            "专属服务"
                        },
                    )
                }
            }
        }

        followError?.let { message ->
            Text(
                text = message,
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

    }
}

// 空间身份信息

@Composable
private fun SpaceIdentityRow(
    space: MobileSpaceDetail,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpaceAvatar(
            space = space,
        )

        Spacer(
            modifier = Modifier.width(14.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = resolveSpaceKindLabel(space.kind),

                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                Text(
                    text = " · No.${space.number.toLong()}",

                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = space.name,

                modifier = Modifier.padding(top = 4.dp),

                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

// 空间头像

@Composable
private fun SpaceAvatar(
    space: MobileSpaceDetail,
) {
    val imageUrl =
        space.avatarUrl?.takeIf { it.isNotBlank() }

    if (imageUrl != null) {
        PreviewableImage(
            imageUrl = imageUrl,
            contentDescription = space.name,

            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape),

            contentScale = ContentScale.Crop,
        )
    } else {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Box(
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = space.name
                        .firstOrNull()
                        ?.uppercase() ?: "S",

                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

// 空间标签

@Composable
private fun SpaceTags(
    tags: List<String>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.take(4).forEach { tag ->
            Surface(
                shape = RoundedCornerShape(999.dp),

                color =
                    MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = tag,

                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp,
                    ),

                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun resolveSpaceKindLabel(
    kind: String,
): String =
    when (kind) {
        "personal" -> "个人空间"
        "group" -> "小组空间"
        "org" -> "组织空间"
        else -> "空间"
    }