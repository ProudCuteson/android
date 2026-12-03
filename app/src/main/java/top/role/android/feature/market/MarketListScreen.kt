package top.role.android.feature.market

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.key
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage

import top.role.android.core.auth.AuthState
import top.role.android.ui.auth.AuthStatusContent
import top.role.android.ui.components.RemoteMessageState
import top.role.android.core.model.engage.MobileMarketCard
import top.role.android.core.model.market.MobileMarketListMode

@Composable
fun MarketListScreen(
    viewModel: MarketListViewModel,
    authState: AuthState,
    remoteOnline: Boolean,
    onLogin: () -> Unit,
    onRetryAuth: () -> Unit,
    onReSignIn: () -> Unit,
    onModeChange: (MobileMarketListMode) -> Unit,
    onMarketClick: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AuthStatusContent(
        authState = authState,
        onLogin = onLogin,
        onRetry = onRetryAuth,
        onReSignIn = onReSignIn,
    ) { _ ->

        if (!remoteOnline) {
            RemoteMessageState(
                title = "当前处于离线状态",
                description = "连接网络后将自动恢复单品浏览。",
            )
        } else {
            MarketListContent(
                state = state,
                onModeChange = onModeChange,
                onMarketClick = onMarketClick,
                onLoadMore = onLoadMore,
                onRetry = onRetry,
            )
        }
    }
}

// MARK: - Market List Content

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketListContent(
    state: MarketListUiState,
    onModeChange: (MobileMarketListMode) -> Unit,
    onMarketClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {

        // MARK: - Tabs

        MarketModeTabs(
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

                    when {

                        // MARK: - Loading

                        state.loading &&
                                state.items.isEmpty() -> {

                            item(
                                key = "market-loading",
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

                        // MARK: - Error

                        state.errorMessage != null &&
                                state.items.isEmpty() -> {

                            item(
                                key = "market-error",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),

                                    contentAlignment = Alignment.Center,
                                ) {

                                    MarketErrorContent(
                                        message = state.errorMessage,
                                        onRetry = onRetry,
                                    )
                                }
                            }
                        }

                        // MARK: - Empty

                        state.items.isEmpty() -> {

                            item(
                                key = "market-empty",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),

                                    contentAlignment = Alignment.Center,
                                ) {

                                    Text(
                                        text = when (state.mode) {

                                            MobileMarketListMode.Featured ->
                                                "暂无推荐单品"

                                            MobileMarketListMode.Latest ->
                                                "暂无最新单品"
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

                                MarketListCard(
                                    item = item,
                                    onClick = {
                                        onMarketClick(item.id)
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
                            key = "market-footer",
                        ) {

                            MarketListFooter(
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

// MARK: - Tabs

private val marketTabs = listOf(
    MobileMarketListMode.Featured,
    MobileMarketListMode.Latest,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketModeTabs(
    selectedMode: MobileMarketListMode,
    onModeChange: (MobileMarketListMode) -> Unit,
) {

    val selectedTabIndex =
        marketTabs.indexOf(selectedMode)

    PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {

        marketTabs.forEach { mode ->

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

                            MobileMarketListMode.Featured ->
                                "推荐"

                            MobileMarketListMode.Latest ->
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
private fun MarketListFooter(
    state: MarketListUiState,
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

@Composable
private fun MarketListCard(
    item: MobileMarketCard,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (item.cover.isNotBlank()) {
                AsyncImage(
                    model = item.cover,
                    contentDescription = item.title,
                    modifier = Modifier.size(112.dp),
                    contentScale = ContentScale.Crop,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = item.price,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = item.kindLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (item.featured) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "平台推荐",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Error

@Composable
private fun MarketErrorContent(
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
