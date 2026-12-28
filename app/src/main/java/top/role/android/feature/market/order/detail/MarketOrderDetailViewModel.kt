package top.role.android.feature.market.order.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

import top.role.android.core.payment.WechatPayLauncher
import top.role.android.core.payment.WechatPayResultBus

class MarketOrderDetailViewModel(
    private val orderId: String,
    private val repository: MarketOrderDetailRepository,
    private val wechatPayLauncher: WechatPayLauncher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MarketOrderDetailUiState()
    )

    val uiState: StateFlow<MarketOrderDetailUiState> =
        _uiState.asStateFlow()

    private var observeJob: Job? = null

    private var started = false

    private var actionJob: Job? = null

    private var confirmationJob: Job? = null

    private var awaitingWechatResult = false

    init {
        observeWechatPaymentResult()
    }


    /*
     * ================================================================
     * Lifecycle
     * ================================================================
     */

    fun start() {
        if (observeJob?.isActive == true) {
            return
        }

        started = true
        observeOrder()
    }

    fun stop() {
        started = false
        awaitingWechatResult = false

        observeJob?.cancel()
        observeJob = null

        actionJob?.cancel()
        actionJob = null

        confirmationJob?.cancel()
        confirmationJob = null

        // 订单详情属于账户私有数据。
        _uiState.value = MarketOrderDetailUiState()
    }

    /*
     * ================================================================
     * Retry
     * ================================================================
     */

    fun retry() {
        if (!started) {
            return
        }

        observeOrder()
    }


    /*
     * ================================================================
     * Observe Order
     * ================================================================
     */

    private fun observeOrder() {
        observeJob?.cancel()
        observeJob = null

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            errorMessage = null,
        )

        observeJob = viewModelScope.launch {
            repository
                .observeOrderDetail(
                    orderId = orderId,
                )
                .collect { result ->

                    result
                        .onSuccess { response ->

                            val order = response.order

                            if (!response.ok || order == null) {
                                awaitingWechatResult = false

                                confirmationJob?.cancel()
                                confirmationJob = null

                                _uiState.value =
                                    MarketOrderDetailUiState(
                                        isLoading = false,
                                        errorMessage = when (response.code) {
                                            "ORDER_NOT_FOUND" ->
                                                "订单不存在或无权查看"

                                            else ->
                                                "订单详情加载失败"
                                        },
                                    )

                                return@onSuccess
                            }

                            val current = _uiState.value

                            val noLongerPending =
                                order.status != "pending"

                            if (noLongerPending) {
                                awaitingWechatResult = false

                                confirmationJob?.cancel()
                                confirmationJob = null
                            }

                            _uiState.value = current.copy(
                                isLoading = false,
                                order = order,
                                errorMessage = null,

                                paying = if (noLongerPending) {
                                    false
                                } else {
                                    current.paying
                                },

                                confirming = if (noLongerPending) {
                                    false
                                } else {
                                    current.confirming
                                },

                                actionMessage = if (
                                    current.confirming &&
                                    order.status == "paid"
                                ) {
                                    "支付成功"
                                } else {
                                    current.actionMessage
                                },
                            )
                        }
                        .onFailure { error ->
                            _uiState.value =
                                _uiState.value.copy(
                                    isLoading = false,
                                    errorMessage = error.message
                                        ?: "订单详情加载失败",
                                )
                        }
                }
        }
    }


    /*
     * ================================================================
     * Continue Payment
     * ================================================================
     */

    fun continuePayment() {
        val state = _uiState.value
        val order = state.order ?: return

        if (
            !started ||
            state.actionInProgress ||
            !state.canContinuePayment
        ) {
            return
        }

        val outTradeNo = order.outTradeNo
            ?.takeIf { it.isNotBlank() }
            ?: return

        if (!wechatPayLauncher.isWechatInstalled()) {
            _uiState.value = state.copy(
                actionError = "WECHAT_NOT_INSTALLED",
            )
            return
        }

        _uiState.value = state.copy(
            paying = true,
            actionError = null,
            actionMessage = null,
        )

        actionJob = viewModelScope.launch {

            val result = repository.beginAppPayment(
                orderId = orderId,
                outTradeNo = outTradeNo,
            ).getOrElse { error ->
                finishAction(
                    error = error.message ?: "APP_PAYMENT_FAILED"
                )
                return@launch
            }

            val payment = result.payment

            if (!result.ok || payment == null) {
                finishAction(
                    error = result.code ?: "APP_PAYMENT_FAILED"
                )
                return@launch
            }

            if (
                result.orderId != orderId ||
                result.outTradeNo != outTradeNo
            ) {
                finishAction(
                    error = "PAYMENT_ORDER_MISMATCH"
                )
                return@launch
            }

            // 支付初始化期间订单可能已更新。

            if (_uiState.value.order?.status != "pending") {
                finishAction()
                return@launch
            }

            awaitingWechatResult = true

            val launchResult =
                wechatPayLauncher.launch(payment)

            launchResult.exceptionOrNull()?.let { error ->
                awaitingWechatResult = false

                finishAction(
                    error = error.message
                        ?: "WECHAT_PAY_LAUNCH_FAILED"
                )
            }
        }
    }


    /*
     * ================================================================
     * Cancel Order
     * ================================================================
     */

    fun cancelOrder() {
        val state = _uiState.value

        if (
            !started ||
            state.actionInProgress ||
            !state.canCancel
        ) {
            return
        }

        _uiState.value = state.copy(
            cancelling = true,
            actionError = null,
            actionMessage = null,
        )

        actionJob = viewModelScope.launch {

            val result = repository.cancelOrder(
                orderId = orderId,
            ).getOrElse { error ->
                finishAction(
                    error = error.message
                        ?: "MARKET_CANCEL_ORDER_FAILED"
                )

                retry()
                return@launch
            }

            if (!result.ok) {
                finishAction(
                    error = result.code
                        ?: "MARKET_CANCEL_ORDER_FAILED"
                )

                retry()
                return@launch
            }

            if (result.orderId != orderId) {
                finishAction(
                    error = "CANCEL_ORDER_MISMATCH"
                )

                retry()
                return@launch
            }

            when (result.status) {
                "cancelled" -> {
                    finishAction(
                        message = "订单已取消"
                    )
                }

                "paid" -> {
                    finishAction(
                        message = "订单已经付款，无法取消"
                    )
                }

                else -> {
                    finishAction(
                        error = "ORDER_STATUS_UNCONFIRMED"
                    )
                }
            }

            // 主动刷新一次，确保读取最新订单状态。
            retry()
        }
    }


    /*
     * ================================================================
     * Utils
     * ================================================================
     */

    private fun finishAction(
        error: String? = null,
        message: String? = null,
    ) {
        _uiState.value = _uiState.value.copy(
            paying = false,
            confirming = false,
            cancelling = false,
            actionError = error,
            actionMessage = message,
        )
    }

    private fun observeWechatPaymentResult() {
        viewModelScope.launch {
            WechatPayResultBus.results.collect { result ->

                if (!started || !awaitingWechatResult) {
                    return@collect
                }

                awaitingWechatResult = false

                when (result.errCode) {

                    0 -> {
                        if (_uiState.value.order?.status == "pending") {
                            _uiState.value = _uiState.value.copy(
                                paying = false,
                                confirming = true,
                                actionError = null,
                            )

                            waitForPaymentConfirmation()
                        } else {
                            finishAction()
                        }
                    }

                    -2 -> {
                        // 取消微信支付不等于取消订单。
                        finishAction()
                    }

                    else -> {
                        finishAction(
                            error = result.errStr
                                ?.takeIf { it.isNotBlank() }
                                ?: "WECHAT_PAY_FAILED"
                        )
                    }
                }
            }
        }
    }

    private fun waitForPaymentConfirmation() {
        confirmationJob?.cancel()

        confirmationJob = viewModelScope.launch {
            delay(8_000)

            if (_uiState.value.confirming) {
                _uiState.value = _uiState.value.copy(
                    confirming = false,
                    actionMessage = "支付结果确认中，请留意订单状态",
                )
            }
        }
    }

    /*
     * ================================================================
     * Cleanup
     * ================================================================
     */

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    /*
     * ================================================================
     * Factory
     * ================================================================
     */

    companion object {

        fun factory(
            orderId: String,
            repository: MarketOrderDetailRepository,
            wechatPayLauncher: WechatPayLauncher,
        ): ViewModelProvider.Factory {

            return object : ViewModelProvider.Factory {

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>,
                ): T {

                    if (
                        modelClass.isAssignableFrom(
                            MarketOrderDetailViewModel::class.java
                        )
                    ) {
                        return MarketOrderDetailViewModel(
                            orderId = orderId,
                            repository = repository,
                            wechatPayLauncher = wechatPayLauncher,
                        ) as T
                    }

                    throw IllegalArgumentException(
                        "Unknown ViewModel class: ${modelClass.name}"
                    )
                }
            }
        }
    }

}