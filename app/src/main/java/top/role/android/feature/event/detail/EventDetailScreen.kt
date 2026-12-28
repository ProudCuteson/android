package top.role.android.feature.event.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import top.role.android.core.model.event.MobileEventDetails
import top.role.android.core.model.event.MobileEventReference
import top.role.android.core.model.event.MobileEventRegistrationPayload
import top.role.android.core.model.event.MobileEventRegistrationPayment
import top.role.android.core.model.space.MobileSpaceEventMedia

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventDetailScreen(
    state: EventDetailUiState,
    registrationState: EventRegistrationUiState,

    onRetry: () -> Unit,
    onLogin: () -> Unit,

    onRetryRegistration: () -> Unit,

    onSubmitRegistration: (
        String?,
        String?,
        String?,
        String?,
        MobileEventRegistrationPayload?,
    ) -> Unit,

    onCancelRegistration: () -> Unit,
    onClearRegistrationMessage: () -> Unit,

    onOpenRegistrationOrder: () -> Unit,

    onSpaceClick: (String) -> Unit,
    onMembershipClick: (String) -> Unit,
    onReferenceClick: (MobileEventReference) -> Unit,

    mediaContent: @Composable (List<MobileSpaceEventMedia>) -> Unit,
) {
    val response = state.detail
    val event = response?.event
    val space = response?.space
    val viewer = response?.viewer

    var showRegistrationSheet by rememberSaveable(
        event?.eventId
    ) {
        mutableStateOf(false)
    }

    LaunchedEffect(
        registrationState.isRegistered,
        registrationState.isPendingPayment,
        viewer?.canAccess,
        viewer?.isSignedIn,
    ) {
        if (
            registrationState.isRegistered ||
                registrationState.isPendingPayment ||
                viewer?.canAccess != true || !viewer.isSignedIn
        ) {
            showRegistrationSheet = false
        }
    }

    when {
        state.isLoading -> {
            EventDetailLoading()
        }

        state.errorMessage != null -> {
            EventDetailError(
                message = state.errorMessage,
                onRetry = onRetry,
            )
        }

        event == null || space == null || viewer == null -> {
            EventDetailError(
                message = "活动不存在或不可访问",
                onRetry = onRetry,
            )
        }

        else -> {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),

                contentPadding = PaddingValues(
                    horizontal = 16.dp,
                    vertical = 16.dp,
                ),

                verticalArrangement =
                    Arrangement.spacedBy(16.dp),
            ) {

                // 活动基础信息

                item(key = "event-header") {
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp),
                    ) {

                        Text(
                            text = event.title,

                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )

                        TextButton(
                            onClick = {
                                onSpaceClick(space.spaceId)
                            },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(space.name)
                        }

                        event.description
                            ?.takeIf { it.isNotBlank() }
                            ?.let {
                                Text(
                                    text = it,
                                    style =
                                        MaterialTheme.typography.bodyLarge,
                                )
                            }
                    }
                }

                if (!viewer.canAccess) {

                    // 未获得访问权限

                    item(key = "locked") {
                        EventSection(title = "访问权限") {
                            when (viewer.reason) {
                                "need_login" -> {
                                    Text("请登录后查看活动详情")

                                    Button(onClick = onLogin) {
                                        Text("登录")
                                    }
                                }

                                "need_membership" -> {
                                    Text("此活动仅对空间成员开放")

                                    Button(
                                        onClick = {
                                            onMembershipClick(space.spaceId)
                                        },
                                    ) {
                                        Text("查看会员方案")
                                    }
                                }

                                else -> {
                                    Text("暂无活动详情的访问权限")
                                }
                            }
                        }
                    }

                } else {

                    val details = event.details

                    if (details != null) {

                        // 活动信息

                        item(key = "event-information") {
                            EventInformationSection(
                                details = details,
                            )
                        }

                        // 活动媒体

                        val images = event.media
                            .filter { it.type == "image" }
                            .sortedBy { it.order }

                        if (images.isNotEmpty()) {
                            item(key = "event-media") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "活动图片",
                                        style = MaterialTheme.typography.titleMedium,
                                    )

                                    mediaContent(images)
                                }
                            }
                        }

                        // 关联资料

                        if (details.refs.isNotEmpty()) {
                            item(key = "event-references") {
                                EventSection(
                                    title = "相关资料",
                                ) {
                                    details.refs.forEach { reference ->
                                        TextButton(
                                            onClick = {
                                                onReferenceClick(reference)
                                            },
                                            contentPadding =
                                                PaddingValues(0.dp),
                                        ) {
                                            Text(
                                                reference.label
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: resolveReferenceLabel(
                                                        reference.targetType
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 报名信息

                        item(key = "event-registration") {
                            EventRegistrationSection(
                                details = details,
                                isSignedIn = viewer.isSignedIn,

                                state = registrationState,

                                onLogin = onLogin,

                                onRegister = {
                                    onClearRegistrationMessage()
                                    showRegistrationSheet = true
                                },

                                onOpenOrder = onOpenRegistrationOrder,

                                onCancel = onCancelRegistration,
                                onRetry = onRetryRegistration,
                            )
                        }

                    } else {
                        item(key = "event-details-empty") {
                            Text(
                                text = "暂未获取到完整活动详情",
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "bottom-safe-area") {
                    Spacer(
                        modifier = Modifier.windowInsetsBottomHeight(
                            WindowInsets.navigationBars
                        ),
                    )
                }
            }

            val details = event.details

            if (
                showRegistrationSheet &&
                viewer.canAccess &&
                viewer.isSignedIn &&
                details != null
            ) {
                EventRegistrationSheet(
                    title = event.title,
                    details = details,
                    state = registrationState,

                    onDismiss = {
                        showRegistrationSheet = false
                        onClearRegistrationMessage()
                    },

                    onSubmit = onSubmitRegistration,
                )
            }

        }
    }
}

@Composable
private fun EventInformationSection(
    details: MobileEventDetails,
) {
    EventSection(
        title = "活动信息",
    ) {
        EventInfoRow(
            label = "状态",
            value = when (details.completionStatus) {
                "done" -> "已完成"
                "canceled" -> "已取消"
                "todo" -> "未完成"
                else -> "正常"
            },
        )

        if (details.isAllDay) {
            val date = details.dayKey
                ?: details.startTime?.let {
                    formatEventTime(
                        timestamp = it,
                        timeZone = details.timeZone,
                        dateOnly = true,
                    )
                }

            EventInfoRow(
                label = "日期",
                value = date,
            )

            EventInfoRow(
                label = "时间",
                value = "全天",
            )
        } else {
            EventInfoRow(
                label = "开始时间",

                value = details.startTime?.let {
                    formatEventTime(
                        timestamp = it,
                        timeZone = details.timeZone,
                    )
                },
            )

            EventInfoRow(
                label = "结束时间",

                value = details.endTime?.let {
                    formatEventTime(
                        timestamp = it,
                        timeZone = details.timeZone,
                    )
                },
            )

            if (details.startTime == null) {
                EventInfoRow(
                    label = "日期",
                    value = details.dayKey,
                )
            }
        }

        EventInfoRow(
            label = "时区",
            value = details.timeZone,
        )

        EventInfoRow(
            label = "地点",
            value = details.location,
        )

        details.recurrence?.let { recurrence ->
            EventInfoRow(
                label = "重复",

                value = when (recurrence.frequency) {
                    "daily" -> "按天重复"
                    "weekly" -> "按周重复"
                    "monthly" -> "按月重复"
                    "yearly" -> "按年重复"
                    else -> recurrence.frequency
                },
            )

            recurrence.interval?.let { interval ->
                if (interval > 1) {
                    EventInfoRow(
                        label = "循环间隔",
                        value = interval.toLong().toString(),
                    )
                }
            }

            EventInfoRow(
                label = "截止日期",
                value = recurrence.until,
            )
        }
    }
}

@Composable
private fun EventRegistrationSection(
    details: MobileEventDetails,
    isSignedIn: Boolean,

    state: EventRegistrationUiState,

    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onCancel: () -> Unit,
    onOpenOrder: () -> Unit,

    onRetry: () -> Unit,
) {
    var showCancelConfirm by remember {
        mutableStateOf(false)
    }

    val deadlineReached =
        details.registrationDeadline?.let {
            System.currentTimeMillis().toDouble() >= it
        } ?: false

    val registrationFull =
        details.registrationLimit?.let {
            it > 0 && details.registrationCount >= it
        } ?: false

    val isPaid =
        details.registrationPayment.kind == "paid"

    val canRegisterInApp =
        details.registrationPayment.canRegisterInApp()

    val canCancel =
        state.isRegistered &&
                state.registration?.listingId == null &&
                state.registration?.marketOrderId == null

    EventSection(
        title = "报名信息",
    ) {
        EventInfoRow(
            label = "报名状态",
            value = when {
                !details.registrationOpen -> "未开放"
                deadlineReached -> "已截止"
                registrationFull -> "人数已满"
                else -> "已开放"
            },
        )

        EventInfoRow(
            label = "报名截止",

            value = details.registrationDeadline?.let {
                formatEventTime(
                    timestamp = it,
                    timeZone = details.timeZone,
                )
            },
        )

        EventInfoRow(
            label = "人数限制",

            value = details.registrationLimit
                ?.takeIf { it > 0 }
                ?.toLong()
                ?.toString(),
        )

        EventInfoRow(
            label = "已报名",

            value = details.registrationCount
                .toLong()
                .toString(),
        )

        EventInfoRow(
            label = "报名费用",

            value = resolveRegistrationPrice(
                details.registrationPayment
            ),
        )

        details.registrationConfig?.note
            ?.takeIf { it.isNotBlank() }
            ?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

        when {
            // 未登录

            !isSignedIn -> {
                if (
                    details.registrationOpen &&
                    !deadlineReached &&
                    !registrationFull &&
                    canRegisterInApp
                ) {
                    Button(
                        onClick = onLogin,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("登录后报名")
                    }
                }
            }

            // 报名状态加载失败

            state.loadError != null -> {
                Text(
                    text = state.loadError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )

                TextButton(onClick = onRetry) {
                    Text("重试")
                }
            }

            // 加载报名状态

            state.isLoading || !state.hasLoaded -> {
                Text(
                    text = "正在获取报名状态…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 已报名

            state.isRegistered -> {
                Text(
                    text = if (
                        state.registration?.status == "submitted"
                    ) {
                        "您已提交报名"
                    } else {
                        "您已报名"
                    },

                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )

                if (canCancel) {
                    OutlinedButton(
                        onClick = {
                            showCancelConfirm = true
                        },

                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (state.isCanceling) {
                                "正在取消…"
                            } else {
                                "取消报名"
                            }
                        )
                    }
                }
            }

            // 收费报名待支付

            state.isPendingPayment -> {
                val order = state.registration?.order

                Text(
                    text = "报名待支付",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )

                if (order != null) {
                    Button(
                        onClick = onOpenOrder,
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (
                                order.paymentChannel == "app" &&
                                order.status == "pending"
                            ) {
                                "前往支付"
                            } else {
                                "查看订单"
                            }
                        )
                    }
                } else {
                    Text(
                        text = "暂未获取到关联订单，请刷新报名状态。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    TextButton(onClick = onRetry) {
                        Text("刷新状态")
                    }
                }
            }

            // 收费限制

            !canRegisterInApp -> {
                Text(
                    text = "当前报名方式暂不可用",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 可以报名

            else -> {
                Button(
                    onClick = onRegister,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when {
                            state.isSubmitting -> "正在报名…"
                            isPaid -> "付费报名"
                            else -> "立即报名"
                        }
                    )
                }
            }

        }

        state.errorMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        state.successMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = {
                showCancelConfirm = false
            },

            title = {
                Text("取消报名")
            },

            text = {
                Text("确定取消本次活动的报名吗？")
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        onCancel()
                    },
                    enabled = !state.isBusy,
                ) {
                    Text("确定取消")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                    },
                ) {
                    Text("返回")
                }
            },
        )
    }
}


@Composable
private fun EventSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),

            verticalArrangement =
                Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,

                style =
                    MaterialTheme.typography.titleMedium,

                fontWeight = FontWeight.SemiBold,
            )

            content()
        }
    }
}

@Composable
private fun EventInfoRow(
    label: String,
    value: String?,
) {
    if (value.isNullOrBlank()) return

    Row(
        modifier = Modifier.fillMaxWidth(),

        horizontalArrangement =
            Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,

            modifier = Modifier.weight(0.35f),

            style =
                MaterialTheme.typography.bodyMedium,

            color =
                MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = value,

            modifier = Modifier.weight(0.65f),

            style =
                MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun EventDetailLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),

        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EventDetailError(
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
            text = "活动加载失败",
            style = MaterialTheme.typography.titleMedium,
        )

        Text(
            text = message,

            modifier = Modifier.padding(top = 8.dp),

            color =
                MaterialTheme.colorScheme.onSurfaceVariant,
        )

        TextButton(onClick = onRetry) {
            Text("重试")
        }
    }
}

internal fun formatEventTime(
    timestamp: Double,
    timeZone: String?,
    dateOnly: Boolean = false,
): String {
    val zone = runCatching {
        ZoneId.of(timeZone ?: ZoneId.systemDefault().id)
    }.getOrElse {
        ZoneId.systemDefault()
    }

    val formatter = DateTimeFormatter.ofPattern(
        if (dateOnly) {
            "yyyy-MM-dd"
        } else {
            "yyyy-MM-dd HH:mm"
        }
    )

    return Instant
        .ofEpochMilli(timestamp.toLong())
        .atZone(zone)
        .format(formatter)
}

internal fun resolveRegistrationPrice(
    payment: MobileEventRegistrationPayment,
): String =
    when (payment.kind) {
        "free" -> "免费"

        "paid" -> {
            val priceCents = payment.priceCents

            if (
                payment.available == true &&
                priceCents != null
            ) {
                String.format(
                    Locale.CHINA,
                    "¥%.2f",
                    priceCents / 100.0,
                )
            } else {
                "收费报名暂不可用"
            }
        }

        else -> "待确认"
    }

private fun resolveReferenceLabel(
    type: String,
): String =
    when (type) {
        "doc" -> "文档"
        "fileAsset" -> "PDF 文件"
        else -> "相关资料"
    }