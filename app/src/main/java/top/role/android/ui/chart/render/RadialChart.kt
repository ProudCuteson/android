package top.role.android.ui.chart.render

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
import top.role.android.ui.chart.rememberMobileChartTheme
import top.role.android.ui.chart.resolveColor
import top.role.android.ui.chart.seriesColor
import top.role.android.ui.chart.runtime.*
import java.util.Locale
import kotlin.math.abs

/**
 * Radial 图表阅读端。
 *
 * 负责视觉配置、背景轨道、数据环及标签。
 */

// MARK: - Render Item

private data class RadialRenderItem(

    val item: ChartRadialItem,

    val color: Color,

    val ratio: Double,
)

// MARK: - Appearance

private data class RadialAppearance(

    val gridVisible: Boolean,

    val gridColor: Color,

    val gridStrokeWidthPx: Float,

    val backgroundVisible: Boolean,

    val backgroundColor: Color,

    val labelVisible: Boolean,

    val labelPosition: String,

    val valueColor: Color,

    val nameColor: Color,

    val labelTextSizePx: Float,

    val compact: Boolean,
)

// MARK: - Chart

@Composable
internal fun RadialChart(

    chart: MobileChartRuntime,

    modifier: Modifier = Modifier,

    display: MobileChartDisplay =
        MobileChartDisplay.document,

    ) {

    // MARK: Model

    val model = remember(chart) {

        chart.radialModel()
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

    // MARK: Render Items

    val renderItems = model.items.mapIndexed {
            index, item ->

        RadialRenderItem(

            item = item,

            color = theme.seriesColor(

                index = item.fieldIndex ?: index,

                override = item.fieldColor,
            ),

            ratio = (
                    item.value / model.maximumValue
                    ).coerceIn(0.0, 1.0),
        )
    }

    // MARK: Grid Appearance

    val gridColor = theme.resolveColor(
        chart.radialGridColor
    ) ?: theme.grid.multiplyRadialAlpha(
        ChartStyle.Radial.GridOpacity
    )

    // MARK: Background Appearance

    val backgroundBaseColor = theme.resolveColor(
        chart.radialBackgroundColor
    ) ?: theme.grid

    val backgroundOpacity =
        chart.radialBackgroundOpacity
            ?.toFloat()
            ?: if (chart.radialBackgroundColor == null) {

                ChartStyle.Radial.BackgroundOpacity

            } else {

                ChartStyle.Radial.CustomBackgroundOpacity
            }

    val backgroundColor =
        backgroundBaseColor.multiplyRadialAlpha(
            backgroundOpacity
        )

    // MARK: Label Appearance

    val customLabelColor = theme.resolveColor(
        chart.radialLabelColor
    )

    val appearance = RadialAppearance(

        gridVisible = chart.radialLinesVisible,

        gridColor = gridColor,

        gridStrokeWidthPx = sizing.sizePx(
            chart.radialGridStrokeWidth.toFloat()
        ),

        backgroundVisible =
            chart.radialBackgroundVisible,

        backgroundColor = backgroundColor,

        labelVisible =
            chart.radialLabelVisible,

        labelPosition =
            chart.radialLabelPosition,

        valueColor =
            customLabelColor ?: theme.label,

        nameColor =
            customLabelColor ?: theme.secondaryLabel,

        labelTextSizePx = sizing.textPx(

            value = ChartStyle.Radial.LabelFontSize,

            minimum =
                ChartStyle.Radial.MinimumLabelFontSize,
        ),

        compact = display.compact,
    )

    // MARK: Legend

    val legendItems = renderItems.map { item ->

        ChartLegendItem(

            key = item.item.id,

            label = item.item.label,

            color = item.color,
        )
    }

    // MARK: Layout

    Column(

        modifier = modifier.fillMaxSize(),

        verticalArrangement = Arrangement.spacedBy(

            sizing.sizeDp(

                value = ChartStyle.Plot.Spacing,

                minimum =
                    ChartStyle.Plot.MinimumSpacing,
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

            val geometry = createRadialGeometry(

                width = size.width,

                height = size.height,

                itemCount = renderItems.size,

                innerRadiusRatio =
                    chart.radialInnerRadius,

                outerRadiusRatio =
                    chart.radialOuterRadius,

                requestedBarSizePx =
                    chart.radialBarSize?.let {

                        sizing.sizePx(it.toFloat())
                    },

                preferredGapPx = sizing.sizePx(
                    ChartStyle.Radial.PreferredGap
                ),

                minimumOuterRadiusPx = sizing.sizePx(
                    ChartStyle.Radial.MinimumOuterRadius
                ),

                minimumRadialSpanPx = sizing.sizePx(
                    ChartStyle.Radial.MinimumRadialSpan
                ),

                webStartAngle =
                    chart.radialStartAngle,

                webEndAngle =
                    chart.radialEndAngle,

                ) ?: return@Canvas

            drawRadialChart(

                geometry = geometry,

                items = renderItems,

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

// MARK: - Drawing

private fun DrawScope.drawRadialChart(

    geometry: RadialGeometry,

    items: List<RadialRenderItem>,

    appearance: RadialAppearance,

    ) {

    // MARK: Grid

    if (
        appearance.gridVisible &&
        appearance.gridStrokeWidthPx > 0f
    ) {

        drawRadialGrid(

            geometry = geometry,

            appearance = appearance,
        )
    }

    // MARK: Data Tracks

    items.forEachIndexed { index, item ->

        val radius = geometry.trackRadius(index)

        if (radius <= 0f) {
            return@forEachIndexed
        }

        // Background Track

        if (appearance.backgroundVisible) {

            drawRadialArc(

                center = geometry.center,

                radius = radius,

                color = appearance.backgroundColor,

                startAngle = geometry.startAngle,

                sweepAngle = geometry.sweepAngle,

                strokeWidth = geometry.barSize,

                cap = StrokeCap.Round,
            )
        }

        // Actual Value

        if (item.ratio > 0.0) {

            drawRadialArc(

                center = geometry.center,

                radius = radius,

                color = item.color,

                startAngle = geometry.startAngle,

                sweepAngle = geometry.sweepAngle *
                        item.ratio.toFloat(),

                strokeWidth = geometry.barSize,

                cap = StrokeCap.Round,
            )
        }
    }

    // MARK: Label

    if (appearance.labelVisible) {

        items.firstOrNull()?.let { item ->

            drawRadialLabel(

                geometry = geometry,

                item = item.item,

                appearance = appearance,
            )
        }
    }
}

// MARK: - Grid

private fun DrawScope.drawRadialGrid(

    geometry: RadialGeometry,

    appearance: RadialAppearance,

    ) {

    val count = ChartStyle.Radial.GridCount
        .coerceAtLeast(1)

    for (index in 1..count) {

        val ratio = index.toFloat() / count

        val radius = geometry.innerRadius +
                geometry.radialSpan * ratio

        drawRadialArc(

            center = geometry.center,

            radius = radius,

            color = appearance.gridColor,

            startAngle = geometry.startAngle,

            sweepAngle = geometry.sweepAngle,

            strokeWidth =
                appearance.gridStrokeWidthPx,

            cap = StrokeCap.Butt,
        )
    }
}

// MARK: - Arc

private fun DrawScope.drawRadialArc(

    center: Offset,

    radius: Float,

    color: Color,

    startAngle: Float,

    sweepAngle: Float,

    strokeWidth: Float,

    cap: StrokeCap,

    ) {

    if (
        !radius.isFinite() ||
        !strokeWidth.isFinite() ||
        !startAngle.isFinite() ||
        !sweepAngle.isFinite() ||
        radius <= 0f ||
        strokeWidth <= 0f ||
        abs(sweepAngle) <= 0.000001f
    ) {
        return
    }

    // 完整圆直接使用 drawCircle。

    if (abs(sweepAngle) >= 359.9999f) {

        drawCircle(

            color = color,

            radius = radius,

            center = center,

            style = Stroke(
                width = strokeWidth,
            ),
        )

        return
    }

    /*
     * 将负向弧线转换为相同覆盖范围的正向弧线。
     *
     * 这样不依赖底层 Canvas 对负 sweepAngle
     * 的具体处理方式。
     */

    val resolvedStart = if (sweepAngle < 0f) {

        startAngle + sweepAngle

    } else {

        startAngle
    }

    drawArc(

        color = color,

        startAngle = resolvedStart,

        sweepAngle = abs(sweepAngle),

        useCenter = false,

        topLeft = Offset(

            x = center.x - radius,

            y = center.y - radius,
        ),

        size = Size(

            width = radius * 2f,

            height = radius * 2f,
        ),

        style = Stroke(

            width = strokeWidth,

            cap = cap,
        ),
    )
}

// MARK: - Label

private fun DrawScope.drawRadialLabel(

    geometry: RadialGeometry,

    item: ChartRadialItem,

    appearance: RadialAppearance,

    ) {

    val center = geometry.center

    val radius = geometry.innerRadius

    val baseTextSize = appearance.labelTextSizePx

    val valueSize = baseTextSize *
            if (appearance.compact) {

                ChartStyle.Radial.CompactValueFontRatio

            } else {

                ChartStyle.Radial.ValueFontRatio
            }

    val nameSize = baseTextSize *
            ChartStyle.Radial.NameFontRatio

    val valuePaint = createTextPaint(

        sizePx = valueSize,

        color = appearance.valueColor,

        ).apply {

        isFakeBoldText = true
    }

    val namePaint = createTextPaint(

        sizePx = nameSize,

        color = appearance.nameColor,
    )

    val position = appearance.labelPosition

    val y = when (position) {

        "insideStart" ->

            center.y -
                    radius *
                    ChartStyle.Radial.InsideLabelOffsetRatio

        "insideEnd" ->

            center.y +
                    radius *
                    ChartStyle.Radial.InsideLabelOffsetRatio

        "outside" ->

            center.y +
                    radius +
                    valueSize

        else ->

            center.y
    }

    val canvas = drawContext.canvas.nativeCanvas

    canvas.drawText(

        formatRadialValue(item.value),

        center.x,

        valuePaint.centeredBaseline(y),

        valuePaint,
    )

    if (
        !appearance.compact &&
        position == "center"
    ) {

        val nameY = y +
                valueSize *
                ChartStyle.Radial.NameOffsetRatio

        canvas.drawText(

            item.label,

            center.x,

            namePaint.centeredBaseline(nameY),

            namePaint,
        )
    }
}

// MARK: - Number Format

private fun formatRadialValue(
    value: Double,
): String {

    return when {

        value >= 1_000_000.0 ->

            String.format(
                Locale.US,
                "%.1fM",
                value / 1_000_000.0,
            )

        value >= 1_000.0 ->

            String.format(
                Locale.US,
                "%.1fK",
                value / 1_000.0,
            )

        value >= 100.0 ->

            String.format(
                Locale.US,
                "%.0f",
                value,
            )

        value >= 10.0 ->

            String.format(
                Locale.US,
                "%.1f",
                value,
            )

        else ->

            String.format(
                Locale.US,
                "%.2f",
                value,
            )
    }
}

// MARK: - Opacity

private fun Color.multiplyRadialAlpha(
    opacity: Float,
): Color {

    return copy(

        alpha = (
                alpha * opacity
                ).coerceIn(0f, 1f),
    )
}