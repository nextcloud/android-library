/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder

/** URIs and request bodies of the Photos album tree (`/remote.php/dav/photos/<user>/albums/`). */
internal object PhotoAlbumDav {
    private const val UTF_8 = "UTF-8"
    private const val PLUS = "+"
    private const val ENCODED_SPACE = "%20"
    private const val SEPARATOR = "/"
    private const val PHOTOS = "photos"
    private const val PHOTOS_PUBLIC = "photospublic"
    private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    private const val NAMESPACES =
        """xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.org/ns""""

    const val LAST_PHOTO = "{http://nextcloud.org/ns}last-photo"
    const val NB_ITEMS = "{http://nextcloud.org/ns}nbItems"
    const val LOCATION = "{http://nextcloud.org/ns}location"
    const val DATE_RANGE = "{http://nextcloud.org/ns}dateRange"
    const val COLLABORATORS = "{http://nextcloud.org/ns}collaborators"
    const val FILTERS = "{http://nextcloud.org/ns}filters"
    const val ORIGINAL_NAME = "{http://nextcloud.org/ns}original-name"
    const val COVER = "{http://nextcloud.org/ns}cover"
    const val DESCRIPTION = "{http://nextcloud.org/ns}description"
    const val ORIGIN = "{http://nextcloud.org/ns}photos-album-file-origin"
    const val ORIGINAL_FILENAME = "{http://nextcloud.org/ns}photos-collection-file-original-filename"
    const val FILE_NAME = "{http://nextcloud.org/ns}file-name"
    const val CONTENT_LENGTH = "{DAV:}getcontentlength"
    const val RESOURCE_TYPE = "{DAV:}resourcetype"

    /** What the web app asks for in its album list, plus the extended API's cover and description. */
    private const val ALBUM_PROPERTIES =
        "<nc:last-photo/><nc:nbItems/><nc:location/><nc:dateRange/><nc:collaborators/><nc:filters/>" +
            "<nc:original-name/><nc:cover/><nc:description/><d:getlastmodified/><d:resourcetype/>"

    /** What the web app asks for in an album, plus place and GPS where the server has them. */
    private const val ITEM_PROPERTIES =
        "<d:getcontentlength/><d:getcontenttype/><d:getetag/><d:getlastmodified/><d:resourcetype/>" +
            "<nc:metadata-blurhash/><nc:metadata-photos-size/><nc:metadata-photos-original_date_time/>" +
            "<nc:metadata-files-live-photo/><nc:metadata-photos-gps/><nc:metadata-photos-place/>" +
            "<nc:has-preview/><nc:hidden/><oc:favorite/><oc:fileid/><oc:permissions/>" +
            "<nc:photos-album-file-origin/><nc:photos-collection-file-original-filename/><nc:file-name/>"

    fun albumsUri(
        client: NextcloudClient,
        home: PhotoAlbumHome
    ): String =
        client.davUri.toString() + SEPARATOR + PHOTOS + SEPARATOR + client.getUserIdEncoded() + SEPARATOR +
            home.segment + SEPARATOR

    fun albumUri(
        client: NextcloudClient,
        home: PhotoAlbumHome,
        name: String
    ): String = albumsUri(client, home) + encode(name)

    fun childUri(
        client: NextcloudClient,
        home: PhotoAlbumHome,
        album: String,
        child: String
    ): String = albumUri(client, home, album) + SEPARATOR + encode(child)

    /** One path segment, percent-encoded (spaces as `%20`). */
    fun encode(segment: String): String = URLEncoder.encode(segment, UTF_8).replace(PLUS, ENCODED_SPACE)

    /** A public album, `/remote.php/dav/photospublic/<token>/`; anyone with the link may read it. */
    fun publicAlbumUri(
        client: NextcloudClient,
        token: String
    ): String = client.davUri.toString() + SEPARATOR + PHOTOS_PUBLIC + SEPARATOR + encode(token) + SEPARATOR

    fun albumPropFind(): RequestBody = propFind(ALBUM_PROPERTIES)

    /** The album's properties and its files' in one Depth 1 PROPFIND. */
    fun albumWithItemsPropFind(): RequestBody = propFind(ALBUM_PROPERTIES + ITEM_PROPERTIES)

    fun itemPropFind(): RequestBody = propFind(ITEM_PROPERTIES)

    /** `d:set` of the given properties, e.g. `nc:location` to its text; values are XML-escaped. */
    fun propertyUpdate(values: Map<String, String>): RequestBody {
        val props = values.entries.joinToString("") { (element, value) -> "<$element>${escape(value)}</$element>" }
        return xml("""<d:propertyupdate $NAMESPACES><d:set><d:prop>$props</d:prop></d:set></d:propertyupdate>""")
    }

    private fun propFind(properties: String): RequestBody =
        xml("""<d:propfind $NAMESPACES><d:prop>$properties</d:prop></d:propfind>""")

    private fun xml(body: String): RequestBody =
        ("""<?xml version="1.0" encoding="UTF-8"?>""" + body).toRequestBody(XML_MEDIA_TYPE.toMediaType())

    private fun escape(text: String): String =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
