package top.role.android.feature.main.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.platform.LocalContext

import top.role.android.core.auth.AuthState
import top.role.android.app.navigation.ContentListRoute
import top.role.android.app.navigation.DocDetailRoute
import top.role.android.app.navigation.SpaceDetailRoute
import top.role.android.app.navigation.MainDestination
import top.role.android.app.navigation.MembershipRoute
import top.role.android.app.navigation.SlideDetailRoute
import top.role.android.app.navigation.SpaceListRoute
import top.role.android.app.navigation.TopicDetailRoute
import top.role.android.app.navigation.TopicListRoute
import top.role.android.core.model.space.SpaceListMode
import top.role.android.feature.discover.DiscoverScreen
import top.role.android.feature.discover.DiscoverViewModel
import top.role.android.feature.discover.DiscoverViewModelFactory
import top.role.android.feature.discover.content.ContentListScreen
import top.role.android.feature.discover.content.ContentListViewModel
import top.role.android.feature.discover.content.ContentListViewModelFactory
import top.role.android.feature.space.list.SpaceListScreen
import top.role.android.feature.space.list.SpaceListViewModel
import top.role.android.feature.space.list.SpaceListViewModelFactory
import top.role.android.feature.discover.topic.TopicListScreen
import top.role.android.feature.discover.topic.TopicListViewModel
import top.role.android.feature.discover.topic.TopicListViewModelFactory
import top.role.android.feature.space.detail.SpaceDetailScreen
import top.role.android.feature.space.detail.SpaceDetailViewModel
import top.role.android.feature.space.detail.SpaceDetailViewModelFactory
import top.role.android.feature.slide.SlideDetailScreen
import top.role.android.feature.slide.SlideDetailViewModel
import top.role.android.feature.slide.SlideDetailViewModelFactory
import top.role.android.feature.topic.TopicDetailScreen
import top.role.android.feature.topic.TopicDetailViewModel
import top.role.android.feature.topic.TopicDetailViewModelFactory
import top.role.android.feature.membership.MembershipScreen
import top.role.android.feature.membership.MembershipViewModel
import top.role.android.feature.membership.MembershipViewModelFactory
import top.role.android.app.navigation.EntityServiceRoute
import top.role.android.app.navigation.EventDetailRoute
import top.role.android.app.navigation.MarketDetailRoute

fun NavGraphBuilder.discoverNavGraph(
    navController: NavHostController,
    dependencies: MainNavigationDependencies,
    onLogin: () -> Unit,
    onRetryAuth: () -> Unit,
    onReSignIn: () -> Unit,
) {
    /*
     * Membership
     *
     * Space / Topic / Content 的所有会员入口，
     * 最终统一只传 spaceId。
     */
    fun openMembership(spaceId: String?) {
        val normalizedSpaceId = spaceId
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return

        navController.navigate(
            MembershipRoute.create(
                spaceId = normalizedSpaceId,
            )
        )
    }

    /*
     * Discover Home
     */
    composable(route = MainDestination.Discover.route) {
        val discoverViewModel: DiscoverViewModel = viewModel(
            factory = DiscoverViewModelFactory(
                repository = dependencies.discoverRepository,
            )
        )

        LaunchedEffect(
            dependencies.authState,
            dependencies.remoteOnline,
        ) {
            if (
                dependencies.authState is AuthState.SignedIn &&
                dependencies.remoteOnline
            ) {
                discoverViewModel.start()
            } else {
                discoverViewModel.stop()
            }
        }

        DiscoverScreen(
            viewModel = discoverViewModel,
            authState = dependencies.authState,
            remoteOnline = dependencies.remoteOnline,
            onLogin = onLogin,
            onRetryAuth = onRetryAuth,
            onReSignIn = onReSignIn,
            onEntityClick = { item ->
                navController.navigate(
                    SpaceDetailRoute.create(
                        type = "space",
                        id = item.id,
                    )
                )
            },
            onTopicClick = { item ->
                if (!item.canOpen) {
                    if (item.lockReason == "member_required") {
                        openMembership(item.space.id)
                    }
                    return@DiscoverScreen
                }

                navController.navigate(
                    TopicDetailRoute.create(
                        id = item.id,
                        publishId = item.publishId,
                    )
                )
            },
            onDocClick = { item ->
                when (item.type) {
                    "doc" -> {
                        navController.navigate(
                            DocDetailRoute.create(
                                docId = item.id,
                            )
                        )
                    }

                    "slide" -> {
                        navController.navigate(
                            SlideDetailRoute.create(
                                slideId = item.id,
                            )
                        )
                    }
                }
            },
            onMoreEntities = { mode ->
                navController.navigate(
                    SpaceListRoute.create(mode = mode)
                )
            },
            onMoreTopics = {
                navController.navigate(TopicListRoute.route)
            },
            onMoreContent = {
                navController.navigate(ContentListRoute.route)
            },
        )
    }

    /*
     * Space List
     */
    composable(
        route = SpaceListRoute.route,
        arguments = listOf(
            navArgument(SpaceListRoute.modeArg) {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val mode = SpaceListMode.fromValue(
            backStackEntry.arguments?.getString(
                SpaceListRoute.modeArg
            )
        )

        val factory = remember(
            mode,
            dependencies.spaceListRepository,
        ) {
            SpaceListViewModelFactory(
                mode = mode,
                repository = dependencies.spaceListRepository,
            )
        }

        val spaceListViewModel: SpaceListViewModel = viewModel(
            key = "space-list:${mode.value}",
            factory = factory,
        )

        val spaceListState by spaceListViewModel.uiState.collectAsStateWithLifecycle()

        SpaceListScreen(
            state = spaceListState,
            onSpaceClick = { item ->
                navController.navigate(
                    SpaceDetailRoute.create(
                        type = "space",
                        id = item.id,
                    )
                )
            },
            onLoadMore = spaceListViewModel::loadMore,
            onRetry = spaceListViewModel::retry,
        )
    }

    /*
     * Topic List
     */
    composable(route = TopicListRoute.route) {
        val factory = remember(
            dependencies.topicListRepository,
        ) {
            TopicListViewModelFactory(
                repository = dependencies.topicListRepository,
            )
        }

        val topicListViewModel: TopicListViewModel = viewModel(
            key = "topic-list",
            factory = factory,
        )

        val topicListState by topicListViewModel.uiState.collectAsStateWithLifecycle()

        TopicListScreen(
            state = topicListState,
            onTopicClick = { item ->
                navController.navigate(
                    TopicDetailRoute.create(
                        id = item.id,
                        publishId = item.publishId,
                    )
                )
            },
            onLoadMore = { mode ->
                topicListViewModel.loadMore(mode = mode)
            },
            onRetrySection = { mode ->
                topicListViewModel.retrySection(mode = mode)
            },
        )
    }

    /*
     * Content List
     */
    composable(route = ContentListRoute.route) {
        val factory = remember(
            dependencies.contentListRepository,
        ) {
            ContentListViewModelFactory(
                repository = dependencies.contentListRepository,
            )
        }

        val contentListViewModel: ContentListViewModel = viewModel(
            key = "content-list",
            factory = factory,
        )

        val contentListState by contentListViewModel.uiState.collectAsStateWithLifecycle()

        ContentListScreen(
            state = contentListState,
            onContentClick = { item ->
                when (item.type) {
                    "doc" -> {
                        navController.navigate(
                            DocDetailRoute.create(
                                docId = item.id,
                            )
                        )
                    }

                    "slide" -> {
                        navController.navigate(
                            SlideDetailRoute.create(
                                slideId = item.id,
                            )
                        )
                    }
                }
            },
            onLoadMore = { type ->
                contentListViewModel.loadMore(contentType = type)
            },
            onRefresh = { contentType ->
                contentListViewModel.refresh(contentType)
            },
        )
    }

    /*
     * Membership
     */
    composable(
        route = MembershipRoute.route,
        arguments = listOf(
            navArgument(MembershipRoute.spaceIdArg) {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val spaceId = backStackEntry.arguments
            ?.getString(MembershipRoute.spaceIdArg)
            .orEmpty()

        val membershipViewModel: MembershipViewModel = viewModel(
            key = "membership:$spaceId",
            factory = MembershipViewModelFactory(
                spaceId = spaceId,
                repository = dependencies.membershipRepository,
                wechatPayLauncher = dependencies.wechatPayLauncher,
            ),
        )

        val membershipState by membershipViewModel.uiState
            .collectAsStateWithLifecycle()

        // 页面恢复时刷新微信安装状态
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            membershipViewModel.refreshWechatInstallation()
        }

        MembershipScreen(
            uiState = membershipState,
            onRetry = membershipViewModel::retry,
            onSelectPlan = membershipViewModel::selectPlan,
            onPurchase = membershipViewModel::purchase,
            onOpenSupport = navController::openSupport,
        )
    }

    /*
     * Space Detail
     *
     * 当前有两个会员入口：
     * 1. EntityHeader：开通会员 / 会员中心
     * 2. 点击 member-only Topic / Content：后端 canOpen / lockReason 拦截。
     */

    composable(
        route = SpaceDetailRoute.route,
        arguments = listOf(
            navArgument(SpaceDetailRoute.typeArg) {
                type = NavType.StringType
            },
            navArgument(SpaceDetailRoute.idArg) {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->

        val type = backStackEntry.arguments
            ?.getString(SpaceDetailRoute.typeArg)
            .orEmpty()

        val spaceId = backStackEntry.arguments
            ?.getString(SpaceDetailRoute.idArg)
            ?: return@composable

        if (type != "space") {
            return@composable
        }

        val context = LocalContext.current

        // ViewModel

        val factory = remember(
            spaceId,
            dependencies.spaceDetailRepository,
            dependencies.followRepository,
        ) {
            SpaceDetailViewModelFactory(
                spaceId = spaceId,
                repository = dependencies.spaceDetailRepository,
                followRepository = dependencies.followRepository,
            )
        }

        val spaceViewModel: SpaceDetailViewModel = viewModel(
            key = "space-detail:$spaceId",
            factory = factory,
        )

        // Detail

        val detailState by spaceViewModel
            .detailState
            .collectAsStateWithLifecycle()

        // Published Contents

        val eventState by spaceViewModel
            .eventState
            .collectAsStateWithLifecycle()

        val topicState by spaceViewModel
            .topicState
            .collectAsStateWithLifecycle()

        val slideState by spaceViewModel
            .slideState
            .collectAsStateWithLifecycle()

        val docState by spaceViewModel
            .docState
            .collectAsStateWithLifecycle()

        // Market

        val marketState by spaceViewModel
            .marketState
            .collectAsStateWithLifecycle()

        // Screen

        SpaceDetailScreen(
            detailState = detailState,

            eventState = eventState,
            topicState = topicState,
            slideState = slideState,
            docState = docState,

            marketState = marketState,

            onMembershipClick = { id ->
                openMembership(id)
            },

            onServiceClick = { id ->
                val isManager =
                    detailState.detail
                        ?.viewer
                        ?.isManager == true

                navController.navigate(
                    EntityServiceRoute.create(
                        spaceId = id,
                        isManager = isManager,
                    )
                )
            },

            onContentClick = { item ->

                // 使用后端返回的访问权限

                if (!item.viewer.canAccess) {
                    when (item.viewer.reason) {
                        "need_membership" -> {
                            openMembership(spaceId)
                        }

                        "need_login" -> {
                            onLogin()
                        }
                    }

                    return@SpaceDetailScreen
                }

                when (item.targetContent) {
                    "event" -> {
                        navController.navigate(
                            EventDetailRoute.create(
                                publishId = item.publishId,
                            )
                        )
                    }

                    "collection" -> {
                        navController.navigate(
                            TopicDetailRoute.create(
                                id = item.targetId,
                                publishId = item.publishId,
                            )
                        )
                    }

                    "slide" -> {
                        navController.navigate(
                            SlideDetailRoute.create(
                                slideId = item.targetId,
                            )
                        )
                    }

                    "doc" -> {
                        navController.navigate(
                            DocDetailRoute.create(
                                docId = item.targetId,
                            )
                        )
                    }
                }
            },

            onMarketClick = { listingId ->
                navController.navigate(
                    MarketDetailRoute.create(
                        listingId = listingId,
                    )
                )
            },

            onLoadMoreContents =
                spaceViewModel::loadMoreContents,

            onRefreshContents =
                spaceViewModel::refreshContents,

            onLoadMoreMarket =
                spaceViewModel::loadMoreMarket,

            onRefreshMarket =
                spaceViewModel::refreshMarket,

            onToggleFollow = spaceViewModel::toggleFollow,

            onRetryDetail =
                spaceViewModel::retryDetail,
        )
    }

    /*
     * Topic Detail
     *
     * 当前同样有两个会员入口：
     * 1. Topic 本身 member_required → TopicHeader Membership CTA
     * 2. Topic 内某个 Doc 被锁 → 点击 Doc 时跳 Membership
     */
    composable(
        route = TopicDetailRoute.route,
        arguments = listOf(
            navArgument(TopicDetailRoute.idArg) {
                type = NavType.StringType
            },
            navArgument(TopicDetailRoute.publishIdArg) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { backStackEntry ->
        val id = backStackEntry.arguments
            ?.getString(TopicDetailRoute.idArg)
            .orEmpty()

        val topicViewModel: TopicDetailViewModel = viewModel(
            key = "topic:$id",
            factory = TopicDetailViewModelFactory(
                topicId = id,
                repository = dependencies.topicDetailRepository,
            ),
        )

        val topicDetailState by topicViewModel.uiState.collectAsStateWithLifecycle()

        TopicDetailScreen(
            state = topicDetailState,
            onSpaceClick = {
                topicDetailState.detail?.space?.let { space ->
                    navController.navigate(
                        SpaceDetailRoute.create(
                            type = "space",
                            id = space.id,
                        )
                    )
                }
            },
            onDocClick = { doc ->
                /*
                 * Topic Doc 自己的 access guard。
                 */
                if (!doc.canOpen) {
                    if (doc.lockReason == "member_required") {
                        openMembership(
                            topicDetailState.detail?.space?.id
                        )
                    }
                    return@TopicDetailScreen
                }

                val topicId = topicDetailState.detail?.topic?.id

                navController.navigate(
                    DocDetailRoute.create(
                        docId = doc.id,
                        topicId = topicId,
                    )
                )
            },
            /*
             * Topic Header 自身的会员 CTA。
             * TopicDetailScreen 内已经限定：
             * topic.lockReason == "member_required"
             * 时才会把这个 callback 给 TopicHeader。
             */
            onMembershipClick = {
                openMembership(
                    topicDetailState.detail?.space?.id
                )
            },
        )
    }

    /*
     * Slide Detail
     */
    composable(
        route = SlideDetailRoute.route,
        arguments = listOf(
            navArgument(SlideDetailRoute.slideIdArg) {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val slideId = backStackEntry.arguments
            ?.getString(SlideDetailRoute.slideIdArg)
            .orEmpty()

        val slideViewModel: SlideDetailViewModel = viewModel(
            key = "slide:$slideId",
            factory = SlideDetailViewModelFactory(
                slideId = slideId,
                repository = dependencies.slideDetailRepository,
            ),
        )

        val slideDetailState by slideViewModel.uiState.collectAsStateWithLifecycle()

        SlideDetailScreen(
            state = slideDetailState,
            onPreviousPage = slideViewModel::goToPreviousPage,
            onNextPage = slideViewModel::goToNextPage,
            onSelectPage = slideViewModel::goToPage,
            onLoadQuestions = slideViewModel::loadQuestions,
            onSubmitQuestion = { text, onSuccess ->
                slideViewModel.submitQuestion(
                    text = text,
                    onSuccess = onSuccess,
                )
            },
            onMarkQuestionAnswered = slideViewModel::markQuestionAnswered,
            onHideQuestion = slideViewModel::hideQuestion,
            onClearQuestionSubmitError = slideViewModel::clearQuestionSubmitError,
            onClearQuestionActionError = slideViewModel::clearQuestionActionError,
            onRetry = slideViewModel::retry,
        )

    }
}