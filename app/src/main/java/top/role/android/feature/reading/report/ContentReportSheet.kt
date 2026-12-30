package top.role.android.feature.reading.report

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentReportSheet(
    submitting: Boolean,
    errorMessage: String?,
    onSubmit: (
        reason: MobileReportReason,
        description: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
    title: String = "举报内容",
) {

    var selectedReason by remember {
        mutableStateOf<MobileReportReason?>(null)
    }

    var description by remember {
        mutableStateOf("")
    }

    val normalizedDescription = description.trim()

    val canSubmit =
        selectedReason != null &&
                !submitting &&
                normalizedDescription.length <= 1000

    ModalBottomSheet(
        onDismissRequest = {
            if (!submitting) {
                onDismiss()
            }
        },
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),

            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = "请选择举报原因",
                style = MaterialTheme.typography.titleMedium,
            )

            MobileReportReason.entries.forEach { reason ->

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !submitting) {
                            selectedReason = reason
                        }
                        .padding(vertical = 2.dp),

                    verticalAlignment =
                        androidx.compose.ui.Alignment.CenterVertically,
                ) {

                    RadioButton(
                        selected = selectedReason == reason,
                        onClick = {
                            if (!submitting) {
                                selectedReason = reason
                            }
                        },
                    )

                    Text(
                        text = reason.title,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Text(
                text = "补充说明（选填）",
                style = MaterialTheme.typography.titleMedium,
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 1000) {
                        description = it
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !submitting,
                minLines = 4,
                maxLines = 6,
                placeholder = {
                    Text("请描述具体情况")
                },
            )

            Text(
                text = "${normalizedDescription.length}/1000",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )

            Text(
                text = "补充说明为选填，请勿填写敏感个人信息。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (errorMessage != null) {

                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = {
                    val reason = selectedReason ?: return@Button

                    onSubmit(
                        reason,
                        normalizedDescription.ifEmpty { null },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canSubmit,
            ) {

                if (submitting) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }

                Text("提交举报")
            }
        }
    }
}