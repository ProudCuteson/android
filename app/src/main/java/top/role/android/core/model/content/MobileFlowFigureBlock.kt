package top.role.android.core.model.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class MobileFlowFigureSize(
    val width: Double? = null,
)


@Serializable
@SerialName("flow-figure")
data class MobileFlowFigureBlock(
    override val id: String,
    override val sourceId: String? = null,

    val align: String = "center",

    val size: MobileFlowFigureSize? = null,

    val flow: MobileFlow,

    val caption: MobileCaption? = null,
) : MobileRenderBlock