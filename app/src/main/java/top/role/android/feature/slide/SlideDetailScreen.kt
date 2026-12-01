package top.role.android.feature.slide

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.QuestionAnswer

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.launch

import top.role.android.feature.slide.components.SlideContinuousReader
import top.role.android.feature.slide.components.SlideLandscapeReader
import top.role.android.feature.slide.components.estimateSlidePageIndex
import top.role.android.feature.slide.components.resolveSlideQuestionPages
import top.role.android.feature.slide.qa.SlideAskSheet


// MARK: - Slide Detail Screen

@Suppress("UNUSED_PARAMETER")
@Composable
fun SlideDetailScreen(
    state: SlideDetailUiState,

    // 暂时保留，兼容现有导航调用。
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,

    onSelectPage: (Int) -> Unit,

    onLoadQuestions: () -> Unit,

    onSubmitQuestion: (
        text: String,
        onSuccess: () -> Unit,
    ) -> Unit,

    onMarkQuestionAnswered: (String) -> Unit,
    onHideQuestion: (String) -> Unit,

    onClearQuestionSubmitError: () -> Unit,
    onClearQuestionActionError: () -> Unit,

    onRetry: () -> Unit,
) {

    // MARK: Question Sheet State

    var showAskSheet by remember {
        mutableStateOf(false)
    }

    var candidatePageIndices by remember {
        mutableStateOf(emptyList<Int>())
    }

    var pendingQuestionPage by remember {
        mutableStateOf<Int?>(null)
    }

    // MARK: Prepare Question Page

    /*
     * 等待 ViewModel 确认提问目标页码，
     * 再打开问题面板。
     *
     * 避免 Sheet 首次加载上一页的问题。
     */
    LaunchedEffect(
        pendingQuestionPage,
        state.currentPageIndex,
        state.pageCount,
    ) {

        val target = pendingQuestionPage
            ?: return@LaunchedEffect

        if (target !in 0 until state.pageCount) {
            pendingQuestionPage = null
            return@LaunchedEffect
        }

        if (state.currentPageIndex == target) {

            pendingQuestionPage = null
            showAskSheet = true
        }
    }

    // MARK: Detail Content

    when {

        state.isLoading -> {
            SlideDetailLoading()
        }

        state.isUnavailable -> {
            SlideDetailUnavailable()
        }

        state.errorMessage != null -> {
            SlideDetailError(
                message = state.errorMessage,
                onRetry = onRetry,
            )
        }

        state.detail != null -> {

            SlideDetailContent(
                state = state,

                onOpenQuestions = { estimatedIndex ->

                    if (
                        state.pageCount > 0 &&
                        !state.submittingQuestion &&
                        state.questionActionId == null
                    ) {

                        val target = estimatedIndex.coerceIn(
                            0,
                            state.pageCount - 1,
                        )

                        // 固定本次提问的候选页码范围。

                        candidatePageIndices =
                            resolveSlideQuestionPages(
                                estimatedPageIndex = target,
                                pageCount = state.pageCount,
                            )

                        onClearQuestionSubmitError()
                        onClearQuestionActionError()

                        // 等待 ViewModel 更新目标页码。

                        pendingQuestionPage = target

                        onSelectPage(target)
                    }
                },
            )
        }
    }

    // MARK: Question Sheet

    if (
        showAskSheet &&
        state.detail != null &&
        state.pageCount > 0
    ) {

        SlideAskSheet(
            slideTitle = state.detail.slide.title,

            pageIndex = state.currentPageIndex,
            pageCount = state.pageCount,

            candidatePageIndices = candidatePageIndices,
            onSelectPage = onSelectPage,

            isOwner = state.isOwner,

            questions = if (state.isOwner) {
                state.presenterQuestions
            } else {
                state.questions
            },

            questionsLoading = state.questionsLoading,
            questionsError = state.questionsError,

            submitting = state.submittingQuestion,
            submitError = state.questionSubmitError,

            questionActionId = state.questionActionId,
            questionActionError = state.questionActionError,

            onDismiss = {

                if (
                    !state.submittingQuestion &&
                    state.questionActionId == null
                ) {
                    showAskSheet = false
                }
            },

            onRefresh = {
                onLoadQuestions()
            },

            onSubmit = { text ->

                onSubmitQuestion(text) {
                    showAskSheet = false
                }
            },

            onMarkAnswered = { questionId ->
                onMarkQuestionAnswered(questionId)
            },

            onHide = { questionId ->
                onHideQuestion(questionId)
            },
        )
    }
}


// MARK: - Slide Detail Content

@Composable
private fun SlideDetailContent(
    state: SlideDetailUiState,
    onOpenQuestions: (Int) -> Unit,
) {

    val detail = state.detail ?: return

    // MARK: Portrait Reading State

    val listState = rememberLazyListState()

    val scope = rememberCoroutineScope()

    // MARK: Landscape State

    var showLandscape by remember {
        mutableStateOf(false)
    }

    var landscapeInitialPageIndex by remember {
        mutableStateOf(0)
    }

    // MARK: Estimated Reading Page

    val estimatedPageIndex by remember(
        listState,
        state.pageCount,
    ) {

        derivedStateOf {

            listState.estimateSlidePageIndex(
                pageCount = state.pageCount,
            )
        }
    }

    // MARK: Landscape Reader

    /*
     * 横屏仅负责阅读。
     *
     * 不显示标题、简介、页码导航和提问入口。
     *
     * 竖屏 listState 保留在当前 Composition 中，
     * 退出横屏时恢复原来的阅读位置。
     */
    if (showLandscape) {

        SlideLandscapeReader(
            slide = detail.slide,

            pages = state.pages,

            initialPageIndex = landscapeInitialPageIndex,

            onExit = {
                showLandscape = false
            },
        )

        return
    }

    // MARK: Portrait Reader

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.background
            ),
    ) {

        // MARK: Reading Toolbar

        SlideReadingToolbar(
            pageIndex = estimatedPageIndex,

            pageCount = state.pageCount,

            canAsk = state.canAsk,

            isOwner = state.isOwner,

            interactionEnabled =
                !state.submittingQuestion &&
                        state.questionActionId == null,

            onSelectPage = { index ->

                if (index in state.pages.indices) {

                    scope.launch {

                        /*
                         * LazyColumn 第 0 项是 Header。
                         *
                         * Slide 页面从第 1 项开始。
                         */
                        listState.scrollToItem(
                            index = index + 1,
                        )
                    }
                }
            },

            onOpenQuestions = {

                onOpenQuestions(
                    listState.estimateSlidePageIndex(
                        pageCount = state.pageCount,
                    )
                )
            },

            onOpenLandscape = {

                landscapeInitialPageIndex =
                    listState.estimateSlidePageIndex(
                        pageCount = state.pageCount,
                    )

                showLandscape = true
            },
        )

        HorizontalDivider()

        // MARK: Continuous Reader

        SlideContinuousReader(
            slide = detail.slide,

            pages = state.pages,

            listState = listState,

            modifier = Modifier.weight(1f),

            header = {

                item(
                    key = "slide-header",
                ) {

                    SlideReadingHeader(
                        title = detail.slide.title,
                        description = detail.slide.description,
                    )
                }
            },
        )
    }
}


// MARK: - Reading Header

@Composable
private fun SlideReadingHeader(
    title: String,
    description: String?,
) {

    Column(
        modifier = Modifier.fillMaxWidth(),

        verticalArrangement =
            Arrangement.spacedBy(6.dp),
    ) {

        Text(
            text = title,

            style = MaterialTheme.typography.titleLarge,

            fontWeight = FontWeight.SemiBold,

            color = MaterialTheme.colorScheme.onBackground,
        )

        description
            ?.takeIf { it.isNotBlank() }
            ?.let { text ->

                Text(
                    text = text,

                    style = MaterialTheme.typography.bodyMedium,

                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
    }
}


// MARK: - Reading Toolbar

@Composable
private fun SlideReadingToolbar(
    pageIndex: Int,
    pageCount: Int,

    canAsk: Boolean,
    isOwner: Boolean,

    interactionEnabled: Boolean,

    onSelectPage: (Int) -> Unit,
    onOpenQuestions: () -> Unit,
    onOpenLandscape: () -> Unit,
) {

    var showPageMenu by remember {
        mutableStateOf(false)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),

        verticalAlignment = Alignment.CenterVertically,
    ) {

        // MARK: Page Navigation

        Box {

            TextButton(
                enabled = pageCount > 0,

                onClick = {
                    showPageMenu = true
                },
            ) {

                Text(
                    text = if (pageCount > 0) {
                        "${pageIndex + 1} / $pageCount"
                    } else {
                        "0 / 0"
                    },
                )

                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,

                    contentDescription = "选择页面",
                )
            }

            DropdownMenu(
                expanded = showPageMenu,

                onDismissRequest = {
                    showPageMenu = false
                },
            ) {

                repeat(pageCount) { index ->

                    DropdownMenuItem(

                        text = {

                            Text(
                                text = "第 ${index + 1} 页",

                                color = if (index == pageIndex) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },

                        onClick = {

                            showPageMenu = false

                            onSelectPage(index)
                        },
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier.weight(1f),
        )

        // MARK: Questions

        /*
         * 普通用户需要 canAsk 权限。
         *
         * Owner / Presenter 即使 canAsk=false，
         * 也可以进入现场问题面板。
         */
        if (canAsk || isOwner) {

            IconButton(
                enabled =
                    pageCount > 0 &&
                            interactionEnabled,

                onClick = onOpenQuestions,
            ) {

                Icon(
                    imageVector = if (isOwner) {
                        Icons.Outlined.QuestionAnswer
                    } else {
                        Icons.Outlined.ChatBubbleOutline
                    },

                    contentDescription = if (isOwner) {
                        "现场提问"
                    } else {
                        "在线提问"
                    },
                )
            }
        }

        // MARK: Landscape

        IconButton(
            enabled = pageCount > 0,

            onClick = onOpenLandscape,
        ) {

            Icon(
                imageVector = Icons.Outlined.Fullscreen,

                contentDescription = "横屏阅读",
            )
        }
    }
}


// MARK: - Loading

@Composable
private fun SlideDetailLoading() {

    Box(
        modifier = Modifier.fillMaxSize(),

        contentAlignment = Alignment.Center,
    ) {

        CircularProgressIndicator()
    }
}


// MARK: - Unavailable

@Composable
private fun SlideDetailUnavailable() {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),

        contentAlignment = Alignment.Center,
    ) {

        Text(
            text = "演示暂不可查看",

            textAlign = TextAlign.Center,

            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}


// MARK: - Error

@Composable
private fun SlideDetailError(
    message: String,
    onRetry: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.Center,
    ) {

        Text(
            text = "演示加载失败",

            style = MaterialTheme.typography.titleMedium,
        )

        Text(
            text = message,

            modifier = Modifier.padding(top = 8.dp),

            style = MaterialTheme.typography.bodyMedium,

            color = MaterialTheme.colorScheme.onSurfaceVariant,

            textAlign = TextAlign.Center,
        )

        Text(
            text = "点击重试",

            modifier = Modifier
                .padding(top = 16.dp)
                .clickable(onClick = onRetry),

            style = MaterialTheme.typography.labelLarge,

            color = MaterialTheme.colorScheme.primary,
        )
    }
}