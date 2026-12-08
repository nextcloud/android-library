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
 * Registers a web push subscription for the app password of the client ([WebPush]); one per app password, a new one
 * replaces the old. [endpoint] is the push service's URL (https), [uaPublicKey] the subscription's P-256 public key and
 * [auth] its 16-byte secret (both base64url, RFC 8291), [appTypes] the apps whose notifications are pushed
 * (comma-separated, `all`, or `all,-spreed` to leave one out).
 *
 * The result is [WebPushRegistration.ACTIVATION_PENDING] when the server now pushes an activation token to the
 * endpoint, which [ActivateWebPushRemoteOperation] sends back, and [WebPushRegistration.ACTIVE] when the same
 * subscription was active already (only the app types changed). A failure carries the server's reason in
 * [RemoteOperationResult.getMessage] (`WEBPUSH_DISABLED` with 403, `INVALID_ENDPOINT` and others with 400).
 */
class RegisterWebPushRemoteOperation(
    private val endpoint: String,
    private val uaPublicKey: String,
    private val auth: String,
    private val appTypes: String = ALL
) : RemoteOperation<WebPushRegistration>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<WebPushRegistration> {
        val body =
            JSONRequestBody("endpoint", endpoint).apply {
                put("uaPublicKey", uaPublicKey)
                put("auth", auth)
                put("appTypes", appTypes)
            }
        return WebPush.execute(client, PostMethod(WebPush.url(client), true, body.get()), TAG) { status, _ ->
            when (status) {
                HttpStatus.SC_CREATED -> WebPushRegistration.ACTIVATION_PENDING
                HttpStatus.SC_OK -> WebPushRegistration.ACTIVE
                else -> null
            }
        }
    }

    companion object {
        /** Every app's notifications. */
        const val ALL = "all"
        private val TAG = RegisterWebPushRemoteOperation::class.java.simpleName
    }
}

/** What [RegisterWebPushRemoteOperation] did. */
enum class WebPushRegistration {
    /** A new subscription: the server pushes an activation token, see [ActivateWebPushRemoteOperation]. */
    ACTIVATION_PENDING,

    /** The subscription was active already; only its app types were updated. */
    ACTIVE
}
