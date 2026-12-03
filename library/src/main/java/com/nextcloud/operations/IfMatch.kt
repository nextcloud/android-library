/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.operations

import com.nextcloud.common.OkHttpMethodBase

private const val IF_MATCH_HEADER = "If-Match"
private const val QUOTE = "\""

/**
 * Makes the request fail with 412 unless the target still has [etag] (with or without quotes). Does nothing for
 * `null`.
 */
internal fun OkHttpMethodBase.addIfMatch(etag: String?) {
    etag?.let { addRequestHeader(IF_MATCH_HEADER, QUOTE + it.removeSurrounding(QUOTE) + QUOTE) }
}
