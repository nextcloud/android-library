/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

/**
 * An album of the Photos app. Times are unix seconds. A property the server does not have (an older Photos app, or
 * an empty album) is `null`.
 *
 * @property name the album's name in the DAV tree (last path segment), used to address it
 * @property title the title to show (`nc:original-name`); for shared albums `"<title> (<owner>)"`
 * @property lastPhotoFileId the cover the server picks (`nc:last-photo`): the chosen cover while it is in the album,
 *   else the photo added last that has a preview; `null` for an empty album
 * @property dateRangeStart earliest modification time of the album's files (`nc:dateRange`, not the capture time)
 * @property filters the smart-album filters as the JSON text the server stores (`nc:filters`), unparsed
 * @property coverFileId the cover the owner chose (`nc:cover`, Photos with the extended API only)
 * @property description `nc:description` (Photos with the extended API only)
 * @property lastModified `d:getlastmodified`; only meaningful on Photos with the extended API, else `null`
 */
data class PhotoAlbum(
    val name: String,
    val title: String,
    val lastPhotoFileId: Long? = null,
    val itemCount: Int? = null,
    val location: String? = null,
    val dateRangeStart: Long? = null,
    val dateRangeEnd: Long? = null,
    val collaborators: List<PhotoAlbumCollaborator> = emptyList(),
    val filters: String? = null,
    val coverFileId: Long? = null,
    val description: String? = null,
    val lastModified: Long? = null
)

/**
 * A user, group or public link the album is shared with (`nc:collaborators`). On a shared album the server lists only
 * the owner.
 *
 * @property id user or group id, or the link token for [TYPE_LINK]
 * @property type [TYPE_USER], [TYPE_GROUP] or [TYPE_LINK]
 */
data class PhotoAlbumCollaborator(
    val id: String,
    val label: String,
    val type: Int
) {
    companion object {
        const val TYPE_USER = 0
        const val TYPE_GROUP = 1
        const val TYPE_LINK = 3
    }
}
