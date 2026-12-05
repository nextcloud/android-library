/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * A small file's content and ETag, for example a JSON file several clients share and change with read-modify-write
 * (write it back with `PutFileRemoteOperation(ifMatch = etag)`).
 *
 * @param etag ETag of the version read, without quotes; `null` when the server did not send one
 */
class FileContent(
    val data: ByteArray,
    val etag: String?
)

/**
 * Reads a small file into memory. A missing file fails with 404 ([ResultCode.FILE_NOT_FOUND]); a file larger than
 * [maxBytes] fails with [ResultCode.OUT_OF_MEMORY] without being read to the end.
 *
 * @param remotePath path relative to the user's files root
 */
class GetFileContentRemoteOperation
    @JvmOverloads
    constructor(
        private val remotePath: String,
        private val maxBytes: Int = DEFAULT_MAX_BYTES
    ) : RemoteOperation<FileContent>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<FileContent> {
            val get = GetMethod(client.getFilesDavUri(remotePath), false)
            return try {
                if (client.execute(get) == HttpStatus.SC_OK) content(get) else RemoteOperationResult(false, get)
            } catch (e: Exception) {
                RemoteOperationResult<FileContent>(e).also {
                    Log_OC.e(TAG, "Reading $remotePath failed: " + it.logMessage, it.exception)
                }
            } finally {
                get.releaseConnection()
            }
        }

        private fun content(get: GetMethod): RemoteOperationResult<FileContent> {
            val data =
                get.getResponseBodyAsStream()?.use { read(it) }
                    ?: return RemoteOperationResult(ResultCode.OUT_OF_MEMORY)
            val etag = etag(get.getResponseHeader(OC_ETAG) ?: get.getResponseHeader(ETAG))
            return RemoteOperationResult<FileContent>(true, get).apply { resultData = FileContent(data, etag) }
        }

        /** The stream's bytes, or `null` when there are more than [maxBytes]. */
        private fun read(input: InputStream): ByteArray? {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) return out.toByteArray()
                if (out.size() + count > maxBytes) return null
                out.write(buffer, 0, count)
            }
        }

        private fun etag(header: String?): String? = header?.removePrefix(WEAK)?.removeSurrounding(QUOTE)

        companion object {
            private val TAG = GetFileContentRemoteOperation::class.java.simpleName
            const val DEFAULT_MAX_BYTES = 4 * 1024 * 1024
            private const val BUFFER_SIZE = 8192
            private const val OC_ETAG = "OC-ETag"
            private const val ETAG = "ETag"
            private const val WEAK = "W/"
            private const val QUOTE = "\""
        }
    }
