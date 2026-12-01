package top.role.android.ui.chart.runtime

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.chart.MobileChartType
import top.role.android.core.model.chart.MobileChartYField

/**
 * Cartesian 系列所属数值轴。
 *
 * 与原始协议中的 left / right 对应。
 */
internal enum class CartesianAxisSide {
    Left,
    Right,
}

/**
 * 已组织完成的 Cartesian 数据系列。
 */
internal data class CartesianSeries(
    val key: String,
    val label: String,

    // 原始 yFields 索引，用于稳定的颜色归属。
    val fieldIndex: Int,

    // 保留系列原始视觉配置。
    val field: MobileChartYField,

    val seriesType: ChartSeriesType,

    val axis: CartesianAxisSide,

    val points: List<ChartCategoricalPoint>,
)

/**
 * Cartesian 图表绘制所需的数据模型。
 */
internal data class CartesianModel(
    val points: List<ChartCategoricalPoint>,

    val series: List<CartesianSeries>,

    val xLabels: List<String>,

    val leftYRange: ChartNumericRange,

    val rightYRange: ChartNumericRange?,
) {

    val hasRightAxis: Boolean
        get() = rightYRange != null

    val isEmpty: Boolean
        get() = points.isEmpty() || series.isEmpty()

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
}

// MARK: - Cartesian Adapter

internal fun MobileChartRuntime.cartesianModel():
        CartesianModel {

    // MARK: Categorical Points

    val points = categoricalPoints()
        .filter { it.yValue.isFinite() }

    val xLabels = points
        .map { it.xLabel }
        .distinct()

    val pointsBySeries = points.groupBy {
        it.seriesKey
    }

    // MARK: Series

    /*
     * 系列顺序以 yFields 为准，
     * 而不是有效数据首次出现的顺序。
     */

    val series = yFields.mapIndexedNotNull { index, field ->

        val values = pointsBySeries[field.key]
            ?: return@mapIndexedNotNull null

        if (values.isEmpty()) {
            return@mapIndexedNotNull null
        }

        CartesianSeries(
            key = field.key,

            label = field.label,

            fieldIndex = index,

            field = field,

            seriesType = resolveCartesianSeriesType(
                field = field,
            ),

            axis = if (field.axis == "right") {

                CartesianAxisSide.Right

            } else {

                CartesianAxisSide.Left
            },

            points = values,
        )
    }

    // MARK: Separate Axis Series

    val leftSeries = series.filter {
        it.axis == CartesianAxisSide.Left
    }

    val rightSeries = series.filter {
        it.axis == CartesianAxisSide.Right
    }

    // MARK: Axis Ranges

    val leftRange = calculateCartesianAxisRange(
        series = leftSeries,
        group = "yAxis",
    )

    val rightRange = if (rightSeries.isNotEmpty()) {

        calculateCartesianAxisRange(
            series = rightSeries,
            group = "rightYAxis",
        )

    } else {

        null
    }

    return CartesianModel(
        points = points,
        series = series,
        xLabels = xLabels,
        leftYRange = leftRange,
        rightYRange = rightRange,
    )
}

// MARK: - Series Type

private fun MobileChartRuntime.resolveCartesianSeriesType(
    field: MobileChartYField,
): ChartSeriesType {

    return when (chartType) {

        MobileChartType.Bar ->
            ChartSeriesType.Bar

        MobileChartType.Area ->
            ChartSeriesType.Area

        MobileChartType.Line ->
            ChartSeriesType.Line

        MobileChartType.Composed ->
            field.resolvedSeriesType

        else ->
            ChartSeriesType.Line
    }
}

// MARK: - Axis Range

private fun MobileChartRuntime.calculateCartesianAxisRange(
    series: List<CartesianSeries>,
    group: String,
): ChartNumericRange {

    val values = series.flatMap { item ->

        item.points.map {
            it.yValue
        }
    }

    val includesZero = series.any {

        it.seriesType == ChartSeriesType.Bar ||
                it.seriesType == ChartSeriesType.Area
    }

    // MARK: Percentage

    val percentage =
        optionString(
            group = group,
            key = "yUnit",
        ) == "%" ||

                series.any { item ->

                    item.field.unit == "%" ||
                            item.key.contains(
                                other = "percent",
                                ignoreCase = true,
                            )
                }

    // MARK: Tick Count

    val targetTickCount =
        axisTickCount(group)
            ?: 5

    return ChartAxisCalculator.calculate(
        values = values,

        policy = if (includesZero) {

            ChartAxisPolicy.ZeroBaseline

        } else {

            ChartAxisPolicy.Adaptive
        },

        targetTickCount = targetTickCount,

        percentage = percentage,
    )
}

// MARK: - Axis Tick Count

private fun MobileChartRuntime.axisTickCount(
    group: String,
): Int? {

    val count = optionObject(group)
        ?.get("yTick")
        ?.chartObject()
        ?.get("count")
        ?.chartDoubleValue()
        ?: return null

    /*
     * 与 iOS Int(exactly:) 的主要语义保持一致：
     * 仅接受有限的整数值。
     */

    if (
        !count.isFinite() ||
        count % 1.0 != 0.0 ||
        count < Int.MIN_VALUE.toDouble() ||
        count > Int.MAX_VALUE.toDouble()
    ) {
        return null
    }

    return count.toInt()
}