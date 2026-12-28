package top.role.android.feature.event.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

import top.role.android.core.model.event.MobileEventDetails
import top.role.android.core.model.event.MobileEventRegistrationPayload

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventRegistrationSheet(
    title: String,
    details: MobileEventDetails,
    state: EventRegistrationUiState,

    onDismiss: () -> Unit,

    onSubmit: (
        String?,
        String?,
        String?,
        String?,
        MobileEventRegistrationPayload?,
    ) -> Unit,
) {
    val config = details.registrationConfig

    val requireName = config?.requireName == true
    val requireMobile = config?.requireMobile == true
    val requireEmail = config?.requireEmail == true
    val allowComment = config?.allowComment == true

    val allowTimePreference =
        config?.allowTimePreference == true

    val allowCustomTime =
        config?.allowCustomTime == true

    val timeSlots =
        config?.timeSlots.orEmpty()

    var name by rememberSaveable {
        mutableStateOf("")
    }

    var mobile by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var comment by rememberSaveable {
        mutableStateOf("")
    }

    var customTimeText by rememberSaveable {
        mutableStateOf("")
    }

    var selectedSlots by remember(timeSlots) {
        mutableStateOf(emptySet<Int>())
    }

    val canSubmit =
        (!requireName || name.isNotBlank()) &&
                (!requireMobile || mobile.isNotBlank()) &&
                (!requireEmail || email.isNotBlank()) &&
                details.registrationPayment.canRegisterInApp() &&
                state.hasLoaded &&
                state.registration == null &&
                !state.isBusy

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
    )

    ModalBottomSheet(
        onDismissRequest = {
            if (!state.isBusy) {
                onDismiss()
            }
        },

        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 24.dp,
                ),

            verticalArrangement =
                Arrangement.spacedBy(16.dp),
        ) {

            Text(
                text = "活动报名",
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (details.registrationPayment.kind == "paid") {
                Text(
                    text = "报名费用：${
                        resolveRegistrationPrice(
                            details.registrationPayment
                        )
                    }",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            config?.note
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

            if (requireName) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },

                    label = { Text("姓名 *") },
                    singleLine = true,
                    enabled = !state.isBusy,

                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (requireMobile) {
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },

                    label = { Text("手机号码 *") },
                    singleLine = true,
                    enabled = !state.isBusy,

                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                    ),

                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (requireEmail) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },

                    label = { Text("电子邮箱 *") },
                    singleLine = true,
                    enabled = !state.isBusy,

                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                    ),

                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 时间偏好

            if (
                allowTimePreference &&
                timeSlots.isNotEmpty()
            ) {
                Text(
                    text = "时间偏好",
                    style = MaterialTheme.typography.titleMedium,
                )

                timeSlots.forEachIndexed { index, slot ->

                    Row(
                        verticalAlignment =
                            Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = index in selectedSlots,

                            enabled = !state.isBusy,

                            onCheckedChange = { checked ->

                                selectedSlots =
                                    if (checked) {
                                        selectedSlots + index
                                    } else {
                                        selectedSlots - index
                                    }
                            },
                        )

                        Column(
                            verticalArrangement =
                                Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = formatEventTime(
                                    timestamp = slot.startTime,
                                    timeZone = details.timeZone,
                                ),
                            )

                            Text(
                                text = "至 " + formatEventTime(
                                    timestamp = slot.endTime,
                                    timeZone = details.timeZone,
                                ),

                                style =
                                    MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            if (allowCustomTime) {
                OutlinedTextField(
                    value = customTimeText,
                    onValueChange = {
                        customTimeText = it
                    },

                    label = { Text("其他时间偏好") },
                    minLines = 2,
                    enabled = !state.isBusy,

                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (allowComment) {
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },

                    label = { Text("备注") },
                    minLines = 3,
                    enabled = !state.isBusy,

                    modifier = Modifier.fillMaxWidth(),
                )
            }

            state.errorMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                modifier = Modifier.fillMaxWidth(),

                enabled = canSubmit,

                onClick = {
                    val selected =
                        if (allowTimePreference) {
                            timeSlots.filterIndexed { index, _ ->
                                index in selectedSlots
                            }
                        } else {
                            emptyList()
                        }

                    val customTime =
                        if (allowCustomTime) {
                            customTimeText.trim()
                                .takeIf { it.isNotEmpty() }
                        } else {
                            null
                        }

                    val payload =
                        if (
                            selected.isNotEmpty() ||
                            customTime != null
                        ) {
                            MobileEventRegistrationPayload(
                                timeSlots = selected.takeIf {
                                    it.isNotEmpty()
                                },

                                customTimeText = customTime,
                            )
                        } else {
                            null
                        }

                    onSubmit(
                        if (requireName) name.trim() else null,

                        if (requireEmail) email.trim() else null,

                        if (requireMobile) mobile.trim() else null,

                        if (allowComment) {
                            comment.trim()
                                .takeIf { it.isNotEmpty() }
                        } else {
                            null
                        },

                        payload,
                    )
                },
            ) {
                Text(
                    when {
                        state.isSubmitting -> "正在提交…"

                        details.registrationPayment.kind == "paid" ->
                            "确认报名并前往支付"

                        else -> "确认报名"
                    }
                )
            }
        }
    }
}