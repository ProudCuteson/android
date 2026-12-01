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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartSizing
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.MobileChartTheme
import top.role.android.ui.chart.rememberMobileChartTheme
import top.role.android.ui.chart.resolveColor
import top.role.android.ui.chart.seriesColor
import top.role.android.ui.chart.runtime.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pie / Donut 阅读端绘制。
 *
 * 数据选择及排序由 PieDataAdapter 负责。
 * 这里只负责视觉配置及实际扇区绘制。
 */

// MARK: - Render Slice

private data class PieRenderSlice(

    val slice: ChartPieSlice,

    val color: Color,

    val share: Double,
)

// MARK: - Appearance

private data class PieAppearance(

    val outerRadius: Double?,

    val innerRadiusRatio: Double,

    val paddingAngle: Double,

    val labelVisible: Boolean,

    val labelFontSizePx: Float,

    val labelColor: Color,

    val minimumLabelRadiusPx: Float,

    val compact: Boolean,
)

// MARK: - Pie Chart

@Composable
internal fun PieChart(

    chart: MobileChartRuntime,

    modifier: Modifier = Modifier,

    display: MobileChartDisplay =
        MobileChartDisplay.document,

    ) {

    // MARK: Model

    val model = remember(chart) {

        chart.pieModel()
    }

    if (model.isEmpty) {

        ChartEmptyState(
            title = "暂无图表数据",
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

    // MARK: Appearance

    val labelFontSize = (
            chart.pieLabelFontSize
                ?: ChartStyle.Pie.LabelFontSize.toDouble()
            )
        .coerceAtMost(
            ChartStyle.Pie.MaximumLabelFontSize.toDouble()
        )
        .toFloat()

    val appearance = PieAppearance(

        outerRadius = chart.pieOuterRadius,

        innerRadiusRatio = chart.pieInnerRadius,

        paddingAngle = chart.piePaddingAngle,

        labelVisible = chart.pieLabelVisible,

        labelFontSizePx = sizing.textPx(
            value = labelFontSize,
            minimum = ChartStyle.Pie.MinimumLabelFontSize,
        ),

        labelColor = theme.resolveColor(
            chart.pieLabelFontColor
        ) ?: Color.White,

        minimumLabelRadiusPx = sizing.sizePx(
            ChartStyle.Pie.MinimumLabelRadius
        ),

        compact = display.compact,
    )

    // MARK: Render Slices

    val renderSlices = model.slices.mapIndexed {
            index, slice ->

        PieRenderSlice(

            slice = slice,

            color = resolvePieSliceColor(
                slice = slice,
                index = index,
                theme = theme,
            ),

            share = slice.value / model.total,
        )
    }

    // MARK: Legend

    val legendItems = renderSlices.map { item ->

        ChartLegendItem(

            key = item.slice.id,

            label = item.slice.name,

            color = item.color,
        )
    }

    // MARK: Layout

    Column(

        modifier = modifier.fillMaxSize(),

        verticalArrangement = Arrangement.spacedBy(
            sizing.sizeDp(
                value = ChartStyle.Plot.Spacing,
                minimum = ChartStyle.Plot.MinimumSpacing,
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

            drawPieChart(
                slices = renderSlices,
                appearance = appearance,
            )
        }

        // MARK: Legend

        if (
            display.showLegend &&
            chart.legendVisible &&
            legendItems.isNotEmpty()
        ) {

            ChartLegend(

                items = legendItems,

                display = display,
            )
        }
    }
}

// MARK: - Slice Color

private fun resolvePieSliceColor(

    slice: ChartPieSlice,

    index: Int,

    theme: MobileChartTheme,

    ): Color {

    /*
     * RowFields：
     * 使用原始 yFields 索引及字段颜色。
     *
     * CategoryValue：
     * 与 iOS 一样，根据排序后的扇区顺序配色。
     */

    return theme.seriesColor(

        index = slice.fieldIndex ?: index,

        override = slice.fieldColor,
    )
}

// MARK: - Pie Drawing

private fun DrawScope.drawPieChart(

    slices: List<PieRenderSlice>,

    appearance: PieAppearance,

    ) {

    if (slices.isEmpty()) {
        return
    }

    val outerRadius = resolvePieOuterRadius(

        availableWidth = size.width,

        availableHeight = size.height,

        configuredRadius = appearance.outerRadius,
    )

    if (
        !outerRadius.isFinite() ||
        outerRadius <= 0f
    ) {

        return
    }

    val center = Offset(
        x = size.width / 2f,
        y = size.height / 2f,
    )

    val innerRadiusRatio = appearance
        .innerRadiusRatio
        .coerceIn(
            0.0,
            ChartStyle.Pie.MaximumInnerRadiusRatio,
        )
        .toFloat()

    val innerRadius =
        outerRadius * innerRadiusRatio

    // MARK: Padding Angle

    val paddingAngle = if (slices.size > 1) {

        appearance.paddingAngle
            .coerceIn(
                0.0,
                ChartStyle.Pie.MaximumPaddingAngle,
            )

    } else {

        // 单一扇区保持完整圆形。

        0.0
    }

    var startAngle = -90.0

    // MARK: Draw Sectors

    slices.forEachIndexed { index, item ->

        /*
         * 最后一个扇区补齐浮点计算误差，
         * 保证整体角度为完整 360°。
         */

        val fullSweep = if (
            index == slices.lastIndex
        ) {

            (270.0 - startAngle)
                .coerceAtLeast(0.0)

        } else {

            item.share * 360.0
        }

        /*
         * 小扇区保护：
         * 间距不能完全吞掉实际数据扇区。
         */

        val effectivePadding = min(
            paddingAngle,
            fullSweep * 0.5,
        )

        val sweep = (
                fullSweep - effectivePadding
                ).coerceAtLeast(0.0)

        if (sweep > 0.0) {

            val sectorStart = (
                    startAngle + effectivePadding / 2.0
                    ).toFloat()

            drawPieSector(

                center = center,

                outerRadius = outerRadius,

                innerRadius = innerRadius,

                color = item.color,

                startAngle = sectorStart,

                sweepAngle = sweep.toFloat(),
            )

            if (
                shouldShowPieLabel(
                    share = item.share,
                    outerRadius = outerRadius,
                    appearance = appearance,
                )
            ) {

                drawPiePercentageLabel(

                    center = center,

                    outerRadius = outerRadius,

                    innerRadius = innerRadius,

                    middleAngle = startAngle +
                            fullSweep / 2.0,

                    visibleSweep = sweep,

                    share = item.share,

                    appearance = appearance,
                )
            }
        }

        startAngle += fullSweep
    }
}

// MARK: - Radius

private fun resolvePieOuterRadius(

    availableWidth: Float,

    availableHeight: Float,

    configuredRadius: Double?,

    ): Float {

    val availableRadius = min(

        availableWidth,

        availableHeight,

        ) * ChartStyle.Pie.OuterRadiusRatio

    if (configuredRadius == null) {

        return availableRadius
    }

    val ratio = (
            configuredRadius /
                    ChartStyle.Pie.ReferenceOuterRadius
            ).coerceIn(0.0, 1.0)

    return availableRadius *
            ratio.toFloat()
}

// MARK: - Sector

private fun DrawScope.drawPieSector(

    center: Offset,

    outerRadius: Float,

    innerRadius: Float,

    color: Color,

    startAngle: Float,

    sweepAngle: Float,

    ) {

    if (innerRadius <= 0f) {

        // MARK: Pie

        drawArc(

            color = color,

            startAngle = startAngle,

            sweepAngle = sweepAngle,

            useCenter = true,

            topLeft = Offset(
                x = center.x - outerRadius,
                y = center.y - outerRadius,
            ),

            size = Size(
                width = outerRadius * 2f,
                height = outerRadius * 2f,
            ),
        )

    } else {

        // MARK: Donut

        val strokeWidth =
            outerRadius - innerRadius

        val pathRadius = (
                outerRadius + innerRadius
                ) / 2f

        if (strokeWidth <= 0f) {
            return
        }

        drawArc(

            color = color,

            startAngle = startAngle,

            sweepAngle = sweepAngle,

            useCenter = false,

            topLeft = Offset(
                x = center.x - pathRadius,
                y = center.y - pathRadius,
            ),

            size = Size(
                width = pathRadius * 2f,
                height = pathRadius * 2f,
            ),

            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Butt,
            ),
        )
    }
}

// MARK: - Label Visibility

private fun shouldShowPieLabel(

    share: Double,

    outerRadius: Float,

    appearance: PieAppearance,

    ): Boolean {

    return appearance.labelVisible &&

            !appearance.compact &&

            share >= ChartStyle.Pie.MinimumLabelShare &&

            outerRadius >= appearance.minimumLabelRadiusPx
}

// MARK: - Percentage Label

private fun DrawScope.drawPiePercentageLabel(

    center: Offset,

    outerRadius: Float,

    innerRadius: Float,

    middleAngle: Double,

    visibleSweep: Double,

    share: Double,

    appearance: PieAppearance,

    ) {

    val labelRadius = if (innerRadius > 0f) {

        // Donut：环形厚度的中间位置。

        (innerRadius + outerRadius) / 2f

    } else {

        outerRadius *
                ChartStyle.Pie.PercentageRadiusRatio
    }

    val radians = middleAngle * PI / 180.0

    val x = center.x +
            cos(radians).toFloat() * labelRadius

    val y = center.y +
            sin(radians).toFloat() * labelRadius

    val label = "${
        (share * 100.0).roundToInt()
    }%"

    val paint = createTextPaint(

        sizePx = appearance.labelFontSizePx,

        color = appearance.labelColor,

        align = Paint.Align.CENTER,

        ).apply {

        isFakeBoldText = true
    }

    // MARK: Label Space

    /*
     * 估算扇区内可用文字空间。
     *
     * 较薄的圆环或较小的扇区，
     * 允许适当缩小字号。
     */

    val availableWidth = min(

        2f * outerRadius,

        (
                labelRadius *
                        visibleSweep *
                        PI / 180.0
                ).toFloat(),
    ) * 0.8f

    val availableHeight = if (innerRadius > 0f) {

        (outerRadius - innerRadius) * 0.85f

    } else {

        outerRadius * 0.5f
    }

    val measuredWidth = paint
        .measureText(label)
        .coerceAtLeast(1f)

    val measuredHeight = paint
        .textHeight()
        .coerceAtLeast(1f)

    val fitScale = min(

        1f,

        min(
            availableWidth / measuredWidth,
            availableHeight / measuredHeight,
        ),
    )

    if (
        fitScale <
        ChartStyle.Pie.LabelMinimumScaleFactor
    ) {

        // 空间不足时不强行显示。

        return
    }

    paint.textSize *= fitScale

    drawContext.canvas.nativeCanvas.drawText(

        label,

        x,

        paint.centeredBaseline(y),

        paint,
    )
}