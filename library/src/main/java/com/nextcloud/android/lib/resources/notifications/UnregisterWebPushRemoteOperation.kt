/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.notifications

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Removes the web push subscription of the client's app password ([WebPush]); this works also when the administrator
 * has turned web push off since. The result is true when a subscription was removed (202), false when there was none
 * (200).
 */
class UnregisterWebPushRemoteOperation : RemoteOperation<Boolean>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Boolean> =
        WebPush.execute(client, DeleteMethod(WebPush.url(client), true), TAG) { status, _ ->
            when (status) {
                HttpStatus.SC_ACCEPTED -> true
                HttpStatus.SC_OK -> false
                else -> null
            }
        }

    companion object {
        private val TAG = UnregisterWebPushRemoteOperation::class.java.simpleName
    }
}
