package top.role.android.ui.chart.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import top.role.android.ui.chart.ChartStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Radar Canvas 几何布局。
 *
 * 所有尺寸均使用实际 Canvas px。
 */
internal data class RadarGeometry(

    val center: Offset,

    val radius: Float,

    val categoryCount: Int,

    val maximumValue: Double,

    val labelGap: Float,

    ) {

    // MARK: - Polar Point

    fun point(

        index: Int,

        radius: Float = this.radius,

        ): Offset {

        if (categoryCount <= 0) {
            return center
        }

        val angle = -PI / 2.0 +
                index.toDouble() *
                2.0 * PI /
                categoryCount.toDouble()

        return Offset(

            x = center.x +
                    cos(angle).toFloat() * radius,

            y = center.y +
                    sin(angle).toFloat() * radius,
        )
    }

    // MARK: - Value Mapping

    fun radiusForValue(
        value: Double,
    ): Float {

        if (
            !value.isFinite() ||
            !maximumValue.isFinite() ||
            maximumValue <= 0.0
        ) {

            return 0f
        }

        val ratio = (
                value / maximumValue
                ).coerceIn(0.0, 1.0)

        return radius * ratio.toFloat()
    }

    fun valuePoint(

        index: Int,

        value: Double,

        ): Offset {

        return point(

            index = index,

            radius = radiusForValue(value),
        )
    }

    // MARK: - Grid Polygon

    fun gridPolygon(
        radius: Float,
    ): Path {

        val points = List(categoryCount) { index ->

            point(
                index = index,
                radius = radius,
            )
        }

        return buildRadarPolygon(points)
    }

    // MARK: - Series Points

    fun seriesPoints(
        values: List<Double>,
    ): List<Offset> {

        return List(categoryCount) { index ->

            valuePoint(

                index = index,

                value = values.getOrElse(index) {
                    0.0
                },
            )
        }
    }
}

// MARK: - Polygon

internal fun buildRadarPolygon(
    points: List<Offset>,
): Path {

    val path = Path()

    val first = points.firstOrNull()
        ?: return path

    path.moveTo(
        first.x,
        first.y,
    )

    for (index in 1 until points.size) {

        val point = points[index]

        path.lineTo(
            point.x,
            point.y,
        )
    }

    path.close()

    return path
}

// MARK: - Geometry Factory

internal fun createRadarGeometry(

    width: Float,

    height: Float,

    categoryCount: Int,

    maximumValue: Double,

    angleLabelsVisible: Boolean,

    maximumLabelWidthPx: Float,

    maximumLabelHeightPx: Float,

    labelGapPx: Float,

    minimumRadiusPx: Float,

    configuredRadiusRatio: Double?,

    configuredAbsoluteRadiusPx: Float?,

    ): RadarGeometry? {

    if (
        categoryCount < 3 ||
        !width.isFinite() ||
        !height.isFinite() ||
        width <= 0f ||
        height <= 0f ||
        !maximumValue.isFinite() ||
        maximumValue <= 0.0
    ) {

        return null
    }

    val center = Offset(

        x = width / 2f,

        y = height / 2f,
    )

    // MARK: Label Margins

    val marginX = if (angleLabelsVisible) {

        min(

            width *
                    ChartStyle.Radar.MaximumLabelMarginRatio,

            maximumLabelWidthPx / 2f +
                    labelGapPx,
        )

    } else {

        labelGapPx
    }

    val marginY = if (angleLabelsVisible) {

        min(

            height *
                    ChartStyle.Radar.MaximumLabelMarginRatio,

            maximumLabelHeightPx / 2f +
                    labelGapPx,
        )

    } else {

        labelGapPx
    }

    val availableRadius = max(

        0f,

        min(

            width / 2f - marginX,

            height / 2f - marginY,
        ),
    )

    // MARK: Configured Radius

    val radius = when {

        configuredRadiusRatio != null -> {

            availableRadius *
                    configuredRadiusRatio
                        .coerceIn(0.0, 1.0)
                        .toFloat()
        }

        configuredAbsoluteRadiusPx != null &&
                configuredAbsoluteRadiusPx.isFinite() -> {

            min(
                availableRadius,
                configuredAbsoluteRadiusPx,
            )
        }

        else -> {

            availableRadius
        }
    }

    if (
        !radius.isFinite() ||
        radius < minimumRadiusPx ||
        radius <= 0f
    ) {

        return null
    }

    return RadarGeometry(

        center = center,

        radius = radius,

        categoryCount = categoryCount,

        maximumValue = maximumValue,

        labelGap = labelGapPx,
    )
}