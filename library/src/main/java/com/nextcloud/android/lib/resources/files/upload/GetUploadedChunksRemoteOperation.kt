/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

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
 * Lists the chunks the server has of a chunked upload ([ChunkedUpload]), sorted by number, to resume it. A missing
 * upload folder answers 404: the server removed it, and the upload has to start again.
 */
class GetUploadedChunksRemoteOperation(
    private val uploadId: String
) : RemoteOperation<List<UploadedChunk>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<UploadedChunk>> {
        val propfind = PropFindMethod(ChunkedUpload.folderUri(client, uploadId), BODY.toRequestBody(XML), 1)
        return try {
            val status = client.execute(propfind)
            val success = status == HttpStatus.SC_MULTI_STATUS
            RemoteOperationResult<List<UploadedChunk>>(success, propfind).apply {
                if (success) {
                    resultData = parse(propfind.getResponseBodyAsStream() ?: return@apply)
                }
            }
        } catch (e: Exception) {
            RemoteOperationResult<List<UploadedChunk>>(e).also {
                Log_OC.e(TAG, "Listing the uploaded chunks failed: " + it.logMessage, it.exception)
            }
        } finally {
            propfind.releaseConnection()
        }
    }

    companion object {
        private val TAG = GetUploadedChunksRemoteOperation::class.java.simpleName
        private val XML = "application/xml; charset=utf-8".toMediaType()
        private const val CONTENT_LENGTH = "{DAV:}getcontentlength"
        private const val BODY =
            """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop>""" +
                """<d:getcontentlength/><d:resourcetype/></d:prop></d:propfind>"""

        /** Chunks in a PROPFIND answer: entries whose name is a number, without the folder itself. */
        internal fun parse(input: java.io.InputStream): List<UploadedChunk> =
            DavMultiStatusParser
                .parse(input)
                .mapNotNull { response ->
                    val number =
                        response.href
                            .trimEnd('/')
                            .substringAfterLast('/')
                            .toIntOrNull()
                    val size = response.text(CONTENT_LENGTH)?.toLongOrNull()
                    if (number != null && size != null && !response.href.endsWith("/")) {
                        UploadedChunk(number, size)
                    } else {
                        null
                    }
                }.sortedBy { it.number }
    }
}
