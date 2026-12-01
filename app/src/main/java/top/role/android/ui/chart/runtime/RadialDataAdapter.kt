package top.role.android.ui.chart.runtime

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartStyle

/**
 * Radial 数据模式及配置解析。
 *
 * 角度保留 Web Runtime 语义，
 * Canvas 坐标转换由 Renderer 负责。
 */

// MARK: - Mode

internal enum class ChartRadialMode {

    TableRows,

    RowFields,
}

// MARK: - Item

internal data class ChartRadialItem(

    val id: String,

    val label: String,

    val value: Double,

    val fieldIndex: Int? = null,

    val fieldColor: String? = null,
)

// MARK: - Model

internal data class RadialModel(

    val mode: ChartRadialMode,

    val items: List<ChartRadialItem>,

    val maximumValue: Double,
) {

    val isEmpty: Boolean
        get() = items.isEmpty()
}

// MARK: - Data Mode

internal val MobileChartRuntime.radialMode: ChartRadialMode
    get() {

        return when (
            optionString("radialOptions", "mode")
        ) {

            "tableRows" ->
                ChartRadialMode.TableRows

            else ->
                ChartRadialMode.RowFields
        }
    }

// MARK: - Value Keys

internal val MobileChartRuntime.radialValueKeys: List<String>
    get() {

        return selectedChartFields(
            group = "radialOptions",
        ).map { it.key }
    }

// MARK: - Items

internal fun MobileChartRuntime.radialItems():
        List<ChartRadialItem> {

    return when (radialMode) {

        ChartRadialMode.TableRows ->
            radialTableRowItems()

        ChartRadialMode.RowFields ->
            radialRowFieldItems()
    }
}

// MARK: - Table Rows

private fun MobileChartRuntime.radialTableRowItems():
        List<ChartRadialItem> {

    val valueKey = radialValueKeys
        .firstOrNull()
        ?: return emptyList()

    return buildList {

        data.forEachIndexed { index, row ->

            val value = row[valueKey]
                ?.chartDoubleValue()
                ?.takeIf {
                    it.isFinite() && it >= 0.0
                }
                ?: return@forEachIndexed

            val label = row[xField]
                ?.chartStringValue()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "Item ${index + 1}"

            add(

                ChartRadialItem(

                    id = "$index:$valueKey",

                    label = label,

                    value = value,
                )
            )
        }
    }
}

// MARK: - Row Fields

private fun MobileChartRuntime.radialRowFieldItems():
        List<ChartRadialItem> {

    val row = selectedChartRow(
        group = "radialOptions",
    ) ?: return emptyList()

    val fields = selectedChartFields(
        group = "radialOptions",
    )

    return fields.mapNotNull { field ->

        val value = row[field.key]
            ?.chartDoubleValue()
            ?.takeIf {
                it.isFinite() && it >= 0.0
            }
            ?: return@mapNotNull null

        val fieldIndex = yFields.indexOfFirst {

            it.key == field.key

        }.takeIf { it >= 0 }

        val label = field.label
            .trim()
            .takeIf { it.isNotEmpty() }
            ?: field.key

        ChartRadialItem(

            id = "field:${field.key}",

            label = label,

            value = value,

            fieldIndex = fieldIndex,

            fieldColor = field.color,
        )
    }
}

// MARK: - Model Factory

internal fun MobileChartRuntime.radialModel():
        RadialModel {

    val items = radialItems()

    val maximumValue = items
        .maxOfOrNull { it.value }
        ?.takeIf {
            it.isFinite() && it > 0.0
        }
        ?: 1.0

    return RadialModel(

        mode = radialMode,

        items = items,

        maximumValue = maximumValue,
    )
}

// MARK: - Radius Options

internal val MobileChartRuntime.radialInnerRadius: Double
    get() = radialRadiusOption(
        key = "innerRadius",
        fallback = ChartStyle.Radial.DefaultInnerRadius,
    )

internal val MobileChartRuntime.radialOuterRadius: Double
    get() = radialRadiusOption(
        key = "outerRadius",
        fallback = ChartStyle.Radial.DefaultOuterRadius,
    )

internal val MobileChartRuntime.radialBarSize: Double?
    get() = optionDouble(
        "radialOptions",
        "barSize",
    )?.takeIf {
        it.isFinite() && it > 0.0
    }

// MARK: - Angle Options

internal val MobileChartRuntime.radialStartAngle: Double
    get() = radialFiniteOption(

        key = "startAngle",

        fallback = ChartStyle.Radial.DefaultStartAngle,
    )

internal val MobileChartRuntime.radialEndAngle: Double
    get() = radialFiniteOption(

        key = "endAngle",

        fallback = ChartStyle.Radial.DefaultEndAngle,
    )

// MARK: - Grid Options

internal val MobileChartRuntime.radialLinesVisible: Boolean
    get() = optionBoolean(
        "radialOptions",
        "radialLines",
    ) ?: true

internal val MobileChartRuntime.radialGridColor: String?
    get() = optionString(
        "radialOptions",
        "gridColor",
    )

internal val MobileChartRuntime.radialGridStrokeWidth: Double
    get() = radialFiniteOption(

        key = "gridStrokeWidth",

        fallback =
            ChartStyle.Radial.GridStrokeWidth.toDouble(),

        ).coerceIn(
        0.0,
        ChartStyle.Axis.MaximumLineWidth.toDouble(),
    )

// MARK: - Background Options

internal val MobileChartRuntime.radialBackgroundVisible: Boolean
    get() = optionBoolean(
        "radialOptions",
        "background",
    ) ?: true

internal val MobileChartRuntime.radialBackgroundColor: String?
    get() = optionString(
        "radialOptions",
        "backgroundColor",
    )

internal val MobileChartRuntime.radialBackgroundOpacity: Double?
    get() = optionDouble(
        "radialOptions",
        "backgroundOpacity",
    )
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0.0, 1.0)

// MARK: - Label Options

internal val MobileChartRuntime.radialLabelVisible: Boolean
    get() = optionBoolean(
        "radialOptions",
        "label",
    ) ?: true

internal val MobileChartRuntime.radialLabelPosition: String
    get() = optionString(
        "radialOptions",
        "labelPosition",
    ) ?: "center"

internal val MobileChartRuntime.radialLabelColor: String?
    get() = optionString(
        "radialOptions",
        "labelColor",
    )

// MARK: - Helpers

private fun MobileChartRuntime.radialFiniteOption(

    key: String,

    fallback: Double,

    ): Double {

    return optionDouble(
        "radialOptions",
        key,
    )
        ?.takeIf { it.isFinite() }
        ?: fallback
}

private fun MobileChartRuntime.radialRadiusOption(

    key: String,

    fallback: Double,

    ): Double {

    val raw = optionObject("radialOptions")
        ?.get(key)
        ?: return fallback

    // MARK: Numeric Value

    val number = raw.chartDoubleValue()

    if (number != null && number.isFinite()) {

        val ratio = if (number <= 1.0) {

            number

        } else {

            number / 100.0
        }

        return ratio.coerceIn(0.0, 1.0)
    }

    // MARK: String / Percentage

    val text = raw.chartStringValue()
        ?.trim()
        ?: return fallback

    val isPercent = text.endsWith("%")

    val numericText = if (isPercent) {

        text.dropLast(1)

    } else {

        text
    }

    val parsed = numericText
        .trim()
        .toDoubleOrNull()
        ?.takeIf { it.isFinite() }
        ?: return fallback

    val ratio = when {

        isPercent ->
            parsed / 100.0

        parsed <= 1.0 ->
            parsed

        else ->
            parsed / 100.0
    }

    return ratio.coerceIn(0.0, 1.0)
}