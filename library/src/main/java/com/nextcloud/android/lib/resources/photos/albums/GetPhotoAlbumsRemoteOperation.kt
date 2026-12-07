/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Lists the user's own albums, or the albums shared with the user: `PROPFIND` Depth 1 on
 * `/remote.php/dav/photos/<user>/albums/` with the props the Photos web app reads, plus `nc:cover` and
 * `nc:description` of the extended API. Needs the Photos app. Counting the items makes this request slow on the
 * server for big albums.
 */
class GetPhotoAlbumsRemoteOperation
    @JvmOverloads
    constructor(
        private val home: PhotoAlbumHome = PhotoAlbumHome.OWN
    ) : RemoteOperation<List<PhotoAlbum>>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoAlbum>> {
            val method = PropFindMethod(PhotoAlbumDav.albumsUri(client, home), PhotoAlbumDav.albumPropFind(), 1)
            return try {
                val status = client.execute(method)
                if (status != HttpStatus.SC_MULTI_STATUS) {
                    return RemoteOperationResult(false, method)
                }
                val albums = method.getResponseBodyAsStream()?.use { PhotoAlbumParser.albums(it) }.orEmpty()
                RemoteOperationResult<List<PhotoAlbum>>(true, method).apply { resultData = albums }
            } catch (e: Exception) {
                failure(e)
            } finally {
                method.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<List<PhotoAlbum>> =
            RemoteOperationResult<List<PhotoAlbum>>(e).also {
                Log_OC.e(TAG, "Listing albums failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = GetPhotoAlbumsRemoteOperation::class.java.simpleName
        }
    }
