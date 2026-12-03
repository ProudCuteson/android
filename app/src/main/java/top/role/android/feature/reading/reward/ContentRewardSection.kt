package top.role.android.feature.reading.reward

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ContentRewardSection(
    state: ContentRewardUiState,
    onSelectPreset: (String) -> Unit,
    onConfirmReward: () -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier,
    onPurchaseCredits: (() -> Unit)? = null,
) {

    val panel = state.panel

    var confirmationPreset by remember(panel?.publishId) {
        mutableStateOf<ContentRewardPreset?>(null)
    }

    var localErrorMessage by remember(panel?.publishId) {
        mutableStateOf<String?>(null)
    }

    // MARK: - Loading

    if (state.isLoading && panel == null) {

        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
            )

            Text(
                text = "正在加载打赏信息…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        return
    }

    // MARK: - Panel Unavailable

    if (panel == null) {

        state.errorMessage?.let { message ->

            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = modifier.padding(vertical = 8.dp),
            )
        }

        return
    }

    // MARK: - Visibility

    if (!panel.enabled || panel.isOwner) {
        return
    }

    // MARK: - Insufficient Credits

    LaunchedEffect(
        state.actionResult,
        onPurchaseCredits,
    ) {

        if (
            state.actionResult ==
            ContentRewardActionResult.INSUFFICIENT_CREDITS &&
            onPurchaseCredits != null
        ) {

            onClearResult()
            onPurchaseCredits()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

        // MARK: - Header

        RewardHeader(
            rewardCount = panel.rewardCount,
        )

        // MARK: - Presets

        val presets = panel.presets.sortedBy {
            it.sortOrder
        }

        presets.chunked(3).forEach { items ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp),
            ) {

                items.forEach { preset ->

                    RewardPresetCard(
                        preset = preset,
                        enabled = state.canReward,
                        modifier = Modifier.weight(1f),
                        onClick = {

                            onClearResult()
                            localErrorMessage = null

                            if (
                                panel.spendableCredits <
                                preset.amountC
                            ) {

                                if (onPurchaseCredits != null) {
                                    onPurchaseCredits()
                                } else {
                                    localErrorMessage =
                                        "可用 Credits 不足。"
                                }

                            } else {

                                onSelectPreset(preset.key)
                                confirmationPreset = preset
                            }
                        },
                    )
                }

                repeat(3 - items.size) {

                    androidx.compose.foundation.layout.Spacer(
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // MARK: - Balance

        RewardBalanceRow(
            spendableCredits = panel.spendableCredits,
            isSending = state.isSending,
            onPurchaseCredits = onPurchaseCredits,
        )

        // MARK: - Unavailable

        if (!panel.canReward) {

            Text(
                text = "当前暂不可打赏。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // MARK: - Success

        if (
            state.actionResult ==
            ContentRewardActionResult.SUCCESS
        ) {

            RewardSuccessMessage(
                onDismiss = onClearResult,
            )
        }

        // MARK: - Error

        val errorMessage =
            localErrorMessage ?: state.errorMessage

        if (
            errorMessage != null &&
            !(
                    state.actionResult ==
                            ContentRewardActionResult.INSUFFICIENT_CREDITS &&
                            onPurchaseCredits != null
                    )
        ) {

            RewardErrorMessage(
                message = errorMessage,
                onDismiss = {
                    localErrorMessage = null
                    onClearResult()
                },
            )
        }
    }

    // MARK: - Confirm Dialog

    confirmationPreset?.let { preset ->

        AlertDialog(
            onDismissRequest = {
                confirmationPreset = null
            },
            title = {
                Text("确认支持")
            },
            text = {

                Text(
                    "你将消耗 ${formatCredits(preset.amountC)} " +
                            "Credits，向作者送出「${preset.label}」。",
                )
            },
            confirmButton = {

                TextButton(
                    onClick = {

                        confirmationPreset = null

                        onConfirmReward()
                    },
                    enabled =
                        state.canReward &&
                                state.selectedPreset?.key == preset.key &&
                                state.selectedPreset?.amountC == preset.amountC,
                ) {
                    Text("确认支持")
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        confirmationPreset = null
                    },
                ) {
                    Text("取消")
                }
            },
        )
    }
}

// MARK: - Header

@Composable
private fun RewardHeader(
    rewardCount: Double,
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        Icon(
            imageVector = Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )

        Text(
            text = "支持创作者",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )

        if (rewardCount > 0) {

            Text(
                text = formatCredits(rewardCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// MARK: - Preset Card

@Composable
private fun RewardPresetCard(
    preset: ContentRewardPreset,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {

            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = preset.label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )

            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {

                Text(
                    text = formatCredits(preset.amountC),
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "Credits",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// MARK: - Balance

@Composable
private fun RewardBalanceRow(
    spendableCredits: Double,
    isSending: Boolean,
    onPurchaseCredits: (() -> Unit)?,
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {

        Text(
            text = "可用",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = formatCredits(spendableCredits),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        androidx.compose.foundation.layout.Spacer(
            modifier = Modifier.weight(1f),
        )

        if (isSending) {

            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
            )

            Text(
                text = "正在处理…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

        } else {

            TextButton(
                onClick = {
                    onPurchaseCredits?.invoke()
                },
                enabled = onPurchaseCredits != null,
            ) {

                Icon(
                    imageVector = Icons.Outlined.AddCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )

                Text(
                    text = "获取 Credits",
                    modifier = Modifier.padding(start = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// MARK: - Success

@Composable
private fun RewardSuccessMessage(
    onDismiss: () -> Unit,
) {

    val color = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color,
        )

        Text(
            text = "支持成功，感谢你的支持！",
            style = MaterialTheme.typography.bodySmall,
            color = color,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = onDismiss,
        ) {

            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "关闭成功提示",
                modifier = Modifier.size(16.dp),
                tint = color,
            )
        }
    }
}

// MARK: - Error

@Composable
private fun RewardErrorMessage(
    message: String,
    onDismiss: () -> Unit,
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = onDismiss,
        ) {

            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "关闭错误提示",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// MARK: - Formatting

private fun formatCredits(
    value: Double,
): String {

    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        "%.2f".format(value)
    }
}