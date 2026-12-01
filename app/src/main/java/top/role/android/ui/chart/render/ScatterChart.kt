package top.role.android.ui.chart.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartSizing
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.rememberMobileChartTheme
import top.role.android.ui.chart.seriesColor
import top.role.android.ui.chart.runtime.ChartScatterPoint
import top.role.android.ui.chart.runtime.optionDouble
import top.role.android.ui.chart.runtime.scatterModel
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Scatter 图表阅读端。
 *
 * 数据解释及范围计算由 ScatterDataAdapter 负责。
 * 坐标轴、网格及坐标映射由 ScatterAxis 负责。
 * 这里只负责散点视觉参数及实际绘制。
 */
@Composable
internal fun ScatterChart(
    chart: MobileChartRuntime,
    modifier: Modifier = Modifier,
    display: MobileChartDisplay = MobileChartDisplay.document,
) {

    // MARK: - Model

    val model = remember(chart) {
        chart.scatterModel()
    }

    if (model.isEmpty) {
        ChartEmptyState(
            title = "暂无图表数据",
            modifier = modifier,
            display = display,
        )

        return
    }

    // MARK: - Theme & Sizing

    val theme = rememberMobileChartTheme()

    val sizing = ChartSizing(
        density = LocalDensity.current,
        display = display,
    )

    // MARK: - Axis Style

    val axisStyle = resolveScatterAxisStyle(
        chart = chart,
        theme = theme,
        textPx = {
            sizing.textPx(
                value = it,
                minimum = ChartStyle.Axis.MinimumLabelFontSize,
            )
        },
        sizePx = {
            sizing.sizePx(it)
        },
    )

    // MARK: - Point Color

    val opacity = model.yField
        ?.opacity
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0.0, 1.0)
        ?.toFloat()
        ?: ChartStyle.Scatter.PointOpacity

    val baseColor = theme.seriesColor(
        index = model.yFieldIndex ?: 0,
        override = model.yField?.color,
    )

    val pointColor = baseColor.copy(
        alpha = (
            baseColor.alpha * opacity
        ).coerceIn(0f, 1f)
    )

    // MARK: - Point Size

    val dotSize = chart.optionDouble(
        group = "scatterOptions",
        key = "dotSize",
    )
        ?.coerceIn(
            ChartStyle.Scatter.MinimumDotSize.toDouble(),
            ChartStyle.Scatter.MaximumDotSize.toDouble(),
        )
        ?.toFloat()
        ?: ChartStyle.Scatter.DefaultDotSize

    /*
     * dotSize 是直径。
     *
     * Canvas drawCircle 使用半径，
     * 因此这里除以 2。
     */

    val baseRadiusPx = sizing.sizePx(
        value = dotSize / 2f,
        minimum = ChartStyle.Scatter.MinimumPointRadius,
    )

    // MARK: - Canvas

    Canvas(
        modifier = modifier.fillMaxSize(),
    ) {
        val minimumCanvasSize = sizing.sizePx(
            ChartStyle.Plot.MinimumCanvasSize
        )

        if (
            size.width < minimumCanvasSize ||
            size.height < minimumCanvasSize
        ) {
            return@Canvas
        }

        // MARK: Geometry

        val geometry = createScatterGeometry(
            width = size.width,
            height = size.height,
            model = model,
            style = axisStyle,
        ) ?: return@Canvas

        // MARK: Grid

        drawScatterGrid(
            geometry = geometry,
            style = axisStyle,
        )

        // MARK: Points

        clipRect(
            left = geometry.plot.left,
            top = geometry.plot.top,
            right = geometry.plot.right,
            bottom = geometry.plot.bottom,
        ) {

            model.points.forEach { point ->
                val radius = scatterPointRadius(
                    point = point,
                    baseRadiusPx = baseRadiusPx,
                    maximumSize = model.maximumSize,
                )

                drawCircle(
                    color = pointColor,
                    radius = radius,
                    center = Offset(
                        x = geometry.valueX(
                            point.xValue
                        ),
                        y = geometry.valueY(
                            point.yValue
                        ),
                    ),
                )
            }
        }

        // MARK: Axes

        drawScatterAxes(
            geometry = geometry,
            model = model,
            style = axisStyle,
        )
    }
}

// MARK: - Point Radius

/**
 * sizeKey 对应数值控制面积，
 * 而不是直接控制半径。
 */
private fun scatterPointRadius(
    point: ChartScatterPoint,
    baseRadiusPx: Float,
    maximumSize: Double?,
): Float {

    val value = point.size
        ?: return baseRadiusPx

    if (
        maximumSize == null ||
        !maximumSize.isFinite() ||
        maximumSize <= 0.0
    ) {
        return baseRadiusPx
    }

    val ratio = (
            value / maximumSize
            ).coerceIn(0.0, 1.0)

    val multiplier = max(
        ChartStyle.Scatter.MinimumAreaMultiplier,
        ChartStyle.Scatter.MaximumAreaMultiplier * ratio.toFloat(),
    )

    return baseRadiusPx * sqrt(multiplier)
}