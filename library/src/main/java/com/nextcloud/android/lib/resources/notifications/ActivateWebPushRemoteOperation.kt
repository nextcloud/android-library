/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.notifications

import com.nextcloud.common.JSONRequestBody
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PostMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Activates the web push subscription of the client's app password with the [activationToken] the server pushed after
 * [RegisterWebPushRemoteOperation] (the payload `{"activationToken": "…"}`). Succeeds when the subscription is active
 * (202, or 200 when it was already); fails with `INVALID_ACTIVATION_TOKEN` (400) or `NO_PUSH_SUBSCRIPTION` (404) in
 * [RemoteOperationResult.getMessage].
 */
class ActivateWebPushRemoteOperation(
    private val activationToken: String
) : RemoteOperation<Boolean>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Boolean> {
        val body = JSONRequestBody("activationToken", activationToken).get()
        return WebPush.execute(client, PostMethod(WebPush.url(client, "/activate"), true, body), TAG) { status, _ ->
            (status == HttpStatus.SC_ACCEPTED || status == HttpStatus.SC_OK).takeIf { it }
        }
    }

    companion object {
        private val TAG = ActivateWebPushRemoteOperation::class.java.simpleName
    }
}
