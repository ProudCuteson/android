package top.role.android.ui.chart.render

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartTheme
import top.role.android.ui.chart.runtime.ChartNumericRange
import top.role.android.ui.chart.runtime.ScatterModel
import top.role.android.ui.chart.runtime.optionString
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

// MARK: - Axis Style

internal data class ScatterAxisStyle(

    val xTick: CartesianTickStyle,

    val yTick: CartesianTickStyle,

    val grid: CartesianGridStyle,

    val xAtTop: Boolean,

    val yAtRight: Boolean,

    val xUnit: String,

    val yUnit: String,

    val titleTextSizePx: Float,

    val titleColor: Color,

    val labelGapPx: Float,

    val outerPaddingPx: Float,
)

// MARK: - Resolve Style

internal fun resolveScatterAxisStyle(

    chart: MobileChartRuntime,

    theme: MobileChartTheme,

    textPx: (Float) -> Float,

    sizePx: (Float) -> Float,

    ): ScatterAxisStyle {

    return ScatterAxisStyle(

        xTick = resolveChartTickStyle(
            chart = chart,
            theme = theme,
            group = "xAxis",
            key = "xTick",
            textPx = textPx,
            sizePx = sizePx,
        ),

        yTick = resolveChartTickStyle(
            chart = chart,
            theme = theme,
            group = "yAxis",
            key = "yTick",
            textPx = textPx,
            sizePx = sizePx,
        ),

        grid = resolveChartGridStyle(
            chart = chart,
            theme = theme,
            sizePx = sizePx,
            horizontalDefault =
                ChartStyle.Scatter.HorizontalGridVisible,
            verticalDefault =
                ChartStyle.Scatter.VerticalGridVisible,
        ),

        xAtTop = chart.optionString(
            "xAxis",
            "position",
        ) == "top",

        yAtRight = chart.optionString(
            "yAxis",
            "position",
        ) == "right",

        xUnit = chart.optionString(
            "xAxis",
            "xUnit",
        ).orEmpty(),

        yUnit = chart.optionString(
            "yAxis",
            "yUnit",
        ).orEmpty(),

        titleTextSizePx = textPx(
            ChartStyle.Axis.TitleFontSize
        ),

        titleColor = theme.secondaryLabel,

        labelGapPx = sizePx(
            ChartStyle.Axis.LabelGap
        ),

        outerPaddingPx = sizePx(8f),
    )
}

// MARK: - Geometry

internal data class ScatterGeometry(

    val plot: Rect,

    val xRange: ChartNumericRange,

    val yRange: ChartNumericRange,

    ) {

    fun valueX(
        value: Double,
    ): Float {

        return plot.left +
                plot.width * progress(value, xRange)
    }

    fun valueY(
        value: Double,
    ): Float {

        return plot.bottom -
                plot.height * progress(value, yRange)
    }

    private fun progress(
        value: Double,
        range: ChartNumericRange,
    ): Float {

        val span = range.span

        if (
            !value.isFinite() ||
            !span.isFinite() ||
            span <= 0.0
        ) {
            return 0.5f
        }

        return (
                (value - range.minimum) / span
                )
            .coerceIn(0.0, 1.0)
            .toFloat()
    }
}

// MARK: - Geometry Factory

internal fun createScatterGeometry(

    width: Float,

    height: Float,

    model: ScatterModel,

    style: ScatterAxisStyle,

    ): ScatterGeometry? {

    val xPaint = createTextPaint(
        style.xTick.textSizePx,
        style.xTick.textColor,
    )

    val yPaint = createTextPaint(
        style.yTick.textSizePx,
        style.yTick.textColor,
    )

    val titlePaint = createTextPaint(
        style.titleTextSizePx,
        style.titleColor,
    )

    val xRange = model.xRange

    val yRange = model.yRange

    val xLabelHeight = if (style.xTick.visible) {
        xPaint.textHeight()
    } else {
        0f
    }

    val yLabelWidth = if (style.yTick.visible) {

        yRange.ticks.maxOfOrNull {

            yPaint.measureText(
                formatScatterAxisValue(
                    value = it,
                    step = yRange.step,
                    unit = style.yUnit,
                )
            )

        } ?: 0f

    } else {
        0f
    }

    // X 轴首尾刻度居中显示，
    // 需要为两端文字预留半个标签宽度。

    val firstXLabelWidth = if (style.xTick.visible) {

        xRange.ticks.firstOrNull()?.let {

            xPaint.measureText(
                formatScatterAxisValue(
                    value = it,
                    step = xRange.step,
                    unit = style.xUnit,
                )
            )

        } ?: 0f

    } else {
        0f
    }

    val lastXLabelWidth = if (style.xTick.visible) {

        xRange.ticks.lastOrNull()?.let {

            xPaint.measureText(
                formatScatterAxisValue(
                    value = it,
                    step = xRange.step,
                    unit = style.xUnit,
                )
            )

        } ?: 0f

    } else {
        0f
    }

    val gap = style.labelGapPx

    val outer = style.outerPaddingPx

    val xTickSpace = if (style.xTick.visible) {

        style.xTick.tickLengthPx +
                gap +
                xLabelHeight

    } else {
        0f
    }

    val yTickSpace = if (style.yTick.visible) {

        style.yTick.tickLengthPx +
                gap +
                yLabelWidth

    } else {
        0f
    }

    val xTitleSpace = if (
        model.xAxisTitle.isNotBlank()
    ) {

        titlePaint.textHeight() + gap

    } else {
        0f
    }

    val yTitleSpace = if (
        model.yAxisTitle.isNotBlank()
    ) {

        titlePaint.textHeight() + gap

    } else {
        0f
    }

    val xAxisSpace = xTickSpace + xTitleSpace

    val yAxisSpace = yTickSpace + yTitleSpace

    val yEndSpace = if (style.yTick.visible) {

        yPaint.textHeight() / 2f

    } else {
        0f
    }

    // MARK: Insets

    val left = outer + max(

        firstXLabelWidth / 2f,

        if (!style.yAtRight) {
            yAxisSpace
        } else {
            0f
        },
    )

    val right = outer + max(

        lastXLabelWidth / 2f,

        if (style.yAtRight) {
            yAxisSpace
        } else {
            0f
        },
    )

    val top = outer + max(

        yEndSpace,

        if (style.xAtTop) {
            xAxisSpace
        } else {
            0f
        },
    )

    val bottom = outer + max(

        yEndSpace,

        if (!style.xAtTop) {
            xAxisSpace
        } else {
            0f
        },
    )

    val plotRight = width - right

    val plotBottom = height - bottom

    if (
        !left.isFinite() ||
        !top.isFinite() ||
        !plotRight.isFinite() ||
        !plotBottom.isFinite() ||
        plotRight <= left ||
        plotBottom <= top
    ) {
        return null
    }

    return ScatterGeometry(

        plot = Rect(
            left = left,
            top = top,
            right = plotRight,
            bottom = plotBottom,
        ),

        xRange = xRange,

        yRange = yRange,
    )
}

// MARK: - Grid

internal fun DrawScope.drawScatterGrid(

    geometry: ScatterGeometry,

    style: ScatterAxisStyle,

    ) {

    val plot = geometry.plot

    val grid = style.grid

    if (grid.widthPx <= 0f) {
        return
    }

    if (grid.horizontalVisible) {

        geometry.yRange.ticks.forEach { value ->

            val y = geometry.valueY(value)

            drawLine(
                color = grid.color,
                start = Offset(plot.left, y),
                end = Offset(plot.right, y),
                strokeWidth = grid.widthPx,
                pathEffect = grid.pathEffect,
            )
        }
    }

    if (grid.verticalVisible) {

        geometry.xRange.ticks.forEach { value ->

            val x = geometry.valueX(value)

            drawLine(
                color = grid.color,
                start = Offset(x, plot.top),
                end = Offset(x, plot.bottom),
                strokeWidth = grid.widthPx,
                pathEffect = grid.pathEffect,
            )
        }
    }
}

// MARK: - Axis Drawing

internal fun DrawScope.drawScatterAxes(

    geometry: ScatterGeometry,

    model: ScatterModel,

    style: ScatterAxisStyle,

    ) {

    drawScatterXAxis(
        geometry = geometry,
        style = style,
    )

    drawScatterYAxis(
        geometry = geometry,
        style = style,
    )

    drawScatterAxisTitles(
        geometry = geometry,
        model = model,
        style = style,
    )
}

// MARK: - X Axis

private fun DrawScope.drawScatterXAxis(

    geometry: ScatterGeometry,

    style: ScatterAxisStyle,

    ) {

    val tick = style.xTick

    if (!tick.visible) {
        return
    }

    val plot = geometry.plot

    val axisY = if (style.xAtTop) {
        plot.top
    } else {
        plot.bottom
    }

    val direction = if (style.xAtTop) {
        -1f
    } else {
        1f
    }

    val paint = createTextPaint(
        sizePx = tick.textSizePx,
        color = tick.textColor,
    )

    val centerY = axisY + direction * (
            tick.tickLengthPx +
                    style.labelGapPx +
                    paint.textHeight() / 2f
            )

    var lastLabelRight = Float.NEGATIVE_INFINITY

    geometry.xRange.ticks.forEach { value ->

        val x = geometry.valueX(value)

        if (tick.tickWidthPx > 0f) {

            drawLine(
                color = tick.tickColor,
                start = Offset(x, axisY),
                end = Offset(
                    x,
                    axisY + direction * tick.tickLengthPx,
                ),
                strokeWidth = tick.tickWidthPx,
            )
        }

        val label = formatScatterAxisValue(
            value = value,
            step = geometry.xRange.step,
            unit = style.xUnit,
        )

        val halfWidth =
            paint.measureText(label) / 2f

        val labelLeft = x - halfWidth

        // 避免较密的数值刻度产生文字重叠。
        // 刻度线和网格仍然完整保留。

        if (
            labelLeft <
            lastLabelRight + style.labelGapPx
        ) {
            return@forEach
        }

        drawContext.canvas.nativeCanvas.drawText(
            label,
            x,
            paint.centeredBaseline(centerY),
            paint,
        )

        lastLabelRight = x + halfWidth
    }
}

// MARK: - Y Axis

private fun DrawScope.drawScatterYAxis(

    geometry: ScatterGeometry,

    style: ScatterAxisStyle,

    ) {

    val tick = style.yTick

    if (!tick.visible) {
        return
    }

    val plot = geometry.plot

    val axisX = if (style.yAtRight) {
        plot.right
    } else {
        plot.left
    }

    val direction = if (style.yAtRight) {
        1f
    } else {
        -1f
    }

    val paint = createTextPaint(

        sizePx = tick.textSizePx,

        color = tick.textColor,

        align = if (style.yAtRight) {
            Paint.Align.LEFT
        } else {
            Paint.Align.RIGHT
        },
    )

    val labelX = axisX + direction * (
            tick.tickLengthPx +
                    style.labelGapPx
            )

    var lastLabelY = Float.POSITIVE_INFINITY

    geometry.yRange.ticks.forEach { value ->

        val y = geometry.valueY(value)

        if (tick.tickWidthPx > 0f) {

            drawLine(
                color = tick.tickColor,
                start = Offset(axisX, y),
                end = Offset(
                    axisX + direction * tick.tickLengthPx,
                    y,
                ),
                strokeWidth = tick.tickWidthPx,
            )
        }

        if (
            lastLabelY - y <
            paint.textHeight() + style.labelGapPx
        ) {
            return@forEach
        }

        drawContext.canvas.nativeCanvas.drawText(

            formatScatterAxisValue(
                value = value,
                step = geometry.yRange.step,
                unit = style.yUnit,
            ),

            labelX,

            paint.centeredBaseline(y),

            paint,
        )

        lastLabelY = y
    }
}

// MARK: - Axis Titles

private fun DrawScope.drawScatterAxisTitles(

    geometry: ScatterGeometry,

    model: ScatterModel,

    style: ScatterAxisStyle,

    ) {

    val canvas = drawContext.canvas.nativeCanvas

    val paint = createTextPaint(
        style.titleTextSizePx,
        style.titleColor,
    )

    val halfHeight = paint.textHeight() / 2f

    val outer = style.outerPaddingPx

    if (model.xAxisTitle.isNotBlank()) {

        val centerY = if (style.xAtTop) {

            outer + halfHeight

        } else {

            size.height - outer - halfHeight
        }

        canvas.drawText(
            model.xAxisTitle,
            geometry.plot.center.x,
            paint.centeredBaseline(centerY),
            paint,
        )
    }

    if (model.yAxisTitle.isNotBlank()) {

        val centerX = if (style.yAtRight) {

            size.width - outer - halfHeight

        } else {

            outer + halfHeight
        }

        val centerY = geometry.plot.center.y

        canvas.save()

        try {

            canvas.rotate(
                if (style.yAtRight) 90f else -90f,
                centerX,
                centerY,
            )

            canvas.drawText(
                model.yAxisTitle,
                centerX,
                paint.centeredBaseline(centerY),
                paint,
            )

        } finally {

            canvas.restore()
        }
    }
}

// MARK: - Number Formatting

internal fun formatScatterAxisValue(

    value: Double,

    step: Double,

    unit: String = "",

    ): String {

    if (!value.isFinite()) {
        return ""
    }

    val absolute = abs(value)

    // 与 iOS 一致：
    // 当自然刻度较小时保留有效精度，
    // 避免 K/M/B 或固定小数位导致重复标签。

    if (
        step < 0.01 ||
        (absolute >= 1000.0 &&
                step < absolute / 100.0) ||
        (step < 1.0 &&
                absolute >= 10.0)
    ) {

        return formatCartesianValue(
            value = value,
            unit = unit,
        )
    }

    val number = when {

        absolute >= 1_000_000_000.0 -> {

            String.format(
                Locale.US,
                "%.1fB",
                value / 1_000_000_000.0,
            )
        }

        absolute >= 1_000_000.0 -> {

            String.format(
                Locale.US,
                "%.1fM",
                value / 1_000_000.0,
            )
        }

        absolute >= 1_000.0 -> {

            String.format(
                Locale.US,
                "%.1fK",
                value / 1_000.0,
            )
        }

        absolute >= 100.0 -> {

            String.format(
                Locale.US,
                "%.0f",
                value,
            )
        }

        absolute >= 10.0 -> {

            String.format(
                Locale.US,
                "%.1f",
                value,
            )
        }

        else -> {

            String.format(
                Locale.US,
                "%.2f",
                value,
            )
        }
    }

    return number + unit
}