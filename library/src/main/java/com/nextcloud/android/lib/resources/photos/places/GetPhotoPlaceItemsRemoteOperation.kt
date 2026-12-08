/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.places

import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumDav
import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumItem
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * All photos of a place (`PROPFIND` Depth 1 on `/remote.php/dav/photos/<user>/places/<name>`; the server does not
 * page). They come as [PhotoAlbumItem]s: the children are named `<fileid>-<filename>` like an album's, and the
 * server sends no path of the file (`ownerPath` is `null`), so a client finds them by file id. A place the user has
 * no photos of fails with 404.
 */
class GetPhotoPlaceItemsRemoteOperation(
    private val name: String
) : RemoteOperation<List<PhotoAlbumItem>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoAlbumItem>> {
        val method = PropFindMethod(PhotoPlaceDav.placeUri(client, name), PhotoAlbumDav.itemPropFind(), 1)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val items = method.getResponseBodyAsStream()?.use { PhotoPlaceDav.items(it) }.orEmpty()
            RemoteOperationResult<List<PhotoAlbumItem>>(true, method).apply { resultData = items }
        } catch (e: Exception) {
            failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<List<PhotoAlbumItem>> =
        RemoteOperationResult<List<PhotoAlbumItem>>(e).also {
            Log_OC.e(TAG, "Reading the place's photos failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = GetPhotoPlaceItemsRemoteOperation::class.java.simpleName
    }
}
