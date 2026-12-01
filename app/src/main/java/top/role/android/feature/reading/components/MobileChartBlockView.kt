package top.role.android.feature.reading.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.core.model.chart.MobileChartRuntime
import top.role.android.core.model.content.MobileChartBlock

import top.role.android.ui.chart.MobileChart
import top.role.android.ui.chart.MobileChartDisplay
import top.role.android.ui.chart.render.ChartEmptyState

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography

/**
 * Doc Chart Block。
 *
 * 图表本身使用独立的公共图表渲染体系，
 * 不参与 Doc 阅读模式缩放。
 *
 * Caption 跟随当前 Doc 阅读排版。
 */
@Composable
fun MobileChartBlockView(

    block: MobileChartBlock,

    runtime: MobileChartRuntime?,

    modifier: Modifier = Modifier,

    ) {

    val typography = LocalDocReadingTypography.current

    // MARK: - Chart Display

    val display = MobileChartDisplay.document.copy(
        showDescription = false,
    )

    // MARK: - Chart Height

    val chartHeight = block.height

        ?.takeIf {
            it.isFinite() && it > 0
        }

        ?.coerceIn(
            DocReaderStyle.chartMinHeight,
            DocReaderStyle.chartMaxHeight,
        )

        ?.dp

        ?: DocReaderStyle.chartDefaultHeight

    // MARK: - Layout

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {

        // MARK: - Chart Content

        Box(

            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),

            ) {

            if (runtime == null) {

                ChartEmptyState(

                    title = "图表不可用",

                    modifier = Modifier.fillMaxSize(),

                    display = display,
                )

            } else {

                // Block Title 优先于 Runtime Title。

                val chart = block.title

                    ?.takeIf { it.isNotBlank() }

                    ?.let { title ->

                        runtime.copy(
                            title = title,
                        )
                    }

                    ?: runtime

                MobileChart(

                    chart = chart,

                    modifier = Modifier.fillMaxSize(),

                    display = display,
                )
            }
        }

        // MARK: - Caption

        block.caption

            ?.takeIf { it.isNotBlank() }

            ?.let { caption ->

                Text(

                    text = caption,

                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = DocReaderStyle.chartCaptionSpacing,
                            start = DocReaderStyle.chartCaptionHorizontalPadding,
                            end = DocReaderStyle.chartCaptionHorizontalPadding,
                        ),

                    style = typography.caption,

                    textAlign = resolveMobileTextAlign(
                        block.align,
                    ),
                )
            }
    }
}