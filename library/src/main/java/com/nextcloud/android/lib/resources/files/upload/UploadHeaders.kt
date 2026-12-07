/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.OkHttpMethodBase

internal object UploadHeaders {
    const val MTIME = "X-OC-MTime"
    const val CTIME = "X-OC-CTime"
    const val TOTAL_LENGTH = "OC-Total-Length"
    const val DESTINATION = "Destination"
    const val IF_NONE_MATCH = "If-None-Match"
    const val ANY = "*"
    const val AUTO_MKCOL = "X-NC-WebDAV-Auto-Mkcol"
    const val AUTO_MKCOL_ON = "1"
}

/** Sets the modification and creation time (epoch seconds) the server stores for the file, when positive. */
internal fun OkHttpMethodBase.addFileTimes(
    modificationTime: Long?,
    creationTime: Long?
) {
    modificationTime?.takeIf { it > 0 }?.let { addRequestHeader(UploadHeaders.MTIME, it.toString()) }
    creationTime?.takeIf { it > 0 }?.let { addRequestHeader(UploadHeaders.CTIME, it.toString()) }
}

/** Makes the request fail with 412 when the target exists already. */
internal fun OkHttpMethodBase.addNoOverwrite() {
    addRequestHeader(UploadHeaders.IF_NONE_MATCH, UploadHeaders.ANY)
}
