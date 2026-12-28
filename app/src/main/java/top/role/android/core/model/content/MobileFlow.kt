package top.role.android.core.model.content

import kotlinx.serialization.Serializable

/*
 * Canvas
 */

@Serializable
data class MobileFlowCanvasSize(
    val width: Double,
    val height: Double,
)


/*
 * Geometry
 */

@Serializable
data class MobileFlowRect(
    val x: Double,
    val y: Double,

    val w: Double,
    val h: Double,
)


/*
 * Label
 */

@Serializable
data class MobileFlowLabel(
    val text: String,

    val fontSize: Double? = null,
    val fontWeight: Double? = null,

    val color: String? = null,

    val align: String? = null,
    val verticalAlign: String? = null,

    val lineHeight: Double? = null,
    val padding: Double? = null,
)


/*
 * Node
 */

@Serializable
data class MobileFlowNode(
    val id: String,

    val shapeType: String,
    val rect: MobileFlowRect,

    val zIndex: Double? = null,

    val fillColor: String? = null,
    val strokeColor: String? = null,
    val strokeWidth: Double? = null,

    val dashStyle: String? = null,
    val cornerRadius: Double? = null,
    val opacity: Double? = null,

    val label: MobileFlowLabel? = null,
)


/*
 * Endpoint
 */

@Serializable
data class MobileFlowEndpoint(
    val nodeId: String,

    val anchor: String? = null,
    val anchorOffset: Double? = null,
)


/*
 * Edge
 */

@Serializable
data class MobileFlowEdge(
    val id: String,

    val from: MobileFlowEndpoint,
    val to: MobileFlowEndpoint,

    val zIndex: Double? = null,
    val routing: String? = null,

    val strokeColor: String? = null,
    val strokeWidth: Double? = null,
    val dashStyle: String? = null,

    val arrowHeadStart: Boolean? = null,
    val arrowHeadEnd: Boolean? = null,

    val label: MobileFlowLabel? = null,
)


/*
 * Flow
 */

@Serializable
data class MobileFlow(
    override val id: String,
    override val sourceId: String? = null,

    val canvas: MobileFlowCanvasSize,

    val nodes: List<MobileFlowNode>,
    val edges: List<MobileFlowEdge>,
) : MobileNodeIdentity