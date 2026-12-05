/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PutMethod
import com.nextcloud.operations.addIfMatch
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.RequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Uploads a file in one PUT request. For large files use the chunked upload ([CreateChunkedUploadRemoteOperation]).
 *
 * @param remotePath target path relative to the user's files root
 * @param body the file's content; its length should be known, so the server can check it
 * @param modificationTime modification time to store (epoch seconds, `X-OC-MTime`), for example the capture time
 * @param creationTime creation time to store (epoch seconds, `X-OC-CTime`)
 * @param overwrite replace an existing file; when `false` (default) an existing file fails the upload with 412
 * @param createParents create missing parent folders (`X-NC-WebDAV-Auto-Mkcol`, Nextcloud 33 and newer)
 * @param ifMatch replace the file only while it still has this ETag (`If-Match`), else fail with 412; for
 *   read-modify-write of small shared files. Implies [overwrite].
 */
@Suppress("LongParameterList")
class PutFileRemoteOperation
    @JvmOverloads
    constructor(
        private val remotePath: String,
        private val body: RequestBody,
        private val modificationTime: Long? = null,
        private val creationTime: Long? = null,
        private val overwrite: Boolean = false,
        private val createParents: Boolean = true,
        private val ifMatch: String? = null
    ) : RemoteOperation<UploadedFile>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<UploadedFile> {
            val putMethod =
                PutMethod(client.getFilesDavUri(remotePath), false, body).apply {
                    addFileTimes(modificationTime, creationTime)
                    if (ifMatch != null) {
                        addIfMatch(ifMatch)
                    } else if (!overwrite) {
                        addNoOverwrite()
                    }
                    if (createParents) addRequestHeader(UploadHeaders.AUTO_MKCOL, UploadHeaders.AUTO_MKCOL_ON)
                }
            return try {
                val status = client.execute(putMethod)
                val success = status == HttpStatus.SC_CREATED || status == HttpStatus.SC_NO_CONTENT
                RemoteOperationResult<UploadedFile>(success, putMethod).apply {
                    if (success) resultData = UploadedFile.from(putMethod)
                }
            } catch (e: Exception) {
                RemoteOperationResult<UploadedFile>(e).also {
                    Log_OC.e(TAG, "Upload failed: " + it.logMessage, it.exception)
                }
            } finally {
                putMethod.releaseConnection()
            }
        }

        companion object {
            private val TAG = PutFileRemoteOperation::class.java.simpleName
        }
    }
