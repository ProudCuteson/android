package top.role.android.ui.chart.render

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartSizing
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.rememberMobileChartTheme
import top.role.android.ui.chart.resolveColor
import top.role.android.ui.chart.seriesColor
import top.role.android.ui.chart.runtime.*
import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Radar 阅读端绘制。
 *
 * 数据解释及自然刻度由 RadarDataAdapter 负责。
 * 几何布局及坐标映射由 RadarGeometry 负责。
 */

private data class RadarRenderSeries(
    val series: RadarSeries,
    val color: Color,
    val fillOpacity: Float,
    val lineWidthPx: Float,
    val dashEffect: PathEffect?,
    val dotVisible: Boolean,
    val dotRadiusPx: Float,
)

// MARK: - Appearance

private data class RadarAppearance(
    val circularGrid: Boolean,
    val gridColor: Color,
    val gridWidthPx: Float,
    val axisColor: Color,
    val axisWidthPx: Float,
    // Angle Labels
    val angleVisible: Boolean,
    val angleLabels: List<String>,
    val angleLabelSizePx: Float,
    val angleLabelColor: Color,
    val labelGapPx: Float,
    // Radius Tick
    val radiusTickVisible: Boolean,
    val radiusTickLineVisible: Boolean,
    val radiusTickFormat: String,
    val radiusTickSizePx: Float,
    val radiusTickColor: Color,
    val tickHalfLengthPx: Float,
    val tickWidthPx: Float,
    val tickLabelOffsetPx: Float,
    // Radius Axis Line
    val radiusAxisLineVisible: Boolean,
    val radiusAxisLineColor: Color,
    val radiusAxisLineWidthPx: Float,
)

// MARK: - Chart

@Composable
internal fun RadarChart(

    chart: MobileChartRuntime,

    modifier: Modifier = Modifier,

    display: MobileChartDisplay =
        MobileChartDisplay.document,

    ) {

    // MARK: Model

    val model = remember(chart) {

        chart.radarModel()
    }

    if (!model.isValid) {

        ChartEmptyState(

            title = if (model.isEmpty) {

                "暂无图表数据"

            } else {

                "雷达图至少需要 3 个维度"
            },

            modifier = modifier,

            display = display,
        )

        return
    }

    // MARK: Theme & Sizing

    val theme = rememberMobileChartTheme()

    val sizing = ChartSizing(

        density = LocalDensity.current,

        display = display,
    )

    // MARK: Font Sizes

    val angleLabelSize = resolveRadarSize(

        raw = chart.radarAngleFontSize,

        fallback = ChartStyle.Radar.AngleLabelFontSize,

        maximum = ChartStyle.Radar.MaximumLabelFontSize,
    )

    val radiusTickSize = resolveRadarSize(

        raw = chart.radarRadiusTickFontSize,

        fallback = ChartStyle.Radar.RadiusLabelFontSize,

        maximum = ChartStyle.Radar.MaximumLabelFontSize,
    )

    val angleLabelSizePx = sizing.textPx(

        value = angleLabelSize,

        minimum = ChartStyle.Radar.MinimumLabelFontSize,
    )

    val radiusTickSizePx = sizing.textPx(

        value = radiusTickSize,

        minimum =
            ChartStyle.Radar.MinimumRadiusLabelFontSize,
    )

    // MARK: Labels

    val angleLabels = model.categories.map { label ->

        formatRadarCategory(

            label = label,

            format = chart.radarAngleFormat,

            maxChars = chart.radarAngleMaxChars,
        )
    }

    // MARK: Appearance

    val appearance = RadarAppearance(

        circularGrid = chart.radarCircularGrid,

        gridColor = theme.grid,

        gridWidthPx = sizing.sizePx(

            value = ChartStyle.Radar.GridWidth,

            minimum = ChartStyle.Radar.MinimumLineWidth,
        ),

        axisColor = theme.axis,

        axisWidthPx = sizing.sizePx(

            value = ChartStyle.Radar.AxisWidth,

            minimum = ChartStyle.Radar.MinimumLineWidth,
        ),

        // Angle Labels

        angleVisible = chart.radarAngleVisible,

        angleLabels = angleLabels,

        angleLabelSizePx = angleLabelSizePx,

        angleLabelColor = theme.resolveColor(

            chart.radarAngleColor

        ) ?: theme.secondaryLabel,

        labelGapPx = max(

            sizing.sizePx(
                ChartStyle.Radar.MinimumLabelGap
            ),

            angleLabelSizePx *
                    ChartStyle.Radar.LabelGapRatio,
        ),

        // Radius Tick

        radiusTickVisible =
            chart.radarRadiusTickVisible,

        radiusTickLineVisible =
            chart.radarRadiusTickLineVisible,

        radiusTickFormat =
            chart.radarRadiusTickFormat,

        radiusTickSizePx = radiusTickSizePx,

        radiusTickColor = theme.resolveColor(

            chart.radarRadiusTickColor

        ) ?: theme.secondaryLabel,

        tickHalfLengthPx = sizing.sizePx(
            ChartStyle.Radar.TickHalfLength
        ),

        tickWidthPx = sizing.sizePx(

            value = ChartStyle.Radar.TickWidth,

            minimum = ChartStyle.Radar.MinimumLineWidth,
        ),

        tickLabelOffsetPx = sizing.sizePx(

            value = ChartStyle.Radar.TickLabelOffset,

            minimum =
                ChartStyle.Radar.MinimumTickLabelOffset,
        ),

        // Radius Axis Line

        radiusAxisLineVisible =
            chart.radarAxisLineVisible,

        radiusAxisLineColor = theme.resolveColor(

            chart.radarAxisLineColor

        ) ?: theme.axis,

        radiusAxisLineWidthPx = sizing.sizePx(

            value = resolveRadarSize(

                raw = chart.radarAxisLineWidth,

                fallback = ChartStyle.Radar.AxisWidth,

                maximum =
                    ChartStyle.Radar.MaximumLineWidth,
            ),

            minimum = ChartStyle.Radar.MinimumLineWidth,
        ),
    )

    // MARK: Render Series

    val renderSeries = model.series.mapIndexed {
            index, series ->

        val field = series.field

        val fillOpacity = field
            ?.opacity
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0.0, 1.0)
            ?.toFloat()
            ?: ChartStyle.Radar.SeriesFillOpacity

        val lineWidth = resolveRadarSize(

            raw = field?.strokeWidth,

            fallback = ChartStyle.Radar.SeriesLineWidth,

            maximum = ChartStyle.Radar.MaximumLineWidth,
        )

        RadarRenderSeries(

            series = series,

            color = theme.seriesColor(

                index = series.fieldIndex ?: index,

                override = field?.color,
            ),

            fillOpacity = fillOpacity,

            lineWidthPx = sizing.sizePx(

                value = lineWidth,

                minimum =
                    ChartStyle.Radar.MinimumLineWidth,
            ),

            dashEffect = chartDashEffect(

                raw = field?.strokeDasharray,

                sizePx = {
                    sizing.sizePx(
                        it.coerceAtMost(100f)
                    )
                },
            ),

            dotVisible = field?.dot != false,

            dotRadiusPx = sizing.sizePx(

                value = ChartStyle.Radar.PointRadius,

                minimum =
                    ChartStyle.Radar.MinimumPointRadius,
            ),
        )
    }

    // MARK: Legend

    val legendItems = renderSeries.map { item ->

        ChartLegendItem(

            key = item.series.key,

            label = item.series.label,

            color = item.color,
        )
    }

    val explicitLegendEnabled = chart.optionBoolean(

        "legend",

        "enabled",

        ) == true

    val showLegend = display.showLegend &&

            chart.legendVisible &&

            (
                    legendItems.size > 1 ||
                            explicitLegendEnabled
                    )

    // MARK: Radius

    val configuredRadiusRatio =
        chart.radarRadiusRatio

    val configuredAbsoluteRadiusPx =
        chart.radarAbsoluteRadius?.let {

            sizing.sizePx(it.toFloat())
        }

    // MARK: Layout

    Column(

        modifier = modifier.fillMaxSize(),

        verticalArrangement = Arrangement.spacedBy(

            sizing.sizeDp(

                value = ChartStyle.Radar.Spacing,

                minimum =
                    ChartStyle.Radar.MinimumSpacing,
            )
        ),

        ) {

        // MARK: Canvas

        Canvas(

            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),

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

            // MARK: Measure Category Labels

            val labelPaint = createTextPaint(

                sizePx = appearance.angleLabelSizePx,

                color = appearance.angleLabelColor,
            )

            val maximumLabelWidth = if (
                appearance.angleVisible
            ) {

                appearance.angleLabels.maxOfOrNull {

                    labelPaint.measureText(it)

                } ?: 0f

            } else {

                0f
            }

            val maximumLabelHeight = if (
                appearance.angleVisible
            ) {

                labelPaint.textHeight()

            } else {

                0f
            }

            // MARK: Geometry

            val geometry = createRadarGeometry(

                width = size.width,

                height = size.height,

                categoryCount = model.categories.size,

                maximumValue = model.range.maximum,

                angleLabelsVisible =
                    appearance.angleVisible,

                maximumLabelWidthPx =
                    maximumLabelWidth,

                maximumLabelHeightPx =
                    maximumLabelHeight,

                labelGapPx =
                    appearance.labelGapPx,

                minimumRadiusPx = sizing.sizePx(
                    ChartStyle.Radar.MinimumRadius
                ),

                configuredRadiusRatio =
                    configuredRadiusRatio,

                configuredAbsoluteRadiusPx =
                    configuredAbsoluteRadiusPx,

                ) ?: return@Canvas

            // MARK: Drawing

            drawRadarChart(

                geometry = geometry,

                range = model.range,

                series = renderSeries,

                appearance = appearance,
            )
        }

        // MARK: Legend

        if (showLegend) {

            ChartLegend(

                items = legendItems,

                display = display,
            )
        }
    }
}

// MARK: - Drawing

private fun DrawScope.drawRadarChart(

    geometry: RadarGeometry,

    range: ChartNumericRange,

    series: List<RadarRenderSeries>,

    appearance: RadarAppearance,

    ) {

    val ticks = range.ticks.filter {

        it.isFinite() &&
                it > 0.0 &&
                it <= range.maximum
    }

    // MARK: Grid

    drawRadarGrid(

        geometry = geometry,

        ticks = ticks,

        appearance = appearance,
    )

    // MARK: Dimension Axes

    drawRadarDimensionAxes(

        geometry = geometry,

        appearance = appearance,
    )

    // MARK: Radius Axis Line

    if (appearance.radiusAxisLineVisible) {

        drawLine(

            color =
                appearance.radiusAxisLineColor,

            start = geometry.center,

            end = geometry.point(0),

            strokeWidth =
                appearance.radiusAxisLineWidthPx,
        )
    }

    // MARK: Series

    series.forEach { item ->

        drawRadarSeries(

            geometry = geometry,

            item = item,
        )
    }

    // MARK: Radius Ticks

    drawRadarRadiusTicks(

        geometry = geometry,

        ticks = ticks,

        appearance = appearance,
    )

    // MARK: Category Labels

    if (appearance.angleVisible) {

        drawRadarCategoryLabels(

            geometry = geometry,

            appearance = appearance,
        )
    }
}

// MARK: - Grid

private fun DrawScope.drawRadarGrid(

    geometry: RadarGeometry,

    ticks: List<Double>,

    appearance: RadarAppearance,

    ) {

    ticks.forEach { tick ->

        val radius = geometry.radiusForValue(tick)

        if (radius <= 0f) {

            return@forEach
        }

        if (appearance.circularGrid) {

            drawCircle(

                color = appearance.gridColor,

                radius = radius,

                center = geometry.center,

                style = Stroke(
                    width = appearance.gridWidthPx,
                ),
            )

        } else {

            drawPath(

                path = geometry.gridPolygon(radius),

                color = appearance.gridColor,

                style = Stroke(

                    width = appearance.gridWidthPx,

                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

// MARK: - Dimension Axes

private fun DrawScope.drawRadarDimensionAxes(

    geometry: RadarGeometry,

    appearance: RadarAppearance,

    ) {

    repeat(geometry.categoryCount) { index ->

        drawLine(

            color = appearance.axisColor,

            start = geometry.center,

            end = geometry.point(index),

            strokeWidth = appearance.axisWidthPx,
        )
    }
}

// MARK: - Series

private fun DrawScope.drawRadarSeries(

    geometry: RadarGeometry,

    item: RadarRenderSeries,

    ) {

    val points = geometry.seriesPoints(
        values = item.series.values,
    )

    val polygon = buildRadarPolygon(points)

    // MARK: Fill

    drawPath(

        path = polygon,

        color = item.color.copy(

            alpha = (
                    item.color.alpha *
                            item.fillOpacity
                    ).coerceIn(0f, 1f),
        ),
    )

    // MARK: Stroke

    drawPath(

        path = polygon,

        color = item.color,

        style = Stroke(

            width = item.lineWidthPx,

            join = StrokeJoin.Round,

            pathEffect = item.dashEffect,
        ),
    )

    // MARK: Dots

    if (item.dotVisible) {

        points.forEach { point ->

            drawCircle(

                color = item.color,

                radius = item.dotRadiusPx,

                center = point,
            )
        }
    }
}

// MARK: - Radius Ticks

private fun DrawScope.drawRadarRadiusTicks(

    geometry: RadarGeometry,

    ticks: List<Double>,

    appearance: RadarAppearance,

    ) {

    val paint = createTextPaint(

        sizePx = appearance.radiusTickSizePx,

        color = appearance.radiusTickColor,

        align = Paint.Align.LEFT,
    )

    val canvas = drawContext.canvas.nativeCanvas

    ticks.forEach { tick ->

        val point = geometry.valuePoint(

            index = 0,

            value = tick,
        )

        // Tick Line

        if (appearance.radiusTickLineVisible) {

            drawLine(

                color = appearance.radiusTickColor,

                start = Offset(

                    x = point.x -
                            appearance.tickHalfLengthPx,

                    y = point.y,
                ),

                end = Offset(

                    x = point.x +
                            appearance.tickHalfLengthPx,

                    y = point.y,
                ),

                strokeWidth =
                    appearance.tickWidthPx,
            )
        }

        // Tick Label

        if (appearance.radiusTickVisible) {

            val label = formatRadarTick(

                value = tick,

                maximumValue = geometry.maximumValue,

                format = appearance.radiusTickFormat,
            )

            canvas.drawText(

                label,

                point.x +
                        appearance.tickLabelOffsetPx,

                paint.centeredBaseline(point.y),

                paint,
            )
        }
    }
}

// MARK: - Category Labels

private fun DrawScope.drawRadarCategoryLabels(

    geometry: RadarGeometry,

    appearance: RadarAppearance,

    ) {

    val paint = createTextPaint(

        sizePx = appearance.angleLabelSizePx,

        color = appearance.angleLabelColor,
    )

    val labelRadius = geometry.radius +

            geometry.labelGap +

            appearance.angleLabelSizePx *
            ChartStyle.Radar.LabelOffsetRatio

    val canvas = drawContext.canvas.nativeCanvas

    val halfHeight =
        paint.textHeight() / 2f

    appearance.angleLabels.forEachIndexed {
            index, label ->

        val point = geometry.point(

            index = index,

            radius = labelRadius,
        )

        val halfWidth =
            paint.measureText(label) / 2f

        /*
         * 保持标签居中，
         * 同时限制在实际 Canvas 边界内。
         */

        val x = point.x.coerceIn(

            halfWidth,

            max(
                halfWidth,
                size.width - halfWidth,
            ),
        )

        val y = point.y.coerceIn(

            halfHeight,

            max(
                halfHeight,
                size.height - halfHeight,
            ),
        )

        canvas.drawText(

            label,

            x,

            paint.centeredBaseline(y),

            paint,
        )
    }
}

// MARK: - Category Formatting

private fun formatRadarCategory(

    label: String,

    format: String,

    maxChars: Int,

    ): String {

    if (format == "full") {

        return label
    }

    val limit = maxChars.coerceAtLeast(1)

    return if (label.length > limit) {

        label.take(limit - 1) + "…"

    } else {

        label
    }
}

// MARK: - Radius Tick Formatting

private fun formatRadarTick(

    value: Double,

    maximumValue: Double,

    format: String,

    ): String {

    if (!value.isFinite()) {

        return ""
    }

    if (format == "percent") {

        val percent = if (

            maximumValue.isFinite() &&
            maximumValue > 0.0

        ) {

            value / maximumValue * 100.0

        } else {

            0.0
        }

        return String.format(

            Locale.US,

            "%.1f",

            percent,

            ).removeSuffix(".0") + "%"
    }

    /*
     * 普通数值保留最多 6 位有效数字，
     * 与 iOS 当前精度规则基本一致。
     */

    return BigDecimal.valueOf(value)

        .round(MathContext(6))

        .stripTrailingZeros()

        .toPlainString()
}

// MARK: - Size Resolution

private fun resolveRadarSize(

    raw: Double?,

    fallback: Float,

    maximum: Float,

    ): Float {

    return raw

        ?.takeIf {

            it.isFinite() &&
                    it > 0.0
        }

        ?.coerceAtMost(
            maximum.toDouble()
        )

        ?.toFloat()

        ?: fallback
}