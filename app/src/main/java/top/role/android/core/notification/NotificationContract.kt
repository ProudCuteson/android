package top.role.android.core.notification

object NotificationContract {

    const val VERSION = 1

    object Channel {

        const val GENERAL = "general"

        const val PLATFORM = "platform"

        const val SERVICE = "service"

        const val CHAT = "chat"
    }

    object Target {

        const val EXPLORE_HOME = "explore.home"

        const val SPACE_SERVICE_DETAIL =
            "space.service.detail"

        const val CHAT_CONVERSATION =
            "chat.conversation"
    }

    object Param {

        const val SPACE_ID = "spaceId"

        const val SERVICE_ID = "serviceId"

        const val CONVERSATION_ID = "conversationId"

        const val MODE = "mode"
    }

    object Extra {

        const val PAYLOAD =
            "top.role.android.notification.PAYLOAD"
    }
}