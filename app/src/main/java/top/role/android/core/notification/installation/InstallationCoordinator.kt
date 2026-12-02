package top.role.android.core.notification.installation

import android.content.Context
import android.util.Log

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import top.role.android.BuildConfig
import top.role.android.core.notification.NotificationPermission

class InstallationCoordinator(

    context: Context,

    private val store: InstallationStore,

    private val repository: InstallationRepository,

    ) {

    private val appContext =
        context.applicationContext

    private val mutex = Mutex()

    // MARK: - Account Binding

    enum class Binding {

        // 认证状态尚未确定
        KEEP,

        // 已认证用户
        BIND,

        // 未登录或登录已失效
        UNBIND,
    }

    // MARK: - Synchronize Installation

    suspend fun synchronize(

        fcmToken: String?,

        binding: Binding,

        ): Boolean {

        return mutex.withLock {

            try {

                val identity =
                    store.getOrCreate()

                // 1. Register Installation

                check(
                    repository.registerInstallation(

                        identity = identity,

                        platform = "android",

                        appVersion =
                            BuildConfig.VERSION_NAME,

                        notificationsEnabled =
                            NotificationPermission.isEnabled(
                                appContext
                            ),

                        ).ok
                )

                // 2. Synchronize Account Binding

                when (binding) {

                    Binding.KEEP -> Unit

                    Binding.BIND -> {

                        check(
                            repository.bindInstallation(
                                identity
                            ).ok
                        )
                    }

                    Binding.UNBIND -> {

                        check(
                            repository.unbindInstallation(
                                identity
                            ).ok
                        )
                    }
                }

                // 3. Register FCM Endpoint

                if (!fcmToken.isNullOrBlank()) {

                    check(
                        repository.registerEndpoint(

                            identity = identity,

                            provider = "fcm",

                            credential = fcmToken,

                            ).ok
                    )
                }

                Log.d(
                    TAG,
                    "Installation synchronized",
                )

                true

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                Log.w(
                    TAG,
                    "Installation synchronization failed",
                )

                false
            }
        }
    }

    companion object {

        private const val TAG =
            "TopRoleInstallation"
    }
}