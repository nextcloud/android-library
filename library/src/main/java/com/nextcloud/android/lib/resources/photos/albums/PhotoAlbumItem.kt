/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

/**
 * A photo or video in an album. The album lists all of them in one response (no paging). Times are unix seconds;
 * properties the server does not have for the file are `null`.
 *
 * @property childName the child's name in the album, `<fileid>-<filename>`; [RemoveFromPhotoAlbumRemoteOperation]
 *   takes it
 * @property ownerPath path relative to the user's files root (`nc:photos-collection-file-original-filename`), only
 *   when the user owns the file
 * @property origin [ORIGIN_USER] (added by someone) or [ORIGIN_FILTERS] (pulled in by the album's filters, cannot be
 *   removed)
 * @property etag without the surrounding quotes
 */
data class PhotoAlbumItem(
    val fileId: Long,
    val childName: String,
    val name: String,
    val ownerPath: String? = null,
    val origin: String? = null,
    val mimeType: String? = null,
    val size: Long? = null,
    val etag: String? = null,
    val lastModified: Long? = null,
    val favorite: Boolean? = null,
    val permissions: String? = null,
    val hasPreview: Boolean? = null,
    val hidden: Boolean? = null,
    val originalDateTime: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val place: String? = null,
    val blurhash: String? = null,
    val livePhotoPeerFileId: Long? = null
) {
    companion object {
        const val ORIGIN_USER = "user"
        const val ORIGIN_FILTERS = "filters"
    }
}
