package top.role.android.feature.discover.topic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.role.android.core.model.topic.MobileTopicCard
import top.role.android.core.model.topic.TopicListMode
import top.role.android.feature.discover.components.TopicCard

// MARK: - Tabs

private val topicTabs = listOf(
    TopicListMode.Featured,
    TopicListMode.Following,
    TopicListMode.Latest,
)

// MARK: - Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicListScreen(
    state: TopicListUiState,
    onTopicClick: (MobileTopicCard) -> Unit,
    onLoadMore: (TopicListMode) -> Unit,
    onRetrySection: (TopicListMode) -> Unit,
) {

    var selectedTabIndex by rememberSaveable {
        mutableIntStateOf(
            topicTabs.indexOf(TopicListMode.Latest)
        )
    }

    // MARK: - Independent Scroll States

    val featuredListState = rememberLazyListState()

    val followingListState = rememberLazyListState()

    val latestListState = rememberLazyListState()

    val mode = topicTabs[selectedTabIndex]

    val section = when (mode) {
        TopicListMode.Featured -> state.featured
        TopicListMode.Following -> state.following
        TopicListMode.Latest -> state.latest
    }

    val listState = when (mode) {
        TopicListMode.Featured -> featuredListState
        TopicListMode.Following -> followingListState
        TopicListMode.Latest -> latestListState
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {

        // MARK: - Tab Bar

        PrimaryTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {

            topicTabs.forEachIndexed { index, item ->

                Tab(
                    selected = selectedTabIndex == index,
                    onClick = {
                        selectedTabIndex = index
                    },
                    text = {
                        Text(
                            text = topicTabTitle(item),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    },
                )
            }
        }

        // MARK: - Current Section

        TopicTabContent(
            mode = mode,
            section = section,
            listState = listState,
            onTopicClick = onTopicClick,
            onLoadMore = {
                onLoadMore(mode)
            },
            onRefresh = {
                onRetrySection(mode)
            },
            modifier = Modifier.weight(1f),
        )
    }
}

// MARK: - Tab Content

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicTabContent(
    mode: TopicListMode,
    section: TopicListSectionState,
    listState: LazyListState,
    onTopicClick: (MobileTopicCard) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {

    // MARK: - Pagination

    val isNearBottom by remember(listState) {

        derivedStateOf {

            val layoutInfo = listState.layoutInfo

            val lastVisibleIndex =
                layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index
                    ?: -1

            val totalItems =
                layoutInfo.totalItemsCount

            totalItems > 0 &&
                    lastVisibleIndex >= 0 &&
                    lastVisibleIndex >= totalItems - 3
        }
    }

    val canAutoLoadMore =
        section.items.isNotEmpty() &&
                !section.isLoading &&
                !section.isLoadingMore &&
                !section.isDone &&
                section.continueCursor != null &&
                section.errorMessage == null

    LaunchedEffect(
        mode,
        isNearBottom,
        canAutoLoadMore,
        section.continueCursor,
    ) {

        if (
            isNearBottom &&
            canAutoLoadMore
        ) {
            onLoadMore()
        }
    }

    // MARK: - Refresh Container

    PullToRefreshBox(
        isRefreshing =
            section.isLoading &&
                    section.items.isNotEmpty(),
        onRefresh = {

            if (
                !section.isLoading &&
                !section.isLoadingMore
            ) {
                onRefresh()
            }
        },
        modifier = modifier.fillMaxWidth(),
    ) {

        LazyColumn(
            state = listState,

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

            if (
                section.isLoading &&
                section.items.isEmpty()
            ) {

                item(
                    key = "${mode.value}:initial-loading",
                ) {

                    Box(
                        modifier = Modifier.fillParentMaxHeight(
                            fraction = 0.6f,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

            } else if (section.items.isEmpty()) {

                // MARK: - Empty / Error

                item(
                    key = "${mode.value}:empty",
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillParentMaxHeight(
                                fraction = 0.6f,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {

                        if (section.errorMessage != null) {

                            TopicSectionError(
                                message = section.errorMessage,
                                onRetry = onRefresh,
                            )

                        } else {

                            Text(
                                text = topicEmptyText(mode),
                                style = MaterialTheme
                                    .typography.bodyMedium,
                                color = MaterialTheme
                                    .colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

            } else {

                // MARK: - Topic Cards

                items(
                    items = section.items,
                    key = {
                        "${mode.value}:${it.id}"
                    },
                ) { item ->

                    TopicCard(
                        item = item,
                        onClick = {
                            onTopicClick(item)
                        },
                    )
                }

                // MARK: - Pagination Footer

                item(
                    key = "${mode.value}:footer",
                ) {

                    TopicListFooter(
                        section = section,
                        onLoadMore = onLoadMore,
                        onRefresh = onRefresh,
                    )
                }
            }
        }
    }
}

// MARK: - Pagination Footer

@Composable
private fun TopicListFooter(
    section: TopicListSectionState,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {

        when {

            section.isLoadingMore -> {

                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )

                Text(
                    text = "正在加载…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme
                        .colorScheme.onSurfaceVariant,
                )
            }

            section.errorMessage != null -> {

                Text(
                    text = section.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )

                TextButton(
                    onClick = {

                        if (
                            !section.isDone &&
                            section.continueCursor != null
                        ) {
                            onLoadMore()
                        } else {
                            onRefresh()
                        }
                    },
                    enabled = !section.isLoading,
                ) {

                    Text("重试")
                }
            }

            !section.isDone &&
                    section.continueCursor != null -> {

                TextButton(
                    onClick = onLoadMore,
                    enabled = !section.isLoading,
                ) {

                    Text(
                        text = "加载更多",
                        style = MaterialTheme
                            .typography.labelLarge,
                    )
                }
            }

            section.isDone &&
                    section.items.isNotEmpty() -> {

                Text(
                    text = "没有更多了",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme
                        .colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        vertical = 8.dp,
                    ),
                )
            }
        }
    }
}

// MARK: - Section Error

@Composable
private fun TopicSectionError(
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
            textAlign = TextAlign.Center,
        )

        TextButton(
            onClick = onRetry,
        ) {

            Text("点击重试")
        }
    }
}

// MARK: - Tab Title

private fun topicTabTitle(
    mode: TopicListMode,
): String {

    return when (mode) {

        TopicListMode.Featured -> "推荐"

        TopicListMode.Following -> "关注"

        TopicListMode.Latest -> "最新"
    }
}

// MARK: - Empty Text

private fun topicEmptyText(
    mode: TopicListMode,
): String {

    return when (mode) {

        TopicListMode.Featured -> "暂无推荐话题"

        TopicListMode.Following -> "暂无关注话题"

        TopicListMode.Latest -> "暂无最新话题"
    }
}