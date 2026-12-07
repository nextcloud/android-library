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
 * All photos and videos of an album (`PROPFIND` Depth 1; the server does not page). Files that no longer exist are
 * left out by the server. A missing album fails with 404.
 */
class GetPhotoAlbumItemsRemoteOperation
    @JvmOverloads
    constructor(
        private val name: String,
        private val home: PhotoAlbumHome = PhotoAlbumHome.OWN
    ) : RemoteOperation<List<PhotoAlbumItem>>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoAlbumItem>> {
            val method = PropFindMethod(PhotoAlbumDav.albumUri(client, home, name), PhotoAlbumDav.itemPropFind(), 1)
            return try {
                val status = client.execute(method)
                if (status != HttpStatus.SC_MULTI_STATUS) {
                    return RemoteOperationResult(false, method)
                }
                val items = method.getResponseBodyAsStream()?.use { PhotoAlbumParser.items(it) }.orEmpty()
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
                Log_OC.e(TAG, "Reading the album's photos failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = GetPhotoAlbumItemsRemoteOperation::class.java.simpleName
        }
    }
