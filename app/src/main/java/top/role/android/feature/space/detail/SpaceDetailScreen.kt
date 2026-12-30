package top.role.android.feature.space.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.core.model.market.MobileMarketCard
import top.role.android.core.model.space.MobileSpacePublishedItem
import top.role.android.core.model.space.SpaceContentType

import top.role.android.feature.market.components.MarketListCard
import top.role.android.feature.space.detail.components.SpaceAnnouncementCard
import top.role.android.feature.space.detail.components.SpaceDetailHeader
import top.role.android.feature.space.detail.components.SpacePublishedCard

@Composable
fun SpaceDetailScreen(
    detailState: SpaceDetailUiState,

    eventState: SpacePageUiState<MobileSpacePublishedItem>,
    topicState: SpacePageUiState<MobileSpacePublishedItem>,
    slideState: SpacePageUiState<MobileSpacePublishedItem>,
    docState: SpacePageUiState<MobileSpacePublishedItem>,

    marketState: SpacePageUiState<MobileMarketCard>,

    onContentClick: (MobileSpacePublishedItem) -> Unit,
    onMarketClick: (String) -> Unit,

    onMembershipClick: (String) -> Unit,
    onServiceClick: (String) -> Unit,

    onLoadMoreContents: (SpaceContentType) -> Unit,
    onRefreshContents: (SpaceContentType) -> Unit,

    onLoadMoreMarket: () -> Unit,
    onRefreshMarket: () -> Unit,

    onToggleFollow: () -> Unit,

    onRetryDetail: () -> Unit,
) {
    val detail = detailState.detail
    val space = detail?.space
    val viewer = detail?.viewer

    when {
        detailState.isLoading -> {
            SpaceDetailLoading()
        }

        detailState.errorMessage != null -> {
            SpaceDetailError(
                message = detailState.errorMessage,
                onRetry = onRetryDetail,
            )
        }

        space == null || viewer == null -> {
            SpaceDetailEmpty()
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),

                contentPadding = PaddingValues(
                    horizontal = 16.dp,
                ),

                verticalArrangement =
                    Arrangement.spacedBy(10.dp),
            ) {

                // Space Header

                item(key = "space-header") {
                    SpaceDetailHeader(
                        space = space,
                        viewer = viewer,

                        isFollowPending = detailState.isFollowPending,
                        followError = detailState.followError,
                        onToggleFollow = onToggleFollow,

                        onMembershipClick = {
                            onMembershipClick(space.spaceId)
                        },

                        onServiceClick = {
                            onServiceClick(space.spaceId)
                        },
                    )
                }

                // Announcement

                detail.announcement?.let { announcement ->
                    val hasContent =
                        announcement.blocks.isNotEmpty() ||
                                announcement.md.isNotBlank()

                    if (hasContent) {
                        item(key = "announcement") {
                            SpaceAnnouncementCard(
                                announcement = announcement,

                                modifier = Modifier.padding(
                                    top = 12.dp,
                                ),
                            )
                        }
                    }
                }

                // Event

                spaceContentsSection(
                    title = "活动",
                    type = SpaceContentType.Event,
                    state = eventState,

                    onContentClick = onContentClick,
                    onLoadMore = {
                        onLoadMoreContents(
                            SpaceContentType.Event
                        )
                    },
                    onRefresh = {
                        onRefreshContents(
                            SpaceContentType.Event
                        )
                    },
                )

                // Topic

                spaceContentsSection(
                    title = "话题",
                    type = SpaceContentType.Topic,
                    state = topicState,

                    onContentClick = onContentClick,
                    onLoadMore = {
                        onLoadMoreContents(
                            SpaceContentType.Topic
                        )
                    },
                    onRefresh = {
                        onRefreshContents(
                            SpaceContentType.Topic
                        )
                    },
                )

                // Slide

                spaceContentsSection(
                    title = "演示",
                    type = SpaceContentType.Slide,
                    state = slideState,

                    onContentClick = onContentClick,
                    onLoadMore = {
                        onLoadMoreContents(
                            SpaceContentType.Slide
                        )
                    },
                    onRefresh = {
                        onRefreshContents(
                            SpaceContentType.Slide
                        )
                    },
                )

                // Doc

                spaceContentsSection(
                    title = "文档",
                    type = SpaceContentType.Doc,
                    state = docState,

                    onContentClick = onContentClick,
                    onLoadMore = {
                        onLoadMoreContents(
                            SpaceContentType.Doc
                        )
                    },
                    onRefresh = {
                        onRefreshContents(
                            SpaceContentType.Doc
                        )
                    },
                )

                // Market

                spaceMarketSection(
                    state = marketState,

                    onMarketClick = onMarketClick,
                    onLoadMore = onLoadMoreMarket,
                    onRefresh = onRefreshMarket,
                )

                // Bottom safe area

                item(key = "bottom-safe-area") {
                    Spacer(
                        modifier = Modifier.windowInsetsBottomHeight(
                            WindowInsets.navigationBars
                        ),
                    )
                }
            }
        }
    }

}

private fun LazyListScope.spaceContentsSection(
    title: String,
    type: SpaceContentType,
    state: SpacePageUiState<MobileSpacePublishedItem>,

    onContentClick: (MobileSpacePublishedItem) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
) {
    if (
        state.items.isEmpty() &&
        state.isDone &&
        !state.isLoading &&
        state.errorMessage == null
    ) {
        return
    }

    val sectionKey = type.value

    item(key = "$sectionKey-header") {
        SpaceSectionTitle(
            title = title,
        )
    }

    items(
        items = state.items,

        key = {
            "$sectionKey:${it.publishId}"
        },
    ) { item ->
        SpacePublishedCard(
            item = item,

            onClick = {
                onContentClick(item)
            },
        )
    }

    if (
        state.isLoading ||
        state.isLoadingMore ||
        state.errorMessage != null ||
        !state.isDone
    ) {
        item(key = "$sectionKey-footer") {
            SpaceSectionFooter(
                state = state,
                onLoadMore = onLoadMore,
                onRefresh = onRefresh,
            )
        }
    }
}

private fun LazyListScope.spaceMarketSection(
    state: SpacePageUiState<MobileMarketCard>,

    onMarketClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
) {
    if (
        state.items.isEmpty() &&
        state.isDone &&
        !state.isLoading &&
        state.errorMessage == null
    ) {
        return
    }

    item(key = "market-header") {
        SpaceSectionTitle(
            title = "商品",
        )
    }

    items(
        items = state.items,

        key = {
            "market:${it.id}"
        },
    ) { item ->
        MarketListCard(
            item = item,

            onClick = {
                onMarketClick(item.id)
            },
        )
    }

    if (
        state.isLoading ||
        state.isLoadingMore ||
        state.errorMessage != null ||
        !state.isDone
    ) {
        item(key = "market-footer") {
            SpaceSectionFooter(
                state = state,
                onLoadMore = onLoadMore,
                onRefresh = onRefresh,
            )
        }
    }
}

@Composable
private fun SpaceSectionTitle(
    title: String,
) {
    Text(
        text = title,

        modifier = Modifier.padding(
            top = 16.dp,
            bottom = 2.dp,
        ),

        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun <T> SpaceSectionFooter(
    state: SpacePageUiState<T>,

    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when {
            state.isLoading || state.isLoadingMore -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                )
            }

            state.errorMessage != null -> {
                Text(
                    text = state.errorMessage,

                    style = MaterialTheme.typography.bodySmall,

                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )

                TextButton(
                    onClick = {
                        if (state.continueCursor != null) {
                            onLoadMore()
                        } else {
                            onRefresh()
                        }
                    },
                ) {
                    Text("重试")
                }
            }

            !state.isDone &&
                    state.continueCursor != null -> {

                TextButton(
                    onClick = onLoadMore,
                ) {
                    Text("加载更多")
                }
            }
        }
    }
}

@Composable
private fun SpaceDetailLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),

        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun SpaceDetailError(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),

        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "空间加载失败",
            style = MaterialTheme.typography.titleMedium,
        )

        Text(
            text = message,

            modifier = Modifier.padding(top = 8.dp),

            color =
                MaterialTheme.colorScheme.onSurfaceVariant,
        )

        TextButton(
            onClick = onRetry,
        ) {
            Text("重试")
        }
    }
}

@Composable
private fun SpaceDetailEmpty() {
    Column(
        modifier = Modifier.fillMaxSize(),

        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "空间不存在或不可访问",

            color =
                MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}