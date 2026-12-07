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
 * WebDAV PROPPATCH method that uses OkHttp with new NextcloudClient
 */
class PropPatchMethod(
    uri: String,
    val body: RequestBody
) : OkHttpMethodBase(uri, false) {
    override fun applyType(temp: Request.Builder) {
        temp.method(METHOD, body)
    }

    private companion object {
        const val METHOD = "PROPPATCH"
    }
}
