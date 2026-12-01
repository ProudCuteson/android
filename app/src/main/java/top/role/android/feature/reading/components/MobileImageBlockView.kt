package top.role.android.feature.reading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale

import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import top.role.android.core.ui.imageviewer.ImageViewerDialog
import top.role.android.core.model.content.MobileImageBlock
import top.role.android.core.model.content.MobileImageFigureBlock

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography


/**
 * 普通图片 Block。
 */
@Composable
fun MobileImageBlockView(
    block: MobileImageBlock,
    modifier: Modifier = Modifier,
) {

    MobileReadingImage(
        src = block.src,
        alt = block.alt,
        ratio = block.ratio,
        modifier = modifier,
    )
}

// MARK: - Image Figure

@Composable
fun MobileImageFigureBlockView(
    block: MobileImageFigureBlock,
    modifier: Modifier = Modifier,
) {

    val typography = LocalDocReadingTypography.current
    val ratio = resolveFigureImageRatio(block)
    val isCropped = block.cropMode == "16:9" || block.cropMode == "4:3"

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment =
            resolveImageHorizontalAlignment(
                block.align,
            ),
    ) {

        // Image

        MobileReadingImage(
            src = block.image.src,
            alt = block.image.alt,
            ratio = ratio,
            crop = isCropped,
            cropFocus = block.cropFocus,
        )

        // Caption

        block.caption?.let { caption ->

            if (caption.inlines.isNotEmpty()) {

                MobileInlineText(
                    inlines = caption.inlines,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = DocReaderStyle.imageCaptionSpacing,
                            start = DocReaderStyle.imageCaptionHorizontalPadding,
                            end = DocReaderStyle.imageCaptionHorizontalPadding,
                        ),

                    baseStyle = typography.caption,

                    textAlign = resolveMobileTextAlign(
                        caption.align,
                    ),

                    fontScale = typography.fontScale,
                )
            }
        }
    }
}

// MARK: - Reading Image
/**
 * Doc 阅读图片组件。
 *
 * 普通 Image 和 ImageFigure 共用。
 *
 * 保留内容指定的比例、裁剪及布局，
 * 点击后通过公共 ImageViewerDialog 浏览原图。
 */
@Composable
private fun MobileReadingImage(
    src: String,
    alt: String?,
    ratio: Double?,
    modifier: Modifier = Modifier,
    crop: Boolean = false,
    cropFocus: String? = null,
) {

    // MARK: - Preview State

    var previewing by remember(src) {
        mutableStateOf(false)
    }

    // MARK: - Image Ratio

    val validRatio = ratio
        ?.takeIf {
            it.isFinite() && it > 0
        }
        ?.toFloat()
        ?.takeIf {
            it.isFinite() && it > 0f
        }

    val imageModifier = modifier
        .fillMaxWidth()
        .then(
            if (validRatio != null) {

                Modifier.aspectRatio(validRatio)

            } else {

                Modifier
            }
        )
        .clip(
            RoundedCornerShape(
                DocReaderStyle.imageCornerRadius,
            )
        )

    // MARK: - Invalid Source

    if (src.isBlank()) {

        ImageErrorPlaceholder(
            modifier = imageModifier,
        )

        return
    }

    // MARK: - Reading Image

    SubcomposeAsyncImage(
        model = src,

        contentDescription = alt?.takeIf {
            it.isNotBlank()
        },

        modifier = imageModifier,

        contentScale = when {

            crop ->
                ContentScale.Crop

            validRatio != null ->
                ContentScale.Fit

            else ->
                ContentScale.FillWidth
        },

        alignment = if (crop) {

            resolveImageCropAlignment(
                cropFocus,
            )

        } else {

            Alignment.Center
        },

        loading = {

            ImageLoadingPlaceholder(
                modifier =
                    if (validRatio != null) {

                        Modifier.fillMaxSize()

                    } else {

                        Modifier.heightIn(
                            min = DocReaderStyle
                                .imagePlaceholderFallbackHeight,
                        )
                    },
            )
        },

        error = {

            ImageErrorPlaceholder(
                modifier =
                    if (validRatio != null) {

                        Modifier.fillMaxSize()

                    } else {

                        Modifier.heightIn(
                            min = DocReaderStyle
                                .imagePlaceholderFallbackHeight,
                        )
                    },
            )
        },

        success = {

            SubcomposeAsyncImageContent(
                modifier = Modifier.clickable(
                    onClickLabel = "查看图片",
                ) {
                    previewing = true
                },
            )
        },
    )

    // MARK: - Image Viewer

    if (previewing) {

        ImageViewerDialog(
            imageUrl = src,

            onDismiss = {
                previewing = false
            },
        )
    }
}

// MARK: - Image Ratio

private fun resolveFigureImageRatio(
    block: MobileImageFigureBlock,
): Double? {

    when (block.cropMode) {
        "16:9" -> return 16.0 / 9.0
        "4:3" -> return 4.0 / 3.0
    }

    val width = block.size?.width

    val height = block.size?.height

    if (
        width != null &&
        height != null &&
        width.isFinite() &&
        height.isFinite() &&
        width > 0 &&
        height > 0
    ) {

        return width / height
    }

    return block.image.ratio
}

// MARK: - Image Alignment

/**
 * 图片容器的水平对齐。
 */
private fun resolveImageHorizontalAlignment(
    align: String?,
): Alignment.Horizontal {

    return when (align) {

        "left" ->
            Alignment.Start

        "right" ->
            Alignment.End

        "center",
        "wide",
        "full" ->
            Alignment.CenterHorizontally

        else ->
            Alignment.CenterHorizontally
    }
}

/**
 * 裁剪时保留的图片区域。
 */
private fun resolveImageCropAlignment(
    focus: String?,
): Alignment {

    return when (focus) {

        "top" ->
            Alignment.TopCenter

        "bottom" ->
            Alignment.BottomCenter

        else ->
            Alignment.Center
    }
}

// MARK: - Loading Placeholder

@Composable
private fun ImageLoadingPlaceholder(
    modifier: Modifier = Modifier,
) {

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(
                min = DocReaderStyle
                    .imagePlaceholderMinHeight,
            )
            .background(
                MaterialTheme.colorScheme
                    .surfaceContainerLow,
            ),

        contentAlignment = Alignment.Center,
    ) {

        CircularProgressIndicator(
            modifier = Modifier.size(
                DocReaderStyle.imageLoadingIndicatorSize,
            ),

            strokeWidth =
                DocReaderStyle
                    .imageLoadingIndicatorStrokeWidth,
        )
    }
}

// MARK: - Error Placeholder

@Composable
private fun ImageErrorPlaceholder(
    modifier: Modifier = Modifier,
) {

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(
                min = DocReaderStyle
                    .imagePlaceholderMinHeight,
            )
            .background(
                MaterialTheme.colorScheme
                    .surfaceContainerLow,
            ),

        contentAlignment = Alignment.Center,
    ) {

        Text(
            text = "图片暂不可用",

            style = MaterialTheme.typography.bodySmall,

            color = MaterialTheme.colorScheme
                .onSurfaceVariant,
        )
    }
}