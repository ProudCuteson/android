package top.role.android.ui.chart.runtime

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.chart.MobileChartYField

/**
 * 公共数据行及字段选择。
 *
 * 保持原始字段顺序，与 iOS 的选择规则一致。
 * 不负责图表绘制。
 */

// MARK: - Selected Row

internal fun MobileChartRuntime.selectedChartRow(
    group: String,
): Map<String, JsonElement>? {

    val config = optionObject(group)

    // MARK: - Row Key

    val selectedRowKey = config?.get("selectedRowKey")

    if (selectedRowKey != null) {

        val matched = data.firstOrNull { row ->

            val value = row[xField]
                ?: return@firstOrNull false

            chartSelectionKeysEqual(
                lhs = value,
                rhs = selectedRowKey,
            )
        }

        if (matched != null) {
            return matched
        }
    }

    // MARK: - Row Index

    val index = config
        ?.get("selectedRowIndex")
        ?.chartDoubleValue()
        ?.takeIf {
            it % 1.0 == 0.0 &&
                    it >= Int.MIN_VALUE.toDouble() &&
                    it <= Int.MAX_VALUE.toDouble()
        }
        ?.toInt()
        ?: 0

    return data.getOrNull(index)
}

// MARK: - Selected Fields

internal fun MobileChartRuntime.selectedChartFields(
    group: String,
): List<MobileChartYField> {

    val values = optionObject(group)
        ?.get("valueKeys") as? JsonArray
        ?: return yFields

    val keys = values
        .mapNotNull {
            it.chartStringValue()
        }
        .toSet()

    return yFields.filter { field ->

        field.key in keys
    }
}

// MARK: - Selection Key Equality

private fun chartSelectionKeysEqual(
    lhs: JsonElement,
    rhs: JsonElement,
): Boolean {

    // MARK: String

    val lhsString = lhs.chartStringValue()
    val rhsString = rhs.chartStringValue()

    if (
        lhsString != null &&
        rhsString != null
    ) {
        return lhsString == rhsString
    }

    // MARK: Number

    val lhsNumber = lhs.chartDoubleValue()
    val rhsNumber = rhs.chartDoubleValue()

    if (
        lhsNumber != null &&
        rhsNumber != null
    ) {
        return lhsNumber == rhsNumber
    }

    // MARK: Boolean

    val lhsBoolean = lhs.chartBooleanValue()
    val rhsBoolean = rhs.chartBooleanValue()

    if (
        lhsBoolean != null &&
        rhsBoolean != null
    ) {
        return lhsBoolean == rhsBoolean
    }

    return false
}