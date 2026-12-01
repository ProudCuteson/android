package top.role.android.ui.chart.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import top.role.android.ui.chart.runtime.CartesianAxisSide
import top.role.android.ui.chart.runtime.CartesianModel
import top.role.android.ui.chart.runtime.CartesianSeries
import top.role.android.ui.chart.runtime.ChartNumericRange
import kotlin.math.max
import kotlin.math.min

/**
 * Cartesian 绘图区及坐标映射。
 *
 * 所有布局尺寸均使用实际 Canvas 像素。
 * 不负责数据范围、刻度及视觉参数解析。
 */
internal data class CartesianGeometry(

    val plot: Rect,

    val xLabels: List<String>,

    val leftYRange: ChartNumericRange,

    val rightYRange: ChartNumericRange?,

    ) {

    val hasRightAxis: Boolean
        get() = rightYRange != null

    val categoryCount: Int
        get() = xLabels.size

    val categoryWidth: Float
        get() = if (categoryCount > 0) {
            plot.width / categoryCount
        } else {
            0f
        }

    private val categoryIndices: Map<String, Int> =
        xLabels.withIndex().associate {
            it.value to it.index
        }

    // MARK: - Axis Range

    fun rangeFor(
        axis: CartesianAxisSide,
    ): ChartNumericRange {

        return when (axis) {

            CartesianAxisSide.Left ->
                leftYRange

            CartesianAxisSide.Right ->
                rightYRange ?: leftYRange
        }
    }

    // MARK: - Category X

    fun categoryX(
        index: Int,
    ): Float {

        if (categoryCount <= 1) {
            return plot.center.x
        }

        return plot.left +
                categoryWidth * (index + 0.5f)
    }

    fun categoryX(
        label: String,
    ): Float? {

        val index = categoryIndices[label]
            ?: return null

        return categoryX(index)
    }

    // MARK: - Value Y

    fun valueY(
        value: Double,
        axis: CartesianAxisSide = CartesianAxisSide.Left,
    ): Float {

        val range = rangeFor(axis)

        val span = range.span

        if (
            !value.isFinite() ||
            !span.isFinite() ||
            span <= 0.0
        ) {
            return plot.center.y
        }

        val progress = (
                (value - range.minimum) / span
                ).coerceIn(0.0, 1.0)

        return plot.bottom -
                plot.height * progress.toFloat()
    }

    // MARK: - Zero Baseline

    fun zeroY(
        axis: CartesianAxisSide = CartesianAxisSide.Left,
    ): Float {

        val range = rangeFor(axis)

        val zero = 0.0.coerceIn(
            range.minimum,
            range.maximum,
        )

        return valueY(
            value = zero,
            axis = axis,
        )
    }

    // MARK: - Series Points

    /**
     * 根据统一分类顺序生成系列绘制坐标。
     *
     * 保留现有行为：
     * 缺失分类不生成数据点。
     */
    fun seriesOffsets(
        series: CartesianSeries,
    ): List<Offset> {

        val byCategory = series.points.associateBy {
            it.xLabel
        }

        return xLabels.mapIndexedNotNull { index, label ->

            val point = byCategory[label]
                ?: return@mapIndexedNotNull null

            Offset(
                x = categoryX(index),

                y = valueY(
                    value = point.yValue,
                    axis = series.axis,
                ),
            )
        }
    }
}

// MARK: - Plot Insets

/**
 * 根据实际标签尺寸确定绘图区边距。
 *
 * 所有值均为 Canvas 像素。
 */
internal data class CartesianInsets(

    val left: Float,

    val top: Float,

    val right: Float,

    val bottom: Float,
)

// MARK: - Geometry Factory

internal fun createCartesianGeometry(
    width: Float,
    height: Float,
    model: CartesianModel,
    insets: CartesianInsets,
): CartesianGeometry? {

    if (
        !width.isFinite() ||
        !height.isFinite() ||
        width <= 0f ||
        height <= 0f
    ) {
        return null
    }

    val left = max(0f, insets.left)
    val top = max(0f, insets.top)

    val right = width - max(0f, insets.right)
    val bottom = height - max(0f, insets.bottom)

    if (
        right <= left ||
        bottom <= top
    ) {
        return null
    }

    return CartesianGeometry(

        plot = Rect(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
        ),

        xLabels = model.xLabels,

        leftYRange = model.leftYRange,

        rightYRange = model.rightYRange,
    )
}

// MARK: - Insets Calculator

/**
 * 根据 Renderer 提供的实际文字测量结果计算边距。
 *
 * 不直接解析 Runtime Options，
 * 也不依赖 Density 或 Android Paint。
 */
internal fun calculateCartesianInsets(

    width: Float,
    height: Float,

    leftLabelWidth: Float,
    rightLabelWidth: Float,

    leftLabelHeight: Float,
    rightLabelHeight: Float,

    xLabelHeight: Float,

    xTitleHeight: Float = 0f,
    leftTitleWidth: Float = 0f,

    leftTickLength: Float = 0f,
    rightTickLength: Float = 0f,
    xTickLength: Float = 0f,

    labelGap: Float = 6f,

    outerPadding: Float = 8f,

    ): CartesianInsets {

    val left = outerPadding +
            leftTitleWidth +
            leftLabelWidth +
            leftTickLength +
            if (leftLabelWidth > 0f) labelGap else 0f

    val right = outerPadding +
            rightLabelWidth +
            rightTickLength +
            if (rightLabelWidth > 0f) labelGap else 0f

    val top = outerPadding +
            max(leftLabelHeight, rightLabelHeight) / 2f

    val bottom = outerPadding +
            xTickLength +
            xLabelHeight +
            xTitleHeight +
            if (xLabelHeight > 0f) labelGap else 0f

    /*
     * 小尺寸图表中限制坐标轴占用空间，
     * 避免绘图区完全被标签挤压。
     *
     * Renderer 后续仍需要根据实际空间
     * 决定是否省略或减少部分标签。
     */

    return CartesianInsets(

        left = min(
            left,
            width * 0.30f,
        ),

        top = min(
            top,
            height * 0.20f,
        ),

        right = min(
            right,
            width * 0.30f,
        ),

        bottom = min(
            bottom,
            height * 0.35f,
        ),
    )
}