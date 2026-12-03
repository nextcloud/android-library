/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropPatchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Marks a file or folder as favourite (`oc:favorite`) or removes the mark. Favourites are per user.
 *
 * @param remotePath path relative to the user's files root
 */
class SetFavoriteRemoteOperation(
    private val remotePath: String,
    private val favorite: Boolean
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val value = if (favorite) FAVORITE else NOT_FAVORITE
        val body = BODY_START + value + BODY_END
        val propPatchMethod =
            PropPatchMethod(client.getFilesDavUri(remotePath), body.toRequestBody(XML_MEDIA_TYPE.toMediaType()))
        return try {
            val status = client.execute(propPatchMethod)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, propPatchMethod)
            }
            // a 207 can still carry a failed status for the property itself
            val updated =
                propPatchMethod
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    ?.any { it.properties.containsKey(FAVORITE_KEY) } == true
            RemoteOperationResult(updated, propPatchMethod)
        } catch (e: Exception) {
            failure(e)
        } finally {
            propPatchMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<Unit> =
        RemoteOperationResult<Unit>(e).also {
            Log_OC.e(TAG, "Set favorite failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = SetFavoriteRemoteOperation::class.java.simpleName
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
        private const val FAVORITE_KEY = "{http://owncloud.org/ns}favorite"
        private const val FAVORITE = "1"
        private const val NOT_FAVORITE = "0"
        private const val BODY_START =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<d:propertyupdate xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">""" +
                """<d:set><d:prop><oc:favorite>"""
        private const val BODY_END = "</oc:favorite></d:prop></d:set></d:propertyupdate>"
    }
}
