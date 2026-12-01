package top.role.android.ui.chart.runtime

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartStyle

/**
 * Pie 数据解释及配置。
 * 支持：
 * - categoryValue
 * - rowFields
 * - 稳定排序
 * - 半径及角度配置
 *
 * 不负责实际 Canvas 绘制。
 */

internal enum class PieDataMode {
    CategoryValue,
    RowFields,
}

// MARK: - Pie Slice

internal data class ChartPieSlice(
    val id: String,
    val name: String,
    val value: Double,
    // RowFields 使用原始字段索引和颜色。
    // CategoryValue 不绑定数值字段颜色。
    val fieldIndex: Int? = null,
    val fieldColor: String? = null,
)

// MARK: - Pie Model

internal data class PieModel(
    val mode: PieDataMode,
    val slices: List<ChartPieSlice>,
    val total: Double,
) {
    val isEmpty: Boolean
        get() = slices.isEmpty() ||
                !total.isFinite() ||
                total <= 0.0
}

// MARK: - Data Mode

internal val MobileChartRuntime.pieDataMode: PieDataMode
    get() {
        return if (
            optionString(
                "pieOptions",
                "mode",
            ) == "categoryValue"
        ) {
            PieDataMode.CategoryValue
        } else {
            PieDataMode.RowFields
        }
    }

// MARK: - Value Key

internal val MobileChartRuntime.pieValueKey: String
    get() = optionString(
        "pieOptions",
        "selectedYKey",
    )
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: yFields.firstOrNull()?.key.orEmpty()

// MARK: - Radius

internal val MobileChartRuntime.pieOuterRadius: Double?
    get() = optionDouble(
        "pieOptions",
        "outerRadius",
    )
        ?.takeIf {
            it.isFinite() && it > 0.0
        }

internal val MobileChartRuntime.pieInnerRadius: Double
    get() {

        val raw = optionDouble(
            "pieOptions",
            "innerRadius",
        ) ?: return 0.0

        if (!raw.isFinite()) {
            return 0.0
        }

        val outer = pieOuterRadius
            ?: ChartStyle.Pie.ReferenceOuterRadius

        val ratio = if (raw <= 1.0) {
            raw
        } else {
            raw / outer
        }

        return ratio.coerceIn(
            0.0,
            ChartStyle.Pie.MaximumInnerRadiusRatio,
        )
    }

internal val MobileChartRuntime.isDonutChart: Boolean
    get() = pieInnerRadius > 0.0

// MARK: - Padding Angle

internal val MobileChartRuntime.piePaddingAngle: Double
    get() = optionDouble(
        "pieOptions",
        "paddingAngle",
    )
        ?.coerceIn(
            0.0,
            ChartStyle.Pie.MaximumPaddingAngle,
        )
        ?: 0.0

// MARK: - Label

internal val MobileChartRuntime.pieLabelVisible: Boolean
    get() = optionBoolean(
        "pieOptions",
        "label",
    ) ?: true

internal val MobileChartRuntime.pieLabelFontSize: Double?
    get() = optionDouble(
        "pieOptions",
        "labelFontSize",
    )
        ?.takeIf {
            it.isFinite() && it > 0.0
        }

internal val MobileChartRuntime.pieLabelFontColor: String?
    get() = optionString(
        "pieOptions",
        "labelFontColor",
    )

// MARK: - Sorting

internal val MobileChartRuntime.pieSortByValue: Boolean
    get() = optionBoolean(
        "pieOptions",
        "sortByValue",
    ) ?: true

// MARK: - Pie Slices

internal fun MobileChartRuntime.pieSlices(): List<ChartPieSlice> {
    val slices = when (pieDataMode) {
        PieDataMode.CategoryValue ->
            pieCategoryValueSlices()

        PieDataMode.RowFields ->
            pieRowFieldsSlices()
    }

    return if (pieSortByValue) {
        slices.sortedByDescending {
            it.value
        }
    } else {
        slices
    }
}

// MARK: - Category Value

private fun MobileChartRuntime.pieCategoryValueSlices(): List<ChartPieSlice> {

    val valueKey = pieValueKey

    if (
        xField.isBlank() ||
        valueKey.isBlank()
    ) {

        return emptyList()
    }

    return buildList {

        data.forEachIndexed { index, row ->

            val value = row[valueKey]
                ?.chartDoubleValue()
                ?.takeIf {
                    it.isFinite() && it > 0.0
                }
                ?: return@forEachIndexed

            val name = row[xField]
                ?.chartStringValue()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "Item ${index + 1}"

            add(

                ChartPieSlice(
                    id = index.toString(),
                    name = name,
                    value = value,
                )
            )
        }
    }
}

// MARK: - Row Fields

private fun MobileChartRuntime.pieRowFieldsSlices():
        List<ChartPieSlice> {

    val row = selectedChartRow(
        group = "pieOptions",
    ) ?: return emptyList()

    val fields = selectedChartFields(
        group = "pieOptions",
    )

    return fields.mapNotNull { field ->

        val value = row[field.key]
            ?.chartDoubleValue()
            ?.takeIf {
                it.isFinite() && it > 0.0
            }
            ?: return@mapNotNull null

        val fieldIndex = yFields.indexOfFirst {

            it.key == field.key

        }.takeIf { it >= 0 }

        ChartPieSlice(

            id = "field:${field.key}",

            name = field.label,

            value = value,

            fieldIndex = fieldIndex,

            fieldColor = field.color,
        )
    }
}

// MARK: - Pie Model

internal fun MobileChartRuntime.pieModel():
        PieModel {

    val slices = pieSlices()

    return PieModel(

        mode = pieDataMode,

        slices = slices,

        total = slices.sumOf {
            it.value
        },
    )
}