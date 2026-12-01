package top.role.android.ui.chart.render

import androidx.compose.ui.geometry.Offset
import top.role.android.ui.chart.ChartStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Radial Canvas 几何布局。
 *
 * 所有尺寸均为实际 Canvas px，
 * 所有角度均为 Canvas degrees。
 */
internal data class RadialGeometry(

    val center: Offset,

    val innerRadius: Float,

    val outerRadius: Float,

    val barSize: Float,

    val gap: Float,

    val startAngle: Float,

    val sweepAngle: Float,

    ) {

    val radialSpan: Float
        get() = outerRadius - innerRadius

    fun trackRadius(
        index: Int,
    ): Float {

        return outerRadius -
                barSize / 2f -
                index * (barSize + gap)
    }
}

// MARK: - Geometry Factory

internal fun createRadialGeometry(

    width: Float,

    height: Float,

    itemCount: Int,

    innerRadiusRatio: Double,

    outerRadiusRatio: Double,

    requestedBarSizePx: Float?,

    preferredGapPx: Float,

    minimumOuterRadiusPx: Float,

    minimumRadialSpanPx: Float,

    webStartAngle: Double,

    webEndAngle: Double,

    ): RadialGeometry? {

    if (
        itemCount <= 0 ||
        !width.isFinite() ||
        !height.isFinite() ||
        width <= 0f ||
        height <= 0f
    ) {
        return null
    }

    // MARK: Center & Radius

    val center = Offset(
        x = width / 2f,
        y = height / 2f,
    )

    val baseRadius = min(
        width,
        height,
    ) / 2f

    val outerRadius = max(

        minimumOuterRadiusPx,

        baseRadius *
                outerRadiusRatio.toFloat(),

        ).coerceAtMost(baseRadius)

    val minimumSpan = minimumRadialSpanPx
        .coerceIn(0f, outerRadius)

    val innerRadius = (
            baseRadius * innerRadiusRatio.toFloat()
            ).coerceIn(
            0f,
            outerRadius - minimumSpan,
        )

    val radialSpan = outerRadius - innerRadius

    if (
        !radialSpan.isFinite() ||
        radialSpan <= 0f
    ) {
        return null
    }

    // MARK: Track Gap

    val gap = if (itemCount > 1) {

        val preferred = max(

            preferredGapPx,

            radialSpan *
                    ChartStyle.Radial.GapRatio,
        )

        val maximum = radialSpan *
                ChartStyle.Radial.MaximumGapShare /
                (itemCount - 1)

        min(
            preferred,
            maximum,
        )

    } else {

        0f
    }

    // MARK: Bar Size

    val automaticBarSize = (

            radialSpan -
                    gap * (itemCount - 1)

            ) / itemCount

    val requested = requestedBarSizePx
        ?.takeIf {
            it.isFinite() && it > 0f
        }

    val barSize = min(

        requested ?: automaticBarSize,

        automaticBarSize,
    )

    if (
        !barSize.isFinite() ||
        barSize <= 0f
    ) {
        return null
    }

    // MARK: Web -> Canvas Angle

    val startAngle = (
            -(webStartAngle % 360.0)
            ).toFloat()

    val sweepAngle = (
            webStartAngle - webEndAngle
            ).coerceIn(

            -ChartStyle.Radial.MaximumSweepAngle,

            ChartStyle.Radial.MaximumSweepAngle,

            ).toFloat()

    if (
        !startAngle.isFinite() ||
        !sweepAngle.isFinite() ||
        abs(sweepAngle) <= 0.000001f
    ) {
        return null
    }

    return RadialGeometry(

        center = center,

        innerRadius = innerRadius,

        outerRadius = outerRadius,

        barSize = barSize,

        gap = gap,

        startAngle = startAngle,

        sweepAngle = sweepAngle,
    )
}