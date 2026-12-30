package top.role.android.feature.chat.conversation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.core.model.chat.MobileConversationMember

@Composable
fun ChatReportMemberDialog(
    members: List<MobileConversationMember>,
    currentUserId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val items = members
        .filter {
            it.userId.isNotBlank() &&
                    it.userId != currentUserId
        }
        .distinctBy { it.userId }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("选择举报对象")
        },

        text = {
            if (items.isEmpty()) {
                Text(
                    text = "暂无可举报的群成员",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(
                            rememberScrollState()
                        ),
                ) {
                    items.forEachIndexed { index, member ->

                        val name = member.user
                            ?.displayName
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: "用户 ${member.userId.takeLast(6)}"

                        Text(
                            text = name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(member.userId)
                                }
                                .padding(
                                    horizontal = 4.dp,
                                    vertical = 14.dp,
                                ),
                            style = MaterialTheme.typography.bodyLarge,
                        )

                        if (index < items.lastIndex) {
                            HorizontalDivider()
                        }
                    }
                }
            }
        },

        confirmButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                Text("取消")
            }
        },
    )
}