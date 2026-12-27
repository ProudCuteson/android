package top.role.android.feature.event.detail

import kotlinx.coroutines.flow.Flow

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.model.event.MobileEventDetailResponse
import top.role.android.core.model.event.MobileEventRegistration
import top.role.android.core.model.event.MobileEventRegistrationPayload
import top.role.android.core.model.event.MobileEventRegistrationSubmitRequest
import top.role.android.core.model.event.MobileEventRegistrationSubmitResponse
import top.role.android.core.model.event.MobileEventRegistrationCancelResponse

class EventDetailRepository(
    private val convexClient: ConvexMobileClient,
) {

    // 活动详情

    fun observeDetail(
        publishId: String,
    ): Flow<Result<MobileEventDetailResponse>> {
        return convexClient.subscribe(
            name =
                "mobile/native/event/detail:getPublishedEventDetail",

            args = mapOf(
                "publishId" to publishId,
            ),
        )
    }

    // 当前用户报名状态

    fun observeRegistration(
        eventId: String,
    ): Flow<Result<MobileEventRegistration?>> {
        return convexClient.subscribe(
            name =
                "mobile/native/event/registration:getMyEventRegistration",

            args = mapOf(
                "eventId" to eventId,
            ),
        )
    }

    // 提交报名

    suspend fun submitRegistration(
        request: MobileEventRegistrationSubmitRequest,
    ): Result<MobileEventRegistrationSubmitResponse> {

        return runCatching {

            val args = buildMap<String, Any?> {

                put("eventId", request.eventId)
                put("publishId", request.publishId)

                put("source", "android")

                request.name?.let {
                    put("name", it)
                }

                request.email?.let {
                    put("email", it)
                }

                request.mobile?.let {
                    put("mobile", it)
                }

                request.comment?.let {
                    put("comment", it)
                }

                request.payload?.let {
                    put("payload", buildRegistrationPayload(it))
                }
            }

            convexClient.mutation<
                    MobileEventRegistrationSubmitResponse
                    >(
                name =
                    "mobile/native/event/registration:submitEventRegistration",

                args = args,
            )
        }
    }

    // 取消报名

    suspend fun cancelRegistration(
        eventId: String,
    ): Result<MobileEventRegistrationCancelResponse> {

        return runCatching {

            convexClient.mutation<
                    MobileEventRegistrationCancelResponse
                    >(
                name =
                    "mobile/native/event/registration:cancelMyEventRegistration",

                args = mapOf(
                    "eventId" to eventId,
                ),
            )
        }
    }

    // 构建 Convex 报名扩展参数

    private fun buildRegistrationPayload(
        payload: MobileEventRegistrationPayload,
    ): Map<String, Any?> {

        return buildMap<String, Any?> {

            payload.timeSlots?.let { slots ->

                put(
                    "timeSlots",
                    slots.map { slot ->
                        mapOf(
                            "startTime" to slot.startTime,
                            "endTime" to slot.endTime,
                        )
                    },
                )
            }

            payload.customTimeText?.let {
                put("customTimeText", it)
            }

            payload.optionKeys?.let {
                put("optionKeys", it)
            }

            payload.extraText?.let {
                put("extraText", it)
            }
        }
    }
}