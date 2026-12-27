package top.role.android.core.model.survey

import kotlinx.serialization.Serializable

@Serializable
data class MobileSurveyPage(
    val page:
    List<MobileSurveyCard> =
        emptyList(),

    val isDone:
    Boolean = true,

    val continueCursor:
    String = "",
)