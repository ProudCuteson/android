package top.role.android.feature.event.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update

import top.role.android.core.model.event.MobileEventRegistration
import top.role.android.core.model.event.MobileEventRegistrationPayload
import top.role.android.core.model.event.MobileEventRegistrationSubmitRequest
import top.role.android.core.model.event.MobileEventDetailResponse
import top.role.android.core.asset.AssetRepository
import top.role.android.core.asset.AssetDeliveryResult

// Event Detail State

data class EventDetailUiState(
    val detail: MobileEventDetailResponse? = null,

    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

data class EventPdfUiState(
    val openingAssetId: String? = null,
    val errorMessage: String? = null,
) {
    val isLoading: Boolean
        get() = openingAssetId != null
}

data class EventRegistrationUiState(
    val registration: MobileEventRegistration? = null,

    val paymentOrderId: String? = null,
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,

    val isSubmitting: Boolean = false,
    val isCanceling: Boolean = false,

    val loadError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
) {
    val isBusy: Boolean
        get() = isSubmitting || isCanceling

    val isRegistered: Boolean
        get() = registration?.status == "approved" ||
                registration?.status == "submitted"

    val isPendingPayment: Boolean
        get() = registration?.status == "pending_payment"
}

// ViewModel

class EventDetailViewModel(
    private val publishId: String,
    private val repository: EventDetailRepository,
    private val assetRepository: AssetRepository,
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(EventDetailUiState())

    val uiState =
        _uiState.asStateFlow()

    // PDF Delivery

    private val _pdfState =
        MutableStateFlow(EventPdfUiState())

    val pdfState =
        _pdfState.asStateFlow()

    // Event Registration

    private val _registrationState =
        MutableStateFlow(EventRegistrationUiState())

    val registrationState =
        _registrationState.asStateFlow()

    private var registrationJob: Job? = null

    private var registrationEventId: String? = null

    private var detailJob: Job? = null

    init {
        observeDetail()
    }

    fun retry() {
        observeDetail()
    }

    // Event Detail subscription

    private fun observeDetail() {
        detailJob?.cancel()

        stopRegistrationObservation()

        _uiState.value =
            EventDetailUiState()

        detailJob = viewModelScope.launch {
            try {
                repository
                    .observeDetail(publishId)
                    .collect { result ->

                        ensureActive()

                        val response =
                            result.getOrThrow()

                        _uiState.value =
                            EventDetailUiState(
                                detail = response,

                                isLoading = false,

                                errorMessage =
                                    if (response.ok) {
                                        null
                                    } else {
                                        resolveEventError(
                                            response.code
                                        )
                                    },
                            )

                        syncRegistrationObservation(response)
                    }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {
                _uiState.value =
                    EventDetailUiState(
                        isLoading = false,

                        errorMessage =
                            error.message ?: "加载活动失败",
                    )

                stopRegistrationObservation()

            }
        }
    }

    private fun resolveEventError(
        code: String?,
    ): String =
        when (code) {
            "SPACE_NOT_FOUND" ->
                "空间不存在或不可访问"

            "SPACE_NOT_ACTIVE" ->
                "空间当前不可用"

            "EVENT_NOT_FOUND" ->
                "活动不存在或已失效"

            "EVENT_NOT_PUBLISHED" ->
                "活动尚未发布或已取消发布"

            else ->
                "加载活动失败"
        }

    fun openPdf(
        assetId: String,
        onSuccess: (AssetDeliveryResult) -> Unit,
    ) {
        if (
            assetId.isBlank() ||
            _pdfState.value.isLoading
        ) {
            return
        }

        _pdfState.value =
            EventPdfUiState(
                openingAssetId = assetId,
            )

        viewModelScope.launch {
            try {
                val delivery =
                    assetRepository.getPublicPdfDelivery(
                        assetId = assetId,
                    )

                ensureActive()

                onSuccess(delivery)

                _pdfState.value =
                    EventPdfUiState()

            } catch (error: CancellationException) {
                _pdfState.value = EventPdfUiState()
                throw error

            } catch (error: Exception) {
                _pdfState.value =
                    EventPdfUiState(
                        errorMessage = "暂时无法打开 PDF，请稍后重试",
                    )
            }
        }
    }

    fun clearPdfError() {
        _pdfState.value =
            _pdfState.value.copy(
                errorMessage = null,
            )
    }

    private fun syncRegistrationObservation(
        response: MobileEventDetailResponse,
    ) {
        val eventId = response.event?.eventId

        val canObserve =
            response.ok &&
                    response.viewer?.canAccess == true &&
                    response.viewer.isSignedIn &&
                    response.event?.details != null &&
                    !eventId.isNullOrBlank()

        if (!canObserve || eventId == null) {
            stopRegistrationObservation()
            return
        }

        observeRegistration(eventId)
    }

    private fun observeRegistration(
        eventId: String,
        force: Boolean = false,
    ) {
        if (
            !force &&
            registrationEventId == eventId &&
            registrationJob?.isActive == true
        ) {
            return
        }

        registrationJob?.cancel()

        registrationEventId = eventId

        _registrationState.value =
            EventRegistrationUiState(
                isLoading = true,
            )

        registrationJob = viewModelScope.launch {

            try {
                repository
                    .observeRegistration(eventId)
                    .collect { result ->

                        ensureActive()

                        val registration =
                            result.getOrThrow()

                        _registrationState.update {
                            it.copy(
                                registration = registration,
                                isLoading = false,
                                hasLoaded = true,
                                loadError = null,
                            )
                        }
                    }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                _registrationState.update {
                    it.copy(
                        isLoading = false,
                        hasLoaded = false,
                        loadError = "暂时无法获取报名状态",
                    )
                }
            }
        }
    }

    private fun stopRegistrationObservation() {
        registrationJob?.cancel()
        registrationJob = null
        registrationEventId = null
        _registrationState.value = EventRegistrationUiState()
    }

    fun retryRegistration() {
        val eventId =
            registrationEventId ?: return

        if (_registrationState.value.isBusy) {
            return
        }

        observeRegistration(
            eventId = eventId,
            force = true,
        )
    }

    fun submitRegistration(
        name: String? = null,
        email: String? = null,
        mobile: String? = null,
        comment: String? = null,
        payload: MobileEventRegistrationPayload? = null,
    ) {
        val detail =
            _uiState.value.detail ?: return

        val event =
            detail.event ?: return

        val details =
            event.details ?: return

        val state =
            _registrationState.value

        if (
            detail.viewer?.canAccess != true ||
            !detail.viewer.isSignedIn ||
            !details.registrationOpen ||
            !state.hasLoaded ||
            state.isBusy ||
            state.registration != null
        ) {
            return
        }

        if (!details.registrationPayment.canRegisterInApp()) {
            _registrationState.update {
                it.copy(
                    errorMessage = "当前报名方式暂不可用",
                )
            }
            return
        }

        _registrationState.update {
            it.copy(
                isSubmitting = true,
                errorMessage = null,
                successMessage = null,
            )
        }

        viewModelScope.launch {

            try {
                val result =
                    repository.submitRegistration(
                        MobileEventRegistrationSubmitRequest(
                            eventId = event.eventId,
                            publishId = event.publishId,

                            name = name,
                            email = email,
                            mobile = mobile,
                            comment = comment,

                            payload = payload,
                        )
                    ).getOrThrow()

                ensureActive()

                if (!result.ok) {
                    throw IllegalStateException(
                        "REGISTRATION_FAILED"
                    )
                }

                if (registrationEventId == event.eventId) {
                    _registrationState.update {
                        it.copy(
                            successMessage =
                                when (result.status) {
                                    "approved" -> "报名成功"
                                    "submitted" -> "报名已提交"
                                    "pending_payment" -> "报名待支付"
                                    else -> "报名已提交"
                                },
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                if (registrationEventId == event.eventId) {
                    _registrationState.update {
                        it.copy(
                            errorMessage =
                                resolveRegistrationError(error),
                        )
                    }
                }

            } finally {

                if (registrationEventId == event.eventId) {
                    _registrationState.update {
                        it.copy(
                            isSubmitting = false,
                        )
                    }
                }
            }
        }
    }

    fun cancelRegistration() {

        val eventId =
            registrationEventId ?: return

        val state =
            _registrationState.value

        val registration =
            state.registration ?: return

        if (
            !state.hasLoaded ||
            state.isBusy ||
            !state.isRegistered
        ) {
            return
        }

        // 暂不处理涉及付费订单的取消及退款。

        if (
            registration.listingId != null ||
            registration.marketOrderId != null
        ) {
            return
        }

        _registrationState.update {
            it.copy(
                isCanceling = true,
                errorMessage = null,
                successMessage = null,
            )
        }

        viewModelScope.launch {

            try {
                val result =
                    repository.cancelRegistration(
                        eventId = eventId,
                    ).getOrThrow()

                ensureActive()

                if (!result.ok) {
                    throw IllegalStateException(
                        "CANCEL_REGISTRATION_FAILED"
                    )
                }

                if (registrationEventId == eventId) {
                    _registrationState.update {
                        it.copy(
                            successMessage = "已取消报名",
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                if (registrationEventId == eventId) {
                    _registrationState.update {
                        it.copy(
                            errorMessage =
                                resolveRegistrationError(error),
                        )
                    }
                }

            } finally {

                if (registrationEventId == eventId) {
                    _registrationState.update {
                        it.copy(
                            isCanceling = false,
                        )
                    }
                }
            }
        }
    }

    fun openRegistrationOrder() {
        val state = _registrationState.value

        if (!state.hasLoaded || state.isBusy) {
            return
        }

        val orderId = state.registration
            ?.order
            ?.orderId
            ?.takeIf { it.isNotBlank() }
            ?: return

        _registrationState.update {
            it.copy(
                paymentOrderId = orderId,
            )
        }
    }

    fun consumePaymentOrder() {
        _registrationState.update {
            it.copy(
                paymentOrderId = null,
            )
        }
    }

    fun clearRegistrationMessage() {
        _registrationState.update {
            it.copy(
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    private fun resolveRegistrationError(
        error: Throwable,
    ): String {

        val message =
            error.message.orEmpty()

        return when {

            "ALREADY_REGISTERED" in message ->
                "您已经报名，请勿重复提交"

            "REGISTRATION_FULL" in message ->
                "活动报名人数已满"

            "REGISTRATION_CLOSED" in message ->
                "活动报名已经关闭"

            "REGISTRATION_DEADLINE" in message ->
                "活动报名已截止"

            "NAME_REQUIRED" in message ->
                "请输入姓名"

            "EMAIL_REQUIRED" in message ->
                "请输入电子邮箱"

            "MOBILE_REQUIRED" in message ->
                "请输入手机号码"

            "REGISTRATION_NOT_FOUND" in message ->
                "未找到有效报名记录"

            "NO_EVENT_ACCESS" in message ->
                "您暂无权限报名此活动"

            "APP_SESSION" in message ||
                    "APP_NOT_AUTHENTICATED" in message ||
                    "UNAUTHORIZED" in message ->
                "请重新登录后操作"

            else ->
                "报名操作失败，请稍后重试"
        }
    }

}

class EventDetailViewModelFactory(
    private val publishId: String,
    private val repository: EventDetailRepository,
    private val assetRepository: AssetRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                EventDetailViewModel::class.java
            )
        ) {
            return EventDetailViewModel(
                publishId = publishId,
                repository = repository,
                assetRepository = assetRepository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}
