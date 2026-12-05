/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MkColMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Creates a folder. An existing folder (405) counts as success.
 *
 * @param remotePath path relative to the user's files root, for example `/Photos/2026`
 * @param createParents also create missing parent folders; otherwise a missing parent fails with 409
 */
class CreateFolderRemoteOperation
    @JvmOverloads
    constructor(
        private val remotePath: String,
        private val createParents: Boolean = true
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
            try {
                create(client, remotePath.trimEnd('/'))
            } catch (e: Exception) {
                RemoteOperationResult<Unit>(e).also {
                    Log_OC.e(TAG, "Creating the folder failed: " + it.logMessage, it.exception)
                }
            }

        private fun create(
            client: NextcloudClient,
            path: String
        ): RemoteOperationResult<Unit> {
            val first = mkcol(client, path)
            val parent = path.substringBeforeLast('/', "")
            if (first.httpCode != HttpStatus.SC_CONFLICT || !createParents || parent.isEmpty()) return first
            val parentResult = create(client, parent)
            return if (parentResult.isSuccess) mkcol(client, path) else parentResult
        }

        private fun mkcol(
            client: NextcloudClient,
            path: String
        ): RemoteOperationResult<Unit> {
            val mkcol = MkColMethod(client.getFilesDavUri(path))
            return try {
                val status = client.execute(mkcol)
                val created = status == HttpStatus.SC_CREATED || status == HttpStatus.SC_METHOD_NOT_ALLOWED
                RemoteOperationResult(created, mkcol)
            } finally {
                mkcol.releaseConnection()
            }
        }

        companion object {
            private val TAG = CreateFolderRemoteOperation::class.java.simpleName
        }
    }
