/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Takes a system tag from a file (DELETE on `/remote.php/dav/systemtags-relations/files/<fileId>/<tagId>`). A file
 * without the tag (404) counts as success, so the operation can be sent again. Fails with 403 when the user may not
 * take the tag or may not change the file. Works with SSO clients.
 */
class UnassignSystemTagRemoteOperation(
    private val fileId: Long,
    private val tagId: Long
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val uri = client.davUri.toString() + SystemTagDav.RELATIONS + fileId + "/" + tagId
        val method = DeleteMethod(uri, false)
        return try {
            val status = client.execute(method)
            RemoteOperationResult(status == HttpStatus.SC_NO_CONTENT || status == HttpStatus.SC_NOT_FOUND, method)
        } catch (e: Exception) {
            SystemTagDav.failure(e)
        } finally {
            method.releaseConnection()
        }
    }
}
