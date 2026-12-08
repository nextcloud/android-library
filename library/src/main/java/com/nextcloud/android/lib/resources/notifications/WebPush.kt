/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.notifications

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.common.OkHttpMethodBase
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC

/**
 * Web push of the notifications app (Nextcloud 34+, `docs/webpush-v2.md` of nextcloud/notifications): the server
 * sends notifications straight to a Web Push endpoint (RFC 8030, encrypted with RFC 8291, signed with VAPID), for
 * example a UnifiedPush distributor, without the Nextcloud push proxy. Available when the capability
 * `notifications.push` contains [CAPABILITY].
 */
object WebPush {
    /** In `notifications.push` of the capabilities when the administrator has web push on. */
    const val CAPABILITY = "webpush"

    internal const val ROUTE = "/ocs/v2.php/apps/notifications/api/v2/webpush"

    internal fun url(
        client: NextcloudClient,
        path: String = ""
    ): String = client.baseUri.toString() + ROUTE + path + "?format=json"

    /** `ocs.data` of an OCS answer, or null when the body is not one. */
    internal fun data(body: String): JsonObject? =
        try {
            JsonParser
                .parseString(body)
                .asJsonObject
                .getAsJsonObject("ocs")
                ?.get("data")
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
        } catch (
            @Suppress("TooGenericExceptionCaught") e: RuntimeException
        ) {
            Log_OC.e(WebPush::class.java.simpleName, "Not an OCS answer", e)
            null
        }

    /** The `message` of an OCS error answer (for example `WEBPUSH_DISABLED`), or null. */
    internal fun message(body: String): String? = data(body)?.get("message")?.takeIf { it.isJsonPrimitive }?.asString

    /** Runs [method] and answers with [map] of its status and body; failures keep the server's error message. */
    @Suppress("TooGenericExceptionCaught")
    internal fun <T> execute(
        client: NextcloudClient,
        method: OkHttpMethodBase,
        tag: String,
        map: (status: Int, body: String) -> T?
    ): RemoteOperationResult<T> =
        try {
            // Not client.execute: these routes answer 400 for wrong input, which must not drop a client certificate.
            val status = method.execute(client)
            val body = method.getResponseBodyAsString()
            val value = map(status, body)
            if (value != null) {
                RemoteOperationResult<T>(true, method).apply { resultData = value }
            } else {
                RemoteOperationResult<T>(false, method).apply { message = message(body) }
            }
        } catch (e: Exception) {
            @Suppress("DEPRECATION")
            RemoteOperationResult<T>(e).also { Log_OC.e(tag, "Web push request failed: " + it.logMessage, e) }
        } finally {
            method.releaseConnection()
        }
}
