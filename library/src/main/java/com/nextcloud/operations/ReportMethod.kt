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

/** A WebDAV REPORT, e.g. `oc:filter-files` on a user's files. */
class ReportMethod(
    uri: String,
    val body: RequestBody
) : OkHttpMethodBase(uri, false) {
    override fun applyType(temp: Request.Builder) {
        temp.method(METHOD, body)
    }

    private companion object {
        const val METHOD = "REPORT"
    }
}
