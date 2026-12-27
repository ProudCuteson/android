package top.role.android.core.ui.imageviewer

import android.widget.Toast

import androidx.compose.foundation.clickable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext

import coil3.compose.AsyncImage

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive

@Composable
fun PreviewableImage(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    resolveOriginalUrl: (suspend () -> String)? = null,
) {
    val url = imageUrl
        ?.takeIf { it.isNotBlank() }
        ?: return

    val context = LocalContext.current

    val originalResolver by rememberUpdatedState(
        resolveOriginalUrl
    )

    var previewing by remember(url) {
        mutableStateOf(false)
    }

    var viewerUrl by remember(url) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(url, previewing) {
        if (!previewing) {
            viewerUrl = null
            return@LaunchedEffect
        }

        try {
            val resolver = originalResolver

            val resolvedUrl = if (resolver != null) {
                resolver()
            } else {
                url
            }

            ensureActive()

            check(resolvedUrl.isNotBlank()) {
                "IMAGE_ORIGINAL_URL_EMPTY"
            }

            viewerUrl = resolvedUrl

        } catch (error: CancellationException) {
            throw error

        } catch (error: Exception) {
            previewing = false
            viewerUrl = null

            Toast.makeText(
                context,
                "原图加载失败",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    AsyncImage(
        model = url,

        contentDescription = contentDescription,

        modifier = modifier.clickable(
            enabled = !previewing,
        ) {
            previewing = true
        },

        contentScale = contentScale,
    )

    if (previewing) {
        viewerUrl?.let { originalUrl ->
            ImageViewerDialog(
                imageUrl = originalUrl,
                onDismiss = {
                    previewing = false
                    viewerUrl = null
                },
            )
        }
    }
}