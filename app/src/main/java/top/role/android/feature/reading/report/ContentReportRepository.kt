package top.role.android.feature.reading.report

import top.role.android.core.convex.ConvexMobileClient

class ContentReportRepository(
    private val convex: ConvexMobileClient,
) {

    companion object {
        private const val CREATE_REPORT_PATH =
            "mobile/native/account/review:createReportMobile"
    }

    suspend fun createReport(
        targetType: MobileReportTargetType,
        targetId: String,
        reason: MobileReportReason,
        description: String?,
    ): MobileCreateReportResponse {

        val normalizedDescription = description
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val args = buildMap<String, Any?> {
            put("targetType", targetType.name)
            put("targetId", targetId)
            put("reason", reason.name)

            normalizedDescription?.let {
                put("description", it)
            }
        }

        return convex.mutation(
            name = CREATE_REPORT_PATH,
            args = args,
        )
    }

    suspend fun createDocReport(
        docId: String,
        reason: MobileReportReason,
        description: String?,
    ): MobileCreateReportResponse {
        return createReport(
            targetType = MobileReportTargetType.doc,
            targetId = docId,
            reason = reason,
            description = description,
        )
    }

    suspend fun createUserReport(
        userId: String,
        reason: MobileReportReason,
        description: String?,
    ): MobileCreateReportResponse {
        return createReport(
            targetType = MobileReportTargetType.user,
            targetId = userId,
            reason = reason,
            description = description,
        )
    }
}