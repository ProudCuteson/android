package top.role.android.core.data.note

import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.data.note.remote.RemoteNoteFullPullResponse
import top.role.android.core.data.note.remote.RemoteNoteLifecycleResponse
import top.role.android.core.data.note.remote.RemoteNotePushRequest
import top.role.android.core.data.note.remote.RemoteNotePushResponse
import top.role.android.core.data.note.remote.RemoteNotePullResponse
import top.role.android.core.data.note.remote.toRemoteRequest
import top.role.android.core.model.note.PersistedNoteSyncSnapshot

class NoteRemoteDataSource(
    private val convexClient: ConvexMobileClient,
) {

    // MARK: - JSON

    private val json = Json {
        encodeDefaults = true
        explicitNulls = false
    }

    // MARK: - Initial Full Pull

    suspend fun pullNotes(): Result<RemoteNoteFullPullResponse> {

        return convexClient
            .subscribe<RemoteNoteFullPullResponse>(
                name = "mobile/android/note/native/pull:pullNotes",
                args = emptyMap(),
            )
            .first()
    }

    // MARK: - Pull Change

    suspend fun pullNoteChanges(
        checkpoint: Double? = null,
        snapshotAt: Double? = null,
        cursor: String? = null,
        limit: Int = 100,
    ): Result<RemoteNotePullResponse> {

        val args = buildMap<String, Any?> {

            checkpoint?.let {
                put("checkpoint", it)
            }

            snapshotAt?.let {
                put("snapshotAt", it)
            }

            cursor?.let {
                put("cursor", it)
            }

            require(limit in 1..100) {
                "NOTE_PULL_LIMIT_INVALID"
            }

            put("limit", limit.toDouble())
        }

        return convexClient
            .subscribe<RemoteNotePullResponse>(
                name = "mobile/android/note/native/pull:pullNoteChanges",
                args = args,
            )
            .first()
    }

    // MARK: - Push

    suspend fun upsertNote(
        snapshot: PersistedNoteSyncSnapshot,
    ): Result<RemoteNotePushResponse> {

        return runCatching {

            // 1. Snapshot -> Remote Request
            val request = snapshot.toRemoteRequest()

            // 2. Remote Request -> Convex Arguments
            val args = request.toConvexArgs()

            // 3. Android Native Push API
            convexClient.mutation<RemoteNotePushResponse>(
                name = "mobile/android/note/native/push:upsertNote",
                args = args,
            )
        }
    }

    // MARK: - Lifecycle

    suspend fun archiveNote(
        noteId: String,
    ): Result<RemoteNoteLifecycleResponse> {

        return mutateLifecycle(
            functionName =
                "mobile/android/note/native/lifecycle:archiveNote",
            noteId = noteId,
        )
    }

    suspend fun restoreNote(
        noteId: String,
    ): Result<RemoteNoteLifecycleResponse> {

        return mutateLifecycle(
            functionName =
                "mobile/android/note/native/lifecycle:restoreNote",
            noteId = noteId,
        )
    }

    suspend fun softDeleteNote(
        noteId: String,
    ): Result<RemoteNoteLifecycleResponse> {

        return mutateLifecycle(
            functionName =
                "mobile/android/note/native/lifecycle:softDeleteNote",
            noteId = noteId,
        )
    }

    private suspend fun mutateLifecycle(
        functionName: String,
        noteId: String,
    ): Result<RemoteNoteLifecycleResponse> {

        require(noteId.isNotBlank()) {
            "NOTE_ID_REQUIRED"
        }

        return runCatching {

            convexClient.mutation<RemoteNoteLifecycleResponse>(
                name = functionName,
                args = mapOf(
                    "noteId" to noteId,
                ),
            )
        }
    }

    // MARK: - Convex Serialization

    private fun RemoteNotePushRequest.toConvexArgs(): Map<String, Any?> {

        val element = json.encodeToJsonElement(
            RemoteNotePushRequest.serializer(),
            this,
        )

        return element.toConvexArg() as Map<String, Any?>
    }

    private fun JsonElement.toConvexArg(): Any? =
        when (this) {

            is JsonObject -> {
                entries.associate { (key, value) ->
                    key to value.toConvexArg()
                }
            }

            is JsonArray -> {
                map { it.toConvexArg() }
            }

            JsonNull -> null

            is JsonPrimitive -> when {
                isString -> content

                booleanOrNull != null ->
                    booleanOrNull

                else ->
                    doubleOrNull
                        ?: error(
                            "Unsupported JSON number: $content"
                        )
            }
        }
}