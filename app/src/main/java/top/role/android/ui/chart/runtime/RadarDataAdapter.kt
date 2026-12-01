package top.role.android.ui.chart.runtime

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.chart.MobileChartYField
import top.role.android.ui.chart.ChartStyle

/**
 * Radar 数据模式与维度、系列组织。
 *
 * 不负责实际 Canvas 绘制。
 */

// MARK: - Mode

internal enum class RadarDataMode {
    TableRows,
    RowFields,
}

// MARK: - Series

internal data class RadarSeries(
    val key: String,
    val label: String,
    val values: List<Double>,
    val fieldIndex: Int? = null,
    val field: MobileChartYField? = null,
)

// MARK: - Model

internal data class RadarModel(
    val mode: RadarDataMode,
    val categories: List<String>,
    val series: List<RadarSeries>,
    val maxValue: Double,
    val range: ChartNumericRange,
) {
    val isEmpty: Boolean
        get() = categories.isEmpty() ||
                series.isEmpty()
    val isValid: Boolean
        get() = categories.size >= 3 &&
                series.isNotEmpty()
}

// MARK: - Mode

internal val MobileChartRuntime.radarDataMode: RadarDataMode
    get() = if (
        optionString(
            "radarOptions",
            "mode",
        ) == "tableRows"
    ) {
        RadarDataMode.TableRows
    } else {
        RadarDataMode.RowFields
    }

// MARK: - Model Factory

internal fun MobileChartRuntime.radarModel(): RadarModel {
    return when (radarDataMode) {
        RadarDataMode.TableRows ->
            radarTableRowsModel()

        RadarDataMode.RowFields ->
            radarRowFieldsModel()
    }
}

// MARK: - Row Fields

private fun MobileChartRuntime.radarRowFieldsModel(): RadarModel {

    val mode = RadarDataMode.RowFields

    val row = selectedChartRow(
        group = "radarOptions",
    ) ?: return createRadarModel(
        mode = mode,
        categories = emptyList(),
        series = emptyList(),
    )

    /*
     * 只有具有有效数值的字段，
     * 才作为当前 Radar 的维度。
     */

    val entries = selectedChartFields(
        group = "radarOptions",
    ).mapNotNull { field ->

        val value = row[field.key]
            ?.chartDoubleValue()
            ?.takeIf { it.isFinite() }
            ?: return@mapNotNull null

        field to value
    }

    val categories = entries.map {
        it.first.label
    }

    val values = entries.map {
        it.second
    }

    val series = if (values.isNotEmpty()) {
        listOf(
            RadarSeries(
                key = "rowFields",
                label = row[xField]
                    ?.chartStringValue()
                    ?: title,
                values = values,
            )
        )

    } else {
        emptyList()
    }

    return createRadarModel(
        mode = mode,
        categories = categories,
        series = series,
    )
}

// MARK: - Table Rows

private fun MobileChartRuntime.radarTableRowsModel(): RadarModel {

    val points = categoricalPoints()
        .filter { it.yValue.isFinite() }

    val categories = points
        .map { it.xLabel }
        .distinct()

    val pointsBySeries = points.groupBy {
        it.seriesKey
    }

    val series = yFields.mapIndexedNotNull { fieldIndex, field ->

        val fieldPoints = pointsBySeries[field.key] .orEmpty()

        if (fieldPoints.isEmpty()) {
            return@mapIndexedNotNull null
        }

        val valuesByCategory = fieldPoints.associate {
            it.xLabel to it.yValue
        }

        RadarSeries(
            key = field.key,
            label = field.label,
            values = categories.map {
                valuesByCategory[it] ?: 0.0
            },
            fieldIndex = fieldIndex,
            field = field,
        )
    }

    return createRadarModel(
        mode = RadarDataMode.TableRows,
        categories = categories,
        series = series,
    )
}

// MARK: - Model Builder

private fun MobileChartRuntime.createRadarModel(
    mode: RadarDataMode,
    categories: List<String>,
    series: List<RadarSeries>,
): RadarModel {

    val maxValue = series
        .asSequence()
        .flatMap { it.values.asSequence() }
        .filter { it.isFinite() }
        .maxOrNull()
        ?.takeIf { it > 0.0 }
        ?: 1.0

    val range = ChartAxisCalculator.calculate(
        values = listOf(
            0.0,
            maxValue,
        ),
        policy = ChartAxisPolicy.ZeroBaseline,
        targetTickCount = radarRadiusTickCount,
    )

    return RadarModel(
        mode = mode,
        categories = categories,
        series = series,
        maxValue = maxValue,
        range = range,
    )
}

// MARK: - Options

private val MobileChartRuntime.radarOptions
    get() = optionObject("radarOptions")

private val MobileChartRuntime.radarAngleTick
    get() = radarOptions
        ?.get("angleTick")
        ?.chartObject()

private val MobileChartRuntime.radarRadiusTick
    get() = radarOptions
        ?.get("radiusTick")
        ?.chartObject()

private val MobileChartRuntime.radarAxisLine
    get() = radarOptions
        ?.get("radiusAxisLine")
        ?.chartObject()

// MARK: - Grid

internal val MobileChartRuntime.radarCircularGrid: Boolean
    get() = radarOptions
        ?.get("gridType")
        ?.chartStringValue() == "circle"

// MARK: - Radius

internal val MobileChartRuntime.radarRadiusRatio: Double?
    get() {

        val text = radarOptions
            ?.get("radius")
            ?.chartStringValue()
            ?: return null

        if (!text.endsWith("%")) {
            return null
        }

        val value = text
            .dropLast(1)
            .toDoubleOrNull()
            ?.takeIf {
                it.isFinite() && it > 0.0
            }
            ?: return null

        return (value / 100.0)
            .coerceAtMost(1.0)
    }

internal val MobileChartRuntime.radarAbsoluteRadius: Double?
    get() {

        if (radarRadiusRatio != null) {
            return null
        }

        return radarOptions
            ?.get("radius")
            ?.chartDoubleValue()
            ?.takeIf {
                it.isFinite() && it > 0.0
            }
    }

// MARK: - Angle Tick

internal val MobileChartRuntime.radarAngleVisible: Boolean
    get() = radarAngleTick
        ?.get("show")
        ?.chartBooleanValue()
        ?: true

internal val MobileChartRuntime.radarAngleFormat: String
    get() = radarAngleTick
        ?.get("format")
        ?.chartStringValue()
        ?: "auto"

internal val MobileChartRuntime.radarAngleMaxChars: Int
    get() = radarAngleTick
        ?.get("maxChars")
        ?.chartDoubleValue()
        ?.coerceIn(1.0, 100.0)
        ?.toInt()
        ?: ChartStyle.Radar.DefaultAngleMaxChars

internal val MobileChartRuntime.radarAngleFontSize: Double?
    get() = radarAngleTick
        ?.get("fontSize")
        ?.chartDoubleValue()

internal val MobileChartRuntime.radarAngleColor: String?
    get() = radarAngleTick
        ?.get("color")
        ?.chartStringValue()

// MARK: - Radius Tick

internal val MobileChartRuntime.radarRadiusTickVisible: Boolean
    get() = radarRadiusTick
        ?.get("show")
        ?.chartBooleanValue()
        ?: true

internal val MobileChartRuntime.radarRadiusTickLineVisible: Boolean
    get() = radarRadiusTick
        ?.get("showLine")
        ?.chartBooleanValue()
        ?: true

internal val MobileChartRuntime.radarRadiusTickCount: Int
    get() = radarRadiusTick
        ?.get("tickCount")
        ?.chartDoubleValue()
        ?.coerceIn(
            ChartStyle.Radar.MinimumRadiusTickCount.toDouble(),
            ChartStyle.Radar.MaximumRadiusTickCount.toDouble(),
        )
        ?.toInt()
        ?: ChartStyle.Radar.DefaultRadiusTickCount

internal val MobileChartRuntime.radarRadiusTickFormat: String
    get() = radarRadiusTick
        ?.get("format")
        ?.chartStringValue()
        ?: "value"

internal val MobileChartRuntime.radarRadiusTickFontSize: Double?
    get() = radarRadiusTick
        ?.get("fontSize")
        ?.chartDoubleValue()

internal val MobileChartRuntime.radarRadiusTickColor: String?
    get() = radarRadiusTick
        ?.get("color")
        ?.chartStringValue()

// MARK: - Radius Axis Line

internal val MobileChartRuntime.radarAxisLineVisible: Boolean
    get() = radarAxisLine
        ?.get("show")
        ?.chartBooleanValue()
        ?: false

internal val MobileChartRuntime.radarAxisLineColor: String?
    get() = radarAxisLine
        ?.get("color")
        ?.chartStringValue()

internal val MobileChartRuntime.radarAxisLineWidth: Double?
    get() = radarAxisLine
        ?.get("width")
        ?.chartDoubleValue()