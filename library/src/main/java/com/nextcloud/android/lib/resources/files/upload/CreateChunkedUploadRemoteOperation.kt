/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MkColMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Creates the upload folder of a chunked upload ([ChunkedUpload]). An existing folder (405) counts as success, so an
 * interrupted upload can call it again.
 *
 * @param uploadId name of the upload folder, unique per upload (letters, digits, `-` and `_`)
 * @param remotePath target path relative to the user's files root
 */
class CreateChunkedUploadRemoteOperation(
    private val uploadId: String,
    private val remotePath: String
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val mkcol =
            MkColMethod(ChunkedUpload.folderUri(client, uploadId)).apply {
                addRequestHeader(UploadHeaders.DESTINATION, client.getFilesDavUri(remotePath))
            }
        return try {
            val status = client.execute(mkcol)
            RemoteOperationResult(status == HttpStatus.SC_CREATED || status == HttpStatus.SC_METHOD_NOT_ALLOWED, mkcol)
        } catch (e: Exception) {
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Creating the upload folder failed: " + it.logMessage, it.exception)
            }
        } finally {
            mkcol.releaseConnection()
        }
    }

    companion object {
        private val TAG = CreateChunkedUploadRemoteOperation::class.java.simpleName
    }
}
