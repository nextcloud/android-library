/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PutMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import okhttp3.RequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Gives a file a system tag (PUT on `/remote.php/dav/systemtags-relations/files/<fileId>/<tagId>`). A file that has
 * the tag already (409) counts as success, so the operation can be sent again. Fails with 403 when the user may not
 * give the tag or may not change the file, and with 412 when the tag does not exist. Works with SSO clients.
 */
class AssignSystemTagRemoteOperation(
    private val fileId: Long,
    private val tagId: Long
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val uri = client.davUri.toString() + SystemTagDav.RELATIONS + fileId + "/" + tagId
        val method = PutMethod(uri, false, RequestBody.EMPTY)
        return try {
            val status = client.execute(method)
            RemoteOperationResult(status == HttpStatus.SC_CREATED || status == HttpStatus.SC_CONFLICT, method)
        } catch (e: Exception) {
            SystemTagDav.failure(e)
        } finally {
            method.releaseConnection()
        }
    }
}
