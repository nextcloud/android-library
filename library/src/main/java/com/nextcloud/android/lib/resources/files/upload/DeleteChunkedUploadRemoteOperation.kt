/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Cancels a chunked upload ([ChunkedUpload]): removes its upload folder and chunks. A missing folder counts as done.
 */
class DeleteChunkedUploadRemoteOperation(
    private val uploadId: String
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val delete = DeleteMethod(ChunkedUpload.folderUri(client, uploadId), false)
        return try {
            val status = client.execute(delete)
            RemoteOperationResult(status == HttpStatus.SC_NO_CONTENT || status == HttpStatus.SC_NOT_FOUND, delete)
        } catch (e: Exception) {
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Deleting the upload folder failed: " + it.logMessage, it.exception)
            }
        } finally {
            delete.releaseConnection()
        }
    }

    companion object {
        private val TAG = DeleteChunkedUploadRemoteOperation::class.java.simpleName
    }
}
