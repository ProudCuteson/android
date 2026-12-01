package top.role.android.ui.chart

/**
 * Chart 公共视觉默认值。
 *
 * 不负责 Runtime 数据解释、主题颜色、
 * Density 转换以及具体绘制。
 */
internal object ChartStyle {

    // MARK: - Container

    object Container {

        const val Spacing = 6f
        const val MinimumSpacing = 3f

        const val Padding = 10f
        const val CornerRadius = 10f
        const val BorderWidth = 0.7f
    }

    // MARK: - Header

    object Header {

        const val TitleFontSize = 15f
        const val MinimumTitleFontSize = 8f
        const val TitleLineLimit = 1
        const val Spacing = 2f
        const val DescriptionFontSize = 11f
        const val MinimumDescriptionFontSize = 7f
        const val DescriptionLineLimit = 2
    }

    // MARK: - Plot

    object Plot {

        const val Spacing = 6f
        const val MinimumSpacing = 4f

        const val MinimumCanvasSize = 48f
    }

    // MARK: - Axis

    object Axis {

        const val LabelFontSize = 10f
        const val MinimumLabelFontSize = 8f
        const val MaximumLabelFontSize = 32f

        const val TitleFontSize = 11f
        const val MinimumTitleFontSize = 8f

        const val TickWidth = 1f
        const val TickLength = 4f

        const val GridWidth = 0.5f

        const val HorizontalGridVisible = true
        const val VerticalGridVisible = false

        const val MaximumLineWidth = 8f

        const val LabelGap = 6f
    }

    // MARK: - Legend

    object Legend {

        const val FontSize = 10f
        const val MinimumFontSize = 8f
        const val MaximumFontSize = 32f

        const val MarkerSize = 8f
        const val MinimumMarkerSize = 6f

        const val MarkerWidthRatio = 1.5f

        const val HorizontalSpacing = 12f
        const val CompactHorizontalSpacing = 8f

        const val VerticalSpacing = 4f

        const val ItemSpacing = 4f
        const val MinimumSpacing = 2f

        const val LineMarkerWidth = 2f
        const val MinimumLineMarkerWidth = 1f

        const val DefaultShape = "circle"

        const val RectMarkerHeightRatio = 0.75f
    }

    // MARK: - Cartesian

    object Cartesian {

        const val LineWidth = 2.5f
        const val MinimumLineWidth = 0.5f
        const val MaximumLineWidth = 8f

        const val SeriesOpacity = 1f
        const val AreaOpacity = 0.18f

        const val DotRadius = 3f
        const val MinimumDotRadius = 1f

        const val ScatterRadius = 4.5f
        const val MinimumScatterRadius = 1f
        const val MaximumScatterRadius = 16f

        const val ScatterStrokeWidthMultiplier = 2f

        // 保留 Android 现有柱状图布局比例。
        const val BarGroupWidthRatio = 0.72f
        const val BarGap = 2f

        // 分类标签布局。
        const val MinimumCategoryLabelWidth = 42f
        const val CategoryLabelWidthRatio = 4f

        const val MaximumCategoryLabelLength = 12
    }

    // MARK: - Scatter

    object Scatter {

        const val DefaultDotSize = 6f

        const val MinimumDotSize = 0.1f

        const val MaximumDotSize = 32f

        const val MinimumPointRadius = 2.5f

        const val PointOpacity = 1f

        const val MinimumAreaMultiplier = 0.35f

        const val MaximumAreaMultiplier = 4f

        const val HorizontalGridVisible = true

        const val VerticalGridVisible = true
    }

    // MARK: - Pie / Donut

    object Pie {

        const val OuterRadiusRatio = 0.44f

        const val ReferenceOuterRadius = 80.0

        const val MaximumInnerRadiusRatio = 0.9

        const val MaximumPaddingAngle = 20.0

        // Label

        const val LabelFontSize = 10f

        const val MinimumLabelFontSize = 8f

        const val MaximumLabelFontSize = 32f

        const val MinimumLabelShare = 0.08

        const val MinimumLabelRadius = 55f

        const val LabelMinimumScaleFactor = 0.7f

        // 保留 Android 原来的标签位置。

        const val PercentageRadiusRatio = 0.63f
    }

    // MARK: - Radial

    object Radial {
        // Radius
        const val DefaultInnerRadius = 0.35
        const val DefaultOuterRadius = 0.90
        const val MinimumOuterRadius = 4f
        const val MinimumRadialSpan = 1f

        // Track Layout
        const val PreferredGap = 2f
        const val GapRatio = 0.04f
        const val MaximumGapShare = 0.25f

        // Angle
        const val DefaultStartAngle = 90.0
        const val DefaultEndAngle = -270.0
        const val MaximumSweepAngle = 360.0

        // Grid
        const val GridCount = 4
        const val GridStrokeWidth = 1f
        const val GridOpacity = 0.35f

        // Background
        const val BackgroundOpacity = 0.38f
        const val CustomBackgroundOpacity = 1f

        // Label
        const val LabelFontSize = 10f
        const val MinimumLabelFontSize = 8f
        const val ValueFontRatio = 1.45f
        const val CompactValueFontRatio = 1.2f
        const val NameFontRatio = 0.85f
        const val NameOffsetRatio = 0.95f
        const val InsideLabelOffsetRatio = 0.45f
    }

    // MARK: - Radar

    object Radar {

        // MARK: Layout
        const val MinimumRadius = 4f
        const val Spacing = 6f
        const val MinimumSpacing = 4f

        // MARK: Angle Labels
        const val AngleLabelFontSize = 10f
        const val MinimumLabelFontSize = 8f
        const val MaximumLabelFontSize = 32f
        const val DefaultAngleMaxChars = 6
        const val MinimumLabelGap = 4f
        const val LabelGapRatio = 0.5f
        const val LabelOffsetRatio = 0.5f
        const val MaximumLabelMarginRatio = 0.25f

        // MARK: Radius Labels
        const val RadiusLabelFontSize = 9f
        const val MinimumRadiusLabelFontSize = 7f
        const val DefaultRadiusTickCount = 5
        const val MinimumRadiusTickCount = 2
        const val MaximumRadiusTickCount = 12
        const val TickHalfLength = 3f
        const val TickWidth = 1f
        const val TickLabelOffset = 5f
        const val MinimumTickLabelOffset = 3f

        // MARK: Grid & Axis
        const val GridWidth = 1f
        const val AxisWidth = 1f
        const val MinimumLineWidth = 0.5f
        const val MaximumLineWidth = 8f

        // MARK: Series
        const val SeriesFillOpacity = 0.16f
        const val SeriesLineWidth = 2.2f
        const val PointRadius = 3f
        const val MinimumPointRadius = 1f
    }

    // MARK: - Empty State

    object EmptyState {

        const val IconSize = 26f
        const val MinimumIconSize = 12f

        const val TitleFontSize = 13f
        const val MinimumTitleFontSize = 8f

        const val DescriptionFontSize = 11f
        const val MinimumDescriptionFontSize = 7f

        const val Spacing = 6f
        const val MinimumSpacing = 3f

        const val Padding = 8f

        const val DescriptionLineLimit = 2
    }

    // MARK: - Scale

    fun effectiveScale(
        scale: Double,
    ): Double {

        return if (scale.isFinite()) {
            scale.coerceAtLeast(0.01)
        } else {
            1.0
        }
    }

    fun scaled(
        value: Float,
        scale: Double,
        minimum: Float = 0f,
    ): Float {

        return (
                value * effectiveScale(scale)
                ).toFloat().coerceAtLeast(minimum)
    }
}