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
 * Reads a public album and its photos and videos without an account: one `PROPFIND` Depth 1 of
 * `/remote.php/dav/photospublic/<token>/` (the server does not page). Run it on a client for the album's server whose
 * credentials are [PublicPhotoAlbum.credentials] of the token. An unknown or removed link fails with 404.
 */
class GetPublicPhotoAlbumRemoteOperation(
    private val token: String
) : RemoteOperation<PublicPhotoAlbum>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<PublicPhotoAlbum> {
        val method =
            PropFindMethod(PhotoAlbumDav.publicAlbumUri(client, token), PhotoAlbumDav.albumWithItemsPropFind(), 1)
        return try {
            val status = client.execute(method)
            val album =
                if (status == HttpStatus.SC_MULTI_STATUS) {
                    method.getResponseBodyAsStream()?.use { PhotoAlbumParser.publicAlbum(it) }
                } else {
                    null
                }
            RemoteOperationResult<PublicPhotoAlbum>(album != null, method).apply { resultData = album }
        } catch (e: Exception) {
            failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<PublicPhotoAlbum> =
        RemoteOperationResult<PublicPhotoAlbum>(e).also {
            Log_OC.e(TAG, "Reading the public album failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = GetPublicPhotoAlbumRemoteOperation::class.java.simpleName
    }
}
