/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.operations

import com.nextcloud.common.OkHttpMethodBase
import okhttp3.Request

/**
 * WebDAV COPY method that uses OkHttp with new NextcloudClient
 *
 * @param destination absolute, URL-encoded URI of the target
 * @param overwrite replace an existing target; when `false` the server answers 412 if the target exists
 */
class CopyMethod(
    uri: String,
    destination: String,
    overwrite: Boolean
) : OkHttpMethodBase(uri, false) {
    init {
        addRequestHeader(DESTINATION_HEADER, destination)
        addRequestHeader(OVERWRITE_HEADER, if (overwrite) OVERWRITE_TRUE else OVERWRITE_FALSE)
    }

    override fun applyType(temp: Request.Builder) {
        temp.method(METHOD, null)
    }

    private companion object {
        const val METHOD = "COPY"
        const val DESTINATION_HEADER = "Destination"
        const val OVERWRITE_HEADER = "Overwrite"
        const val OVERWRITE_TRUE = "T"
        const val OVERWRITE_FALSE = "F"
    }
}
