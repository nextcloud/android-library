/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.OkHttpMethodBase

/**
 * What the server reported about a file it stored.
 *
 * @param fileId numeric file id from the `OC-FileId` header, or `null` when the server did not send one
 * @param etag ETag of the new file version without quotes, or `null` when the server did not send one
 */
data class UploadedFile(
    val fileId: Long?,
    val etag: String?
) {
    internal companion object {
        private const val FILE_ID_HEADER = "OC-FileId"
        private const val OC_ETAG_HEADER = "OC-ETag"
        private const val ETAG_HEADER = "ETag"
        private const val QUOTE = "\""

        /** The `OC-FileId` header is the file id padded to eight digits followed by the instance id. */
        fun parseFileId(header: String?): Long? = header?.takeWhile { it.isDigit() }?.toLongOrNull()

        fun from(method: OkHttpMethodBase): UploadedFile =
            UploadedFile(
                fileId = parseFileId(method.getResponseHeader(FILE_ID_HEADER)),
                etag =
                    (method.getResponseHeader(OC_ETAG_HEADER) ?: method.getResponseHeader(ETAG_HEADER))
                        ?.removeSurrounding(QUOTE)
            )
    }
}
