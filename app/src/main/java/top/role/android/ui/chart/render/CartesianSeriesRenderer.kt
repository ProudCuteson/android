package top.role.android.ui.chart.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartTheme
import top.role.android.ui.chart.seriesColor
import top.role.android.ui.chart.runtime.CartesianSeries
import top.role.android.ui.chart.runtime.ChartCurveType
import top.role.android.ui.chart.runtime.ChartSeriesType
import kotlin.math.abs
import kotlin.math.min

// MARK: - Series Appearance

internal data class CartesianSeriesAppearance(
    val color: Color,
    val opacity: Float,
    val areaOpacity: Float,
    val lineWidthPx: Float,
    val dotRadiusPx: Float,
    val scatterRadiusPx: Float,
    val dashEffect: PathEffect?,
)

internal data class CartesianRenderSeries(
    val series: CartesianSeries,
    val appearance: CartesianSeriesAppearance,
)

// MARK: - Resolve Appearance

internal fun resolveCartesianRenderSeries(
    series: CartesianSeries,
    theme: MobileChartTheme,
    sizePx: (Float) -> Float,
): CartesianRenderSeries {

    val field = series.field

    val opacity = field.opacity
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0.0, 1.0)
        ?.toFloat()
        ?: ChartStyle.Cartesian.SeriesOpacity

    val areaOpacity = field.opacity
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0.0, 1.0)
        ?.toFloat()
        ?: ChartStyle.Cartesian.AreaOpacity

    val lineWidth = field.strokeWidth
        ?.takeIf { it.isFinite() }
        ?.coerceIn(
            ChartStyle.Cartesian.MinimumLineWidth.toDouble(),
            ChartStyle.Cartesian.MaximumLineWidth.toDouble(),
        )
        ?.toFloat()
        ?: ChartStyle.Cartesian.LineWidth

    val scatterRadius = field.strokeWidth
        ?.times(
            ChartStyle.Cartesian.ScatterStrokeWidthMultiplier
        )
        ?.takeIf { it.isFinite() }
        ?.coerceIn(
            ChartStyle.Cartesian.MinimumScatterRadius.toDouble(),
            ChartStyle.Cartesian.MaximumScatterRadius.toDouble(),
        )
        ?.toFloat()
        ?: ChartStyle.Cartesian.ScatterRadius

    return CartesianRenderSeries(

        series = series,

        appearance = CartesianSeriesAppearance(

            color = theme.seriesColor(
                index = series.fieldIndex,
                override = field.color,
            ),

            opacity = opacity,

            areaOpacity = areaOpacity,

            lineWidthPx = sizePx(lineWidth),

            dotRadiusPx = sizePx(
                ChartStyle.Cartesian.DotRadius
            ),

            scatterRadiusPx = sizePx(scatterRadius),

            dashEffect = chartDashEffect(
                raw = field.strokeDasharray,
                sizePx = sizePx,
            ),
        ),
    )
}

// MARK: - Series Drawing

internal fun DrawScope.drawCartesianSeries(
    geometry: CartesianGeometry,
    series: List<CartesianRenderSeries>,
    curveType: ChartCurveType,
    sizePx: (Float) -> Float,
) {

    val areaSeries = series.filter {
        it.series.seriesType == ChartSeriesType.Area
    }

    val barSeries = series.filter {
        it.series.seriesType == ChartSeriesType.Bar
    }

    val lineSeries = series.filter {
        it.series.seriesType == ChartSeriesType.Line
    }

    val scatterSeries = series.filter {
        it.series.seriesType == ChartSeriesType.Scatter
    }

    val plot = geometry.plot

    /*
     * 数据图形限制在 Plot 内部。
     *
     * 特别是 Smooth 曲线可能产生局部过冲，
     * 避免覆盖坐标轴文字及其他界面。
     */

    clipRect(
        left = plot.left,
        top = plot.top,
        right = plot.right,
        bottom = plot.bottom,
    ) {

        // Area -> Bar -> Line -> Scatter

        areaSeries.forEach { item ->

            drawAreaSeries(
                geometry = geometry,
                item = item,
                curveType = curveType,
            )
        }

        drawBarSeries(
            geometry = geometry,
            series = barSeries,
            sizePx = sizePx,
        )

        lineSeries.forEach { item ->

            drawLineSeries(
                geometry = geometry,
                item = item,
                curveType = curveType,
            )
        }

        scatterSeries.forEach { item ->

            drawScatterSeries(
                geometry = geometry,
                item = item,
            )
        }
    }
}

// MARK: - Line

private fun DrawScope.drawLineSeries(
    geometry: CartesianGeometry,
    item: CartesianRenderSeries,
    curveType: ChartCurveType,
) {

    val series = item.series

    val appearance = item.appearance

    val points = geometry.seriesOffsets(series)

    if (points.isEmpty()) {
        return
    }

    val color = appearance.color.withOpacity(
        appearance.opacity
    )

    if (points.size > 1) {

        val path = buildCartesianPath(
            points = points,
            curveType = curveType,
        )

        drawPath(
            path = path,
            color = color,

            style = Stroke(
                width = appearance.lineWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = appearance.dashEffect,
            ),
        )
    }

    /*
     * dot 按系列控制。
     *
     * 单数据点即使没有开启 dot，
     * 也保留一个可见标记。
     */

    if (
        series.field.dot == true ||
        points.size == 1
    ) {

        points.forEach { point ->

            drawCircle(
                color = color,
                radius = appearance.dotRadiusPx,
                center = point,
            )
        }
    }
}

// MARK: - Area

private fun DrawScope.drawAreaSeries(
    geometry: CartesianGeometry,
    item: CartesianRenderSeries,
    curveType: ChartCurveType,
) {

    val series = item.series

    val appearance = item.appearance

    val points = geometry.seriesOffsets(series)

    if (points.isEmpty()) {
        return
    }

    val baselineY = geometry.zeroY(series.axis)

    val color = appearance.color.withOpacity(
        appearance.opacity
    )

    if (points.size > 1) {

        val fillPath = buildCartesianAreaPath(
            points = points,
            baselineY = baselineY,
            curveType = curveType,
        )

        drawPath(
            path = fillPath,
            color = appearance.color.withOpacity(
                appearance.areaOpacity
            ),
        )

        /*
         * 保留 Android 现有 Area 轮廓线。
         */

        val linePath = buildCartesianPath(
            points = points,
            curveType = curveType,
        )

        drawPath(
            path = linePath,
            color = color,

            style = Stroke(
                width = appearance.lineWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = appearance.dashEffect,
            ),
        )
    }

    if (
        series.field.dot == true ||
        points.size == 1
    ) {

        points.forEach { point ->

            drawCircle(
                color = color,
                radius = appearance.dotRadiusPx,
                center = point,
            )
        }
    }
}

// MARK: - Bar

private fun DrawScope.drawBarSeries(
    geometry: CartesianGeometry,
    series: List<CartesianRenderSeries>,
    sizePx: (Float) -> Float,
) {

    if (
        geometry.categoryCount == 0 ||
        series.isEmpty()
    ) {
        return
    }

    val groupWidth =
        geometry.categoryWidth *
                ChartStyle.Cartesian.BarGroupWidthRatio

    val barSlotWidth =
        groupWidth / series.size

    val gap = min(
        sizePx(ChartStyle.Cartesian.BarGap),
        barSlotWidth * 0.35f,
    )

    val barWidth = barSlotWidth - gap

    if (barWidth <= 0f) {
        return
    }

    series.forEachIndexed { seriesIndex, item ->

        val data = item.series

        val appearance = item.appearance

        val color = appearance.color.withOpacity(
            appearance.opacity
        )

        // 每个系列使用自身所属轴的零基线。

        val baselineY = geometry.zeroY(data.axis)

        val byCategory = data.points.associateBy {
            it.xLabel
        }

        geometry.xLabels.forEachIndexed categoryLoop@{
                categoryIndex, label ->

            val point = byCategory[label]
                ?: return@categoryLoop

            val categoryCenter =
                geometry.categoryX(categoryIndex)

            val groupLeft =
                categoryCenter - groupWidth / 2f

            val left =
                groupLeft +
                        seriesIndex * barSlotWidth +
                        gap / 2f

            val valueY = geometry.valueY(
                value = point.yValue,
                axis = data.axis,
            )

            val top = min(
                baselineY,
                valueY,
            )

            val barHeight = abs(
                baselineY - valueY
            )

            /*
             * 零值保持零高度。
             * 不人为绘制一个代表非零值的柱体。
             */

            if (barHeight <= 0f) {
                return@categoryLoop
            }

            drawRect(
                color = color,

                topLeft = Offset(
                    x = left,
                    y = top,
                ),

                size = Size(
                    width = barWidth,
                    height = barHeight,
                ),
            )
        }
    }
}

// MARK: - Categorical Scatter

private fun DrawScope.drawScatterSeries(
    geometry: CartesianGeometry,
    item: CartesianRenderSeries,
) {

    val appearance = item.appearance

    val color = appearance.color.withOpacity(
        appearance.opacity
    )

    geometry.seriesOffsets(
        item.series
    ).forEach { point ->

        drawCircle(
            color = color,
            radius = appearance.scatterRadiusPx,
            center = point,
        )
    }
}

// MARK: - Opacity

private fun Color.withOpacity(
    opacity: Float,
): Color {

    return copy(
        alpha = (
                alpha * opacity
                ).coerceIn(0f, 1f)
    )
}