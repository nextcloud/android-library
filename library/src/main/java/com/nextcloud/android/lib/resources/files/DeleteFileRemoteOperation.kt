/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.nextcloud.operations.addIfMatch
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Deletes a file or folder. With the Deleted files app enabled (the default) the server moves it to the trash bin, from
 * where [RestoreTrashbinItemRemoteOperation] can restore it.
 *
 * @param remotePath path relative to the user's files root
 * @param etag if set, the server deletes only when the file still has this ETag and answers 412 otherwise
 */
class DeleteFileRemoteOperation
    @JvmOverloads
    constructor(
        private val remotePath: String,
        private val etag: String? = null
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val deleteMethod = DeleteMethod(client.getFilesDavUri(remotePath), false).apply { addIfMatch(etag) }
            return try {
                val status = client.execute(deleteMethod)
                RemoteOperationResult(status == HttpStatus.SC_NO_CONTENT, deleteMethod)
            } catch (e: Exception) {
                failure(e)
            } finally {
                deleteMethod.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<Unit> =
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Delete failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = DeleteFileRemoteOperation::class.java.simpleName
        }
    }
