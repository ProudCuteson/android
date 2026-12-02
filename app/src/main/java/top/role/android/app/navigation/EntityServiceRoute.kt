package top.role.android.app.navigation

import android.net.Uri

object EntityServiceRoute {

    const val spaceIdArg = "spaceId"
    const val modeArg = "mode"
    const val serviceIdArg = "serviceId"

    private const val base = "entity-service"

    const val route =
        "$base/{$spaceIdArg}/{$modeArg}" +
                "?$serviceIdArg={$serviceIdArg}"

    const val MODE_MINE = "mine"
    const val MODE_MANAGED = "managed"

    fun create(
        spaceId: String,
        isManager: Boolean,
        serviceId: String? = null,
    ): String {

        val mode = if (isManager) {
            MODE_MANAGED
        } else {
            MODE_MINE
        }

        val path =
            "$base/${Uri.encode(spaceId)}/$mode"

        return if (!serviceId.isNullOrBlank()) {

            "$path?$serviceIdArg=${Uri.encode(serviceId)}"

        } else {

            path
        }
    }
}

object EntityServiceReferencePreviewRoute {

    const val serviceIdArg = "serviceId"
    const val targetTypeArg = "targetType"
    const val targetIdArg = "targetId"
    const val sourceArg = "source"

    private const val base =
        "entity-service/reference-preview"

    const val route =
        "$base/{$serviceIdArg}/{$targetTypeArg}/{$targetIdArg}/{$sourceArg}"

    fun create(
        serviceId: String,
        targetType: String,
        targetId: String,
        source: String,
    ): String {
        return "$base/$serviceId/$targetType/$targetId/$source"
    }
}