package top.role.android.ui.chart.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.rememberMobileChartTheme
import top.role.android.ui.chart.runtime.cartesianModel
import top.role.android.ui.chart.runtime.curveType
import top.role.android.ui.chart.runtime.legendVisible
import top.role.android.ui.chart.ChartSizing

// MARK: - Cartesian Chart

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun CartesianChart(
    chart: MobileChartRuntime,
    modifier: Modifier = Modifier,
    display: MobileChartDisplay = MobileChartDisplay.document,
) {
    // MARK: Data Model

    val model = remember(chart) {
        chart.cartesianModel()
    }

    if (model.isEmpty) {
        ChartEmptyState(
            title = "暂无图表数据",
            modifier = modifier,
            display = display,
        )

        return
    }

    // MARK: Theme

    val theme = rememberMobileChartTheme()

    // MARK: Display Sizing

    val sizing = ChartSizing(
        density = LocalDensity.current,
        display = display,
    )

    val sizePx: (Float) -> Float = {
        sizing.sizePx(it)
    }

    val textPx: (Float) -> Float = {
        sizing.textPx(it)
    }

    // MARK: Axis Appearance

    val axisStyle = resolveCartesianAxisStyle(
        chart = chart,
        theme = theme,
        textPx = textPx,
        sizePx = sizePx,
    )

    // MARK: Series Appearance

    val renderSeries = model.series.map { series ->
        resolveCartesianRenderSeries(
            series = series,
            theme = theme,
            sizePx = sizePx,
        )
    }

    // MARK: Curve

    val curveType = chart.curveType

    // MARK: Legend

    val legendItems = renderSeries.map { item ->

        ChartLegendItem(
            key = item.series.key,
            label = item.series.label,
            color = item.appearance.color,
        )
    }

    val showLegend =
        display.showLegend &&
                chart.legendVisible &&
                legendItems.isNotEmpty()

    // MARK: Layout

    val spacingDp = sizing.sizeDp(
        value = ChartStyle.Plot.Spacing,
        minimum = ChartStyle.Plot.MinimumSpacing,
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(spacingDp),
    ) {

        // MARK: Canvas

        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
        ) {

            val minimumCanvasSize = sizePx(
                ChartStyle.Plot.MinimumCanvasSize
            )

            if (
                size.width < minimumCanvasSize ||
                size.height < minimumCanvasSize
            ) {
                return@Canvas
            }

            // MARK: Insets

            val insets = measureCartesianInsets(
                width = size.width,
                height = size.height,
                model = model,
                style = axisStyle,
            )

            // MARK: Geometry

            val geometry = createCartesianGeometry(
                width = size.width,
                height = size.height,
                model = model,
                insets = insets,
                ) ?: return@Canvas

            // MARK: Grid

            drawCartesianGrid(
                geometry = geometry,
                style = axisStyle,
            )

            // MARK: Series

            drawCartesianSeries(
                geometry = geometry,
                series = renderSeries,
                curveType = curveType,
                sizePx = sizePx,
            )

            // MARK: Axes

            drawCartesianAxes(
                geometry = geometry,
                style = axisStyle,
            )
        }

        // MARK: Legend

        if (showLegend) {
            ChartLegend(
                items = legendItems,
                display = display,
            )
        }
    }
}
