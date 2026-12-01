package top.role.android.ui.chart

import androidx.compose.runtime.Immutable

enum class MobileChartScene {
    Document,
    Slide,
}

@Immutable
data class MobileChartDisplay(

    val showTitle: Boolean = true,

    val showDescription: Boolean = true,

    val showLegend: Boolean = true,

    val compact: Boolean = false,

    val scale: Double = 1.0,

    val backgroundMode: String? = null,

    val scene: MobileChartScene =
        MobileChartScene.Document,

    ) {

    val effectiveScale: Double
        get() = ChartStyle.effectiveScale(scale)

    companion object {

        // MARK: - Document Preset

        val document = MobileChartDisplay(
            backgroundMode = "transparent",
            scene = MobileChartScene.Document,
        )

        // MARK: - Slide Preset

        fun slide(
            scale: Double,
        ): MobileChartDisplay {

            return MobileChartDisplay(
                scale = scale,
                backgroundMode = "transparent",
                scene = MobileChartScene.Slide,
            )
        }
    }
}