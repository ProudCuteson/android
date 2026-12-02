package top.role.android.feature.reading.reward

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.heightIn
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

@Composable
fun ContentRewardSection(
    state: ContentRewardUiState,
    onSelectPreset: (String) -> Unit,
    onConfirmReward: () -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier,
) {

    var showConfirmDialog by remember {
        mutableStateOf(false)
    }

    val panel = state.panel

    // MARK: - Loading

    if (state.isLoading && panel == null) {

        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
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
                modifier = modifier.padding(16.dp),
            )
        }

        return
    }

    // MARK: - Visibility

    if (!panel.enabled || panel.isOwner) {
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

        // MARK: - Header

        Text(
            text = "打赏",
            style = MaterialTheme.typography.titleMedium,
        )

        // MARK: - Balance

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {

            Text(
                text = "账户余额",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = formatCredits(panel.balance),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {

            Text(
                text = "可用积分",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = formatCredits(panel.spendableCredits),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        // MARK: - Presets

        if (panel.presets.isNotEmpty()) {

            Text(
                text = "选择打赏金额",
                style = MaterialTheme.typography.bodyMedium,
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {

                items(
                    items = panel.presets.sortedBy {
                        it.sortOrder
                    },
                    key = {
                        it.key
                    },
                ) { preset ->

                    val selected =
                        state.selectedPresetKey == preset.key

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                enabled = state.canReward,
                            ) {
                                onSelectPreset(preset.key)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme
                                    .secondaryContainer
                            } else {
                                MaterialTheme.colorScheme
                                    .surfaceContainer
                            },
                        ),
                    ) {

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {

                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleMedium,
                            )

                            Text(
                                text = "${formatCredits(preset.amountC)} 积分",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // MARK: - Error

        state.errorMessage?.let { message ->

            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // MARK: - Action

        if (!panel.canReward) {

            Text(
                text = "当前暂不可打赏。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )

        } else if (!state.hasSufficientCredits &&
            state.selectedPresetKey != null
        ) {

            Text(
                text = "可用积分不足，请选择其他档位。",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Button(
            onClick = {
                showConfirmDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.canReward &&
                    state.hasSufficientCredits &&
                    !state.isSending,
        ) {

            if (state.isSending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Text("确认打赏")
            }
        }

        // MARK: - Summary

        Text(
            text = "已收到 ${formatCredits(panel.rewardAmountC)} 积分 · ${panel.rewardCount.toInt()} 次打赏",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    // MARK: - Confirm Dialog

    if (showConfirmDialog) {

        AlertDialog(
            onDismissRequest = {
                if (!state.isSending) {
                    showConfirmDialog = false
                }
            },

            title = {
                Text("确认打赏")
            },

            text = {
                Text(
                    "确定向作者打赏 ${state.selectedPreset?.label ?: ""} 吗？",
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onConfirmReward()
                    },
                    enabled = !state.isSending,
                ) {
                    Text("确认")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showConfirmDialog = false
                    },
                    enabled = !state.isSending,
                ) {
                    Text("取消")
                }
            },
        )
    }

    // MARK: - Result Dialog

    when (state.actionResult) {

        ContentRewardActionResult.SUCCESS -> {

            AlertDialog(
                onDismissRequest = onClearResult,
                title = {
                    Text("打赏成功")
                },
                text = {
                    Text("感谢你的支持！")
                },
                confirmButton = {
                    TextButton(onClick = onClearResult) {
                        Text("完成")
                    }
                },
            )
        }

        ContentRewardActionResult.INSUFFICIENT_CREDITS -> {

            AlertDialog(
                onDismissRequest = onClearResult,
                title = {
                    Text("积分不足")
                },
                text = {
                    Text(
                        state.errorMessage ?: "当前可用积分不足。",
                    )
                },
                confirmButton = {
                    TextButton(onClick = onClearResult) {
                        Text("知道了")
                    }
                },
            )
        }

        ContentRewardActionResult.UNAVAILABLE,
        ContentRewardActionResult.FAILED -> {

            AlertDialog(
                onDismissRequest = onClearResult,
                title = {
                    Text("打赏未完成")
                },
                text = {
                    Text(
                        state.errorMessage ?: "请稍后重试。",
                    )
                },
                confirmButton = {
                    TextButton(onClick = onClearResult) {
                        Text("知道了")
                    }
                },
            )
        }

        null -> Unit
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