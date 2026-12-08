/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.notifications

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * The server's VAPID public key for web push ([WebPush]): uncompressed P-256, base64url encoded, as a push service
 * (for example a UnifiedPush distributor) wants it to accept the server's pushes.
 */
class GetWebPushVapidKeyRemoteOperation : RemoteOperation<String>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<String> =
        WebPush.execute(client, GetMethod(WebPush.url(client, "/vapid"), true), TAG) { status, body ->
            if (status == HttpStatus.SC_OK) {
                WebPush
                    .data(body)
                    ?.get("vapid")
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
                    ?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
        }

    companion object {
        private val TAG = GetWebPushVapidKeyRemoteOperation::class.java.simpleName
    }
}
