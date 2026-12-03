package top.role.android.feature.survey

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme

import androidx.compose.runtime.key
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import top.role.android.core.auth.AuthState
import top.role.android.core.model.engage.MobileSurveyCard
import top.role.android.core.model.survey.MobileSurveyListMode
import top.role.android.ui.auth.AuthStatusContent

@Composable
fun SurveyListScreen(
    viewModel: SurveyListViewModel,
    authState: AuthState,
    onLogin: () -> Unit,
    onRetryAuth: () -> Unit,
    onReSignIn: () -> Unit,
    onModeChange: (MobileSurveyListMode) -> Unit,
    onSurveyClick: (String) -> Unit,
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

        SurveyListContent(
            state = state,
            onModeChange = onModeChange,
            onSurveyClick = onSurveyClick,
            onLoadMore = onLoadMore,
            onRetry = onRetry,
        )
    }
}


// MARK: Survey List Content

// MARK: - Survey List Content

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurveyListContent(
    state: SurveyListUiState,
    onModeChange: (MobileSurveyListMode) -> Unit,
    onSurveyClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {

        // MARK: - Tabs

        SurveyModeTabs(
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
                                key = "survey-loading",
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
                                key = "survey-error",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),
                                    contentAlignment = Alignment.Center,
                                ) {

                                    SurveyErrorContent(
                                        message = state.errorMessage,
                                        onRetry = onRetry,
                                    )
                                }
                            }
                        }

                        // MARK: - Empty

                        state.items.isEmpty() -> {

                            item(
                                key = "survey-empty",
                            ) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f),
                                    contentAlignment = Alignment.Center,
                                ) {

                                    Text(
                                        text = when (state.mode) {

                                            MobileSurveyListMode.Featured ->
                                                "暂无推荐调查"

                                            MobileSurveyListMode.Latest ->
                                                "暂无最新调查"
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

                                SurveyListCard(
                                    item = item,
                                    onClick = {
                                        onSurveyClick(item.id)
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
                            key = "survey-footer",
                        ) {

                            SurveyListFooter(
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

private val surveyTabs = listOf(
    MobileSurveyListMode.Featured,
    MobileSurveyListMode.Latest,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurveyModeTabs(
    selectedMode: MobileSurveyListMode,
    onModeChange: (MobileSurveyListMode) -> Unit,
) {

    val selectedTabIndex =
        surveyTabs.indexOf(selectedMode)

    PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {

        surveyTabs.forEach { mode ->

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

                            MobileSurveyListMode.Featured ->
                                "推荐"

                            MobileSurveyListMode.Latest ->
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
private fun SurveyListFooter(
    state: SurveyListUiState,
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

// MARK: Survey Card

@Composable
private fun SurveyListCard(
    item: MobileSurveyCard,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            }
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
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (item.responseKind == "report") "测评" else "调查",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = "${item.responses.toInt()} 次参与",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (item.views > 0) {
                Text(
                    text = "${item.views.toInt()} 次浏览",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}


// MARK: Loading / Error

@Composable
private fun SurveyErrorContent(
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