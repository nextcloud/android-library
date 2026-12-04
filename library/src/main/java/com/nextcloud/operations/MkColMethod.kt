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
 * WebDAV MKCOL method that uses OkHttp with new NextcloudClient
 */
class MkColMethod(
    uri: String
) : OkHttpMethodBase(uri, false) {
    override fun applyType(temp: Request.Builder) {
        temp.method(METHOD, null)
    }

    private companion object {
        const val METHOD = "MKCOL"
    }
}
