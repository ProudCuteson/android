package top.role.android.ui.chart.render

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.InsertChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import top.role.android.ui.chart.ChartSizing
import top.role.android.ui.chart.ChartStyle
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.rememberMobileChartTheme

/**
 * Chart 公共空状态。
 *
 * 支持 Document 和 Slide 场景。
 * 不额外设置背景，由外层 Chart 容器决定。
 */
@Composable
internal fun ChartEmptyState(

    title: String,

    modifier: Modifier = Modifier,

    description: String? = null,

    display: MobileChartDisplay =
        MobileChartDisplay.document,

    ) {

    val theme = rememberMobileChartTheme()

    val sizing = ChartSizing(
        density = LocalDensity.current,
        display = display,
    )

    val iconSize = sizing.sizeDp(
        value = ChartStyle.EmptyState.IconSize,
        minimum = ChartStyle.EmptyState.MinimumIconSize,
    )

    val titleFontSize = sizing.textSp(
        value = ChartStyle.EmptyState.TitleFontSize,
        minimum = ChartStyle.EmptyState.MinimumTitleFontSize,
    )

    val descriptionFontSize = sizing.textSp(
        value = ChartStyle.EmptyState.DescriptionFontSize,
        minimum = ChartStyle.EmptyState.MinimumDescriptionFontSize,
    )

    val spacing = sizing.sizeDp(
        value = ChartStyle.EmptyState.Spacing,
        minimum = ChartStyle.EmptyState.MinimumSpacing,
    )

    val padding = sizing.sizeDp(
        value = ChartStyle.EmptyState.Padding,
    )

    Box(

        modifier = modifier
            .fillMaxSize()
            .padding(padding),

        contentAlignment = Alignment.Center,

        ) {

        Column(

            horizontalAlignment =
                Alignment.CenterHorizontally,

            verticalArrangement =
                Arrangement.spacedBy(spacing),

            ) {

            Icon(

                imageVector = Icons.Outlined.InsertChart,

                contentDescription = null,

                modifier = Modifier.size(iconSize),

                tint = theme.secondaryLabel,
            )

            Text(

                text = title,

                fontSize = titleFontSize,

                fontWeight = FontWeight.Medium,

                color = theme.label,

                textAlign = TextAlign.Center,

                maxLines = 2,

                overflow = TextOverflow.Ellipsis,
            )

            if (!description.isNullOrBlank()) {

                Text(

                    text = description,

                    fontSize = descriptionFontSize,

                    color = theme.secondaryLabel,

                    textAlign = TextAlign.Center,

                    maxLines =
                        ChartStyle.EmptyState.DescriptionLineLimit,

                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}