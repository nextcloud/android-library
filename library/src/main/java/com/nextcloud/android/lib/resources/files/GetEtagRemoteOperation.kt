/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Reads only the ETag of a file or folder (PROPFIND, depth 0), without quotes. A folder's ETag changes when anything
 * below it is added, changed, moved or deleted, so comparing it is a cheap check for changes.
 *
 * @param remotePath path relative to the user's files root, e.g. `/Photos`
 */
class GetEtagRemoteOperation(
    private val remotePath: String
) : RemoteOperation<String>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<String> {
        val propFindMethod =
            PropFindMethod(
                client.getFilesDavUri(remotePath),
                PROPFIND_BODY.toRequestBody(XML_MEDIA_TYPE.toMediaType()),
                0
            )
        return try {
            val status = client.execute(propFindMethod)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, propFindMethod)
            }
            val etag =
                propFindMethod
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    ?.firstOrNull()
                    ?.text(GETETAG)
                    ?.removeSurrounding(QUOTE)
            RemoteOperationResult<String>(etag != null, propFindMethod).apply { resultData = etag }
        } catch (e: Exception) {
            failure(e)
        } finally {
            propFindMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<String> =
        RemoteOperationResult<String>(e).also {
            Log_OC.e(TAG, "Get etag failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = GetEtagRemoteOperation::class.java.simpleName
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
        private const val GETETAG = "{DAV:}getetag"
        private const val QUOTE = "\""
        private const val PROPFIND_BODY =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<d:propfind xmlns:d="DAV:"><d:prop><d:getetag/></d:prop></d:propfind>"""
    }
}
