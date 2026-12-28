package top.role.android.feature.reading.components.flow

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

import top.role.android.core.model.content.MobileFlowRect
import top.role.android.core.model.content.MobileFlowNode
import top.role.android.core.model.content.MobileFlowEdge

object FlowGeometry {

    data class Point(
        val x: Double,
        val y: Double,
    )

    data class Bounds(
        val x: Double,
        val y: Double,
        val width: Double,
        val height: Double,
    ) {
        val minX get() = x
        val minY get() = y
        val maxX get() = x + width
        val maxY get() = y + height

        val midX get() = x + width / 2
        val midY get() = y + height / 2
    }

    enum class Anchor {
        TOP,
        RIGHT,
        BOTTOM,
        LEFT;

        val isHorizontal: Boolean
            get() = this == LEFT || this == RIGHT

        companion object {
            fun parse(value: String?): Anchor? {
                return when (value) {
                    "top" -> TOP
                    "right" -> RIGHT
                    "bottom" -> BOTTOM
                    "left" -> LEFT
                    else -> null
                }
            }
        }
    }

    data class EdgeGeometry(
        val start: Point,
        val end: Point,

        val fromAnchor: Anchor,
        val toAnchor: Anchor,

        val points: List<Point>,
        val labelPoint: Point,
    )

    private data class EndpointBounds(
        val from: Bounds,
        val to: Bounds,
    )

    /*
     * ================================================================
     * Node Geometry
     * ================================================================
     */

    fun rect(source: MobileFlowRect): Bounds {
        return Bounds(
            x = source.x,
            y = source.y,
            width = source.w,
            height = source.h,
        )
    }

    fun rectCenter(rect: Bounds): Point {
        return Point(
            x = rect.midX,
            y = rect.midY,
        )
    }

    fun nodeCenter(node: MobileFlowNode): Point {
        return rectCenter(rect(node.rect))
    }

    fun nodeBounds(node: MobileFlowNode): Bounds {

        val bounds = rect(node.rect)

        if (node.shapeType != "circle") {
            return bounds
        }

        val center = nodeCenter(node)

        val size = min(
            bounds.width,
            bounds.height,
        )

        return Bounds(
            x = center.x - size / 2,
            y = center.y - size / 2,
            width = size,
            height = size,
        )
    }

    private fun resolveAnchorOffset(
        offset: Double?,
    ): Double {
        return offset
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0.0, 1.0)
            ?: 0.5
    }

    /*
     * 根据节点的真实形状计算锚点。
     */

    fun nodeAnchorPoint(
        node: MobileFlowNode,
        anchor: Anchor,
        anchorOffset: Double? = null,
    ): Point {

        val bounds = nodeBounds(node)
        val center = rectCenter(bounds)

        val halfW = bounds.width / 2
        val halfH = bounds.height / 2

        val t = resolveAnchorOffset(anchorOffset) * 2 - 1

        val horizontal = anchor.isHorizontal

        val alongHalf =
            if (horizontal) halfH else halfW

        val normalHalf =
            if (horizontal) halfW else halfH

        val along = t * alongHalf

        var normal = normalHalf

        when (node.shapeType) {

            "circle", "ellipse" -> {
                normal = normalHalf *
                        sqrt(max(0.0, 1 - t * t))
            }

            "diamond" -> {
                normal = normalHalf * (1 - abs(t))
            }

            "rect", "rounded-rect" -> {

                val defaultRadius =
                    if (node.shapeType == "rounded-rect") {
                        10.0
                    } else {
                        0.0
                    }

                val rawRadius =
                    node.cornerRadius ?: defaultRadius

                val radius =
                    if (rawRadius.isFinite()) {
                        max(0.0, rawRadius)
                    } else {
                        0.0
                    }

                val alongRadius =
                    min(radius, alongHalf)

                val normalRadius =
                    min(radius, normalHalf)

                if (
                    alongRadius > 0 &&
                    normalRadius > 0
                ) {
                    val corner = max(
                        0.0,
                        abs(along) - (alongHalf - alongRadius),
                    )

                    val ratio = min(
                        1.0,
                        corner / alongRadius,
                    )

                    normal =
                        normalHalf - normalRadius +
                                normalRadius *
                                sqrt(max(0.0, 1 - ratio * ratio))
                }
            }
        }

        return when (anchor) {

            Anchor.TOP -> Point(
                center.x + along,
                center.y - normal,
            )

            Anchor.RIGHT -> Point(
                center.x + normal,
                center.y + along,
            )

            Anchor.BOTTOM -> Point(
                center.x + along,
                center.y + normal,
            )

            Anchor.LEFT -> Point(
                center.x - normal,
                center.y + along,
            )
        }
    }

    /*
     * ================================================================
     * Anchor Geometry
     * ================================================================
     */

    fun resolveAutoAnchor(
        from: MobileFlowNode,
        to: MobileFlowNode,
    ): Anchor {

        val a = nodeCenter(from)
        val b = nodeCenter(to)

        val dx = b.x - a.x
        val dy = b.y - a.y

        if (abs(dx) >= abs(dy)) {
            return if (dx >= 0) {
                Anchor.RIGHT
            } else {
                Anchor.LEFT
            }
        }

        return if (dy >= 0) {
            Anchor.BOTTOM
        } else {
            Anchor.TOP
        }
    }

    private fun offsetAnchorPoint(
        point: Point,
        anchor: Anchor,
        distance: Double,
    ): Point {

        return when (anchor) {

            Anchor.TOP ->
                Point(point.x, point.y - distance)

            Anchor.RIGHT ->
                Point(point.x + distance, point.y)

            Anchor.BOTTOM ->
                Point(point.x, point.y + distance)

            Anchor.LEFT ->
                Point(point.x - distance, point.y)
        }
    }

    /*
     * ================================================================
     * Path Geometry
     * ================================================================
     */

    private fun compactPoints(
        points: List<Point>,
    ): List<Point> {

        val result = mutableListOf<Point>()

        for (point in points) {
            val last = result.lastOrNull()

            if (
                last == null ||
                last.x != point.x ||
                last.y != point.y
            ) {
                result.add(point)
            }
        }

        return result
    }

    /*
     * V1 基础路径，作为 V1.1 的回退。
     */

    private fun buildBasicOrthoPoints(
        start: Point,
        end: Point,
        fromAnchor: Anchor,
        toAnchor: Anchor,
        gap: Double,
    ): List<Point> {

        val a = offsetAnchorPoint(
            start,
            fromAnchor,
            gap,
        )

        val b = offsetAnchorPoint(
            end,
            toAnchor,
            gap,
        )

        val fromHorizontal = fromAnchor.isHorizontal
        val toHorizontal = toAnchor.isHorizontal

        if (fromHorizontal && toHorizontal) {

            val midX =
                if (fromAnchor == toAnchor) {

                    if (fromAnchor == Anchor.RIGHT) {
                        max(a.x, b.x)
                    } else {
                        min(a.x, b.x)
                    }

                } else {
                    (a.x + b.x) / 2
                }

            return compactPoints(
                listOf(
                    start,
                    a,
                    Point(midX, a.y),
                    Point(midX, b.y),
                    b,
                    end,
                )
            )
        }

        if (!fromHorizontal && !toHorizontal) {

            val midY =
                if (fromAnchor == toAnchor) {

                    if (fromAnchor == Anchor.BOTTOM) {
                        max(a.y, b.y)
                    } else {
                        min(a.y, b.y)
                    }

                } else {
                    (a.y + b.y) / 2
                }

            return compactPoints(
                listOf(
                    start,
                    a,
                    Point(a.x, midY),
                    Point(b.x, midY),
                    b,
                    end,
                )
            )
        }

        val corner =
            if (fromHorizontal) {
                Point(b.x, a.y)
            } else {
                Point(a.x, b.y)
            }

        return compactPoints(
            listOf(start, a, corner, b, end)
        )
    }

    /*
     * ================================================================
     * Bounded Orthogonal Routing
     * ================================================================
     */

    private fun outerAnchorPoint(
        point: Point,
        anchor: Anchor,
        rect: Bounds,
        gap: Double,
    ): Point {

        return when (anchor) {

            Anchor.TOP ->
                Point(point.x, rect.minY - gap)

            Anchor.RIGHT ->
                Point(rect.maxX + gap, point.y)

            Anchor.BOTTOM ->
                Point(point.x, rect.maxY + gap)

            Anchor.LEFT ->
                Point(rect.minX - gap, point.y)
        }
    }

    /*
     * 允许沿矩形边界通过，但不允许穿过内部。
     */

    private fun crossesRect(
        a: Point,
        b: Point,
        rect: Bounds,
    ): Boolean {

        if (a.x == b.x) {
            return a.x > rect.minX &&
                    a.x < rect.maxX &&
                    max(a.y, b.y) > rect.minY &&
                    min(a.y, b.y) < rect.maxY
        }

        if (a.y == b.y) {
            return a.y > rect.minY &&
                    a.y < rect.maxY &&
                    max(a.x, b.x) > rect.minX &&
                    min(a.x, b.x) < rect.maxX
        }

        return true
    }

    /*
     * 只移除同方向共线的中间点。
     */

    private fun simplifyOrthoPoints(
        points: List<Point>,
    ): List<Point> {

        val result = mutableListOf<Point>()

        for (p in compactPoints(points)) {

            if (result.size >= 2) {

                val a = result[result.size - 2]
                val b = result[result.size - 1]

                val vertical =
                    a.x == b.x &&
                            b.x == p.x &&
                            (b.y - a.y) * (p.y - b.y) > 0

                val horizontal =
                    a.y == b.y &&
                            b.y == p.y &&
                            (b.x - a.x) * (p.x - b.x) > 0

                if (vertical || horizontal) {
                    result[result.lastIndex] = p
                    continue
                }
            }

            result.add(p)
        }

        return result
    }

    private fun hasBacktracking(
        points: List<Point>,
    ): Boolean {

        for (i in 1 until points.lastIndex) {

            val a = points[i - 1]
            val b = points[i]
            val c = points[i + 1]

            val dot =
                (b.x - a.x) * (c.x - b.x) +
                        (b.y - a.y) * (c.y - b.y)

            if (dot < 0) {
                return true
            }
        }

        return false
    }

    /*
     * 保留候选坐标的插入顺序。
     */

    private fun unique(
        values: List<Double>,
    ): List<Double> {
        return values
            .map { if (it == 0.0) 0.0 else it }
            .distinct()
    }

    private fun routeGuides(
        a: Double,
        b: Double,
        lo1: Double,
        hi1: Double,
        lo2: Double,
        hi2: Double,
        gap: Double,
    ): List<Double> {

        val values = mutableListOf(
            a,
            b,
            (a + b) / 2,

            lo1 - gap,
            hi1 + gap,

            lo2 - gap,
            hi2 + gap,
        )

        if (hi1 < lo2) {
            values.add((hi1 + lo2) / 2)
        }

        if (hi2 < lo1) {
            values.add((hi2 + lo1) / 2)
        }

        return unique(values)
    }

    private fun resolveBoundedOrthoPoints(
        start: Point,
        end: Point,
        fromAnchor: Anchor,
        toAnchor: Anchor,
        bounds: EndpointBounds,
        gap: Double,
    ): List<Point>? {

        val from = bounds.from
        val to = bounds.to

        val a = outerAnchorPoint(
            start,
            fromAnchor,
            from,
            gap,
        )

        val b = outerAnchorPoint(
            end,
            toAnchor,
            to,
            gap,
        )

        if (
            crossesRect(start, a, to) ||
            crossesRect(b, end, from)
        ) {
            return null
        }

        val xs = routeGuides(
            a.x,
            b.x,
            from.minX,
            from.maxX,
            to.minX,
            to.maxX,
            gap,
        )

        val ys = routeGuides(
            a.y,
            b.y,
            from.minY,
            from.maxY,
            to.minY,
            to.maxY,
            gap,
        )

        var best: List<Point>? = null

        var bestScore = Double.POSITIVE_INFINITY

        fun consider(interior: List<Point>) {

            val middle = compactPoints(
                listOf(a) + interior + listOf(b)
            )

            for ((p, q) in middle.zipWithNext()) {

                if (
                    crossesRect(p, q, from) ||
                    crossesRect(p, q, to)
                ) {
                    return
                }
            }

            val points = simplifyOrthoPoints(
                listOf(start) + middle + listOf(end)
            )

            if (hasBacktracking(points)) {
                return
            }

            var score =
                max(0, points.size - 2) * gap * 2

            for ((p, q) in points.zipWithNext()) {

                score +=
                    abs(q.x - p.x) +
                            abs(q.y - p.y)
            }

            if (score < bestScore) {

                best = points
                bestScore = score
            }
        }

        // 1. 优先考虑居中路径。

        val midX = (a.x + b.x) / 2
        val midY = (a.y + b.y) / 2

        consider(
            listOf(
                Point(midX, a.y),
                Point(midX, b.y),
            )
        )

        consider(
            listOf(
                Point(a.x, midY),
                Point(b.x, midY),
            )
        )

        if (a.x == b.x || a.y == b.y) {
            consider(emptyList())
        }

        consider(listOf(Point(a.x, b.y)))
        consider(listOf(Point(b.x, a.y)))

        // 2. 两个中间转折点。

        for (x in xs) {

            consider(
                listOf(
                    Point(x, a.y),
                    Point(x, b.y),
                )
            )
        }

        for (y in ys) {

            consider(
                listOf(
                    Point(a.x, y),
                    Point(b.x, y),
                )
            )
        }

        // 3. 三个中间转折点。

        for (x in xs) {

            for (y in ys) {

                consider(
                    listOf(
                        Point(x, a.y),
                        Point(x, y),
                        Point(b.x, y),
                    )
                )

                consider(
                    listOf(
                        Point(a.x, y),
                        Point(x, y),
                        Point(x, b.y),
                    )
                )
            }
        }

        // 4. 前面的路径均失败时，尝试复杂路径。

        if (best == null) {

            for (x1 in xs) {

                for (y in ys) {

                    for (x2 in xs) {

                        consider(
                            listOf(
                                Point(x1, a.y),
                                Point(x1, y),
                                Point(x2, y),
                                Point(x2, b.y),
                            )
                        )
                    }
                }
            }

            for (y1 in ys) {

                for (x in xs) {

                    for (y2 in ys) {

                        consider(
                            listOf(
                                Point(a.x, y1),
                                Point(x, y1),
                                Point(x, y2),
                                Point(b.x, y2),
                            )
                        )
                    }
                }
            }
        }

        return best
    }

    private fun buildOrthoPoints(
        start: Point,
        end: Point,
        fromAnchor: Anchor,
        toAnchor: Anchor,
        gap: Double = 16.0,
        bounds: EndpointBounds,
    ): List<Point> {

        val safeGap =
            if (gap.isFinite() && gap > 0) {
                gap
            } else {
                16.0
            }

        val distances = unique(
            listOf(
                safeGap,
                safeGap / 2,
                safeGap / 4,
                safeGap / 8,
                safeGap / 16,
                min(safeGap, 0.001),
            )
        )

        for (distance in distances) {

            val points = resolveBoundedOrthoPoints(
                start = start,
                end = end,

                fromAnchor = fromAnchor,
                toAnchor = toAnchor,

                bounds = bounds,
                gap = distance,
            )

            if (points != null) {
                return points
            }
        }

        return buildBasicOrthoPoints(
            start = start,
            end = end,

            fromAnchor = fromAnchor,
            toAnchor = toAnchor,

            gap = safeGap,
        )
    }

    /*
     * ================================================================
     * Path Midpoint
     * ================================================================
     */

    fun pathMidpoint(
        points: List<Point>,
    ): Point {

        val first = points.firstOrNull()
            ?: return Point(0.0, 0.0)

        if (points.size == 1) {
            return first
        }

        val lengths = points
            .zipWithNext()
            .map { (a, b) ->
                hypot(
                    b.x - a.x,
                    b.y - a.y,
                )
            }

        val totalLength = lengths.sum()

        if (totalLength <= 0) {
            return first
        }

        var remaining = totalLength / 2

        for ((index, length) in lengths.withIndex()) {

            if (length == 0.0) {
                continue
            }

            if (remaining <= length) {

                val a = points[index]
                val b = points[index + 1]

                val ratio = remaining / length

                return Point(
                    x = a.x + (b.x - a.x) * ratio,
                    y = a.y + (b.y - a.y) * ratio,
                )
            }

            remaining -= length
        }

        return points.last()
    }

    /*
     * ================================================================
     * Edge Geometry
     * ================================================================
     */

    fun resolveEdgeGeometry(
        edge: MobileFlowEdge,
        fromNode: MobileFlowNode,
        toNode: MobileFlowNode,
    ): EdgeGeometry {

        val fromAnchor =
            Anchor.parse(edge.from.anchor)
                ?: resolveAutoAnchor(
                    fromNode,
                    toNode,
                )

        val toAnchor =
            Anchor.parse(edge.to.anchor)
                ?: resolveAutoAnchor(
                    toNode,
                    fromNode,
                )

        val start = nodeAnchorPoint(
            node = fromNode,
            anchor = fromAnchor,
            anchorOffset = edge.from.anchorOffset,
        )

        val end = nodeAnchorPoint(
            node = toNode,
            anchor = toAnchor,
            anchorOffset = edge.to.anchorOffset,
        )

        val points =
            if (edge.routing == "ortho") {

                buildOrthoPoints(
                    start = start,
                    end = end,

                    fromAnchor = fromAnchor,
                    toAnchor = toAnchor,

                    bounds = EndpointBounds(
                        from = nodeBounds(fromNode),
                        to = nodeBounds(toNode),
                    ),
                )

            } else {

                compactPoints(
                    listOf(start, end)
                )
            }

        return EdgeGeometry(
            start = start,
            end = end,

            fromAnchor = fromAnchor,
            toAnchor = toAnchor,

            points = points,

            labelPoint = pathMidpoint(points),
        )
    }
}