package top.role.android.feature.reading.components.flow

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

import top.role.android.core.model.content.MobileFlowFigureBlock

import top.role.android.feature.reading.components.MobileInlineText
import top.role.android.feature.reading.components.resolveMobileTextAlign

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography


/**
 * Doc Flow Figure 渲染组件。
 *
 * 负责：
 *
 * - Flow 正文布局。
 * - 画布比例与对齐。
 * - Caption 渲染。
 * - 全屏预览入口。
 *
 * 图形绘制由 FlowCanvasRenderer 负责。
 */
@Composable
fun MobileFlowBlockView(
    block: MobileFlowFigureBlock,
    modifier: Modifier = Modifier,
) {

    val typography = LocalDocReadingTypography.current

    var showingPreview by remember(block.id) {
        mutableStateOf(false)
    }

    val validCanvas = isValidFlowCanvas(
        block.flow,
    )

    val horizontalAlignment = when (block.align) {

        "left" -> Alignment.Start

        "right" -> Alignment.End

        else -> Alignment.CenterHorizontally
    }

    Column(
        modifier = modifier.fillMaxWidth(),

        horizontalAlignment = horizontalAlignment,
    ) {

        /*
         * ========================================================
         * Flow Canvas
         * ========================================================
         */

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (validCanvas) {

                        Modifier.clickable(
                            onClickLabel = "打开全屏缩放预览",
                        ) {
                            showingPreview = true
                        }

                    } else {

                        Modifier
                    }
                ),
        ) {

            FlowCanvasRenderer(
                flow = block.flow,

                modifier = if (validCanvas) {

                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            (
                                    block.flow.canvas.width /
                                            block.flow.canvas.height
                                    ).toFloat()
                        )

                } else {

                    Modifier
                        .fillMaxWidth()
                        .height(
                            DocReaderStyle.flowPlaceholderHeight,
                        )
                },
            )

            /*
             * Preview Indicator
             */

            if (validCanvas) {

                Surface(
                    modifier = Modifier

                        .align(Alignment.TopEnd)

                        .padding(
                            DocReaderStyle
                                .flowPreviewIndicatorSpacing,
                        )

                        .clearAndSetSemantics { },

                    shape = CircleShape,

                    color = MaterialTheme.colorScheme
                        .surfaceContainerHigh
                        .copy(alpha = 0.85f),
                ) {

                    Icon(
                        imageVector = Icons.Default.OpenInFull,

                        contentDescription = null,

                        modifier = Modifier
                            .padding(
                                DocReaderStyle.flowPreviewIndicatorPadding,
                            )
                            .size(
                                DocReaderStyle.flowPreviewIndicatorSize,
                            ),

                        tint = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
        }

        /*
         * ========================================================
         * Caption
         * ========================================================
         */

        block.caption
            ?.takeIf {
                it.inlines.isNotEmpty()
            }
            ?.let { caption ->

                MobileInlineText(
                    inlines = caption.inlines,

                    modifier = Modifier
                        .fillMaxWidth()

                        .padding(
                            horizontal =
                                DocReaderStyle
                                    .flowCaptionHorizontalPadding,
                        )

                        .padding(
                            top =
                                DocReaderStyle
                                    .flowCaptionSpacing,
                        ),

                    baseStyle = typography.caption,

                    textAlign = resolveMobileTextAlign(
                        caption.align,
                    ),

                    fontScale = typography.fontScale,
                )
            }
    }

    /*
     * ============================================================
     * Full Screen Preview
     * ============================================================
     */

    if (showingPreview) {

        FlowPreviewView(
            flow = block.flow,

            onDismiss = {
                showingPreview = false
            },
        )
    }
}