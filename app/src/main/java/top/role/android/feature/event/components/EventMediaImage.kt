package top.role.android.feature.event.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive

import top.role.android.core.data.image.ImageRepository
import top.role.android.core.model.image.MobileImageVariantKind
import top.role.android.core.ui.imageviewer.PreviewableImage

@Composable
fun EventMediaImage(
    imageId: String,
    imageRepository: ImageRepository,

    kind: MobileImageVariantKind,

    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var imageUrl by remember(
        imageId,
        imageRepository,
        kind,
    ) {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember(imageId, imageRepository) {
        mutableStateOf(true)
    }

    var errorMessage by remember(imageId, imageRepository) {
        mutableStateOf<String?>(null)
    }

    var retryCount by remember(imageId, imageRepository) {
        mutableStateOf(0)
    }

    LaunchedEffect(
        imageId,
        imageRepository,
        kind,
        retryCount,
    ) {
        isLoading = true
        errorMessage = null
        imageUrl = null

        try {
            val preview = imageRepository.getPreviewUrl(
                imageId = imageId,
                kind = kind,
            )

            ensureActive()

            check(preview.url.isNotBlank()) {
                "IMAGE_PREVIEW_URL_EMPTY"
            }

            imageUrl = preview.url

        } catch (error: CancellationException) {
            throw error

        } catch (error: Exception) {
            errorMessage =
                error.message ?: "图片加载失败"

        } finally {
            isLoading = false
        }
    }

    val url = imageUrl

    if (url != null) {
        PreviewableImage(
            imageUrl = url,

            contentDescription = "活动图片",

            modifier = modifier
                .clip(MaterialTheme.shapes.medium),

            contentScale = contentScale,

            resolveOriginalUrl = {
                imageRepository.getPreviewUrl(
                    imageId = imageId,
                    kind = MobileImageVariantKind.Original,
                ).url
            },
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                ),

            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Column(
                    horizontalAlignment =
                        Alignment.CenterHorizontally,

                    verticalArrangement =
                        Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = errorMessage ?: "图片不可用",

                        style =
                            MaterialTheme.typography.bodySmall,

                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    TextButton(
                        onClick = {
                            retryCount++
                        },
                    ) {
                        Text("重试")
                    }
                }
            }
        }
    }
}