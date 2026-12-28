package top.role.android.core.model.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("formula")
data class MobileFormulaBlock(
    override val id: String,
    override val sourceId: String? = null,

    val latex: String,

    val align: String = "center",

    val spacingBefore: Double? = null,
    val spacingAfter: Double? = null,

    val svg: MobileFormulaSvg? = null,
) : MobileRenderBlock


@Serializable
data class MobileFormulaSvg(
    val src: String,

    val width: Double,
    val height: Double,

    val widthEm: Double? = null,
    val heightEm: Double? = null,
)