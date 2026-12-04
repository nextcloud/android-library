/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropPatchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Sets properties of an own album (`PROPPATCH`); `null` leaves one as it is. Success only when the server reports
 * every property set with 200. Shared albums refuse it.
 *
 * @param location free text, `""` clears it
 * @param description up to 2000 characters; Photos with the extended API only
 * @param coverFileId a file in the album, or -1 for none; Photos with the extended API only
 */
class UpdatePhotoAlbumRemoteOperation
    @JvmOverloads
    constructor(
        private val name: String,
        private val location: String? = null,
        private val description: String? = null,
        private val coverFileId: Long? = null
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val values =
                buildMap {
                    location?.let { put(LOCATION, it) }
                    description?.let { put(DESCRIPTION, it) }
                    coverFileId?.let { put(COVER, it.toString()) }
                }
            if (values.isEmpty()) return RemoteOperationResult(ResultCode.OK)
            val method =
                PropPatchMethod(
                    PhotoAlbumDav.albumUri(client, PhotoAlbumHome.OWN, name),
                    PhotoAlbumDav.propertyUpdate(values)
                )
            return try {
                val status = client.execute(method)
                // a 207 can still carry a failed status for a property
                val set =
                    if (status == HttpStatus.SC_MULTI_STATUS) {
                        method
                            .getResponseBodyAsStream()
                            ?.use { DavMultiStatusParser.parse(it) }
                            ?.flatMap { it.properties.keys }
                            .orEmpty()
                            .toSet()
                    } else {
                        emptySet()
                    }
                RemoteOperationResult(values.keys.all { KEYS.getValue(it) in set }, method)
            } catch (e: Exception) {
                failure(e)
            } finally {
                method.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<Unit> =
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Updating the album failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = UpdatePhotoAlbumRemoteOperation::class.java.simpleName
            private const val LOCATION = "nc:location"
            private const val DESCRIPTION = "nc:description"
            private const val COVER = "nc:cover"
            private val KEYS =
                mapOf(
                    LOCATION to PhotoAlbumDav.LOCATION,
                    DESCRIPTION to PhotoAlbumDav.DESCRIPTION,
                    COVER to PhotoAlbumDav.COVER
                )
        }
    }
