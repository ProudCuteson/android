package top.role.android.feature.slide.render

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.role.android.core.model.slide.MobileSlideElement
import top.role.android.core.model.chart.toMobileChartRuntime

import top.role.android.ui.chart.MobileChart
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.render.ChartEmptyState

/**
 * Slide Chart Element。
 *
 * 使用公共 Chart Renderer，
 * 尺寸遵循 Slide Canvas Scale。
 */
@Composable
fun SlideChartElement(
    element: MobileSlideElement,
    scale: Double,
    modifier: Modifier = Modifier,
) {

    // MARK: - Display

    val display = MobileChartDisplay.slide(
        scale = scale,
    ).copy(
        showTitle = element.showTitle != false,
        showDescription = true,
        showLegend = true,
        compact = true,
        backgroundMode = element.backgroundMode,
    )

    // MARK: - Chart Runtime

    val chart = element.chart

    if (chart == null) {

        ChartEmptyState(
            title = "图表不可用",
            modifier = modifier,
            display = display,
        )

        return
    }

    // MARK: - Render

    MobileChart(
        chart = chart.toMobileChartRuntime(),
        modifier = modifier,
        display = display,
    )
}