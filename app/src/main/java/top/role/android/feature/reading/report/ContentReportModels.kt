package top.role.android.feature.reading.report

import kotlinx.serialization.Serializable

// MARK: - Report Reason

@Serializable
enum class MobileReportTargetType {
    doc,
    space,
    user,
}

@Serializable
enum class MobileReportReason(
    val title: String,
) {
    illegal("违法违规"),
    porn("色情内容"),
    violence("暴力或血腥"),
    fraud("欺诈或诈骗"),
    harassment("骚扰或人身攻击"),
    privacy("侵犯隐私"),
    copyright("侵犯版权"),
    spam("垃圾信息"),
    political("政治敏感内容"),
    other("其他问题"),
}

// MARK: - Response

@Serializable
data class MobileCreateReportResponse(
    val ok: Boolean,
    val reportId: String? = null,
    val code: String? = null,
) {

    val errorMessage: String
        get() = when (code) {

            "DESCRIPTION_TOO_LONG" ->
                "补充说明不能超过 1000 个字符。"

            "DOC_NOT_FOUND" ->
                "该内容不存在或已被删除。"

            "SPACE_NOT_FOUND" ->
                "相关空间不存在或已被删除。"

            "CANNOT_REPORT_OWN_CONTENT" ->
                "不能举报自己发布的内容。"

            "USER_NOT_FOUND" ->
                "该用户不存在。"

            "CANNOT_REPORT_SELF" ->
                "不能举报自己。"

            else ->
                "举报提交失败，请稍后重试。"
        }
}