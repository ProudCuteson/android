package top.role.android.ui.chart.runtime

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.chart.MobileChartType
import top.role.android.core.model.chart.MobileChartYField

/**
 * Chart 公共 Runtime 扩展。
 *
 * 负责：
 * - 公共分类数据转换
 * - 系列及曲线类型
 * - 轴名称及图例策略
 * - Options 读取
 * - JSON 标量访问
 *
 * 各图表专属的数据解释由对应 DataAdapter 负责。
 */

// MARK: - Categorical Point

internal data class ChartCategoricalPoint(
    val id: String,
    val xLabel: String,
    val seriesKey: String,
    val seriesLabel: String,
    val yValue: Double,
)

// MARK: - Curve Type

internal enum class ChartCurveType {
    Linear,
    Step,
    StepBefore,
    StepAfter,
    Smooth,
}

// MARK: - Series Type

internal enum class ChartSeriesType {
    Bar,
    Line,
    Area,
    Scatter,
}

// MARK: - Resolved Series Type

internal val MobileChartYField.resolvedSeriesType:
        ChartSeriesType

    get() = when (seriesType ?.trim() ?.lowercase()) {
        "bar" ->
            ChartSeriesType.Bar
        "area" ->
            ChartSeriesType.Area
        "scatter" ->
            ChartSeriesType.Scatter
        else ->
            ChartSeriesType.Line
    }

// MARK: - Categorical Points

/**
 * 公共分类数据转换。
 *
 * 按照原始数据行及 yFields 顺序展开数据点。
 *
 * - 保留源数据顺序
 * - 忽略空分类
 * - 忽略无效数值
 * - 不在这里补齐缺失数据
 *
 * 目前由 Cartesian、Radar 共用。
 */
internal fun MobileChartRuntime.categoricalPoints():
        List<ChartCategoricalPoint> {

    if (
        xField.isBlank() ||
        yFields.isEmpty()
    ) {

        return emptyList()
    }

    return buildList {

        data.forEachIndexed { rowIndex, row ->

            val xLabel = row[xField]
                ?.chartStringValue()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return@forEachIndexed

            yFields.forEach { field ->

                val value = row[field.key]
                    ?.chartDoubleValue()
                    ?: return@forEach

                add(
                    ChartCategoricalPoint(
                        id = "$rowIndex:${field.key}",
                        xLabel = xLabel,
                        seriesKey = field.key,
                        seriesLabel = field.label,
                        yValue = value,
                    )
                )
            }
        }
    }
}

// MARK: - Axis Display Names

internal val MobileChartRuntime.xAxisDisplayName: String

    get() = xFieldLabel
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: xField

internal val MobileChartRuntime.yAxisDisplayName: String

    get() {

        val field = yFields.singleOrNull()
            ?: return "Value"

        val unit = field.unit
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        return if (unit != null) {

            "${field.label} ($unit)"

        } else {

            field.label
        }
    }

// MARK: - Legend Visibility

/**
 * 公共图例默认策略：
 *
 * - 显式 legend.enabled 优先
 * - 多 Y Fields 默认显示
 * - Pie 默认显示
 *
 * 各 Renderer 可以根据实际数据模式，
 * 进一步决定是否显示图例。
 */
internal val MobileChartRuntime.legendVisible: Boolean

    get() = optionBoolean(
        group = "legend",
        key = "enabled",
    ) ?: (
            yFields.size > 1 ||
                    chartType == MobileChartType.Pie
            )

// MARK: - Curve Type

internal val MobileChartRuntime.curveType: ChartCurveType

    get() {
        val raw = options
            ?.chartObject()
            ?.get("curveType")
            ?.chartStringValue()
            ?.trim()

        return when (raw) {
            "linear" ->
                ChartCurveType.Linear

            "step" ->
                ChartCurveType.Step

            "stepBefore" ->
                ChartCurveType.StepBefore

            "stepAfter" ->
                ChartCurveType.StepAfter

            "natural" ->
                ChartCurveType.Smooth

            else ->
                ChartCurveType.Smooth
        }
    }

// MARK: - Options Helpers

internal fun MobileChartRuntime.optionObject(
    group: String,
): JsonObject? {

    return options
        ?.chartObject()
        ?.get(group)
        ?.chartObject()
}

internal fun MobileChartRuntime.optionString(
    group: String,
    key: String,
): String? {

    return optionObject(group)
        ?.get(key)
        ?.chartStringValue()
}

internal fun MobileChartRuntime.optionDouble(
    group: String,
    key: String,
): Double? {

    return optionObject(group)
        ?.get(key)
        ?.chartDoubleValue()
}

internal fun MobileChartRuntime.optionBoolean(
    group: String,
    key: String,
): Boolean? {

    return optionObject(group)
        ?.get(key)
        ?.chartBooleanValue()
}

// MARK: - JSON Helpers

/**
 * 安全读取 JSON Object。
 */
internal fun JsonElement.chartObject(): JsonObject? =

    this as? JsonObject

/**
 * 读取 JSON 标量的文本表示。
 *
 * 支持字符串、数字、布尔值。
 * JsonNull、Object、Array 返回 null。
 */
internal fun JsonElement.chartStringValue(): String? =

    (this as? JsonPrimitive)
        ?.contentOrNull

/**
 * 读取有限数值。
 *
 * 保留现有数值字符串转换能力。
 * 排除 NaN 和 Infinity。
 */
internal fun JsonElement.chartDoubleValue(): Double? =

    (this as? JsonPrimitive)
        ?.doubleOrNull
        ?.takeIf { it.isFinite() }

/**
 * 读取布尔值。
 */
internal fun JsonElement.chartBooleanValue(): Boolean? =

    (this as? JsonPrimitive)
        ?.booleanOrNull