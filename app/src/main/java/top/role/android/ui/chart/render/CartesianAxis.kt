package top.role.android.ui.chart.render

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.ceil
import kotlin.math.max
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartTheme
import top.role.android.ui.chart.resolveColor
import top.role.android.ui.chart.runtime.*

// MARK: - Axis Appearance

internal data class CartesianTickStyle(
    val visible: Boolean,
    val textSizePx: Float,
    val textColor: Color,
    val tickColor: Color,
    val tickWidthPx: Float,
    val tickLengthPx: Float,
)

internal data class CartesianGridStyle(
    val horizontalVisible: Boolean,
    val verticalVisible: Boolean,
    val color: Color,
    val widthPx: Float,
    val pathEffect: PathEffect?,
)

internal data class CartesianAxisStyle(
    val xTick: CartesianTickStyle,
    val leftTick: CartesianTickStyle,
    val rightTick: CartesianTickStyle,

    val leftUnit: String,
    val rightUnit: String,

    val xTitle: String,
    val leftTitle: String?,

    val titleTextSizePx: Float,
    val titleColor: Color,

    val axisColor: Color,
    val grid: CartesianGridStyle,

    val labelGapPx: Float,
    val outerPaddingPx: Float,
)

// MARK: - Configuration

internal fun resolveCartesianAxisStyle(
    chart: MobileChartRuntime,
    theme: MobileChartTheme,
    textPx: (Float) -> Float,
    sizePx: (Float) -> Float,
): CartesianAxisStyle {

    fun resolveTick(
        group: String,
        key: String,
    ): CartesianTickStyle {

        return resolveChartTickStyle(
            chart = chart,
            theme = theme,
            group = group,
            key = key,
            textPx = textPx,
            sizePx = sizePx,
        )
    }

    val grid = resolveChartGridStyle(
        chart = chart,
        theme = theme,
        sizePx = sizePx,
    )

    return CartesianAxisStyle(
        xTick = resolveTick("xAxis", "xTick"),

        leftTick = resolveTick("yAxis", "yTick"),

        rightTick = resolveTick("rightYAxis", "yTick"),

        leftUnit = chart.optionString(
            "yAxis",
            "yUnit",
        ).orEmpty(),

        rightUnit = chart.optionString(
            "rightYAxis",
            "yUnit",
        ).orEmpty(),

        xTitle = chart.xAxisDisplayName,

        leftTitle = if (
            chart.yFields.size == 1 &&
            chart.yFields.first().axis != "right"
        ) {
            chart.yAxisDisplayName
        } else {
            null
        },

        titleTextSizePx = textPx(
            ChartStyle.Axis.TitleFontSize
        ),

        titleColor = theme.secondaryLabel,

        axisColor = theme.axis,

        grid = grid,

        labelGapPx = sizePx(
            ChartStyle.Axis.LabelGap
        ),

        outerPaddingPx = sizePx(8f),
    )
}

internal fun resolveChartTickStyle(
    chart: MobileChartRuntime,
    theme: MobileChartTheme,
    group: String,
    key: String,
    textPx: (Float) -> Float,
    sizePx: (Float) -> Float,
): CartesianTickStyle {

    val options = chart.optionObject(group)
        ?.get(key)
        ?.chartObject()

    val rawFontSize = options
        ?.get("fontSize")
        ?.chartDoubleValue()
        ?.takeIf { it > 0.0 }
        ?: ChartStyle.Axis.LabelFontSize.toDouble()

    val fontSize = rawFontSize.coerceIn(
        ChartStyle.Axis.MinimumLabelFontSize.toDouble(),
        ChartStyle.Axis.MaximumLabelFontSize.toDouble(),
    ).toFloat()

    val width = options
        ?.get("width")
        ?.chartDoubleValue()
        ?: ChartStyle.Axis.TickWidth.toDouble()

    return CartesianTickStyle(

        visible = options
            ?.get("show")
            ?.chartBooleanValue()
            ?: true,

        textSizePx = textPx(fontSize),

        textColor = theme.resolveColor(
            options
                ?.get("fontColor")
                ?.chartStringValue()
        ) ?: theme.secondaryLabel,

        tickColor = theme.resolveColor(
            options
                ?.get("color")
                ?.chartStringValue()
        ) ?: theme.axis,

        tickWidthPx = sizePx(
            width.coerceIn(
                0.0,
                ChartStyle.Axis.MaximumLineWidth.toDouble(),
            ).toFloat()
        ),

        tickLengthPx = sizePx(
            ChartStyle.Axis.TickLength
        ),
    )
}

internal fun resolveChartGridStyle(
    chart: MobileChartRuntime,
    theme: MobileChartTheme,
    sizePx: (Float) -> Float,
    horizontalDefault: Boolean = ChartStyle.Axis.HorizontalGridVisible,
    verticalDefault: Boolean = ChartStyle.Axis.VerticalGridVisible,
): CartesianGridStyle {

    val gridWidth = chart.optionDouble(
        "gridOptions",
        "width",
    ) ?: ChartStyle.Axis.GridWidth.toDouble()

    return CartesianGridStyle(

        horizontalVisible = chart.optionBoolean(
            "gridOptions",
            "showHorizontal",
        ) ?: horizontalDefault,

        verticalVisible = chart.optionBoolean(
            "gridOptions",
            "showVertical",
        ) ?: verticalDefault,

        color = theme.resolveColor(
            chart.optionString(
                "gridOptions",
                "color",
            )
        ) ?: theme.grid,

        widthPx = sizePx(
            gridWidth.coerceIn(
                0.0,
                ChartStyle.Axis.MaximumLineWidth.toDouble(),
            ).toFloat()
        ),

        pathEffect = chartDashEffect(
            raw = chart.optionString(
                "gridOptions",
                "dasharray",
            ),
            sizePx = sizePx,
        ),
    )
}

// MARK: - Dash Effect

internal fun chartDashEffect(
    raw: String?,
    sizePx: (Float) -> Float,
): PathEffect? {

    val intervals = raw
        ?.split(Regex("[,\\s]+"))
        ?.mapNotNull { it.toFloatOrNull() }
        ?.filter { it.isFinite() && it > 0f }
        ?.map(sizePx)
        ?.filter { it.isFinite() && it > 0f }
        .orEmpty()

    if (intervals.isEmpty()) {
        return null
    }

    /*
     * Android DashPathEffect 要求偶数个间隔。
     * 奇数个间隔重复一次。
     */
    val normalized = if (intervals.size % 2 == 0) {
        intervals
    } else {
        intervals + intervals
    }

    return PathEffect.dashPathEffect(
        intervals = normalized.toFloatArray(),
        phase = 0f,
    )
}

// MARK: - Number Format

internal fun formatCartesianValue(
    value: Double,
    unit: String = "",
): String {

    if (!value.isFinite()) {
        return ""
    }

    if (value == 0.0) {
        return "0$unit"
    }

    val decimal = BigDecimal.valueOf(value)
        .round(MathContext(12))
        .stripTrailingZeros()

    val magnitude = kotlin.math.abs(value)

    val number = if (
        magnitude >= 0.000001 &&
        magnitude < 1_000_000_000_000.0
    ) {

        decimal.toPlainString()

    } else {

        decimal.toString()
    }

    return number + unit
}

// MARK: - Text Paint

internal fun createTextPaint(
    sizePx: Float,
    color: Color,
    align: Paint.Align = Paint.Align.CENTER,
): Paint {

    return Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sizePx
        this.color = color.toArgb()
        textAlign = align
    }
}

internal fun Paint.textHeight(): Float {
    return fontMetrics.descent - fontMetrics.ascent
}

internal fun Paint.centeredBaseline(
    centerY: Float,
): Float {
    return centerY -
            (fontMetrics.ascent + fontMetrics.descent) / 2f
}

// MARK: - Measure Axis Insets

internal fun measureCartesianInsets(
    width: Float,
    height: Float,
    model: CartesianModel,
    style: CartesianAxisStyle,
): CartesianInsets {

    val leftPaint = createTextPaint(
        style.leftTick.textSizePx,
        style.leftTick.textColor,
    )

    val rightPaint = createTextPaint(
        style.rightTick.textSizePx,
        style.rightTick.textColor,
    )

    val xPaint = createTextPaint(
        style.xTick.textSizePx,
        style.xTick.textColor,
    )

    val titlePaint = createTextPaint(
        style.titleTextSizePx,
        style.titleColor,
    )

    val leftWidth = if (style.leftTick.visible) {

        model.leftYRange.ticks.maxOfOrNull {
            leftPaint.measureText(
                formatCartesianValue(it, style.leftUnit)
            )
        } ?: 0f

    } else {
        0f
    }

    val rightWidth = if (
        model.hasRightAxis &&
        style.rightTick.visible
    ) {

        model.rightYRange?.ticks?.maxOfOrNull {
            rightPaint.measureText(
                formatCartesianValue(it, style.rightUnit)
            )
        } ?: 0f

    } else {
        0f
    }

    return calculateCartesianInsets(
        width = width,
        height = height,

        leftLabelWidth = leftWidth,
        rightLabelWidth = rightWidth,

        leftLabelHeight = if (style.leftTick.visible) {
            leftPaint.textHeight()
        } else {
            0f
        },

        rightLabelHeight = if (
            model.hasRightAxis &&
            style.rightTick.visible
        ) {
            rightPaint.textHeight()
        } else {
            0f
        },

        xLabelHeight = if (style.xTick.visible) {
            xPaint.textHeight()
        } else {
            0f
        },

        xTitleHeight = if (style.xTitle.isNotBlank()) {
            titlePaint.textHeight() + style.labelGapPx
        } else {
            0f
        },

        leftTitleWidth = if (!style.leftTitle.isNullOrBlank()) {
            titlePaint.textHeight() + style.labelGapPx
        } else {
            0f
        },

        leftTickLength = if (style.leftTick.visible) {
            style.leftTick.tickLengthPx
        } else {
            0f
        },

        rightTickLength = if (
            model.hasRightAxis &&
            style.rightTick.visible
        ) {
            style.rightTick.tickLengthPx
        } else {
            0f
        },

        xTickLength = if (style.xTick.visible) {
            style.xTick.tickLengthPx
        } else {
            0f
        },

        labelGap = style.labelGapPx,

        outerPadding = style.outerPaddingPx,
    )
}

// MARK: - Grid

internal fun DrawScope.drawCartesianGrid(
    geometry: CartesianGeometry,
    style: CartesianAxisStyle,
) {

    val plot = geometry.plot
    val grid = style.grid

    if (grid.widthPx <= 0f) {
        return
    }

    if (grid.horizontalVisible) {

        geometry.leftYRange.ticks.forEach { value ->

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

        geometry.xLabels.indices.forEach { index ->

            val x = geometry.categoryX(index)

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

internal fun DrawScope.drawCartesianAxes(
    geometry: CartesianGeometry,
    style: CartesianAxisStyle,
) {

    drawYAxis(
        geometry = geometry,
        axis = CartesianAxisSide.Left,
        tick = style.leftTick,
        unit = style.leftUnit,
        labelGapPx = style.labelGapPx,
    )

    if (geometry.hasRightAxis) {

        drawYAxis(
            geometry = geometry,
            axis = CartesianAxisSide.Right,
            tick = style.rightTick,
            unit = style.rightUnit,
            labelGapPx = style.labelGapPx,
        )
    }

    drawXAxis(
        geometry = geometry,
        style = style,
    )

    drawAxisTitles(
        geometry = geometry,
        style = style,
    )
}

// MARK: - Y Axis

private fun DrawScope.drawYAxis(
    geometry: CartesianGeometry,
    axis: CartesianAxisSide,
    tick: CartesianTickStyle,
    unit: String,
    labelGapPx: Float,
) {

    if (!tick.visible) {
        return
    }

    val plot = geometry.plot

    val isRight = axis == CartesianAxisSide.Right

    val axisX = if (isRight) {
        plot.right
    } else {
        plot.left
    }

    val direction = if (isRight) 1f else -1f

    val paint = createTextPaint(
        sizePx = tick.textSizePx,
        color = tick.textColor,
        align = if (isRight) {
            Paint.Align.LEFT
        } else {
            Paint.Align.RIGHT
        },
    )

    val range = geometry.rangeFor(axis)

    range.ticks.forEach { value ->

        val y = geometry.valueY(value, axis)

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

        drawContext.canvas.nativeCanvas.drawText(
            formatCartesianValue(value, unit),

            axisX + direction * (
                    tick.tickLengthPx + labelGapPx
                    ),

            paint.centeredBaseline(y),

            paint,
        )
    }
}

// MARK: - X Axis

private fun DrawScope.drawXAxis(
    geometry: CartesianGeometry,
    style: CartesianAxisStyle,
) {

    val tick = style.xTick

    if (!tick.visible) {
        return
    }

    val labels = geometry.xLabels

    if (labels.isEmpty()) {
        return
    }

    val plot = geometry.plot

    val paint = createTextPaint(
        sizePx = tick.textSizePx,
        color = tick.textColor,
    )

    val widest = labels.maxOfOrNull {
        paint.measureText(
            shortenCategoryLabel(it)
        )
    } ?: 0f

    val desiredWidth = max(
        widest + style.labelGapPx * 2f,
        tick.textSizePx *
                ChartStyle.Cartesian.CategoryLabelWidthRatio,
    ).coerceAtLeast(1f)

    val maxLabels = (
            plot.width / desiredWidth
            ).toInt().coerceAtLeast(1)

    val step = ceil(
        labels.size.toDouble() / maxLabels
    ).toInt().coerceAtLeast(1)

    labels.forEachIndexed { index, label ->

        if (index % step != 0) {
            return@forEachIndexed
        }

        val x = geometry.categoryX(index)

        if (tick.tickWidthPx > 0f) {

            drawLine(
                color = tick.tickColor,
                start = Offset(x, plot.bottom),
                end = Offset(
                    x,
                    plot.bottom + tick.tickLengthPx,
                ),
                strokeWidth = tick.tickWidthPx,
            )
        }

        val centerY = plot.bottom +
                tick.tickLengthPx +
                style.labelGapPx +
                paint.textHeight() / 2f

        drawContext.canvas.nativeCanvas.drawText(
            shortenCategoryLabel(label),
            x,
            paint.centeredBaseline(centerY),
            paint,
        )
    }
}

// MARK: - Axis Titles

private fun DrawScope.drawAxisTitles(
    geometry: CartesianGeometry,
    style: CartesianAxisStyle,
) {

    val paint = createTextPaint(
        style.titleTextSizePx,
        style.titleColor,
    )

    val canvas = drawContext.canvas.nativeCanvas

    if (style.xTitle.isNotBlank()) {

        val y = size.height -
                style.outerPaddingPx -
                paint.fontMetrics.descent

        canvas.drawText(
            style.xTitle,
            geometry.plot.center.x,
            y,
            paint,
        )
    }

    val leftTitle = style.leftTitle

    if (!leftTitle.isNullOrBlank()) {

        val x = style.outerPaddingPx +
                paint.textHeight() / 2f

        val y = geometry.plot.center.y

        canvas.save()

        try {

            canvas.rotate(-90f, x, y)

            canvas.drawText(
                leftTitle,
                x,
                paint.centeredBaseline(y),
                paint,
            )

        } finally {
            canvas.restore()
        }
    }
}

// MARK: - Category Labels

private fun shortenCategoryLabel(
    label: String,
): String {

    val limit =
        ChartStyle.Cartesian.MaximumCategoryLabelLength

    return if (label.length > limit) {

        label.take(limit - 1) + "…"

    } else {
        label
    }
}