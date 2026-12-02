package top.role.android.core.notification.installation

import top.role.android.core.convex.ConvexMobileClient

class InstallationRepository(

    private val convexClient: ConvexMobileClient,

    ) {

    // MARK: - Register Installation

    suspend fun registerInstallation(

        identity: InstallationIdentity,

        platform: String,

        appVersion: String,

        notificationsEnabled: Boolean,

        ): InstallationResult {

        return convexClient.mutation<InstallationResult>(

            name =
                "notification/installations:registerInstallation",

            args = mapOf(

                "installationId" to
                        identity.installationId,

                "installationSecret" to
                        identity.installationSecret,

                "platform" to
                        platform,

                "appVersion" to
                        appVersion,

                "notificationsEnabled" to
                        notificationsEnabled,
            ),
        )
    }

    // MARK: - Register Endpoint

    suspend fun registerEndpoint(

        identity: InstallationIdentity,

        provider: String,

        credential: String,

        ): InstallationResult {

        return convexClient.mutation<InstallationResult>(

            name =
                "notification/endpoints:registerEndpoint",

            args = mapOf(

                "installationId" to
                        identity.installationId,

                "installationSecret" to
                        identity.installationSecret,

                "provider" to
                        provider,

                "credential" to
                        credential,
            ),
        )
    }

    // MARK: - Bind Installation

    suspend fun bindInstallation(

        identity: InstallationIdentity,

        ): InstallationResult {

        return convexClient.mutation<InstallationResult>(

            name =
                "mobile/native/notification/bind:bindInstallation",

            args = mapOf(

                "installationId" to
                        identity.installationId,

                "installationSecret" to
                        identity.installationSecret,
            ),
        )
    }

    // MARK: - Unbind Installation

    suspend fun unbindInstallation(

        identity: InstallationIdentity,

        ): InstallationResult {

        return convexClient.mutation<InstallationResult>(

            name =
                "notification/installations:unbindInstallation",

            args = mapOf(

                "installationId" to
                        identity.installationId,

                "installationSecret" to
                        identity.installationSecret,
            ),
        )
    }
}