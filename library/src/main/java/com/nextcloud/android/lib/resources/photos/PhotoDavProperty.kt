/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

internal const val DAV_PREFIX = "d"
internal const val OC_PREFIX = "oc"
internal const val NC_PREFIX = "nc"
internal const val SEARCH_DAV_PREFIX = "ns"

internal val NAMESPACES =
    mapOf(
        DAV_PREFIX to "DAV:",
        OC_PREFIX to "http://owncloud.org/ns",
        NC_PREFIX to "http://nextcloud.org/ns",
        SEARCH_DAV_PREFIX to "https://github.com/icewind1991/SearchDAV/ns"
    )

internal enum class PhotoDavProperty(
    private val prefix: String,
    private val localName: String
) {
    FILE_ID(OC_PREFIX, "fileid"),
    CONTENT_TYPE(DAV_PREFIX, "getcontenttype"),
    SIZE(OC_PREFIX, "size"),
    ETAG(DAV_PREFIX, "getetag"),
    LAST_MODIFIED(DAV_PREFIX, "getlastmodified"),
    UPLOAD_TIME(NC_PREFIX, "upload_time"),
    FAVORITE(OC_PREFIX, "favorite"),
    PERMISSIONS(OC_PREFIX, "permissions"),
    MOUNT_TYPE(NC_PREFIX, "mount-type"),
    OWNER_ID(OC_PREFIX, "owner-id"),
    HAS_PREVIEW(NC_PREFIX, "has-preview"),
    HIDDEN(NC_PREFIX, "hidden"),
    ORIGINAL_DATE_TIME(NC_PREFIX, "metadata-photos-original_date_time"),
    PHOTO_SIZE(NC_PREFIX, "metadata-photos-size"),
    GPS(NC_PREFIX, "metadata-photos-gps"),
    PLACE(NC_PREFIX, "metadata-photos-place"),

    // place-country and caption are only served by servers with the Photos extended API
    PLACE_COUNTRY(NC_PREFIX, "metadata-photos-place-country"),
    CAPTION(NC_PREFIX, "metadata-photos-caption"),
    BLURHASH(NC_PREFIX, "metadata-blurhash"),
    LIVE_PHOTO(NC_PREFIX, "metadata-files-live-photo"),
    CHECKSUMS(OC_PREFIX, "checksums");

    /** Element name with the prefix the request body declares, e.g. `oc:fileid`. */
    val element: String get() = "$prefix:$localName"

    /** Key of the property in a parsed response, e.g. `{http://owncloud.org/ns}fileid`. */
    val key: String get() = "{${NAMESPACES.getValue(prefix)}}$localName"
}
