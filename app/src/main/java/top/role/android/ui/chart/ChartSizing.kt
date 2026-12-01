package top.role.android.ui.chart

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Chart 场景尺寸转换。
 *
 * Document:
 * - 布局尺寸使用 dp
 * - 文字尺寸使用 sp
 *
 * Slide:
 * - 设计尺寸乘以 Canvas Scale
 * - 不额外叠加系统 Density 和字体缩放
 */

internal class ChartSizing(
    private val density: Density,
    private val display: MobileChartDisplay,
    ) {

    val scale: Double
        get() = display.effectiveScale

    // MARK: - Layout Size

    fun sizePx(
        value: Float,
        minimum: Float = 0f,
    ): Float {

        val scaled = ChartStyle.scaled(
            value = value,
            scale = scale,
            minimum = minimum,
        )

        return when (display.scene) {

            MobileChartScene.Document -> {

                with(density) {
                    scaled.dp.toPx()
                }
            }

            MobileChartScene.Slide -> {
                scaled
            }
        }
    }

    fun sizeDp(
        value: Float,
        minimum: Float = 0f,
    ): Dp {

        return with(density) {

            sizePx(
                value = value,
                minimum = minimum,
            ).toDp()
        }
    }

    // MARK: - Text Size

    fun textPx(
        value: Float,
        minimum: Float = 0f,
    ): Float {

        val scaled = ChartStyle.scaled(
            value = value,
            scale = scale,
            minimum = minimum,
        )

        return when (display.scene) {

            MobileChartScene.Document -> {

                with(density) {
                    scaled.sp.toPx()
                }
            }

            MobileChartScene.Slide -> {
                scaled
            }
        }
    }

    fun textSp(
        value: Float,
        minimum: Float = 0f,
    ): TextUnit {

        return with(density) {

            textPx(
                value = value,
                minimum = minimum,
            ).toSp()
        }
    }
}