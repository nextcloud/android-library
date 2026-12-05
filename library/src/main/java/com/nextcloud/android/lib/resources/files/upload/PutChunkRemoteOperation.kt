/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PutMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.RequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Uploads one chunk of a chunked upload ([ChunkedUpload]); uploading a number again replaces that chunk.
 *
 * @param number chunk number, from [ChunkedUpload.FIRST_CHUNK] to [ChunkedUpload.LAST_CHUNK], in file order
 * @param remotePath the target path the upload was created with
 * @param totalLength size of the whole file, so the server can check it before it is assembled
 */
class PutChunkRemoteOperation(
    private val uploadId: String,
    private val number: Int,
    private val body: RequestBody,
    private val remotePath: String,
    private val totalLength: Long
) : RemoteOperation<Unit>() {
    init {
        require(number in ChunkedUpload.FIRST_CHUNK..ChunkedUpload.LAST_CHUNK) { "Invalid chunk number $number" }
    }

    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val put =
            PutMethod("${ChunkedUpload.folderUri(client, uploadId)}/$number", false, body).apply {
                addRequestHeader(UploadHeaders.DESTINATION, client.getFilesDavUri(remotePath))
                addRequestHeader(UploadHeaders.TOTAL_LENGTH, totalLength.toString())
            }
        return try {
            val status = client.execute(put)
            RemoteOperationResult(status == HttpStatus.SC_CREATED || status == HttpStatus.SC_NO_CONTENT, put)
        } catch (e: Exception) {
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Chunk upload failed: " + it.logMessage, it.exception)
            }
        } finally {
            put.releaseConnection()
        }
    }

    companion object {
        private val TAG = PutChunkRemoteOperation::class.java.simpleName
    }
}
