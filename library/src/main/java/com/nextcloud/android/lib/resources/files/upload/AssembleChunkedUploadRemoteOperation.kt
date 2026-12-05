/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MoveMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Assembles a chunked upload ([ChunkedUpload]) into its target. The server removes the upload folder afterwards.
 * Large files take the server a while: use a client with a long read timeout
 * ([NextcloudClient.withSessionTimeOut]).
 *
 * @param remotePath target path relative to the user's files root; it may differ from the one the upload was created
 *   with, for example to pick another name after a 412
 * @param totalLength size of the whole file
 * @param modificationTime modification time to store (epoch seconds, `X-OC-MTime`)
 * @param creationTime creation time to store (epoch seconds, `X-OC-CTime`)
 * @param overwrite replace an existing file; when `false` (default) an existing file fails with 412 and the chunks
 *   stay, so the upload can be assembled under another name
 */
@Suppress("LongParameterList")
class AssembleChunkedUploadRemoteOperation
    @JvmOverloads
    constructor(
        private val uploadId: String,
        private val remotePath: String,
        private val totalLength: Long,
        private val modificationTime: Long? = null,
        private val creationTime: Long? = null,
        private val overwrite: Boolean = false
    ) : RemoteOperation<UploadedFile>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<UploadedFile> {
            val move =
                MoveMethod(
                    "${ChunkedUpload.folderUri(client, uploadId)}/$ASSEMBLED_FILE",
                    client.getFilesDavUri(remotePath),
                    overwrite
                ).apply {
                    addRequestHeader(UploadHeaders.TOTAL_LENGTH, totalLength.toString())
                    addFileTimes(modificationTime, creationTime)
                }
            return try {
                val status = client.execute(move)
                val success = status == HttpStatus.SC_CREATED || status == HttpStatus.SC_NO_CONTENT
                RemoteOperationResult<UploadedFile>(success, move).apply {
                    if (success) resultData = UploadedFile.from(move)
                }
            } catch (e: Exception) {
                RemoteOperationResult<UploadedFile>(e).also {
                    Log_OC.e(TAG, "Assembling the upload failed: " + it.logMessage, it.exception)
                }
            } finally {
                move.releaseConnection()
            }
        }

        companion object {
            private val TAG = AssembleChunkedUploadRemoteOperation::class.java.simpleName
            private const val ASSEMBLED_FILE = ".file"
        }
    }
