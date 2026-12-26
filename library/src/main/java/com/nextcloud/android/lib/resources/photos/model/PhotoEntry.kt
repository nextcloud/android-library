/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * A media file from a Photos timeline SEARCH. Every property the request did not select, or that the server does not
 * have for this file, is `null`. Times are unix seconds.
 *
 * @property remotePath path relative to the user's files root, e.g. `/Photos/2024/IMG_1.jpg`
 * @property etag without the surrounding quotes
 * @property mountType empty for the user's own storage, else e.g. `shared`, `group`, `external`
 * @property hidden `true` for the video half of a Live Photo, which the timeline does not show on its own
 * @property livePhotoPeerFileId file id of the other half of a Live Photo (`nc:metadata-files-live-photo`)
 * @property checksums e.g. `SHA1:…`, `MD5:…` (`oc:checksums`)
 */
data class PhotoEntry(
    val fileId: Long,
    val remotePath: String,
    val name: String,
    val mimeType: String? = null,
    val size: Long? = null,
    val etag: String? = null,
    val lastModified: Long? = null,
    val uploadTime: Long? = null,
    val favorite: Boolean? = null,
    val permissions: String? = null,
    val mountType: String? = null,
    val ownerId: String? = null,
    val hasPreview: Boolean? = null,
    val hidden: Boolean? = null,
    val originalDateTime: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null,
    val place: String? = null,
    val placeCountry: String? = null,
    val blurhash: String? = null,
    val livePhotoPeerFileId: Long? = null,
    val caption: String? = null,
    val checksums: List<String>? = null
)
