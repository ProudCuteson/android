package top.role.android.core.notification

import top.role.android.core.auth.AuthState

sealed interface NotificationDestination {

    data object OpenApp : NotificationDestination

    data object ExploreHome : NotificationDestination

    data class SpaceServiceDetail(
        val spaceId: String,
        val serviceId: String,
        val mode: String,
    ) : NotificationDestination

    data class ChatConversation(
        val conversationId: String,
    ) : NotificationDestination
}

sealed interface NotificationResolution {

    data object Wait : NotificationResolution

    data object Reject : NotificationResolution

    data class Ready(
        val destination: NotificationDestination,
    ) : NotificationResolution
}

object NotificationResolver {

    fun resolve(
        payload: NotificationPayload,
        authState: AuthState,
        remoteOnline: Boolean,
    ): NotificationResolution {

        if (
            payload.version != NotificationContract.VERSION ||
            payload.notificationId.isBlank()
        ) {
            return NotificationResolution.Reject
        }

        val expiresAt = payload.expiresAt

        if (
            expiresAt != null &&
            expiresAt <= System.currentTimeMillis()
        ) {
            return NotificationResolution.Reject
        }

        val target = payload.target

        val recipientUserId = payload.recipientUserId

        val requiresAccount =
            target?.type ==
                    NotificationContract.Target.SPACE_SERVICE_DETAIL ||
                    target?.type ==
                    NotificationContract.Target.CHAT_CONVERSATION

        // 私有业务目标必须明确接收账户。
        if (
            requiresAccount &&
            recipientUserId.isNullOrBlank()
        ) {
            return NotificationResolution.Reject
        }

        // 账户定向通知。
        if (recipientUserId != null) {

            if (recipientUserId.isBlank()) {
                return NotificationResolution.Reject
            }

            when (authState) {

                is AuthState.Loading -> {
                    return NotificationResolution.Wait
                }

                is AuthState.SignedIn -> {

                    if (authState.userId != recipientUserId) {
                        return NotificationResolution.Reject
                    }

                    if (!remoteOnline) {
                        return NotificationResolution.Wait
                    }
                }

                else -> {
                    return NotificationResolution.Reject
                }
            }
        }

        val destination = when (target?.type) {

            NotificationContract.Target.EXPLORE_HOME -> {
                NotificationDestination.ExploreHome
            }

            NotificationContract.Target.SPACE_SERVICE_DETAIL -> {

                val spaceId = target.params[
                    NotificationContract.Param.SPACE_ID
                ]?.takeIf { it.isNotBlank() }
                    ?: return NotificationResolution.Reject

                val serviceId = target.params[
                    NotificationContract.Param.SERVICE_ID
                ]?.takeIf { it.isNotBlank() }
                    ?: return NotificationResolution.Reject

                val mode = target.params[
                    NotificationContract.Param.MODE
                ] ?: "managed"

                if (mode != "managed" && mode != "mine") {
                    return NotificationResolution.Reject
                }

                NotificationDestination.SpaceServiceDetail(
                    spaceId = spaceId,
                    serviceId = serviceId,
                    mode = mode,
                )
            }

            NotificationContract.Target.CHAT_CONVERSATION -> {

                val conversationId = target.params[
                    NotificationContract.Param.CONVERSATION_ID
                ]?.takeIf { it.isNotBlank() }
                    ?: return NotificationResolution.Reject

                NotificationDestination.ChatConversation(
                    conversationId = conversationId,
                )
            }

            else -> NotificationDestination.OpenApp
        }

        return NotificationResolution.Ready(destination)
    }
}