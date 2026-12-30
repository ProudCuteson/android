package top.role.android.app

import android.content.Context
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

// Auth & Session
import top.role.android.core.auth.AuthRepository
import top.role.android.core.storage.SessionStorage

// Convex
import top.role.android.core.convex.ConvexConfig
import top.role.android.core.convex.ConvexMobileClient

// Network
import top.role.android.core.network.ApiConfig
import top.role.android.core.network.auth.AuthApi
import top.role.android.core.network.AppHttpClient
import top.role.android.core.network.NetworkMonitor

// Notification
import top.role.android.core.notification.installation.InstallationStore
import top.role.android.core.notification.installation.InstallationRepository
import top.role.android.core.notification.installation.InstallationCoordinator

// Local Database
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.repository.LocalRoomRepository
import top.role.android.core.database.note.repository.LocalNoteRepository
import top.role.android.core.database.note.repository.LocalNoteImageRepository
import top.role.android.core.database.note.repository.LocalNoteOperationRepository

// Image Infrastructure
import top.role.android.core.data.image.AliyunOssImageUploader
import top.role.android.core.data.image.AndroidImageSourceInspector
import top.role.android.core.data.image.ConvexImageRemoteDataSource
import top.role.android.core.data.image.ImageRepository
import top.role.android.core.data.image.ImageRepositoryImpl
import top.role.android.core.data.image.LocalImageFileStore

// Note Data
import top.role.android.core.data.note.NoteRemoteDataSource
import top.role.android.core.data.note.NotePullMerger
import top.role.android.core.data.note.NoteMediaCoordinator
import top.role.android.core.data.note.NoteImageService

// Note Sync
import top.role.android.core.data.note.sync.NoteSyncEngine
import top.role.android.core.data.note.sync.NoteSyncSnapshotBuilder
import top.role.android.core.data.note.sync.NoteLifecycleOperationService
import top.role.android.core.storage.NoteSyncCheckpointStorage

// Note AI
import top.role.android.core.data.note.ai.NoteAiRemoteDataSource

// Discover
import top.role.android.feature.discover.DiscoverRepository
import top.role.android.feature.discover.content.ContentListRepository
import top.role.android.feature.space.list.SpaceListRepository
import top.role.android.feature.discover.topic.TopicListRepository
import top.role.android.feature.space.detail.SpaceDetailRepository
import top.role.android.feature.event.detail.EventDetailRepository
import top.role.android.feature.reading.DocDetailRepository
import top.role.android.feature.slide.SlideDetailRepository
import top.role.android.feature.topic.TopicDetailRepository

// Discover Doc Engagement
import top.role.android.feature.reading.interaction.ContentInteractionRepository
import top.role.android.feature.reading.report.ContentReportRepository
import top.role.android.feature.reading.block.ContentBlockRepository
import top.role.android.feature.reading.reward.ContentRewardRepository
import top.role.android.feature.reading.comment.ContentCommentRepository

// Chat
import top.role.android.feature.chat.conversationlist.ChatConversationListRepository
import top.role.android.feature.chat.conversation.ChatConversationRepository
import top.role.android.feature.chat.conversation.ChatImagePreviewRepository
import top.role.android.feature.chat.friends.ChatFriendsRepository
import top.role.android.feature.chat.group.ChatGroupRepository

// Engage
import top.role.android.feature.survey.SurveyListRepository
import top.role.android.feature.survey.detail.SurveyDetailRepository
import top.role.android.feature.bounty.BountyListRepository
import top.role.android.feature.bounty.detail.BountyDetailRepository

// Market
import top.role.android.feature.market.MarketListRepository
import top.role.android.feature.market.detail.MarketDetailRepository
import top.role.android.feature.market.order.MarketOrderListRepository
import top.role.android.feature.market.order.detail.MarketOrderDetailRepository

// Membership & Payment
import top.role.android.feature.membership.MembershipRepository
import top.role.android.feature.credit.CreditsRepository
import top.role.android.core.payment.WechatPayLauncher

// Account & Preferences
import top.role.android.feature.account.AccountRepository
import top.role.android.feature.account.password.AccountPasswordRepository
import top.role.android.core.preferences.AppPreferencesRepository

// Asset
import top.role.android.core.asset.AssetUploadRepository
import top.role.android.core.asset.AssetUploadFileResolver
import top.role.android.core.asset.AssetUploadService
import top.role.android.core.asset.AssetRepository

// Other Features
import top.role.android.feature.banner.BannerRepository
import top.role.android.feature.space.service.EntityServiceRepository
import top.role.android.feature.content.picker.ContentPickerRepository
import top.role.android.feature.browse.pdf.PdfDocumentLoader
import top.role.android.feature.follow.FollowRepository


class AppContainer(
    context: Context,
) {

    private val appContext = context.applicationContext


    /*
     * Auth & Session
     */

    val sessionStorage = SessionStorage(
        context = appContext,
    )

    val authApi = AuthApi(
        baseUrl = ApiConfig.BASE_URL,
        sessionStorage = sessionStorage,
    )

    val authRepository = AuthRepository(
        authApi = authApi,
    )


    /*
     * Convex
     */

    val convexClient = ConvexMobileClient(
        deploymentUrl = ConvexConfig.DEPLOYMENT_URL,
        sessionStorage = sessionStorage,
    )


    /*
     * Network Infrastructure
     */

    private val httpClient = OkHttpClient()

    val appHttpClient = AppHttpClient(
        httpClient = httpClient,
        sessionStorage = sessionStorage,
        baseUrl = ApiConfig.BASE_URL,
    )

    val networkMonitor = NetworkMonitor(
        context = appContext,
    )

    /*
     * Notification Infrastructure
     */

    private val installationStore = InstallationStore(
        context = appContext,
    )

    private val installationRepository = InstallationRepository(
        convexClient = convexClient,
    )

    val installationCoordinator = InstallationCoordinator(
        context = appContext,
        store = installationStore,
        repository = installationRepository,
    )


    /*
     * Local Database
     */

    val database = NoteDatabase.create(
        context = appContext,
    )

    /*
     * Local Repositories
     */

    val localRoomRepository = LocalRoomRepository(
        database = database,
    )

    val localNoteRepository = LocalNoteRepository(
        database = database,
    )

    val localNoteImageRepository = LocalNoteImageRepository(
        database = database,
    )

    val localNoteOperationRepository = LocalNoteOperationRepository(
        database = database,
    )

    /*
     * Image Infrastructure
     */

    private val imageSourceInspector = AndroidImageSourceInspector(
        contentResolver = appContext.contentResolver,
    )

    private val imageRemoteDataSource = ConvexImageRemoteDataSource(
        convexClient = convexClient,
    )

    private val imageObjectUploader = AliyunOssImageUploader(
        contentResolver = appContext.contentResolver,
        httpClient = httpClient,
    )

    val imageRepository: ImageRepository = ImageRepositoryImpl(
        remoteDataSource = imageRemoteDataSource,
        objectUploader = imageObjectUploader,
        sourceInspector = imageSourceInspector,
    )

    private val localImageFileStore = LocalImageFileStore(
        context = appContext,
        contentResolver = appContext.contentResolver,
    )


    /*
     * Note Remote
     */

    val noteRemoteDataSource = NoteRemoteDataSource(
        convexClient = convexClient,
    )


    /*
     * Note Media
     */

    private val noteMediaCoordinator = NoteMediaCoordinator(
        database = database,
    )

    val noteImageService = NoteImageService(
        mediaCoordinator = noteMediaCoordinator,
        localRepository = localNoteImageRepository,
        fileStore = localImageFileStore,
        sourceInspector = imageSourceInspector,
        imageRepository = imageRepository,
    )


    /*
     * Note Sync Serialization
     */

    private val noteSyncJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }


    /*
     * Note Sync Checkpoint
     */

    val noteSyncCheckpointStorage = NoteSyncCheckpointStorage(
        context = appContext,
    )


    /*
     * Note Pull
     */

    private val notePullMerger = NotePullMerger(
        database = database,
    )


    /*
     * Note Lifecycle
     */

    val noteLifecycleOperationService = NoteLifecycleOperationService(
        noteRepository = localNoteRepository,
        operationRepository = localNoteOperationRepository,
        remoteDataSource = noteRemoteDataSource,
    )


    /*
     * Note Sync Snapshot
     */

    private val noteSyncSnapshotBuilder = NoteSyncSnapshotBuilder(
        json = noteSyncJson,
    )


    /*
     * Note Sync Engine
     */

    val noteSyncEngine = NoteSyncEngine(
        noteRepository = localNoteRepository,
        remoteDataSource = noteRemoteDataSource,
        snapshotBuilder = noteSyncSnapshotBuilder,
        pullMerger = notePullMerger,
        checkpointStorage = noteSyncCheckpointStorage,
        lifecycleService = noteLifecycleOperationService,
        json = noteSyncJson,
    )

    // TODO:
    // NoteSyncEngine 目前只负责 Pull / Lifecycle / Push。
    //
    // 图片中断恢复、Pending 图片上传及上传完成后的
    // Note 同步触发，需要在上层同步调度中确认。
    //
    // 暂时不在 AppContainer 中启动同步任务。


    /*
     * Note AI
     */

    val noteAiRemoteDataSource = NoteAiRemoteDataSource(
        httpClient = httpClient,
    )


    /*
     * PDF Reader
     */

    val pdfDocumentLoader = PdfDocumentLoader(
        context = appContext,
        client = httpClient,
    )


    /*
     * Asset Infrastructure
     */

    val assetRepository = AssetRepository(
        convexClient = convexClient,
    )

    private val assetUploadRepository = AssetUploadRepository(
        convexClient = convexClient,
    )

    private val assetUploadFileResolver = AssetUploadFileResolver(
        context = appContext,
    )

    val assetUploadService = AssetUploadService(
        repository = assetUploadRepository,
        fileResolver = assetUploadFileResolver,
        client = httpClient,
    )


    /*
     * Payment
     */

    val wechatPayLauncher = WechatPayLauncher(
        context = appContext,
    )


    /*
     * Discover
     */

    val discoverRepository = DiscoverRepository(
        convexClient = convexClient,
    )

    val spaceListRepository = SpaceListRepository(
        convexClient = convexClient,
    )

    val topicListRepository = TopicListRepository(
        convexClient = convexClient,
    )

    val contentListRepository = ContentListRepository(
        convexClient = convexClient,
    )

    val spaceDetailRepository = SpaceDetailRepository(
        convexClient = convexClient,
    )

    val followRepository = FollowRepository(
        convexClient = convexClient,
    )

    val eventDetailRepository = EventDetailRepository(
        convexClient = convexClient,
    )

    val topicDetailRepository = TopicDetailRepository(
        convexClient = convexClient,
    )

    val docDetailRepository = DocDetailRepository(
        convexClient = convexClient,
    )

    val slideDetailRepository = SlideDetailRepository(
        convexClient = convexClient,
    )

    // MARK: - Content Engagement

    val contentInteractionRepository =
        ContentInteractionRepository(
            convex = convexClient,
        )

    val contentReportRepository =
        ContentReportRepository(
            convex = convexClient,
        )

    val contentBlockRepository =
        ContentBlockRepository(
            convex = convexClient,
        )

    val contentRewardRepository =
        ContentRewardRepository(
            convex = convexClient,
        )

    val contentCommentRepository =
        ContentCommentRepository(
            convex = convexClient,
        )


    /*
     * Chat
     */

    val chatConversationListRepository = ChatConversationListRepository(
        convexClient = convexClient,
    )

    val chatConversationRepository = ChatConversationRepository(
        convexClient = convexClient,
    )

    val chatImagePreviewRepository = ChatImagePreviewRepository(
        convexClient = convexClient,
    )

    val chatFriendsRepository = ChatFriendsRepository(
        convexClient = convexClient,
    )

    val chatGroupRepository = ChatGroupRepository(
        convexClient = convexClient,
    )

    val surveyListRepository = SurveyListRepository(
        convexClient = convexClient,
    )

    val surveyDetailRepository = SurveyDetailRepository(
        convexClient = convexClient,
    )

    val bountyListRepository = BountyListRepository(
        convexClient = convexClient,
    )

    val bountyDetailRepository = BountyDetailRepository(
        convexClient = convexClient,
    )


    /*
     * Market
     */

    val marketListRepository = MarketListRepository(
        convexClient = convexClient,
    )

    val marketDetailRepository = MarketDetailRepository(
        convexClient = convexClient,
        appHttpClient = appHttpClient,
    )

    val marketOrderListRepository = MarketOrderListRepository(
        convexClient = convexClient,
    )

    val marketOrderDetailRepository = MarketOrderDetailRepository(
        convexClient = convexClient,
        appHttpClient = appHttpClient,
    )

    /*
     * Membership
     */

    val membershipRepository = MembershipRepository(
        convexClient = convexClient,
        appHttpClient = appHttpClient,
    )


    /*
     * Credits
     */

    val creditsRepository = CreditsRepository(
        convexClient = convexClient,
        appHttpClient = appHttpClient,
    )


    /*
     * Account
     */

    val accountRepository = AccountRepository(
        convexClient = convexClient,
    )

    val accountPasswordRepository = AccountPasswordRepository(
        convexClient = convexClient,
    )


    /*
     * App Preferences
     */

    val appPreferencesRepository = AppPreferencesRepository(
        context = appContext,
    )


    /*
     * Banner
     */

    val bannerRepository = BannerRepository(
        convexClient = convexClient,
    )

    /*
     * Space Service
     */

    val entityServiceRepository = EntityServiceRepository(
        convexClient = convexClient,
    )

    /*
     * Content Picker
     */

    val contentPickerRepository = ContentPickerRepository(
        convexClient = convexClient,
    )

}