/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.places

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Lists the places of the user's photos: `PROPFIND` Depth 1 on `/remote.php/dav/photos/<user>/places/` with the
 * count and cover the Photos web app reads, plus the country of the extended API (`nc:place-country`). Needs the
 * Photos app with places on (the server's reverse geocoding; off without an internet connection or with
 * `photos/disable_places`). Counting the photos makes this request slow on the server for big libraries.
 */
class GetPhotoPlacesRemoteOperation : RemoteOperation<List<PhotoPlace>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoPlace>> {
        val method = PropFindMethod(PhotoPlaceDav.placesUri(client), PhotoPlaceDav.placePropFind(), 1)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val places = method.getResponseBodyAsStream()?.use { PhotoPlaceDav.places(it) }.orEmpty()
            RemoteOperationResult<List<PhotoPlace>>(true, method).apply { resultData = places }
        } catch (e: Exception) {
            failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<List<PhotoPlace>> =
        RemoteOperationResult<List<PhotoPlace>>(e).also {
            Log_OC.e(TAG, "Listing places failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = GetPhotoPlacesRemoteOperation::class.java.simpleName
    }
}
