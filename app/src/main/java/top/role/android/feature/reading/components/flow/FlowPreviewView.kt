package top.role.android.feature.reading.components.flow

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import kotlin.math.max

import top.role.android.core.model.content.MobileFlow

import top.role.android.ui.typography.DocReaderStyle


/*
 * ================================================================
 * Zoom Configuration
 * ================================================================
 */

private const val MAX_FLOW_ZOOM = 4f

private const val DOUBLE_TAP_ZOOM = 2.5f


/*
 * ================================================================
 * Pan Geometry
 * ================================================================
 */

/**
 * 限制画布移动范围。
 *
 * 画布不足以填满屏幕时保持居中。
 */
private fun clampFlowPan(
    flow: MobileFlow,

    viewport: IntSize,

    paddingPx: Float,

    zoom: Float,
    pan: Offset,
): Offset {

    val fit = flowFitScale(
        flow = flow,

        viewportWidth = viewport.width.toFloat(),
        viewportHeight = viewport.height.toFloat(),

        paddingPx = paddingPx,
    )

    val width =
        flow.canvas.width.toFloat() * fit * zoom

    val height =
        flow.canvas.height.toFloat() * fit * zoom

    val maxX = max(
        0f,
        (width - viewport.width) / 2f,
    )

    val maxY = max(
        0f,
        (height - viewport.height) / 2f,
    )

    return Offset(
        x = pan.x.coerceIn(-maxX, maxX),

        y = pan.y.coerceIn(-maxY, maxY),
    )
}


/*
 * ================================================================
 * Flow Preview
 * ================================================================
 */

/**
 * Flow 全屏只读预览。
 *
 * 支持：
 *
 * - 自动适应屏幕。
 * - 双指缩放。
 * - 拖动查看。
 * - 双击放大与复位。
 * - 屏幕尺寸变化时重新适配。
 *
 * 不修改 Flow 原始数据及作者设定的颜色。
 */
@Composable
fun FlowPreviewView(
    flow: MobileFlow,

    onDismiss: () -> Unit,
) {

    /*
     * ============================================================
     * State
     * ============================================================
     */

    var zoom by remember(flow) {
        mutableFloatStateOf(1f)
    }

    var pan by remember(flow) {
        mutableStateOf(Offset.Zero)
    }

    var viewport by remember(flow) {
        mutableStateOf(IntSize.Zero)
    }

    val validCanvas = isValidFlowCanvas(flow)

    val paddingPx = with(LocalDensity.current) {

        DocReaderStyle
            .flowPreviewPadding
            .toPx()
    }

    /*
     * ============================================================
     * Zoom Control
     * ============================================================
     */

    fun resetZoom() {

        zoom = 1f

        pan = Offset.Zero
    }

    fun updateZoom(
        targetZoom: Float,

        centroid: Offset,

        panDelta: Offset = Offset.Zero,
    ) {

        if (
            !validCanvas ||

            viewport.width <= 0 ||

            viewport.height <= 0 ||

            !targetZoom.isFinite() ||

            !centroid.x.isFinite() ||

            !centroid.y.isFinite() ||

            !panDelta.x.isFinite() ||

            !panDelta.y.isFinite()
        ) {
            return
        }

        val nextZoom = targetZoom.coerceIn(
            1f,
            MAX_FLOW_ZOOM,
        )

        val ratio = nextZoom / zoom

        val center = Offset(
            x = viewport.width / 2f,

            y = viewport.height / 2f,
        )

        /*
         * 围绕触摸中心缩放。
         *
         * 避免缩放时总是以屏幕中心为基准，
         * 导致用户正在查看的内容发生明显移动。
         */

        val nextPan =
            pan * ratio +
                    (centroid - center) * (1f - ratio) +
                    panDelta

        zoom = nextZoom

        pan = clampFlowPan(
            flow = flow,

            viewport = viewport,

            paddingPx = paddingPx,

            zoom = zoom,

            pan = nextPan,
        )
    }

    /*
     * ============================================================
     * Preview Dialog
     * ============================================================
     */

    Dialog(
        onDismissRequest = onDismiss,

        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {

        Surface(
            modifier = Modifier.fillMaxSize(),

            color = MaterialTheme.colorScheme.background,
        ) {

            Column(
                modifier = Modifier.fillMaxSize(),
            ) {

                /*
                 * ================================================
                 * Toolbar
                 * ================================================
                 */

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal =
                                DocReaderStyle
                                    .flowPreviewIndicatorPadding,
                        ),

                    verticalAlignment = Alignment.CenterVertically,
                ) {

                    TextButton(
                        onClick = onDismiss,
                    ) {

                        Text("关闭")
                    }

                    Box(
                        modifier = Modifier.weight(1f),

                        contentAlignment = Alignment.Center,
                    ) {

                        Text(
                            text = "流程图",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    TextButton(
                        onClick = {
                            resetZoom()
                        },

                        enabled = validCanvas,
                    ) {

                        Text("适应屏幕")
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme
                        .outlineVariant,
                )

                /*
                 * ================================================
                 * Canvas
                 * ================================================
                 */

                if (!validCanvas) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),

                        contentAlignment = Alignment.Center,
                    ) {

                        Text(
                            text = "流程图暂时无法显示",

                            style = MaterialTheme.typography
                                .bodySmall,

                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }

                } else {

                    FlowCanvasRenderer(
                        flow = flow,

                        zoom = zoom,

                        pan = pan,

                        paddingPx = paddingPx,

                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clipToBounds()

                            /*
                             * Viewport
                             */

                            .onSizeChanged { size ->

                                if (viewport != size) {

                                    viewport = size

                                    resetZoom()
                                }
                            }

                            /*
                             * Double Tap
                             */

                            .pointerInput(
                                flow,

                                viewport,

                                paddingPx,
                            ) {

                                detectTapGestures(
                                    onDoubleTap = { point ->

                                        if (zoom > 1.05f) {

                                            resetZoom()

                                        } else {

                                            updateZoom(
                                                targetZoom =
                                                    DOUBLE_TAP_ZOOM,

                                                centroid = point,
                                            )
                                        }
                                    },
                                )
                            }

                            /*
                             * Pinch and Pan
                             */

                            .pointerInput(
                                flow,

                                viewport,

                                paddingPx,
                            ) {

                                detectTransformGestures {
                                        centroid,
                                        panChange,
                                        zoomChange,
                                        _ ->

                                    updateZoom(
                                        targetZoom =
                                            zoom * zoomChange,

                                        centroid = centroid,

                                        panDelta = panChange,
                                    )
                                }
                            },
                    )
                }
            }
        }
    }
}