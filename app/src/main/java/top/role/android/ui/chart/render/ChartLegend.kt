package top.role.android.ui.chart.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import top.role.android.ui.chart.ChartSizing
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.rememberMobileChartTheme

// MARK: - Legend Item

@Immutable
internal data class ChartLegendItem(
    val key: String,
    val label: String,
    val color: Color,
)

// MARK: - Legend

@Composable
internal fun ChartLegend(
    items: List<ChartLegendItem>,
    display: MobileChartDisplay,
    modifier: Modifier = Modifier,
) {

    if (items.isEmpty() || !display.showLegend) {
        return
    }

    val theme = rememberMobileChartTheme()

    val sizing = ChartSizing(
        density = LocalDensity.current,
        display = display,
    )

    // MARK: Font

    val fontSize = sizing.textSp(
        value = ChartStyle.Legend.FontSize,
        minimum = ChartStyle.Legend.MinimumFontSize,
    )

    // MARK: Marker

    val markerSize = sizing.sizeDp(
        value = ChartStyle.Legend.MarkerSize,
        minimum = ChartStyle.Legend.MinimumMarkerSize,
    )

    // MARK: Spacing

    val horizontalGap = sizing.sizeDp(

        value = if (display.compact) {
            ChartStyle.Legend.CompactHorizontalSpacing
        } else {
            ChartStyle.Legend.HorizontalSpacing
        },

        minimum = ChartStyle.Legend.MinimumSpacing,
    )

    val verticalGap = sizing.sizeDp(
        value = ChartStyle.Legend.VerticalSpacing,
        minimum = ChartStyle.Legend.MinimumSpacing,
    )

    val itemGap = sizing.sizeDp(
        value = ChartStyle.Legend.ItemSpacing,
        minimum = ChartStyle.Legend.MinimumSpacing,
    )

    // MARK: Layout

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            horizontalGap,
            Alignment.CenterHorizontally,
        ),
        verticalArrangement = Arrangement.spacedBy(
            verticalGap,
        ),
    ) {
        items.forEach { item ->
            ChartLegendRow(
                item = item,
                markerSize = markerSize,
                fontSize = fontSize,
                itemGap = itemGap,
                textColor = theme.secondaryLabel,
            )
        }
    }

}

// MARK: - Legend Row

@Composable
private fun ChartLegendRow(
    item: ChartLegendItem,
    markerSize: Dp,
    fontSize: TextUnit,
    itemGap: Dp,
    textColor: Color,
    ) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(itemGap),
        ) {

        Box(
            modifier = Modifier
                .size(markerSize)
                .background(
                    color = item.color,
                    shape = CircleShape,
                ),
        )

        Text(
            text = item.label,
            fontSize = fontSize,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}