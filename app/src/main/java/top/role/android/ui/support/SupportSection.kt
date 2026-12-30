package top.role.android.ui.support

import android.net.Uri

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

object SupportConfig {
    const val URL = "https://role.top/home/support"
    const val EMAIL = "support@role.top"

    fun buildUrl(orderId: String? = null): String {
        return Uri.parse(URL)
            .buildUpon()
            .apply {
                orderId
                    ?.takeIf { it.isNotBlank() }
                    ?.let { appendQueryParameter("orderId", it) }
            }
            .build()
            .toString()
    }

    fun isSupportUrl(url: String): Boolean {
        val uri = Uri.parse(url)

        return uri.scheme == "https" &&
                uri.host == "role.top" &&
                (uri.port == -1 || uri.port == 443) &&
                uri.path == "/home/support"
    }
}

@Composable
fun SupportSection(
    modifier: Modifier = Modifier,
    orderId: String? = null,
    onOpenSupport: (String) -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = {
            onOpenSupport(SupportConfig.buildUrl(orderId))
        },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "帮助与客服",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = SupportConfig.EMAIL,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}