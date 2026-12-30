package top.role.android.app

import android.util.Log

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.time.Duration.Companion.milliseconds

import top.role.android.core.auth.AuthState

import top.role.android.app.navigation.InAppBrowserRoute
import top.role.android.feature.auth.SignInScreen
import top.role.android.feature.auth.SignInViewModel
import top.role.android.feature.auth.SignInViewModelFactory
import top.role.android.feature.main.MainScreen
import top.role.android.feature.main.navigation.inAppBrowserNavGraph

// Notification
import top.role.android.core.notification.NotificationInbox
import top.role.android.core.notification.installation.InstallationCoordinator
import top.role.android.core.notification.installation.InstallationLifecycle
import top.role.android.feature.main.navigation.ContentEngagementDependencies


@OptIn(FlowPreview::class)
@Composable
fun AppRoot(
    appContainer: AppContainer,
    appPreferencesViewModel: AppPreferencesViewModel,
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // MARK: - Session

    val sessionViewModel: AppSessionViewModel = viewModel(
        factory = AppSessionViewModelFactory(
            context = context.applicationContext,
            sessionStorage = appContainer.sessionStorage,
            convexClient = appContainer.convexClient,
            authRepository = appContainer.authRepository,
            localRoomRepository = appContainer.localRoomRepository,
        ),
    )

    val authState by sessionViewModel
        .authState
        .collectAsStateWithLifecycle()

    val activeLocalRoom by sessionViewModel
        .activeLocalRoom
        .collectAsStateWithLifecycle()

    // MARK: - Notification

    val pendingNotification by NotificationInbox
        .pending
        .collectAsStateWithLifecycle()

    var showRemoteSignIn by rememberSaveable {
        mutableStateOf(false)
    }

    // MARK: - Preferences

    val appearance by appPreferencesViewModel
        .appearance
        .collectAsStateWithLifecycle()

    val weekStart by appPreferencesViewModel
        .weekStart
        .collectAsStateWithLifecycle()

    val docReadingPreset by appPreferencesViewModel
        .docReadingPreset
        .collectAsStateWithLifecycle()

    val hasAcceptedAuthAgreement by appPreferencesViewModel
        .hasAcceptedAuthAgreement
        .collectAsStateWithLifecycle()


    // MARK: - Network

    val isOnline by appContainer
        .networkMonitor
        .isOnline
        .collectAsStateWithLifecycle(
            initialValue = false,
        )

    val currentIsOnline by rememberUpdatedState(isOnline)

    // MARK: - Notification Installation

    val installationBinding =
        when (authState) {

            is AuthState.SignedIn ->
                InstallationCoordinator.Binding.BIND

            AuthState.Loading,
            is AuthState.NeedVerify ->
                InstallationCoordinator.Binding.KEEP

            AuthState.SignedOut,
            is AuthState.RequireLogin,
            is AuthState.AccountUnavailable ->
                InstallationCoordinator.Binding.UNBIND
        }

    InstallationLifecycle(
        coordinator = appContainer.installationCoordinator,
        remoteOnline = isOnline,
        binding = installationBinding,
        authenticatedUserId = (authState as? AuthState.SignedIn)?.userId,
    )

    // MARK: - Sync Requests

    /*
     * 只作为同步调度信号。
     *
     * Note 的实际内容、Revision、Snapshot、
     * Lifecycle Operation 等状态仍然以数据库为准。
     */

    val syncRequestVersion = remember {
        MutableStateFlow(0L)
    }

    suspend fun restoreAuthAndRequestSync(): Boolean {

        if (!currentIsOnline) {
            return false
        }

        return try {

            val userId =
                sessionViewModel.checkSessionOnForeground()

            if (userId != null) {

                syncRequestVersion.update {
                    it + 1
                }

                true

            } else {
                false
            }

        } catch (error: CancellationException) {

            throw error

        } catch (error: Exception) {

            Log.e(
                "AppSession",
                "Session recovery failed",
                error,
            )

            false
        }
    }


    // MARK: - Network Recovery

    LaunchedEffect(isOnline) {

        if (!isOnline) {
            return@LaunchedEffect
        }

        restoreAuthAndRequestSync()
    }


    // MARK: - Foreground Session Check

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(
        lifecycleOwner,
        sessionViewModel,
    ) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_START) {

                scope.launch {

                    restoreAuthAndRequestSync()
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {

            lifecycleOwner.lifecycle.removeObserver(
                observer,
            )
        }
    }


    // MARK: - Remote Sign In State

    LaunchedEffect(authState) {

        if (
            showRemoteSignIn &&
            authState is AuthState.SignedIn
        ) {
            showRemoteSignIn = false
        }
    }


    // MARK: - Local Room Initialization

    /*
     * Local Room 是本地业务数据的归属空间。
     *
     * Guest Room 不需要远端身份。
     * User Room 即使暂时离线或认证失效，
     * 仍然可以使用其本地数据。
     */

    val room = activeLocalRoom

    if (room == null) {

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        return
    }

    val resolvedLocalRoomId = room.localRoomId

    var guestRoomId by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(Unit) {
        guestRoomId =
            appContainer.localRoomRepository
                .getOrCreateGuestRoom()
                .localRoomId
    }

    // MARK: - Remote Identity

    /*
     * localRoomId:
     * 本地数据库的独立空间 ID。
     *
     * localOwnerUserId:
     * 当前 Local Room 对应的远端账户 ID。
     *
     * remoteUserId:
     * 当前已通过认证的远端账户 ID。
     */

    val localOwnerUserId = room.remoteUserId

    val remoteUserId =
        (authState as? AuthState.SignedIn)?.userId

    val canSync =
        isOnline &&
                localOwnerUserId != null &&
                remoteUserId != null &&
                localOwnerUserId == remoteUserId


    // MARK: - Note Image Sync

    LaunchedEffect(
        resolvedLocalRoomId,
        localOwnerUserId,
        remoteUserId,
        canSync,
    ) {

        if (!canSync) {
            return@LaunchedEffect
        }

        val ownerUserId =
            localOwnerUserId ?: return@LaunchedEffect

        val imageService = appContainer.noteImageService

        // MARK: - Identity Check

        suspend fun canProcessImages(): Boolean {

            val storedSession =
                appContainer.sessionStorage.session.first()

            val currentRoom =
                sessionViewModel.activeLocalRoom.value

            val currentAuth =
                sessionViewModel.authState.value
                        as? AuthState.SignedIn

            return currentIsOnline &&
                    storedSession != null &&
                    !storedSession.isExpired &&
                    storedSession.userId == ownerUserId &&
                    currentRoom?.localRoomId == resolvedLocalRoomId &&
                    currentRoom.remoteUserId == ownerUserId &&
                    currentAuth?.userId == ownerUserId
        }

        // MARK: - Execute Image Tasks

        suspend fun executeImageTasks(
            includeFailed: Boolean,
        ) {
            try {

                if (!canProcessImages()) {
                    Log.d(
                        "NoteImageSync",
                        "Image processing skipped",
                    )
                    return
                }

                Log.d(
                    "NoteImageSync",
                    "Processing room: $resolvedLocalRoomId",
                )

                imageService.uploadPendingByRoom(
                    localRoomId = resolvedLocalRoomId,
                    includeFailed = includeFailed,
                    canContinue = {
                        canProcessImages()
                    },
                )

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                Log.e(
                    "NoteImageSync",
                    "Image processing failed",
                    error,
                )
            }
        }

        // MARK: - Recover Interrupted Uploads

        imageService.recoverInterruptedUploads(
            localRoomId = resolvedLocalRoomId,
        )

        // MARK: - Local Image Requests

        val imageRequests =
            appContainer.localNoteImageRepository
                .observePendingImagesByRoom(
                    localRoomId = resolvedLocalRoomId,
                )
                .map { images ->
                    images.map { image ->
                        Triple(
                            image.localImageId,
                            image.uploadState,
                            image.updatedAt,
                        )
                    }
                }
                .distinctUntilChanged()
                .filter { it.isNotEmpty() }
                .debounce(500.milliseconds)
                .map { false }

        // MARK: - Explicit Recovery Requests

        val explicitImageRequests =
            syncRequestVersion.map { true }

        // MARK: - Unified Requests

        merge(
            imageRequests,
            explicitImageRequests,
        ).collect { includeFailed ->

            executeImageTasks(
                includeFailed = includeFailed,
            )
        }
    }

    // MARK: - Note Sync

    LaunchedEffect(
        resolvedLocalRoomId,
        localOwnerUserId,
        remoteUserId,
        canSync,
    ) {

        if (!canSync) {
            return@LaunchedEffect
        }

        val ownerUserId =
            localOwnerUserId ?: return@LaunchedEffect


        // MARK: Execute Sync

        suspend fun executeSync() {

            /*
             * 每次真正执行之前重新检查身份。
             *
             * 避免直接使用已经过期的 Compose 状态。
             */

            val currentRoom =
                sessionViewModel.activeLocalRoom.value

            val currentAuth =
                sessionViewModel.authState.value
                        as? AuthState.SignedIn

            if (
                currentRoom?.localRoomId != resolvedLocalRoomId ||
                currentRoom.remoteUserId != ownerUserId ||
                currentAuth?.userId != ownerUserId ||
                !currentIsOnline
            ) {
                return
            }

            try {

                val storedSession =
                    appContainer.sessionStorage.session.first()

                if (storedSession?.userId != ownerUserId) {
                    return
                }

                // 再次确认 Room 与认证没有在挂起期间变化。

                if (
                    sessionViewModel.activeLocalRoom.value
                        ?.localRoomId != resolvedLocalRoomId ||
                    (
                            sessionViewModel.authState.value
                                    as? AuthState.SignedIn
                            )?.userId != ownerUserId ||
                    !currentIsOnline
                ) {
                    return
                }

                appContainer.noteSyncEngine.syncRoom(
                    localRoomId = resolvedLocalRoomId,
                    localOwnerUserId = ownerUserId,
                )

                Log.d(
                    "NoteSync",
                    "Room sync completed: $resolvedLocalRoomId",
                )

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                Log.e(
                    "NoteSync",
                    "Room sync failed",
                    error,
                )
            }
        }


        // MARK: Local Revision Requests

        val revisionRequests =
            appContainer.localNoteRepository
                .observeLocalRevisions(
                    localRoomId = resolvedLocalRoomId,
                )
                .debounce(1_500.milliseconds)
                .map { Unit }


        // MARK: Explicit Requests

        val explicitRequests =
            syncRequestVersion
                .drop(1)
                .map { Unit }


        // MARK: Unified Requests

        merge(
            revisionRequests,
            explicitRequests,
        ).collect {

            executeSync()
        }
    }


    // MARK: - Main Content

    if (showRemoteSignIn) {

        SignedOutContent(
            appContainer = appContainer,

            hasAcceptedAuthAgreement =
                hasAcceptedAuthAgreement,

            onAcceptAuthAgreement =
                appPreferencesViewModel::acceptAuthAgreement,

            onContinueToDay = {

                showRemoteSignIn = false
            },
        )

    } else {

        /*
         * Room 变化时重新建立 MainScreen 的 Composition。
         *
         * 避免继续复用上一个 Room 的导航状态、
         * 页面状态及本地业务数据订阅。
         */

        key(resolvedLocalRoomId) {

            MainScreen(

                // MARK: Identity

                activeLocalRoomId = resolvedLocalRoomId,

                authState = authState,

                remoteOnline = isOnline,

                // MARK: Notification

                pendingNotification = pendingNotification,

                onNotificationConsumed = { notificationId ->
                    NotificationInbox.consume(notificationId)
                },

                // MARK: Note

                guestRoomId = guestRoomId,

                localNoteRepository =
                    appContainer.localNoteRepository,

                noteLifecycleOperationService =
                    appContainer.noteLifecycleOperationService,

                noteAiRemoteDataSource =
                    appContainer.noteAiRemoteDataSource,

                noteImageService =
                    appContainer.noteImageService,

                imageRepository =
                    appContainer.imageRepository,


                // MARK: Discover

                discoverRepository =
                    appContainer.discoverRepository,

                spaceListRepository =
                    appContainer.spaceListRepository,

                topicListRepository =
                    appContainer.topicListRepository,

                contentListRepository =
                    appContainer.contentListRepository,

                spaceDetailRepository =
                    appContainer.spaceDetailRepository,

                followRepository =
                    appContainer.followRepository,

                eventDetailRepository=
                    appContainer.eventDetailRepository,

                topicDetailRepository =
                    appContainer.topicDetailRepository,

                docDetailRepository =
                    appContainer.docDetailRepository,

                slideDetailRepository =
                    appContainer.slideDetailRepository,

                contentEngagementDependencies =
                    ContentEngagementDependencies(
                        interactionRepository =
                            appContainer.contentInteractionRepository,

                        reportRepository =
                            appContainer.contentReportRepository,

                        blockRepository =
                            appContainer.contentBlockRepository,

                        rewardRepository =
                            appContainer.contentRewardRepository,

                        commentRepository =
                            appContainer.contentCommentRepository,
                    ),


                // MARK: Chat

                chatConversationListRepository =
                    appContainer.chatConversationListRepository,

                chatConversationRepository =
                    appContainer.chatConversationRepository,

                chatImagePreviewRepository =
                    appContainer.chatImagePreviewRepository,

                chatFriendsRepository =
                    appContainer.chatFriendsRepository,

                chatGroupRepository =
                    appContainer.chatGroupRepository,


                // MARK: Engage

                surveyListRepository =
                    appContainer.surveyListRepository,

                surveyDetailRepository =
                    appContainer.surveyDetailRepository,

                bountyListRepository =
                    appContainer.bountyListRepository,

                bountyDetailRepository =
                    appContainer.bountyDetailRepository,


                // MARK: Market

                marketListRepository =
                    appContainer.marketListRepository,

                marketDetailRepository =
                    appContainer.marketDetailRepository,

                marketOrderListRepository =
                    appContainer.marketOrderListRepository,

                marketOrderDetailRepository =
                    appContainer.marketOrderDetailRepository,


                // MARK: Membership

                membershipRepository =
                    appContainer.membershipRepository,

                wechatPayLauncher =
                    appContainer.wechatPayLauncher,


                // MARK: Account

                accountRepository =
                    appContainer.accountRepository,

                accountPasswordRepository =
                    appContainer.accountPasswordRepository,

                creditsRepository =
                    appContainer.creditsRepository,


                // MARK: Other Features

                bannerRepository =
                    appContainer.bannerRepository,

                entityServiceRepository =
                    appContainer.entityServiceRepository,

                contentPickerRepository =
                    appContainer.contentPickerRepository,

                assetRepository =
                    appContainer.assetRepository,

                assetUploadService =
                    appContainer.assetUploadService,

                pdfDocumentLoader =
                    appContainer.pdfDocumentLoader,


                // MARK: Preferences

                appearance = appearance,

                weekStart = weekStart,

                docReadingPreset = docReadingPreset,

                onAppearanceChange =
                    appPreferencesViewModel::setAppearance,

                onWeekStartChange =
                    appPreferencesViewModel::setWeekStart,

                onDocReadingPresetChange =
                    appPreferencesViewModel::setDocReadingPreset,

                // MARK: Authentication Actions

                onLogin = {

                    showRemoteSignIn = true
                },

                onRetryAuth = {

                    scope.launch {

                        restoreAuthAndRequestSync()
                    }
                },

                onRestoreAuth = {

                    restoreAuthAndRequestSync()
                },

                onReSignIn = {

                    sessionViewModel.signOut(
                        onComplete = {
                            showRemoteSignIn = true
                        },
                    )
                },

                onSignOut = {

                    sessionViewModel.signOut()
                },
            )
        }
    }
}


// MARK: - Signed Out Content

@Composable
private fun SignedOutContent(
    appContainer: AppContainer,
    hasAcceptedAuthAgreement: Boolean,
    onAcceptAuthAgreement: () -> Unit,
    onContinueToDay: () -> Unit,
) {

    val signInViewModel: SignInViewModel = viewModel(
        factory = SignInViewModelFactory(
            authRepository = appContainer.authRepository,
            sessionStorage = appContainer.sessionStorage,
        ),
    )

    val state by signInViewModel
        .uiState
        .collectAsStateWithLifecycle()

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "sign_in",
    ) {

        composable(
            route = "sign_in",
        ) {

            SignInScreen(

                state = state,

                hasAcceptedAgreement =
                    hasAcceptedAuthAgreement,

                onAcceptAgreement =
                    onAcceptAuthAgreement,

                onPhoneChange =
                    signInViewModel::updatePhone,

                onCodeChange =
                    signInViewModel::updateCode,

                onPasswordChange =
                    signInViewModel::updatePassword,

                onSendOtp =
                    signInViewModel::sendOtp,

                onSignIn =
                    signInViewModel::verifyAndSignIn,

                onPasswordSignIn =
                    signInViewModel::signInWithPassword,

                onBackToPhone =
                    signInViewModel::backToPhone,

                onOpenTerms = {

                    navController.navigate(
                        InAppBrowserRoute.create(
                            title = "用户协议",
                            url = "https://role.top/home/term",
                        ),
                    )
                },

                onOpenPrivacy = {

                    navController.navigate(
                        InAppBrowserRoute.create(
                            title = "隐私政策",
                            url = "https://role.top/home/privacy",
                        ),
                    )
                },

                onContinueToDay =
                    onContinueToDay,
            )
        }

        // MARK: In-App Browser

        inAppBrowserNavGraph(
            navController = navController,
        )
    }
}