/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.owncloud.android.lib.common.accounts.AccountUtils
import com.owncloud.android.lib.ocs.SEPARATOR
import java.io.InputStream
import java.net.URLDecoder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

internal object PhotoEntryParser {
    private const val FILES = "files"
    private const val UTF_8 = "UTF-8"
    private const val PLUS = "+"
    private const val ENCODED_PLUS = "%2B"
    private const val TRUE = "true"
    private const val ONE = "1"
    private const val QUOTE = "\""
    private const val WIDTH = "width"
    private const val HEIGHT = "height"
    private const val LATITUDE = "latitude"
    private const val LONGITUDE = "longitude"
    private const val ALTITUDE = "altitude"
    private val WHITESPACE = Regex("\\s+")

    /**
     * @param userId the plain user id, used to turn hrefs into paths relative to the user's files root
     */
    fun parse(
        input: InputStream,
        userId: String
    ): List<PhotoEntry> = DavMultiStatusParser.parse(input).mapNotNull { toEntry(it, userId) }

    private fun toEntry(
        response: DavResponse,
        userId: String
    ): PhotoEntry? = entry(response, remotePath(response.href, userId))

    /** The entry of one response with a file id, at [remotePath] (also for children of Photos collections). */
    fun entry(
        response: DavResponse,
        remotePath: String
    ): PhotoEntry? =
        response.text(PhotoDavProperty.FILE_ID.key)?.toLongOrNull()?.let { fileId ->
            PhotoEntry(
                fileId = fileId,
                remotePath = remotePath,
                name = remotePath.substringAfterLast(SEPARATOR),
                mimeType = response.text(PhotoDavProperty.CONTENT_TYPE.key),
                size = response.text(PhotoDavProperty.SIZE.key)?.toLongOrNull(),
                etag = response.text(PhotoDavProperty.ETAG.key)?.removeSurrounding(QUOTE),
                lastModified = lastModified(response),
                uploadTime = response.text(PhotoDavProperty.UPLOAD_TIME.key)?.toLongOrNull(),
                favorite = response.flag(PhotoDavProperty.FAVORITE),
                permissions = response.text(PhotoDavProperty.PERMISSIONS.key),
                mountType = response.rawText(PhotoDavProperty.MOUNT_TYPE.key),
                ownerId = response.text(PhotoDavProperty.OWNER_ID.key),
                hasPreview = response.flag(PhotoDavProperty.HAS_PREVIEW),
                hidden = response.flag(PhotoDavProperty.HIDDEN),
                originalDateTime = response.text(PhotoDavProperty.ORIGINAL_DATE_TIME.key)?.toLongOrNull(),
                width = response.childText(PhotoDavProperty.PHOTO_SIZE.key, WIDTH)?.toIntOrNull(),
                height = response.childText(PhotoDavProperty.PHOTO_SIZE.key, HEIGHT)?.toIntOrNull(),
                latitude = response.childText(PhotoDavProperty.GPS.key, LATITUDE)?.toDoubleOrNull(),
                longitude = response.childText(PhotoDavProperty.GPS.key, LONGITUDE)?.toDoubleOrNull(),
                altitude = response.childText(PhotoDavProperty.GPS.key, ALTITUDE)?.toDoubleOrNull(),
                place = response.text(PhotoDavProperty.PLACE.key),
                placeCountry = response.text(PhotoDavProperty.PLACE_COUNTRY.key),
                blurhash = response.text(PhotoDavProperty.BLURHASH.key),
                livePhotoPeerFileId = response.text(PhotoDavProperty.LIVE_PHOTO.key)?.toLongOrNull(),
                caption = response.text(PhotoDavProperty.CAPTION.key),
                checksums = response.text(PhotoDavProperty.CHECKSUMS.key)?.split(WHITESPACE)
            )
        }

    /** The path of [href] relative to the files root of [userId]. */
    fun remotePath(
        href: String,
        userId: String
    ): String {
        val decoded = URLDecoder.decode(href.replace(PLUS, ENCODED_PLUS), UTF_8)
        return decoded.substringAfter(AccountUtils.WEBDAV_PATH_9_0 + SEPARATOR + FILES + SEPARATOR + userId)
    }

    /** `d:getlastmodified` in unix seconds. */
    fun lastModified(response: DavResponse): Long? =
        response.text(PhotoDavProperty.LAST_MODIFIED.key)?.let(::parseHttpDate)

    private fun DavResponse.flag(property: PhotoDavProperty): Boolean? =
        text(property.key)?.let { it == TRUE || it == ONE }

    private fun parseHttpDate(text: String): Long? =
        runCatching { ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond() }.getOrNull()
}
