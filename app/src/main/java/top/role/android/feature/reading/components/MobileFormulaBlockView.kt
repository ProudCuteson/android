package top.role.android.feature.reading.components

import android.net.Uri

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width

import androidx.compose.foundation.text.selection.SelectionContainer

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import coil3.compose.AsyncImage

import top.role.android.core.model.content.MobileFormulaBlock
import top.role.android.core.model.content.MobileFormulaSvg

import top.role.android.ui.theme.LocalTopRoleDarkTheme

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography


/*
 * ================================================================
 * Formula Load Phase
 * ================================================================
 */

private enum class FormulaLoadPhase {

    Loading,

    Loaded,

    Failed,
}


/*
 * ================================================================
 * Formula Size
 * ================================================================
 */

private data class FormulaPreferredSize(

    val width: Dp,

    val height: Dp,
)


/*
 * ================================================================
 * Formula Color Filter
 * ================================================================
 */

/**
 * 保持与 iOS 一致：
 *
 * Light：反转 SVG 的 RGB。
 * Dark：保持 SVG 原始颜色。
 *
 * Alpha 不发生变化。
 */
private val FormulaInvertColorFilter =
    ColorFilter.colorMatrix(

        ColorMatrix(
            floatArrayOf(

                -1f, 0f, 0f, 0f, 255f,

                0f, -1f, 0f, 0f, 255f,

                0f, 0f, -1f, 0f, 255f,

                0f, 0f, 0f, 1f, 0f,
            )
        )
    )


/*
 * ================================================================
 * Formula Preferred Size
 * ================================================================
 */

/**
 * 优先使用 SVG 的 em 尺寸。
 *
 * 如果没有 em 尺寸，则使用 SVG 原始宽高。
 */
private fun resolveFormulaPreferredSize(
    svg: MobileFormulaSvg?,

    bodyFontSizeDp: Dp,

    fontScale: Float,
): FormulaPreferredSize? {

    if (svg == null) {

        return null
    }

    fun makeSize(
        width: Double,

        height: Double,
    ): FormulaPreferredSize? {

        val w = width.toFloat() *
                DocReaderStyle.formulaSizeScale

        val h = height.toFloat() *
                DocReaderStyle.formulaSizeScale

        if (
            !w.isFinite() ||
            !h.isFinite() ||
            w <= 0f ||
            h <= 0f
        ) {

            return null
        }

        return FormulaPreferredSize(
            width = w.dp,

            height = h.dp,
        )
    }

    /*
     * 1. Original EM Metrics
     */

    val widthEm = svg.widthEm

    val heightEm = svg.heightEm

    if (
        widthEm != null &&
        heightEm != null &&

        widthEm.isFinite() &&
        heightEm.isFinite() &&

        widthEm > 0 &&
        heightEm > 0
    ) {

        makeSize(
            width =
                widthEm * bodyFontSizeDp.value,

            height =
                heightEm * bodyFontSizeDp.value,
        )?.let {

            return it
        }
    }

    /*
     * 2. Intrinsic SVG Metrics
     */

    return makeSize(
        width = svg.width * fontScale,

        height = svg.height * fontScale,
    )
}


/*
 * ================================================================
 * SVG Source
 * ================================================================
 */

private fun resolveFormulaSvgSource(
    raw: String?,
): String? {

    val source = raw
        ?.trim()
        ?.takeIf {
            it.isNotEmpty()
        }
        ?: return null

    val uri = Uri.parse(source)

    val scheme = uri.scheme?.lowercase()

    if (
        scheme != "https" &&
        scheme != "http"
    ) {

        return null
    }

    if (uri.host.isNullOrBlank()) {

        return null
    }

    return source
}


/*
 * ================================================================
 * Formula Block Renderer
 * ================================================================
 */

/**
 * Doc Formula Block 原生渲染组件。
 *
 * - 服务端 SVG 资源。
 * - 复用 Coil ImageLoader。
 * - 跟随 Doc 阅读字号。
 * - 超出正文宽度时等比例缩小。
 * - Light 下反色。
 * - 加载失败时显示 LaTeX 文本。
 */
@Composable
fun MobileFormulaBlockView(
    block: MobileFormulaBlock,

    modifier: Modifier = Modifier,
) {

    /*
     * ============================================================
     * Typography and Theme
     * ============================================================
     */

    val typography =
        LocalDocReadingTypography.current

    val isDark =
        LocalTopRoleDarkTheme.current

    val bodyFontSize =
        typography.body.fontSize

    /*
     * typography.body 已经应用了阅读模式的 fontScale。
     *
     * 这里通过 Density 转换为实际布局使用的 dp，
     * 不再重复乘以 typography.fontScale。
     */

    val bodyFontSizeDp = with(LocalDensity.current) {

        bodyFontSize.toDp()
    }

    val preferredSize = resolveFormulaPreferredSize(
        svg = block.svg,

        bodyFontSizeDp = bodyFontSizeDp,

        fontScale = typography.fontScale,
    )

    val source = resolveFormulaSvgSource(
        block.svg?.src,
    )


    /*
     * ============================================================
     * State
     * ============================================================
     */

    var phase by remember(source) {

        mutableStateOf(
            FormulaLoadPhase.Loading
        )
    }


    /*
     * ============================================================
     * Alignment
     * ============================================================
     */

    val alignment = when (block.align) {

        "left" -> Alignment.CenterStart

        "right" -> Alignment.CenterEnd

        else -> Alignment.Center
    }


    /*
     * ============================================================
     * Color Filter
     * ============================================================
     */

    val colorFilter =
        if (isDark) {

            null

        } else {

            FormulaInvertColorFilter
        }


    /*
     * ============================================================
     * Render
     * ============================================================
     */

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),

        contentAlignment = alignment,
    ) {

        /*
         * SVG 不存在、尺寸无效或加载失败。
         */

        if (
            source == null ||

            preferredSize == null ||

            phase == FormulaLoadPhase.Failed
        ) {

            FormulaFallback(
                latex = block.latex,
            )

        } else {

            /*
             * ================================================
             * Formula Fit Layout
             * ================================================
             */

            val fittedWidth = minOf(
                preferredSize.width,

                maxWidth,
            )

            /*
             * 不拉伸较短的公式。
             *
             * 当公式宽度超过可用宽度时，
             * 保持宽高比例进行缩小。
             */

            val scale =
                fittedWidth.value /
                        preferredSize.width.value

            val fittedHeight =
                preferredSize.height * scale

            if (fittedWidth.value > 0f) {

                Box(
                    modifier = Modifier

                        .width(fittedWidth)

                        .height(fittedHeight),

                    contentAlignment = Alignment.Center,
                ) {

                    /*
                     * ========================================
                     * SVG Image
                     * ========================================
                     */

                    AsyncImage(
                        model = source,

                        contentDescription = block.latex,

                        modifier = Modifier.fillMaxSize(),

                        contentScale = ContentScale.Fit,

                        colorFilter = colorFilter,

                        onLoading = {

                            phase =
                                FormulaLoadPhase.Loading
                        },

                        onSuccess = {

                            phase =
                                FormulaLoadPhase.Loaded
                        },

                        onError = {

                            phase =
                                FormulaLoadPhase.Failed
                        },
                    )


                    /*
                     * ========================================
                     * Loading
                     * ========================================
                     */

                    if (
                        phase == FormulaLoadPhase.Loading
                    ) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(
                                minOf(
                                    DocReaderStyle
                                        .formulaLoadingIndicatorSize,

                                    fittedWidth,

                                    fittedHeight,
                                ),
                            ),

                            strokeWidth =
                                DocReaderStyle
                                    .formulaLoadingIndicatorStrokeWidth,
                        )
                    }
                }
            }
        }
    }
}


/*
 * ================================================================
 * Formula Fallback
 * ================================================================
 */

/**
 * SVG 不可用时显示 LaTeX 源码。
 *
 * 允许用户选择及复制。
 */
@Composable
private fun FormulaFallback(
    latex: String,
) {

    SelectionContainer {

        Text(
            text = latex,

            style = DocReaderStyle.formulaFallback,

            color = MaterialTheme.colorScheme
                .onSurfaceVariant,
        )
    }
}