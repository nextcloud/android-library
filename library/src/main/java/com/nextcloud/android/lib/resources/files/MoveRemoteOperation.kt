/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MoveMethod
import com.nextcloud.operations.addIfMatch
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Moves or renames a file or folder. The target's parent folder must exist (409 otherwise).
 *
 * @param sourcePath path relative to the user's files root
 * @param targetPath new path relative to the user's files root
 * @param etag if set, the server moves only when the source still has this ETag and answers 412 otherwise
 * @param overwrite replace an existing target; when `false` (default) an existing target fails the move with 412
 */
class MoveRemoteOperation
    @JvmOverloads
    constructor(
        private val sourcePath: String,
        private val targetPath: String,
        private val etag: String? = null,
        private val overwrite: Boolean = false
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val moveMethod =
                MoveMethod(client.getFilesDavUri(sourcePath), client.getFilesDavUri(targetPath), overwrite).apply {
                    addIfMatch(etag)
                }
            return try {
                val status = client.execute(moveMethod)
                RemoteOperationResult(status == HttpStatus.SC_CREATED || status == HttpStatus.SC_NO_CONTENT, moveMethod)
            } catch (e: Exception) {
                failure(e)
            } finally {
                moveMethod.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<Unit> =
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Move failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = MoveRemoteOperation::class.java.simpleName
        }
    }
