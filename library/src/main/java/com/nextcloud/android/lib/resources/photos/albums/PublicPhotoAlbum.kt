/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import okhttp3.Credentials

/**
 * A public album (a Photos album with a public link) as anyone with the link sees it: its properties and its photos
 * and videos. Read with [GetPublicPhotoAlbumRemoteOperation] on a [com.nextcloud.common.NextcloudClient] whose user is
 * the token and whose credentials are [credentials].
 *
 * @property album [PhotoAlbum.name] is the token, [PhotoAlbum.title] the album's title; collaborators and filters
 *   are not shown to the public
 * @property items [PhotoAlbumItem.ownerPath] is always `null` (the public does not see where the files are)
 */
data class PublicPhotoAlbum(
    val album: PhotoAlbum,
    val items: List<PhotoAlbumItem>
) {
    companion object {
        private const val SEPARATOR = "/"
        private const val PUBLIC_PREVIEW = "/index.php/apps/photos/api/v1/publicPreview/"

        /**
         * The `Authorization` header of a public album: Basic with the token as user and no password, as the web
         * app sends it.
         */
        @JvmStatic
        fun credentials(token: String): String = Credentials.basic(token, "")

        /**
         * A preview of [fileId] at most [size] pixels wide and high, without credentials (the token is in the query):
         * `<server>/index.php/apps/photos/api/v1/publicPreview/<fileId>?x=<size>&y=<size>&token=<token>`.
         */
        @JvmStatic
        fun previewUri(
            serverUri: String,
            token: String,
            fileId: Long,
            size: Int
        ): String =
            serverUri.trimEnd('/') + PUBLIC_PREVIEW + fileId + "?x=" + size + "&y=" + size + "&token=" +
                PhotoAlbumDav.encode(token)

        /** The original file of a child ([PhotoAlbumItem.childName]); a GET needs [credentials]. */
        @JvmStatic
        fun originalUri(
            serverUri: String,
            token: String,
            childName: String
        ): String =
            serverUri.trimEnd('/') + "/remote.php/dav/photospublic/" + PhotoAlbumDav.encode(token) + SEPARATOR +
                PhotoAlbumDav.encode(childName)
    }
}
