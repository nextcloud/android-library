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
 * One album's properties (`PROPFIND` Depth 0), the same as in [GetPhotoAlbumsRemoteOperation]. A missing album
 * fails with 404.
 */
class GetPhotoAlbumRemoteOperation
    @JvmOverloads
    constructor(
        private val name: String,
        private val home: PhotoAlbumHome = PhotoAlbumHome.OWN
    ) : RemoteOperation<PhotoAlbum>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<PhotoAlbum> {
            val method = PropFindMethod(PhotoAlbumDav.albumUri(client, home, name), PhotoAlbumDav.albumPropFind(), 0)
            return try {
                val status = client.execute(method)
                val album =
                    if (status == HttpStatus.SC_MULTI_STATUS) {
                        method.getResponseBodyAsStream()?.use { PhotoAlbumParser.album(it) }
                    } else {
                        null
                    }
                RemoteOperationResult<PhotoAlbum>(album != null, method).apply { resultData = album }
            } catch (e: Exception) {
                failure(e)
            } finally {
                method.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<PhotoAlbum> =
            RemoteOperationResult<PhotoAlbum>(e).also {
                Log_OC.e(TAG, "Reading the album failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = GetPhotoAlbumRemoteOperation::class.java.simpleName
        }
    }
