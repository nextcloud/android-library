/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.operations

import com.nextcloud.common.OkHttpMethodBase
import okhttp3.Request
import okhttp3.RequestBody

/**
 * WebDAV PROPFIND method that uses OkHttp with new NextcloudClient.
 * Nextcloud accepts a depth of 0 or 1 only.
 */
class PropFindMethod(
    uri: String,
    val body: RequestBody,
    depth: Int
) : OkHttpMethodBase(uri, false) {
    init {
        addRequestHeader(DEPTH_HEADER, depth.toString())
    }

    override fun applyType(temp: Request.Builder) {
        temp.method(METHOD, body)
    }

    private companion object {
        const val METHOD = "PROPFIND"
        const val DEPTH_HEADER = "Depth"
    }
}
