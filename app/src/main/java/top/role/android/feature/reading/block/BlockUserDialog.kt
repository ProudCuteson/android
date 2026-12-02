package top.role.android.feature.reading.block

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp


@Composable
fun BlockUserDialog(
    isBlocking: Boolean,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {

    AlertDialog(
        onDismissRequest = {
            if (!isBlocking) {
                onDismiss()
            }
        },

        title = {
            Text("屏蔽该用户？")
        },

        text = {
            androidx.compose.foundation.layout.Column {

                Text(
                    "屏蔽后，该用户发布的内容和其创建的空间将不再向你展示。",
                )

                if (errorMessage != null) {

                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        modifier = androidx.compose.ui.Modifier.padding(
                            top = 12.dp,
                        ),
                    )
                }
            }
        },

        confirmButton = {

            Button(
                onClick = onConfirm,
                enabled = !isBlocking,
            ) {

                if (isBlocking) {
                    CircularProgressIndicator(
                        modifier = androidx.compose.ui.Modifier
                            .size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("屏蔽用户")
                }
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss,
                enabled = !isBlocking,
            ) {
                Text("取消")
            }
        },
    )
}