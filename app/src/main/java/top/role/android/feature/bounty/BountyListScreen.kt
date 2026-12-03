
package top.role.android.feature.bounty

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.key

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import top.role.android.core.auth.AuthState
import top.role.android.core.model.bounty.MobileBountyListMode
import top.role.android.core.model.engage.MobileBountyCard
import top.role.android.ui.auth.AuthStatusContent

// MARK: Bounty List Screen

@Composable
fun BountyListScreen(
    viewModel: BountyListViewModel,
    authState: AuthState,
    onLogin: () -> Unit,
    onRetryAuth: () -> Unit,
    onReSignIn: () -> Unit,
    onModeChange: (MobileBountyListMode) -> Unit,
    onBountyClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AuthStatusContent(
        authState = authState,
        onLogin = onLogin,
        onRetry = onRetryAuth,
        onReSignIn = onReSignIn,
    ) { _ ->

        BountyListContent(
            state = state,
            onModeChange = onModeChange,
            onBountyClick = onBountyClick,
            onLoadMore = onLoadMore,
            onRetry = onRetry,
        )
    }
}

// MARK: Bounty List Content

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BountyListContent(
    state: BountyListUiState,
    onModeChange: (MobileBountyListMode) -> Unit,
    onBountyClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {

        // MARK: - Tabs

        BountyModeTabs(
            selectedMode = state.mode,
            onModeChange = onModeChange,
        )

        // MARK: - Refresh Container

        PullToRefreshBox(
            isRefreshing =
                state.loading && state.items.isNotEmpty(),

            onRefresh = {
                if (
                    !state.loading &&
                    !state.loadingMore
                ) {
                    onRetry()
                }
            },

            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {

            key(state.mode) {

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),

                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 24.dp,
                    ),

                    verticalArrangement =
                        Arrangement.spacedBy(10.dp),
                ) {

                    // MARK: - Initial Loading

                    when {

                        state.loading &&
                                state.items.isEmpty() -> {

                            item(
                                key = "bounty-loading",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),
                                    contentAlignment = Alignment.Center,
                                ) {

                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }

                        // MARK: - Initial Error

                        state.errorMessage != null &&
                                state.items.isEmpty() -> {

                            item(
                                key = "bounty-error",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),
                                    contentAlignment = Alignment.Center,
                                ) {

                                    ErrorContent(
                                        message = state.errorMessage,
                                        onRetry = onRetry,
                                    )
                                }
                            }
                        }

                        // MARK: - Empty

                        state.items.isEmpty() -> {

                            item(
                                key = "bounty-empty",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),
                                    contentAlignment = Alignment.Center,
                                ) {

                                    Text(
                                        text = when (state.mode) {

                                            MobileBountyListMode.Featured ->
                                                "暂无推荐任务"

                                            MobileBountyListMode.Latest ->
                                                "暂无最新任务"
                                        },

                                        style = MaterialTheme
                                            .typography.bodyMedium,

                                        color = MaterialTheme
                                            .colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // MARK: - Items

                        else -> {

                            items(
                                items = state.items,
                                key = { it.id },
                            ) { item ->

                                BountyListCard(
                                    item = item,
                                    onClick = {
                                        onBountyClick(item.id)
                                    },
                                )
                            }
                        }
                    }

                    // MARK: - Pagination Footer

                    if (
                        state.items.isNotEmpty() ||
                        (
                                !state.loading &&
                                        state.errorMessage == null &&
                                        !state.isDone &&
                                        state.continueCursor.isNotBlank()
                                )
                    ) {

                        item(
                            key = "bounty-footer",
                        ) {

                            BountyListFooter(
                                state = state,
                                onLoadMore = onLoadMore,
                                onRetry = onRetry,
                            )
                        }
                    }
                }
            }
        }
    }
}

// MARK: Mode Tabs

private val bountyTabs = listOf(
    MobileBountyListMode.Featured,
    MobileBountyListMode.Latest,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BountyModeTabs(
    selectedMode: MobileBountyListMode,
    onModeChange: (MobileBountyListMode) -> Unit,
) {

    val selectedTabIndex =
        bountyTabs.indexOf(selectedMode)

    PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {

        bountyTabs.forEach { mode ->

            Tab(
                selected = selectedMode == mode,

                onClick = {

                    if (selectedMode != mode) {
                        onModeChange(mode)
                    }
                },

                text = {

                    Text(
                        text = when (mode) {

                            MobileBountyListMode.Featured ->
                                "推荐"

                            MobileBountyListMode.Latest ->
                                "最新"
                        },

                        style = MaterialTheme.typography.titleSmall,
                    )
                },
            )
        }
    }
}

// MARK: - Pagination Footer

@Composable
private fun BountyListFooter(
    state: BountyListUiState,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {

        when {

            state.loading -> Unit

            state.loadingMore -> {

                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )

                Text(
                    text = "正在加载…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.errorMessage != null -> {

                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )

                TextButton(
                    onClick = onRetry,
                ) {

                    Text("重试")
                }
            }

            !state.isDone &&
                    state.continueCursor.isNotBlank() -> {

                TextButton(
                    onClick = onLoadMore,
                ) {

                    Text(
                        text = "加载更多",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            state.isDone &&
                    state.items.isNotEmpty() -> {

                Text(
                    text = "没有更多了",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}

// MARK: Bounty Card

@Composable
private fun BountyListCard(
    item: MobileBountyCard,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = item.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (item.featured) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "平台推荐",
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (item.description.isNotBlank()) {
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = bountyKindLabel(item.kind),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            if (item.reward.isNotBlank()) {
                Text(
                    text = item.reward,
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            if (item.deadlineLabel.isNotBlank()) {
                Text(
                    text = item.deadlineLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (item.expired) {
            Text(
                text = "已截止",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// MARK: Error

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )

        TextButton(
            onClick = onRetry,
        ) {

            Text("点击重试")
        }
    }
}