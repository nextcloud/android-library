/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.android.lib.resources.photos.PhotoEntryParser
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.childElements
import java.io.InputStream
import java.net.URLDecoder

internal object PhotoAlbumParser {
    private const val UTF_8 = "UTF-8"
    private const val PLUS = "+"
    private const val ENCODED_PLUS = "%2B"
    private const val SEPARATOR = "/"
    private const val COLLECTION = "collection"
    private const val ID = "id"
    private const val LABEL = "label"
    private const val TYPE = "type"
    private val START = Regex(""""start"\s*:\s*(-?\d+)""")
    private val END = Regex(""""end"\s*:\s*(-?\d+)""")

    /** The albums of a Depth 1 listing; the albums home itself is left out. */
    fun albums(input: InputStream): List<PhotoAlbum> =
        DavMultiStatusParser
            .parse(input)
            .filter(::isCollection)
            .mapNotNull(::album)
            .drop(1)

    /** The album of a Depth 0 PROPFIND. */
    fun album(input: InputStream): PhotoAlbum? = DavMultiStatusParser.parse(input).firstOrNull()?.let(::album)

    /** A public album with its files, from one Depth 1 PROPFIND; null when the album itself is missing. */
    fun publicAlbum(input: InputStream): PublicPhotoAlbum? {
        val responses = DavMultiStatusParser.parse(input)
        val album = responses.firstOrNull()?.takeIf(::isCollection)?.let(::album) ?: return null
        return PublicPhotoAlbum(album, responses.drop(1).filterNot(::isCollection).mapNotNull(::item))
    }

    /** The files of an album; the album itself is left out. */
    fun items(input: InputStream): List<PhotoAlbumItem> =
        DavMultiStatusParser.parse(input).filterNot(::isCollection).mapNotNull(::item)

    private fun album(response: DavResponse): PhotoAlbum? {
        val name = lastSegment(response.href) ?: return null
        val range = response.text(PhotoAlbumDav.DATE_RANGE)
        return PhotoAlbum(
            name = name,
            title = response.text(PhotoAlbumDav.ORIGINAL_NAME) ?: name,
            lastPhotoFileId = response.text(PhotoAlbumDav.LAST_PHOTO)?.toLongOrNull()?.takeIf { it > 0 },
            itemCount = response.text(PhotoAlbumDav.NB_ITEMS)?.toIntOrNull(),
            location = response.text(PhotoAlbumDav.LOCATION),
            dateRangeStart =
                range
                    ?.let { START.find(it) }
                    ?.groupValues
                    ?.get(1)
                    ?.toLongOrNull(),
            dateRangeEnd =
                range
                    ?.let { END.find(it) }
                    ?.groupValues
                    ?.get(1)
                    ?.toLongOrNull(),
            collaborators = collaborators(response),
            filters = response.text(PhotoAlbumDav.FILTERS),
            coverFileId = response.text(PhotoAlbumDav.COVER)?.toLongOrNull()?.takeIf { it > 0 },
            description = response.text(PhotoAlbumDav.DESCRIPTION),
            lastModified = PhotoEntryParser.lastModified(response)?.takeIf { it > 0 }
        )
    }

    private fun collaborators(response: DavResponse): List<PhotoAlbumCollaborator> =
        response.properties[PhotoAlbumDav.COLLABORATORS]
            ?.childElements()
            .orEmpty()
            .mapNotNull { collaborator ->
                val fields = collaborator.childElements().associate { it.localName to it.textContent.trim() }
                val type = fields[TYPE]?.toIntOrNull() ?: return@mapNotNull null
                PhotoAlbumCollaborator(id = fields[ID].orEmpty(), label = fields[LABEL].orEmpty(), type = type)
            }

    private fun item(response: DavResponse): PhotoAlbumItem? {
        val childName = lastSegment(response.href)
        val photo = PhotoEntryParser.entry(response, remotePath = "")
        if (childName == null || photo == null) return null
        return PhotoAlbumItem(
            fileId = photo.fileId,
            childName = childName,
            name = response.text(PhotoAlbumDav.FILE_NAME) ?: childName.removePrefix("${photo.fileId}-"),
            ownerPath = response.text(PhotoAlbumDav.ORIGINAL_FILENAME),
            origin = response.text(PhotoAlbumDav.ORIGIN),
            mimeType = photo.mimeType,
            size = photo.size ?: response.text(PhotoAlbumDav.CONTENT_LENGTH)?.toLongOrNull(),
            etag = photo.etag,
            lastModified = photo.lastModified,
            favorite = photo.favorite,
            permissions = photo.permissions,
            hasPreview = photo.hasPreview,
            hidden = photo.hidden,
            originalDateTime = photo.originalDateTime,
            width = photo.width,
            height = photo.height,
            latitude = photo.latitude,
            longitude = photo.longitude,
            place = photo.place,
            blurhash = photo.blurhash,
            livePhotoPeerFileId = photo.livePhotoPeerFileId
        )
    }

    /** Whether the response is a collection (an album or a place), not a file. */
    fun isCollection(response: DavResponse): Boolean =
        response.properties[PhotoAlbumDav.RESOURCE_TYPE]?.childElements()?.any { it.localName == COLLECTION } == true

    /** The decoded last path segment of [href]: an album's, a place's or a child's name. */
    fun lastSegment(href: String): String? =
        URLDecoder
            .decode(href.replace(PLUS, ENCODED_PLUS), UTF_8)
            .trimEnd('/')
            .substringAfterLast(SEPARATOR)
            .ifEmpty { null }
}
