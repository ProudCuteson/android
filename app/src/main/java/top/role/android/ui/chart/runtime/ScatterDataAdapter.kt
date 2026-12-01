package top.role.android.ui.chart.runtime

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.chart.MobileChartYField
import kotlin.math.roundToInt

/**
 * Scatter 数据解释。
 *
 * 负责：
 * - X / Y / Name / Size 字段选择
 * - 有效数据点
 * - 独立 X / Y 数值范围
 * - 轴标题及系列归属
 *
 * 不负责 Canvas 坐标及绘制样式。
 */

// MARK: - Scatter Point

internal data class ChartScatterPoint(

    val id: String,

    val xValue: Double,

    val yValue: Double,

    val name: String?,

    val size: Double? = null,
)

// MARK: - Scatter Model

internal data class ScatterModel(

    val points: List<ChartScatterPoint>,

    val xRange: ChartNumericRange,

    val yRange: ChartNumericRange,

    val xAxisTitle: String,

    val yAxisTitle: String,

    val yFieldIndex: Int?,

    val yField: MobileChartYField?,

    val maximumSize: Double?,
) {

    val isEmpty: Boolean
        get() = points.isEmpty()
}

// MARK: - Field Selection

internal val MobileChartRuntime.scatterXAxisKey: String
    get() = optionString(
        group = "scatterOptions",
        key = "xKey",
    )
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: xField

internal val MobileChartRuntime.scatterYAxisKey: String
    get() = optionString(
        group = "scatterOptions",
        key = "yKey",
    )
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: yFields.firstOrNull()?.key.orEmpty()

internal val MobileChartRuntime.scatterNameKey: String?
    get() = optionString(
        group = "scatterOptions",
        key = "nameKey",
    )
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

internal val MobileChartRuntime.scatterSizeKey: String?
    get() = optionString(
        group = "scatterOptions",
        key = "sizeKey",
    )
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

// MARK: - Axis Display Name

internal val MobileChartRuntime.scatterXAxisDisplayName: String
    get() {

        val key = scatterXAxisKey

        if (key == xField) {

            return xFieldLabel
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: key
        }

        return key
    }

internal val MobileChartRuntime.scatterYAxisDisplayName: String
    get() {

        val key = scatterYAxisKey

        val field = yFields.firstOrNull {
            it.key == key
        } ?: return key

        val unit = field.unit
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        return if (unit != null) {

            "${field.label} ($unit)"

        } else {

            field.label
        }
    }

// MARK: - Scatter Points

internal fun MobileChartRuntime.scatterPoints():
        List<ChartScatterPoint> {

    val xKey = scatterXAxisKey

    val yKey = scatterYAxisKey

    val nameKey = scatterNameKey

    val sizeKey = scatterSizeKey

    if (
        xKey.isBlank() ||
        yKey.isBlank()
    ) {
        return emptyList()
    }

    return buildList {

        data.forEachIndexed { index, row ->

            val x = row[xKey]
                ?.chartDoubleValue()
                ?: return@forEachIndexed

            val y = row[yKey]
                ?.chartDoubleValue()
                ?: return@forEachIndexed

            val name = nameKey
                ?.let { row[it]?.chartStringValue() }
                ?: row[xField]?.chartStringValue()

            val size = sizeKey
                ?.let { row[it]?.chartDoubleValue() }
                ?.takeIf { it.isFinite() && it >= 0.0 }

            add(
                ChartScatterPoint(
                    id = index.toString(),
                    xValue = x,
                    yValue = y,
                    name = name,
                    size = size,
                )
            )
        }
    }
}

// MARK: - Scatter Model

internal fun MobileChartRuntime.scatterModel():
        ScatterModel {

    val points = scatterPoints()

    val fieldIndex = yFields
        .indexOfFirst {
            it.key == scatterYAxisKey
        }
        .takeIf { it >= 0 }

    val field = fieldIndex?.let {
        yFields[it]
    }

    // 显式轴单位已经显示在刻度上时，
    // 避免在 Y 轴标题重复显示单位。

    val yTitle = if (
        optionString("yAxis", "yUnit") != null &&
        field != null
    ) {
        field.label
    } else {
        scatterYAxisDisplayName
    }

    return ScatterModel(

        points = points,

        xRange = ChartAxisCalculator.calculate(
            values = points.map { it.xValue },
            policy = ChartAxisPolicy.Padded,
            targetTickCount = scatterTickCount(
                group = "xAxis",
                key = "xTick",
            ),
        ),

        yRange = ChartAxisCalculator.calculate(
            values = points.map { it.yValue },
            policy = ChartAxisPolicy.Padded,
            targetTickCount = scatterTickCount(
                group = "yAxis",
                key = "yTick",
            ),
        ),

        xAxisTitle = scatterXAxisDisplayName,

        yAxisTitle = yTitle,

        yFieldIndex = fieldIndex,

        yField = field,

        maximumSize = points
            .mapNotNull { it.size }
            .maxOrNull(),
    )
}

// MARK: - Tick Count

private fun MobileChartRuntime.scatterTickCount(
    group: String,
    key: String,
): Int {

    val count = optionObject(group)
        ?.get(key)
        ?.chartObject()
        ?.get("count")
        ?.chartDoubleValue()
        ?: return 5

    return count
        .coerceIn(2.0, 20.0)
        .roundToInt()
}