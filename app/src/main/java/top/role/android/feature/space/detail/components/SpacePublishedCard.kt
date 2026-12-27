package top.role.android.feature.space.detail.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import java.text.DateFormat
import java.util.Date

import top.role.android.core.model.space.MobileSpacePublishedItem

@Composable
fun SpacePublishedCard(
    item: MobileSpacePublishedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locked = !item.viewer.canAccess

    val timeLabel = remember(item.updatedAt) {
        DateFormat
            .getDateInstance(DateFormat.MEDIUM)
            .format(Date(item.updatedAt.toLong()))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClick = onClick,
            ),

        shape = RoundedCornerShape(18.dp),

        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {

            // 内容类型与访问状态

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = resolveContentTypeLabel(
                        item.targetContent
                    ),

                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                if (locked) {
                    Spacer(
                        modifier = Modifier.width(8.dp),
                    )

                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "内容已锁定",

                        modifier = Modifier.size(16.dp),

                        tint =
                            MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(
                    modifier = Modifier.weight(1f),
                )

                if (item.featured) {
                    Text(
                        text = "精选",

                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // 标题与简介

            Text(
                text = item.title,

                modifier = Modifier.padding(top = 8.dp),

                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,

                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            item.description
                ?.takeIf { it.isNotBlank() }
                ?.let { description ->
                    Text(
                        text = description,

                        modifier = Modifier.padding(top = 6.dp),

                        style = MaterialTheme.typography.bodyMedium,

                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant,

                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

            // 更新时间与权限提示

            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "更新于 $timeLabel",

                    style = MaterialTheme.typography.labelMedium,

                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (locked) {
                    Spacer(
                        modifier = Modifier.width(10.dp),
                    )

                    Text(
                        text = resolveAccessLabel(
                            item.viewer.reason
                        ),

                        style = MaterialTheme.typography.labelSmall,

                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun resolveContentTypeLabel(
    type: String,
): String =
    when (type) {
        "event" -> "活动"
        "collection" -> "话题"
        "slide" -> "演示"
        "doc" -> "文档"
        else -> "内容"
    }

private fun resolveAccessLabel(
    reason: String,
): String =
    when (reason) {
        "need_login" -> "登录后查看"
        "need_membership" -> "仅成员可查看"
        else -> "暂无访问权限"
    }