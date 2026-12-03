package top.role.android.feature.discover.content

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

import top.role.android.core.model.content.MobileContentCard
import top.role.android.core.model.content.MobileContentType
import top.role.android.feature.discover.components.ContentCard

// MARK: - Tabs

private val contentTabs = listOf(
    MobileContentType.Doc,
    MobileContentType.Slide,
)

// MARK: - Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentListScreen(
    state: ContentListUiState,
    onContentClick: (MobileContentCard) -> Unit,
    onLoadMore: (MobileContentType) -> Unit,
    onRefresh: (MobileContentType) -> Unit,
) {

    var selectedTabIndex by rememberSaveable {
        mutableIntStateOf(
            contentTabs.indexOf(MobileContentType.Doc)
        )
    }

    // MARK: - Independent Scroll States

    val docListState = rememberLazyListState()

    val slideListState = rememberLazyListState()

    val contentType = contentTabs[selectedTabIndex]

    val listState = when (contentType) {
        MobileContentType.Doc -> docListState
        MobileContentType.Slide -> slideListState
    }

    // MARK: - Current Content State

    val items = when (contentType) {
        MobileContentType.Doc -> state.docs
        MobileContentType.Slide -> state.slides
    }

    val isLoading = when (contentType) {
        MobileContentType.Doc -> state.isLoadingDocs
        MobileContentType.Slide -> state.isLoadingSlides
    }

    val isLoadingMore = when (contentType) {
        MobileContentType.Doc -> state.isLoadingMoreDocs
        MobileContentType.Slide -> state.isLoadingMoreSlides
    }

    val isDone = when (contentType) {
        MobileContentType.Doc -> state.docsDone
        MobileContentType.Slide -> state.slidesDone
    }

    val hasNextPage = when (contentType) {
        MobileContentType.Doc -> state.canLoadMoreDocs
        MobileContentType.Slide -> state.canLoadMoreSlides
    }

    val errorMessage = when (contentType) {

        MobileContentType.Doc ->
            state.docFeatured.errorMessage
                ?: state.docLatest.errorMessage

        MobileContentType.Slide ->
            state.slideFeatured.errorMessage
                ?: state.slideLatest.errorMessage
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {

        // MARK: - Tab Bar

        PrimaryTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {

            contentTabs.forEachIndexed { index, type ->

                Tab(
                    selected = selectedTabIndex == index,
                    onClick = {
                        selectedTabIndex = index
                    },
                    text = {

                        Text(
                            text = contentTabTitle(type),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    },
                )
            }
        }

        // MARK: - Current Tab

        ContentTabContent(
            contentType = contentType,
            items = items,
            listState = listState,
            isLoading = isLoading,
            isLoadingMore = isLoadingMore,
            isDone = isDone,
            hasNextPage = hasNextPage,
            errorMessage = errorMessage,
            onContentClick = onContentClick,
            onLoadMore = {
                onLoadMore(contentType)
            },
            onRefresh = {
                onRefresh(contentType)
            },
            modifier = Modifier.weight(1f),
        )
    }
}

// MARK: - Tab Content

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContentTabContent(
    contentType: MobileContentType,
    items: List<MobileContentCard>,
    listState: LazyListState,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    isDone: Boolean,
    hasNextPage: Boolean,
    errorMessage: String?,
    onContentClick: (MobileContentCard) -> Unit,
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
        items.isNotEmpty() &&
                !isLoading &&
                !isLoadingMore &&
                hasNextPage &&
                errorMessage == null

    LaunchedEffect(
        contentType,
        isNearBottom,
        canAutoLoadMore,
        items.size,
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
            isLoading && items.isNotEmpty(),

        onRefresh = {

            if (
                !isLoading &&
                !isLoadingMore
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
                isLoading &&
                items.isEmpty()
            ) {

                item(
                    key = "${contentType.value}:loading",
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillParentMaxHeight(
                                fraction = 0.6f,
                            ),

                        contentAlignment = Alignment.Center,
                    ) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

            } else if (items.isEmpty()) {

                // MARK: - Empty / Error

                item(
                    key = "${contentType.value}:empty",
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillParentMaxHeight(
                                fraction = 0.6f,
                            ),

                        contentAlignment = Alignment.Center,
                    ) {

                        if (errorMessage != null) {

                            ContentSectionError(
                                message = errorMessage,
                                onRetry = onRefresh,
                            )

                        } else {

                            Text(
                                text = contentEmptyText(contentType),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // 即使当前列表为空，
                // 如果后端仍有 Cursor，保留加载更多入口。

                if (
                    hasNextPage &&
                    errorMessage == null
                ) {

                    item(
                        key = "${contentType.value}:empty-footer",
                    ) {

                        ContentListFooter(
                            isLoading = isLoading,
                            isLoadingMore = isLoadingMore,
                            isDone = isDone,
                            hasNextPage = hasNextPage,
                            errorMessage = null,
                            onLoadMore = onLoadMore,
                            onRefresh = onRefresh,
                        )
                    }
                }

            } else {

                // MARK: - Content Cards

                items(
                    items = items,
                    key = {
                        "${contentType.value}:${it.id}"
                    },
                ) { item ->

                    ContentCard(
                        item = item,
                        onClick = {
                            onContentClick(item)
                        },
                    )
                }

                // MARK: - Pagination Footer

                item(
                    key = "${contentType.value}:footer",
                ) {

                    ContentListFooter(
                        isLoading = isLoading,
                        isLoadingMore = isLoadingMore,
                        isDone = isDone,
                        hasNextPage = hasNextPage,
                        errorMessage = errorMessage,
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
private fun ContentListFooter(
    isLoading: Boolean,
    isLoadingMore: Boolean,
    isDone: Boolean,
    hasNextPage: Boolean,
    errorMessage: String?,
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

            isLoading -> Unit

            isLoadingMore -> {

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

            errorMessage != null -> {

                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )

                TextButton(
                    onClick = onRefresh,
                ) {

                    Text("重新刷新")
                }

                if (hasNextPage) {

                    TextButton(
                        onClick = onLoadMore,
                    ) {

                        Text("继续加载更多")
                    }
                }
            }

            hasNextPage -> {

                TextButton(
                    onClick = onLoadMore,
                ) {

                    Text(
                        text = "加载更多",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            isDone -> {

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

// MARK: - Section Error

@Composable
private fun ContentSectionError(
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

private fun contentTabTitle(
    contentType: MobileContentType,
): String {

    return when (contentType) {

        MobileContentType.Doc -> "创作"

        MobileContentType.Slide -> "演示"
    }
}

// MARK: - Empty Text

private fun contentEmptyText(
    contentType: MobileContentType,
): String {

    return when (contentType) {

        MobileContentType.Doc -> "暂无文档"

        MobileContentType.Slide -> "暂无演示文稿"
    }
}