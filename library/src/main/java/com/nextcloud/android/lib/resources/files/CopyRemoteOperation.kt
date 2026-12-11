/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.CopyMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Copies a file or folder (WebDAV `COPY`). The target's parent folder must exist (409 otherwise).
 *
 * @param sourcePath path relative to the user's files root
 * @param targetPath path of the copy relative to the user's files root
 * @param overwrite replace an existing target; when `false` (default) an existing target fails the copy with 412
 */
class CopyRemoteOperation
    @JvmOverloads
    constructor(
        private val sourcePath: String,
        private val targetPath: String,
        private val overwrite: Boolean = false
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val copyMethod = CopyMethod(client.getFilesDavUri(sourcePath), client.getFilesDavUri(targetPath), overwrite)
            return try {
                val status = client.execute(copyMethod)
                RemoteOperationResult(status == HttpStatus.SC_CREATED || status == HttpStatus.SC_NO_CONTENT, copyMethod)
            } catch (e: Exception) {
                failure(e)
            } finally {
                copyMethod.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<Unit> =
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Copy failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = CopyRemoteOperation::class.java.simpleName
        }
    }
