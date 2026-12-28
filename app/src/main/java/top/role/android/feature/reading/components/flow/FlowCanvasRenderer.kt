package top.role.android.feature.reading.components.flow

import android.graphics.Canvas as NativeCanvas
import android.graphics.Color as NativeColor
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

import top.role.android.ui.theme.AppContentColors
import top.role.android.ui.theme.LocalTopRoleDarkTheme
import top.role.android.core.model.content.MobileFlow
import top.role.android.core.model.content.MobileFlowNode
import top.role.android.core.model.content.MobileFlowEdge
import top.role.android.core.model.content.MobileFlowLabel


/*
 * ================================================================
 * Render Items
 * ================================================================
 */

private sealed interface FlowRenderContent {

    data class Node(
        val node: MobileFlowNode,
    ) : FlowRenderContent

    data class Edge(
        val edge: MobileFlowEdge,
        val geometry: FlowGeometry.EdgeGeometry,
    ) : FlowRenderContent
}


private data class FlowRenderItem(
    val content: FlowRenderContent,

    val zIndex: Double,
    val order: Int,
)


internal fun isValidFlowCanvas(
    flow: MobileFlow,
): Boolean {

    val width = flow.canvas.width
    val height = flow.canvas.height

    return width.isFinite() &&
            height.isFinite() &&
            width > 0 &&
            height > 0 &&
            width.toFloat().isFinite() &&
            height.toFloat().isFinite() &&
            width.toFloat() > 0 &&
            height.toFloat() > 0 &&
            (width / height).toFloat().isFinite() &&
            (width / height).toFloat() > 0
}


private fun makeRenderItems(
    flow: MobileFlow,
): List<FlowRenderItem>? {

    if (!isValidFlowCanvas(flow)) {
        return null
    }

    val nodeMap = mutableMapOf<String, MobileFlowNode>()

    for (node in flow.nodes) {

        val rect = node.rect

        if (
            nodeMap.containsKey(node.id) ||

            !listOf(
                rect.x,
                rect.y,
                rect.w,
                rect.h,
            ).all {
                it.isFinite() &&
                        it.toFloat().isFinite()
            } ||

            rect.w <= 0 ||
            rect.h <= 0
        ) {
            return null
        }

        nodeMap[node.id] = node
    }

    val items = mutableListOf<FlowRenderItem>()

    flow.edges.forEachIndexed { index, edge ->

        val from = nodeMap[edge.from.nodeId]
            ?: return null

        val to = nodeMap[edge.to.nodeId]
            ?: return null

        val geometry = FlowGeometry.resolveEdgeGeometry(
            edge = edge,
            fromNode = from,
            toNode = to,
        )

        if (
            geometry.points.any {
                !it.x.toFloat().isFinite() ||
                        !it.y.toFloat().isFinite()
            }
        ) {
            return null
        }

        items.add(
            FlowRenderItem(
                content = FlowRenderContent.Edge(
                    edge = edge,
                    geometry = geometry,
                ),

                zIndex = edge.zIndex
                    ?.takeIf { it.isFinite() }
                    ?: 0.0,

                order = index,
            )
        )
    }

    flow.nodes.forEachIndexed { index, node ->

        items.add(
            FlowRenderItem(
                content = FlowRenderContent.Node(node),

                zIndex = node.zIndex
                    ?.takeIf { it.isFinite() }
                    ?: 1.0,

                order = flow.edges.size + index,
            )
        )
    }

    return items.sortedWith(
        compareBy<FlowRenderItem> { it.zIndex }
            .thenBy { it.order }
    )
}


/*
 * ================================================================
 * Viewport
 * ================================================================
 */

internal fun flowFitScale(
    flow: MobileFlow,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float = 0f,
): Float {

    if (
        !isValidFlowCanvas(flow) ||
        viewportWidth <= 0f ||
        viewportHeight <= 0f
    ) {
        return 0f
    }

    val width = (viewportWidth - paddingPx * 2)
        .coerceAtLeast(1f)

    val height = (viewportHeight - paddingPx * 2)
        .coerceAtLeast(1f)

    return min(
        width / flow.canvas.width.toFloat(),
        height / flow.canvas.height.toFloat(),
    ).takeIf {
        it.isFinite() && it > 0f
    } ?: 0f
}


/*
 * ================================================================
 * Canvas Renderer
 * ================================================================
 */

@Composable
fun FlowCanvasRenderer(
    flow: MobileFlow,
    modifier: Modifier = Modifier,

    background: Color? = null,

    zoom: Float = 1f,
    pan: Offset = Offset.Zero,

    paddingPx: Float = 0f,

    resolveContentColor: (String) -> Color? = { null },
) {

    val isDark = LocalTopRoleDarkTheme.current

    val colorResolver: (String) -> Color? = remember(
        isDark,
        resolveContentColor,
    ) {

        { raw ->

            AppContentColors.resolveCss(
                raw = raw,
                isDark = isDark,
            ) ?: resolveContentColor(raw)
        }
    }

    val items = remember(flow) {
        makeRenderItems(flow)
    }

    if (items == null) {

        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "流程图暂时无法显示",

                style = MaterialTheme.typography.bodySmall,

                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
            )
        }

        return
    }

    Canvas(
        modifier = modifier.semantics {
            contentDescription =
                "流程图，${flow.nodes.size} 个形状，" +
                        "${flow.edges.size} 条连接线"
        },
    ) {

        val logicalWidth = flow.canvas.width.toFloat()
        val logicalHeight = flow.canvas.height.toFloat()

        val fit = flowFitScale(
            flow = flow,
            viewportWidth = size.width,
            viewportHeight = size.height,
            paddingPx = paddingPx,
        )

        val scale = fit * zoom

        if (!scale.isFinite() || scale <= 0f) {
            return@Canvas
        }

        val translateX =
            (size.width - logicalWidth * scale) / 2f +
                    pan.x

        val translateY =
            (size.height - logicalHeight * scale) / 2f +
                    pan.y

        drawIntoCanvas { canvas ->

            val native = canvas.nativeCanvas

            val saved = native.save()

            try {

                native.translate(
                    translateX,
                    translateY,
                )

                native.scale(scale, scale)

                native.clipRect(
                    0f,
                    0f,
                    logicalWidth,
                    logicalHeight,
                )

                background?.let { color ->

                    native.drawRect(
                        0f,
                        0f,
                        logicalWidth,
                        logicalHeight,

                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            this.color = color.toArgb()
                        },
                    )
                }

                items.forEach { item ->

                    when (val content = item.content) {

                        is FlowRenderContent.Node -> {

                            drawNodeShape(
                                canvas = native,
                                node = content.node,
                                resolver = colorResolver,
                            )

                            drawLabel(
                                canvas = native,
                                label = content.node.label,

                                center = FlowGeometry.nodeCenter(
                                    content.node,
                                ),

                                bounds = FlowGeometry.rect(
                                    content.node.rect,
                                ),

                                resolver = colorResolver,
                            )
                        }

                        is FlowRenderContent.Edge -> {

                            drawEdge(
                                canvas = native,
                                edge = content.edge,
                                geometry = content.geometry,
                                resolver = colorResolver,
                            )

                            drawLabel(
                                canvas = native,
                                label = content.edge.label,

                                center = content.geometry.labelPoint,

                                bounds = null,

                                resolver = colorResolver,
                            )
                        }
                    }
                }

            } finally {
                native.restoreToCount(saved)
            }
        }
    }
}


/*
 * ================================================================
 * Stroke
 * ================================================================
 */

private fun strokeWidth(
    value: Double?,
): Float {

    return value
        ?.takeIf {
            it.isFinite() &&
                    it.toFloat().isFinite()
        }
        ?.coerceAtLeast(0.0)
        ?.toFloat()
        ?: 2f
}


private fun strokePaint(
    color: Int,
    width: Float,
    dashStyle: String?,
): Paint {

    return Paint(Paint.ANTI_ALIAS_FLAG).apply {

        this.color = color

        style = Paint.Style.STROKE

        strokeWidth = width

        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND

        pathEffect = when (dashStyle) {

            "dashed" -> DashPathEffect(
                floatArrayOf(8f, 5f),
                0f,
            )

            "dotted" -> DashPathEffect(
                floatArrayOf(2f, 4f),
                0f,
            )

            else -> null
        }
    }
}


/*
 * ================================================================
 * Node Shapes
 * ================================================================
 */

private fun FlowGeometry.Bounds.toRectF(): RectF {

    return RectF(
        minX.toFloat(),
        minY.toFloat(),
        maxX.toFloat(),
        maxY.toFloat(),
    )
}


private fun nodePath(
    node: MobileFlowNode,
): Path? {

    val rect = FlowGeometry.rect(
        node.rect
    ).toRectF()

    return Path().apply {

        when (node.shapeType) {

            "rect" -> {
                addRect(rect, Path.Direction.CW)
            }

            "rounded-rect" -> {

                val radius = node.cornerRadius
                    ?.takeIf { it.isFinite() }
                    ?.toFloat()
                    ?: 12f

                val safeRadius = radius.coerceIn(
                    0f,
                    min(rect.width(), rect.height()) / 2f,
                )

                addRoundRect(
                    rect,
                    safeRadius,
                    safeRadius,
                    Path.Direction.CW,
                )
            }

            "circle" -> {

                addOval(
                    FlowGeometry.nodeBounds(node).toRectF(),
                    Path.Direction.CW,
                )
            }

            "ellipse" -> {
                addOval(rect, Path.Direction.CW)
            }

            "diamond" -> {

                moveTo(
                    rect.centerX(),
                    rect.top,
                )

                lineTo(
                    rect.right,
                    rect.centerY(),
                )

                lineTo(
                    rect.centerX(),
                    rect.bottom,
                )

                lineTo(
                    rect.left,
                    rect.centerY(),
                )

                close()
            }

            else -> return null
        }
    }
}


private fun applyOpacity(
    color: Int,
    opacity: Double?,
): Int {

    val value = opacity
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0.0, 1.0)
        ?: 1.0

    return NativeColor.argb(
        (NativeColor.alpha(color) * value).roundToInt(),
        NativeColor.red(color),
        NativeColor.green(color),
        NativeColor.blue(color),
    )
}


private fun drawNodeShape(
    canvas: NativeCanvas,
    node: MobileFlowNode,
    resolver: (String) -> Color?,
) {

    val path = nodePath(node)
        ?: return

    resolveFlowColor(
        value = node.fillColor,
        fallback = "#ffffff",
        resolver = resolver,
    )?.let { fill ->

        canvas.drawPath(
            path,

            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyOpacity(fill, node.opacity)
                style = Paint.Style.FILL
            },
        )
    }

    val width = strokeWidth(node.strokeWidth)

    if (width <= 0f) {
        return
    }

    resolveFlowColor(
        value = node.strokeColor,
        fallback = "#64748b",
        resolver = resolver,
    )?.let { stroke ->

        canvas.drawPath(
            path,

            strokePaint(
                color = applyOpacity(
                    stroke,
                    node.opacity,
                ),

                width = width,
                dashStyle = node.dashStyle,
            ),
        )
    }
}


/*
 * ================================================================
 * Edge
 * ================================================================
 */

private fun drawEdge(
    canvas: NativeCanvas,
    edge: MobileFlowEdge,
    geometry: FlowGeometry.EdgeGeometry,
    resolver: (String) -> Color?,
) {

    val points = geometry.points

    if (points.size < 2) {
        return
    }

    val stroke = resolveFlowColor(
        value = edge.strokeColor,
        fallback = "#64748b",
        resolver = resolver,
    ) ?: return

    val width = strokeWidth(edge.strokeWidth)

    if (width > 0f) {

        val path = Path().apply {

            moveTo(
                points.first().x.toFloat(),
                points.first().y.toFloat(),
            )

            points.drop(1).forEach { point ->

                lineTo(
                    point.x.toFloat(),
                    point.y.toFloat(),
                )
            }
        }

        canvas.drawPath(
            path,

            strokePaint(
                color = stroke,
                width = width,
                dashStyle = edge.dashStyle,
            ),
        )
    }

    if (edge.arrowHeadStart == true) {

        drawArrow(
            canvas = canvas,

            from = points[1],
            to = points[0],

            color = stroke,
        )
    }

    if (edge.arrowHeadEnd == true) {

        drawArrow(
            canvas = canvas,

            from = points[points.lastIndex - 1],
            to = points.last(),

            color = stroke,
        )
    }
}


/*
 * ================================================================
 * Arrow
 * ================================================================
 */

private fun drawArrow(
    canvas: NativeCanvas,

    from: FlowGeometry.Point,
    to: FlowGeometry.Point,

    color: Int,
) {

    val dx = to.x - from.x
    val dy = to.y - from.y

    val magnitude = hypot(dx, dy)

    if (!magnitude.isFinite() || magnitude <= 0) {
        return
    }

    val ux = dx / magnitude
    val uy = dy / magnitude

    val length = 10.0
    val halfWidth = 5.0

    val baseX = to.x - length * ux
    val baseY = to.y - length * uy

    val path = Path().apply {

        moveTo(
            to.x.toFloat(),
            to.y.toFloat(),
        )

        lineTo(
            (baseX - halfWidth * uy).toFloat(),
            (baseY + halfWidth * ux).toFloat(),
        )

        lineTo(
            (baseX + halfWidth * uy).toFloat(),
            (baseY - halfWidth * ux).toFloat(),
        )

        close()
    }

    canvas.drawPath(
        path,

        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        },
    )
}


/*
 * ================================================================
 * Label
 * ================================================================
 */

private fun labelTypeface(
    weight: Double?,
): Typeface {

    val resolved =
        when (weight) {
            500.0 -> 500
            600.0 -> 600
            700.0 -> 700
            else -> 400
        }

    return if (Build.VERSION.SDK_INT >= 28) {

        Typeface.create(
            Typeface.DEFAULT,
            resolved,
            false,
        )

    } else {

        when (resolved) {

            500 -> Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL,
            )

            600, 700 -> Typeface.DEFAULT_BOLD

            else -> Typeface.DEFAULT
        }
    }
}


private fun drawLabel(
    canvas: NativeCanvas,

    label: MobileFlowLabel?,

    center: FlowGeometry.Point,

    bounds: FlowGeometry.Bounds?,

    resolver: (String) -> Color?,
) {

    if (label == null || label.text.isEmpty()) {
        return
    }

    val color = resolveFlowColor(
        value = label.color,
        fallback = "#1e293b",
        resolver = resolver,
    ) ?: return

    val fontSize = label.fontSize
        ?.takeIf {
            it.isFinite() && it > 0 &&
                    it.toFloat().isFinite()
        }
        ?: 16.0

    val lineHeight = label.lineHeight
        ?.takeIf { it.isFinite() && it > 0 }
        ?: (fontSize * 1.4)

    val padding = label.padding
        ?.takeIf { it.isFinite() }
        ?: 12.0

    val lines = label.text
        .replace("\r\n", "\n")
        .split('\n')

    val totalHeight =
        (lines.size - 1).coerceAtLeast(0) * lineHeight

    var x = center.x

    var firstY = center.y - totalHeight / 2

    var alignment = Paint.Align.CENTER

    bounds?.let { rect ->

        when (label.align) {

            "left" -> {
                x = rect.minX + padding
                alignment = Paint.Align.LEFT
            }

            "right" -> {
                x = rect.maxX - padding
                alignment = Paint.Align.RIGHT
            }
        }

        when (label.verticalAlign) {

            "top" -> {

                firstY =
                    rect.minY + padding + fontSize / 2
            }

            "bottom" -> {

                firstY =
                    rect.maxY - padding -
                            fontSize / 2 - totalHeight
            }
        }
    }

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {

        this.color = color

        textSize = fontSize.toFloat()

        typeface = labelTypeface(label.fontWeight)

        textAlign = alignment

        style = Paint.Style.FILL
    }

    val metrics = paint.fontMetrics

    /*
     * Android drawText 使用 baseline。
     * 转换为与 iOS Canvas 相同的垂直中心定位。
     */

    val baselineOffset =
        -(metrics.ascent + metrics.descent) / 2f

    lines.forEachIndexed { index, line ->

        canvas.drawText(
            line,

            x.toFloat(),

            (firstY + index * lineHeight).toFloat() +
                    baselineOffset,

            paint,
        )
    }
}


/*
 * ================================================================
 * Color
 * ================================================================
 */

private fun resolveFlowColor(
    value: String?,
    fallback: String,
    resolver: (String) -> Color?,
): Int? {

    val raw = value
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: fallback

    if (raw.equals("none", ignoreCase = true)) {
        return null
    }

    return resolver(raw)?.toArgb()

        ?: AppContentColors
            .resolveLiteral(fallback)
            ?.toArgb()
}
