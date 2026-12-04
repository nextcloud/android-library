/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import com.nextcloud.common.OkHttpMethodBase
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC

/** Runs a write without a response body; success when [isSuccess] accepts the status code. */
@Suppress("TooGenericExceptionCaught", "DEPRECATION")
internal fun NextcloudClient.write(
    method: OkHttpMethodBase,
    tag: String,
    isSuccess: (Int) -> Boolean
): RemoteOperationResult<Unit> =
    try {
        RemoteOperationResult(isSuccess(execute(method)), method)
    } catch (e: Exception) {
        RemoteOperationResult<Unit>(e).also { Log_OC.e(tag, "Request failed: " + it.logMessage, it.exception) }
    } finally {
        method.releaseConnection()
    }
