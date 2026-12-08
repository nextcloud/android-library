/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.android.lib.resources.photos.PhotoEntryParser
import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumParser
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.io.InputStream

/** Parsing of the Recognize app's DAV answers ([RecognizeDav]). */
internal object RecognizeParser {
    private const val SEPARATOR = "/"
    private const val FILES = "files"
    private const val NB_ITEMS = "{http://nextcloud.org/ns}nbItems"
    private const val FACE_PREVIEW_IMAGE = "{http://nextcloud.org/ns}face-preview-image"
    private const val FACE_DETECTIONS = "{http://nextcloud.org/ns}face-detections"
    private const val REAL_PATH = "{http://nextcloud.org/ns}realpath"
    private const val FILE_NAME = "{http://nextcloud.org/ns}file-name"
    private const val UNASSIGNED_CLUSTER = -1L

    private val json = Json { ignoreUnknownKeys = true }

    /** The people of a Depth 1 listing of `faces/`, most faces first; the root itself is left out. */
    fun people(input: InputStream): List<RecognizePerson> =
        DavMultiStatusParser
            .parse(input)
            .filter(PhotoAlbumParser::isCollection)
            .drop(1)
            .mapNotNull(::person)
            .sortedByDescending { it.itemCount }

    /** The faces of a Depth 1 listing of a person or of `unassigned-faces/`; the collection itself is left out. */
    fun facePhotos(
        input: InputStream,
        userId: String
    ): List<RecognizeFacePhoto> =
        DavMultiStatusParser
            .parse(input)
            .filterNot(PhotoAlbumParser::isCollection)
            .mapNotNull { facePhoto(it, userId) }

    /** The faces of a file from a Depth 0 PROPFIND on it. */
    fun detections(input: InputStream): List<RecognizeFaceDetection> =
        DavMultiStatusParser
            .parse(input)
            .firstOrNull()
            ?.let { detections(it.text(FACE_DETECTIONS)) }
            .orEmpty()

    /** Faces of people, without the ones that belong to nobody. */
    fun ofPeople(detections: List<RecognizeFaceDetection>): List<RecognizeFaceDetection> =
        detections.filter { (it.clusterId ?: UNASSIGNED_CLUSTER) >= 0 }

    private fun person(response: DavResponse): RecognizePerson? {
        val name = PhotoAlbumParser.lastSegment(response.href) ?: return null
        val preview = response.text(FACE_PREVIEW_IMAGE)?.let(::parse) as? JsonObject
        val detection = preview?.get("detection") as? JsonObject
        return RecognizePerson(
            name = name,
            itemCount = response.text(NB_ITEMS)?.toIntOrNull() ?: 0,
            coverFileId = preview?.long("fileid")?.takeIf { it > 0 },
            coverBox = detection?.let(::box),
            clusterId = detection?.long("clusterId")
        )
    }

    private fun facePhoto(
        response: DavResponse,
        userId: String
    ): RecognizeFacePhoto? {
        val childName = PhotoAlbumParser.lastSegment(response.href)
        val detectionId = childName?.takeWhile(Char::isDigit)?.toLongOrNull()
        if (childName == null || detectionId == null) return null
        // nc:realpath is "/<user>/files/<path>".
        val path =
            response
                .text(REAL_PATH)
                ?.removePrefix(SEPARATOR + userId + SEPARATOR + FILES)
                ?.takeIf { it.startsWith(SEPARATOR) }
                ?: (SEPARATOR + (response.text(FILE_NAME) ?: childName.substringAfter('-')))
        val detections = detections(response.text(FACE_DETECTIONS))
        return PhotoEntryParser.entry(response, path)?.let { photo ->
            RecognizeFacePhoto(
                detectionId = detectionId,
                childName = childName,
                photo = photo,
                box = detections.firstOrNull { it.id == detectionId }?.box,
                detections = detections
            )
        }
    }

    private fun detections(text: String?): List<RecognizeFaceDetection> =
        (text?.let(::parse) as? JsonArray).orEmpty().mapNotNull { element ->
            val detection = element as? JsonObject ?: return@mapNotNull null
            RecognizeFaceDetection(
                id = detection.long("id") ?: return@mapNotNull null,
                fileId = detection.long("fileId"),
                box = box(detection) ?: return@mapNotNull null,
                clusterId = detection.long("clusterId"),
                title = (detection["title"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            )
        }

    private fun box(detection: JsonObject): RecognizeFaceBox? {
        val values = listOf("x", "y", "width", "height").map { detection.double(it) }
        if (values.any { it == null }) return null
        val (x, y, width, height) = values.requireNoNulls()
        return RecognizeFaceBox(x, y, width, height)
    }

    private fun parse(text: String): JsonElement? = runCatching { json.parseToJsonElement(text) }.getOrNull()

    private fun JsonObject.long(key: String): Long? =
        (get(key) as? JsonPrimitive)?.let { it.longOrNull ?: it.content.toLongOrNull() }

    private fun JsonObject.double(key: String): Double? =
        (get(key) as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
}
