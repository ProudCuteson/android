package top.role.android.ui.chart.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import top.role.android.ui.chart.runtime.ChartCurveType

// MARK: - Line Path

internal fun buildCartesianPath(
    points: List<Offset>,
    curveType: ChartCurveType,
): Path {

    val path = Path()

    if (points.isEmpty()) {
        return path
    }

    val first = points.first()

    path.moveTo(
        first.x,
        first.y,
    )

    appendCartesianCurve(
        path = path,
        points = points,
        curveType = curveType,
    )

    return path
}

// MARK: - Area Path

internal fun buildCartesianAreaPath(
    points: List<Offset>,
    baselineY: Float,
    curveType: ChartCurveType,
): Path {

    val path = Path()

    if (points.isEmpty()) {
        return path
    }

    val first = points.first()
    val last = points.last()

    path.moveTo(
        first.x,
        baselineY,
    )

    path.lineTo(
        first.x,
        first.y,
    )

    appendCartesianCurve(
        path = path,
        points = points,
        curveType = curveType,
    )

    path.lineTo(
        last.x,
        baselineY,
    )

    path.close()

    return path
}

// MARK: - Curve Dispatch

private fun appendCartesianCurve(
    path: Path,
    points: List<Offset>,
    curveType: ChartCurveType,
) {

    if (points.size <= 1) {
        return
    }

    when (curveType) {

        ChartCurveType.Linear ->
            appendLinearPath(
                path = path,
                points = points,
            )

        ChartCurveType.Step ->
            appendStepCenterPath(
                path = path,
                points = points,
            )

        ChartCurveType.StepBefore ->
            appendStepBeforePath(
                path = path,
                points = points,
            )

        ChartCurveType.StepAfter ->
            appendStepAfterPath(
                path = path,
                points = points,
            )

        ChartCurveType.Smooth ->
            appendSmoothPath(
                path = path,
                points = points,
            )
    }
}

// MARK: - Linear

private fun appendLinearPath(
    path: Path,
    points: List<Offset>,
) {

    for (index in 1 until points.size) {

        val point = points[index]

        path.lineTo(
            point.x,
            point.y,
        )
    }
}

// MARK: - Step Center

private fun appendStepCenterPath(
    path: Path,
    points: List<Offset>,
) {

    for (index in 1 until points.size) {

        val previous = points[index - 1]
        val current = points[index]

        val middleX =
            (previous.x + current.x) / 2f

        path.lineTo(
            middleX,
            previous.y,
        )

        path.lineTo(
            middleX,
            current.y,
        )

        path.lineTo(
            current.x,
            current.y,
        )
    }
}

// MARK: - Step Before

private fun appendStepBeforePath(
    path: Path,
    points: List<Offset>,
) {

    for (index in 1 until points.size) {

        val previous = points[index - 1]
        val current = points[index]

        path.lineTo(
            previous.x,
            current.y,
        )

        path.lineTo(
            current.x,
            current.y,
        )
    }
}

// MARK: - Step After

private fun appendStepAfterPath(
    path: Path,
    points: List<Offset>,
) {

    for (index in 1 until points.size) {

        val previous = points[index - 1]
        val current = points[index]

        path.lineTo(
            current.x,
            previous.y,
        )

        path.lineTo(
            current.x,
            current.y,
        )
    }
}

// MARK: - Smooth

private fun appendSmoothPath(
    path: Path,
    points: List<Offset>,
) {

    if (points.size < 3) {

        appendLinearPath(
            path = path,
            points = points,
        )

        return
    }

    for (index in 0 until points.lastIndex) {

        val p0 = points[
            (index - 1).coerceAtLeast(0)
        ]

        val p1 = points[index]

        val p2 = points[index + 1]

        val p3 = points[
            (index + 2).coerceAtMost(points.lastIndex)
        ]

        val control1 = Offset(

            x = p1.x +
                    (p2.x - p0.x) / 6f,

            y = p1.y +
                    (p2.y - p0.y) / 6f,
        )

        val control2 = Offset(

            x = p2.x -
                    (p3.x - p1.x) / 6f,

            y = p2.y -
                    (p3.y - p1.y) / 6f,
        )

        path.cubicTo(

            control1.x,
            control1.y,

            control2.x,
            control2.y,

            p2.x,
            p2.y,
        )
    }
}