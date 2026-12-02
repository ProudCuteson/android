package top.role.android.feature.main.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController

import top.role.android.app.navigation.MainDestination
import top.role.android.app.navigation.EntityServiceRoute
import top.role.android.app.navigation.ChatConversationRoute

import top.role.android.core.auth.AuthState
import top.role.android.core.notification.NotificationDestination
import top.role.android.core.notification.NotificationPayload
import top.role.android.core.notification.NotificationResolution
import top.role.android.core.notification.NotificationResolver

@Composable
fun NotificationNavigation(
    navController: NavHostController,
    pendingNotification: NotificationPayload?,
    authState: AuthState,
    remoteOnline: Boolean,
    navigationReady: Boolean,
    onConsumed: (String) -> Unit,
) {

    LaunchedEffect(
        pendingNotification,
        authState,
        remoteOnline,
        navigationReady,
    ) {

        val payload =
            pendingNotification ?: return@LaunchedEffect

        if (!navigationReady) {
            return@LaunchedEffect
        }

        when (
            val resolution = NotificationResolver.resolve(
                payload = payload,
                authState = authState,
                remoteOnline = remoteOnline,
            )
        ) {

            NotificationResolution.Wait -> {
                // 等待认证或网络状态变化。
            }

            NotificationResolution.Reject -> {

                Log.d(
                    "TopRoleNotification",
                    "Notification rejected",
                )

                onConsumed(payload.notificationId)
            }

            is NotificationResolution.Ready -> {

                try {

                    navigateNotificationDestination(
                        navController = navController,
                        destination = resolution.destination,
                    )

                    Log.d(
                        "TopRoleNotification",
                        "Notification navigation completed",
                    )

                } catch (error: Exception) {

                    Log.e(
                        "TopRoleNotification",
                        "Notification navigation failed",
                        error,
                    )

                } finally {

                    onConsumed(payload.notificationId)
                }
            }
        }
    }
}

private fun navigateNotificationDestination(
    navController: NavHostController,
    destination: NotificationDestination,
) {

    when (destination) {

        // MARK: - Open App

        NotificationDestination.OpenApp -> {
            // 保持当前页面。
        }

        // MARK: - Platform

        NotificationDestination.ExploreHome -> {

            navController.navigate(
                MainDestination.QuickStart.route,
            ) {
                launchSingleTop = true
            }
        }

        // MARK: - Space Service

        is NotificationDestination.SpaceServiceDetail -> {

            navController.navigate(
                EntityServiceRoute.create(
                    spaceId = destination.spaceId,
                    isManager = destination.mode ==
                            EntityServiceRoute.MODE_MANAGED,
                    serviceId = destination.serviceId,
                ),
            )
        }

        // MARK: - Chat

        is NotificationDestination.ChatConversation -> {

            navController.navigate(
                MainDestination.Chat.route,
            ) {
                launchSingleTop = true
            }

            navController.navigate(
                ChatConversationRoute.create(
                    conversationId =
                        destination.conversationId,
                ),
            ) {
                launchSingleTop = true
            }
        }
    }
}