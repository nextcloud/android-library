/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.places

import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumDav
import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumItem
import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumParser
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.NextcloudClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InputStream

/** URIs, request bodies and parsing of the Photos places tree (`/remote.php/dav/photos/<user>/places/`). */
internal object PhotoPlaceDav {
    private const val SEPARATOR = "/"
    private const val PHOTOS = "photos"
    private const val PLACES = "places"
    private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    private const val PLACE_COUNTRY = "{http://nextcloud.org/ns}place-country"

    /** What the web app asks for in its places list, plus the extended API's country. */
    private const val PLACE_PROPERTIES = "<nc:last-photo/><nc:nbItems/><nc:place-country/><d:resourcetype/>"

    fun placesUri(client: NextcloudClient): String =
        client.davUri.toString() + SEPARATOR + PHOTOS + SEPARATOR + client.getUserIdEncoded() + SEPARATOR + PLACES +
            SEPARATOR

    fun placeUri(
        client: NextcloudClient,
        name: String
    ): String = placesUri(client) + PhotoAlbumDav.encode(name)

    fun placePropFind(): RequestBody =
        (
            """<?xml version="1.0" encoding="UTF-8"?><d:propfind xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns" """ +
                """xmlns:nc="http://nextcloud.org/ns"><d:prop>$PLACE_PROPERTIES</d:prop></d:propfind>"""
        ).toRequestBody(XML_MEDIA_TYPE.toMediaType())

    /** The places of a Depth 1 listing; the places root itself is left out. */
    fun places(input: InputStream): List<PhotoPlace> =
        DavMultiStatusParser
            .parse(input)
            .filter(PhotoAlbumParser::isCollection)
            .drop(1)
            .mapNotNull(::place)

    /** The photos of a place; they have the shape of album items, without the owner's path. */
    fun items(input: InputStream): List<PhotoAlbumItem> = PhotoAlbumParser.items(input)

    private fun place(response: DavResponse): PhotoPlace? {
        val name = PhotoAlbumParser.lastSegment(response.href) ?: return null
        return PhotoPlace(
            name = name,
            itemCount = response.text(PhotoAlbumDav.NB_ITEMS)?.toIntOrNull(),
            lastPhotoFileId = response.text(PhotoAlbumDav.LAST_PHOTO)?.toLongOrNull()?.takeIf { it > 0 },
            countryCode = response.rawText(PLACE_COUNTRY)
        )
    }
}
