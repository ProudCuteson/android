package top.role.android.ui.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.chart.MobileChartType
import top.role.android.ui.chart.render.CartesianChart
import top.role.android.ui.chart.render.PieChart
import top.role.android.ui.chart.render.ScatterChart
import top.role.android.ui.chart.render.RadialChart
import top.role.android.ui.chart.render.RadarChart

@Composable
fun MobileChart(

    chart: MobileChartRuntime,

    modifier: Modifier = Modifier,

    display: MobileChartDisplay =
        MobileChartDisplay.document,

    ) {

    // MARK: - Theme & Sizing

    val theme = rememberMobileChartTheme()

    val sizing = ChartSizing(
        density = LocalDensity.current,
        display = display,
    )

    // MARK: - Background Mode

    val backgroundMode = display.backgroundMode
        ?.trim()
        ?.lowercase()

    val hasContainer =
        backgroundMode == "card" ||
                backgroundMode == "panel"

    val backgroundColor = when (backgroundMode) {

        "card" ->
            theme.background

        "panel" ->
            theme.panel

        else ->
            Color.Transparent
    }

    // MARK: - Container Style

    val containerModifier = if (hasContainer) {

        val padding = sizing.sizeDp(
            value = ChartStyle.Container.Padding,
        )

        val cornerRadius = sizing.sizeDp(
            value = ChartStyle.Container.CornerRadius,
        )

        val borderWidth = sizing.sizeDp(
            value = ChartStyle.Container.BorderWidth,
        )

        val shape = RoundedCornerShape(
            cornerRadius
        )

        Modifier
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = borderWidth,
                color = theme.border,
                shape = shape,
            )
            .padding(padding)

    } else {

        Modifier
    }

    val contentSpacing = sizing.sizeDp(
        value = ChartStyle.Container.Spacing,
        minimum = ChartStyle.Container.MinimumSpacing,
    )

    // MARK: - Layout

    Column(

        modifier = modifier
            .fillMaxSize()
            .then(containerModifier),

        verticalArrangement =
            Arrangement.spacedBy(contentSpacing),

        ) {

        // MARK: Header

        MobileChartHeader(
            chart = chart,
            display = display,
            sizing = sizing,
            theme = theme,
        )

        // MARK: Body

        Box(
            modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
            MobileChartBody(
                chart = chart,
                display = display,
            )
        }
    }
}

// MARK: - Header

@Composable
private fun MobileChartHeader(
    chart: MobileChartRuntime,
    display: MobileChartDisplay,
    sizing: ChartSizing,
    theme: MobileChartTheme,
) {

    val title = chart.title
        .trim()
        .takeIf {
            display.showTitle &&
                    it.isNotEmpty()
        }

    val description = chart.description
        ?.trim()
        ?.takeIf {
            display.showDescription &&
                    it.isNotEmpty()
        }

    if (
        title == null &&
        description == null
    ) {
        return
    }

    val titleFontSize = sizing.textSp(
        value = ChartStyle.Header.TitleFontSize,
        minimum = ChartStyle.Header.MinimumTitleFontSize,
    )

    val descriptionFontSize = sizing.textSp(
        value = ChartStyle.Header.DescriptionFontSize,
        minimum = ChartStyle.Header.MinimumDescriptionFontSize,
    )

    val headerSpacing = sizing.sizeDp(
        value = ChartStyle.Header.Spacing,
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(headerSpacing),
    ) {

        if (title != null) {

            Text(
                text = title,
                fontSize = titleFontSize,
                fontWeight = FontWeight.SemiBold,
                color = theme.label,
                maxLines = ChartStyle.Header.TitleLineLimit,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (description != null) {

            Text(
                text = description,
                fontSize = descriptionFontSize,
                color = theme.secondaryLabel,
                maxLines = ChartStyle.Header.DescriptionLineLimit,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// MARK: - Chart Body

@Composable
private fun MobileChartBody(
    chart: MobileChartRuntime,
    display: MobileChartDisplay,
) {

    when (chart.chartType) {

        MobileChartType.Bar,
        MobileChartType.Line,
        MobileChartType.Area,
        MobileChartType.Composed -> {

            CartesianChart(
                chart = chart,
                modifier = Modifier.fillMaxSize(),
                display = display,
            )

        }

        MobileChartType.Scatter -> {

            ScatterChart(
                chart = chart,
                modifier = Modifier.fillMaxSize(),
                display = display,
            )
        }

        MobileChartType.Pie -> {

            PieChart(
                chart = chart,
                modifier = Modifier.fillMaxSize(),
                display = display,
            )
        }

        MobileChartType.Radar -> {

            RadarChart(
                chart = chart,
                modifier = Modifier.fillMaxSize(),
                display = display,
            )
        }

        MobileChartType.Radial -> {

            RadialChart(
                chart = chart,
                modifier = Modifier.fillMaxSize(),
                display = display,
            )
        }
    }
}