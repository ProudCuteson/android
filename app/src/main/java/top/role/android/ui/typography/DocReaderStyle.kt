package top.role.android.ui.typography

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Doc 阅读基础视觉与排版标准。
 *
 * 以 Standard 阅读模式作为基础。
 * 与自研 Core 的 BlockTypography 相互独立。
 */
object DocReaderStyle {

    // MARK: - Document Page

    val pageHorizontalPadding = 18.dp
    val pageTopPadding = 18.dp
    val pageBottomPadding = 56.dp

    // MARK: - Body

    val body = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Normal,
    )

    // MARK: - Line Height

    // 基准值
    const val bodyLineHeight = 1.70f
    const val headingLineHeight = 1.25f
    const val captionLineHeight = 1.35f

    // MARK: - Block Layout

    val blockSpacing = 22.dp
    val paragraphTopSpacing = 0.dp

    // MARK: - Document Header

    val documentTitle = TextStyle(
        fontSize = 32.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
    )
    val compactDocumentTitle = documentTitle.copy(
        fontSize = 28.sp,
        lineHeight = 36.sp,
    )
    val documentDescription = TextStyle(
        fontSize = 17.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Normal,
    )
    val compactDocumentDescription = documentDescription.copy(
        fontSize = 15.sp,
        lineHeight = 23.sp,
    )
    val documentDescriptionTopSpacing = 12.dp
    val documentMetaTopSpacing = 20.dp
    val documentHeaderBottomSpacing = 10.dp
    // MARK: - Document Author
    val authorAvatarSize = 40.dp
    val authorAvatarSpacing = 10.dp
    val authorNumberSpacing = 8.dp
    val authorSubtitleSpacing = 2.dp
    const val authorSubtitleMaxLines = 2
    // MARK: - Document Space
    val spaceTopSpacing = 10.dp
    val spaceHorizontalPadding = 10.dp
    val spaceVerticalPadding = 6.dp

    // MARK: - Content Headings

    val heading1 = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
    )
    val heading2 = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
    )
    val heading3 = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val heading4 = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val heading5 = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val heading6 = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
    )
    fun heading(level: Int): TextStyle =
        when (level) {
            1 -> heading1
            2 -> heading2
            3 -> heading3
            4 -> heading4
            5 -> heading5
            else -> heading6
        }

    // MARK: - Heading Layout

    val heading1TopSpacing = 18.dp
    val heading2TopSpacing = 16.dp
    val heading3TopSpacing = 14.dp
    val headingSmallTopSpacing = 12.dp
    fun headingTopSpacing(level: Int) =
        when (level) {
            1 -> heading1TopSpacing
            2 -> heading2TopSpacing
            3 -> heading3TopSpacing
            else -> headingSmallTopSpacing
        }

    // MARK: - Quote

    val quote = body
    val quotePaddingVertical = 4.dp
    val quoteIndicatorWidth = 3.dp
    val quoteIndicatorCornerRadius = 999.dp
    const val quoteIndicatorAlpha = 0.55f
    val quoteContentSpacing = 12.dp

    // MARK: - Caption

    val caption = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
    )

    // MARK: - Inline Code

    const val inlineCodeLightBackgroundAlpha = 0.06f
    const val inlineCodeDarkBackgroundAlpha = 0.08f

    // MARK: - Code Block

    val code = TextStyle(
        fontSize = 16.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        lineHeight = 25.sp,
        letterSpacing = 0.sp,
    )

    val compactCode = code.copy(
        fontSize = 14.sp,
        lineHeight = 22.sp,
    )

    // MARK: - Code Container

    val codeCornerRadius = 12.dp
    val codeVerticalPadding = 12.dp
    val codeHorizontalPadding = 14.dp
    val codeContentStartPadding = 10.dp

    // 保留已有参数。

    val codeLanguageSpacing = 8.dp

    // MARK: - Code Header

    val codeHeaderTopPadding = 6.dp
    val codeHeaderBottomPadding = 4.dp

    // MARK: - Code Copy

    val codeCopyIconSize = 14.dp
    val codeCopyIconSpacing = 4.dp
    val codeCopyButtonMinHeight = 36.dp
    val codeCopyButtonHorizontalPadding = 6.dp
    val codeCopyButtonCornerRadius = 8.dp
    const val codeCopyFeedbackDurationMs = 1500L

    // MARK: - Code Line Number

    const val codeLineNumberAlpha = 0.5f
    val codeLineNumberMinWidth = 34.dp
    val codeLineNumberExtraWidth = 12.dp
    val codeLineNumberSpacing = 12.dp
    val codeWithoutLineNumberSpacing = 4.dp

    // MARK: - Superscript / Subscript

    const val scriptFontScale = 0.75f

    // MARK: - List

    val listItemSpacing = 8.dp
    val listIndentWidth = 16.dp
    val listMarkerMinWidth = 30.dp
    val listBulletMarkerMinWidth = 22.dp
    val listMarkerSpacing = 4.dp
    const val listMaxVisualIndent = 4

    // MARK: - Image

    val imageCornerRadius = 12.dp
    val imageCaptionSpacing = 8.dp
    val imageCaptionHorizontalPadding = 4.dp
    // Image - Placeholder
    val imagePlaceholderMinHeight = 48.dp
    val imagePlaceholderFallbackHeight = 120.dp
    val imageLoadingIndicatorSize = 24.dp
    val imageLoadingIndicatorStrokeWidth = 2.dp

    // MARK: Table

    // MARK: - Table Border
    val tableBorderWidth = 0.5.dp
    const val tableBorderAlpha = 0.8f
    // MARK: - Table Cell Layout
    val tableCellHorizontalPadding = 8.dp
    val tableCellVerticalPadding = 8.dp
    val tableCellLineSpacing = 2.dp
    // MARK: - Table List
    val tableListIndentWidth = 8.dp
    const val tableListMaxVisualIndent = 3
    val tableListMarkerMinWidth = 18.dp
    val tableListMarkerSpacing = 4.dp
    // MARK: - Table Column Layout
    const val tableDefaultColumnWidth = 110.0
    const val tableMinColumnWidth = 96.0
    val tableFallbackViewportWidth = 320.dp
    // MARK: - Table Row Layout
    const val tableMinRowHeight = 36.0
    const val tableRespectOriginalRowHeight = true

    // MARK: - Chart

    val chartDefaultHeight = 300.dp
    const val chartMinHeight = 240.0
    const val chartMaxHeight = 480.0
    val chartCaptionSpacing = imageCaptionSpacing
    val chartCaptionHorizontalPadding = imageCaptionHorizontalPadding

    // MARK: - Flow

    val flowCaptionSpacing = imageCaptionSpacing

    val flowCaptionHorizontalPadding =
        imageCaptionHorizontalPadding

    val flowPlaceholderHeight = 80.dp

    val flowPreviewPadding = 16.dp

    val flowPreviewIndicatorSpacing = 4.dp

    val flowPreviewIndicatorPadding = 6.dp

    val flowPreviewIndicatorSize = 14.dp

    // MARK: - Formula

    const val formulaSizeScale = 0.85f

    val formulaFallback = TextStyle(
        fontSize = 13.sp,
        fontFamily = FontFamily.Monospace,
    )

    val formulaLoadingIndicatorSize =
        imageLoadingIndicatorSize

    val formulaLoadingIndicatorStrokeWidth =
        imageLoadingIndicatorStrokeWidth

    // MARK: - Disclosure

    val disclosureTitle = body.copy(
        fontWeight = FontWeight.SemiBold,
    )
    val disclosureCornerRadius = 12.dp
    // Disclosure - Header
    val disclosureHeaderSpacing = 8.dp
    val disclosureHeaderHorizontalPadding = 12.dp
    val disclosureHeaderVerticalPadding = 12.dp
    // Disclosure - Indicator
    val disclosureIndicatorSize = 20.dp
    // Disclosure - Content
    val disclosureContentSpacing = 18.dp
    val disclosureContentHorizontalPadding = 14.dp
    val disclosureContentTopPadding = 0.dp
    val disclosureContentBottomPadding = 14.dp

    // MARK: - Divider

    val dividerThickness = 1.dp
    const val dividerMaxSpacing = 48.0

    // MARK: - SoftBreak

    val inlineSoftBreakHeight = 4.dp
    val softBreakHeight = 12.dp
}