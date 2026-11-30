package top.role.android.core.model.note.media

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

object NoteMediaCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val serializer =
        ListSerializer(NoteMedia.serializer())

    // MARK: - JSON

    fun parse(raw: String?): JsonElement? {

        if (raw.isNullOrBlank()) return null

        return json.parseToJsonElement(raw)
            .takeUnless { it == JsonNull }
    }

    fun stringify(
        media: JsonElement,
    ): String {

        return json.encodeToString(
            JsonElement.serializer(),
            media,
        )
    }

    // MARK: - Model

    fun readModel(
        media: JsonElement,
    ): List<NoteMedia> {

        require(media is JsonArray) {
            "NOTE_MEDIA_ARRAY_REQUIRED"
        }

        return json.decodeFromJsonElement(
            serializer,
            media,
        )
    }

    fun readModel(
        raw: String?,
    ): List<NoteMedia> {

        val media = parse(raw)
            ?: return emptyList()

        return readModel(media)
    }

    fun stringifyModel(
        media: List<NoteMedia>,
    ): String {

        return json.encodeToString(
            serializer,
            media,
        )
    }

    // MARK: - Images

    fun extractImages(
        raw: String?,
    ): List<NoteMedia> {

        return readModel(raw)
            .filter {
                it.type == "image" &&
                        it.imageId.isNotBlank()
            }
            .sortedBy { it.order }
    }

    fun extractImageIds(
        raw: String?,
    ): List<String> {

        return extractImages(raw)
            .map { it.imageId }
    }

    // MARK: - Count

    fun imageCount(
        raw: String?,
    ): Int {

        return extractImages(raw).size
    }

    // MARK: - Equality

    fun sameMedia(
        leftJson: String?,
        rightJson: String?,
    ): Boolean {

        return readModel(leftJson) ==
                readModel(rightJson)
    }
}