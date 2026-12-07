/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.owncloud.android.lib.common.network.WebdavUtils
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.SEPARATOR
import org.apache.commons.httpclient.HttpStatus

/**
 * Deletes an item of the user's trash bin for good (DELETE on `/remote.php/dav/trashbin/<user>/trash/<name>`). Works
 * with SSO clients. To empty the whole trash bin, use `EmptyTrashbinRemoteOperation`.
 *
 * @param trashName the item's name in the trash bin ([TrashbinItem.trashName]), e.g. `IMG_1.jpg.d1700000000`
 */
class DeleteTrashbinItemRemoteOperation(
    private val trashName: String
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val uri =
            client.davUri.toString() + TRASHBIN + SEPARATOR + client.getUserIdEncoded() + TRASH +
                WebdavUtils.encodePath(SEPARATOR + trashName)
        val deleteMethod = DeleteMethod(uri, false)
        return try {
            val status = client.execute(deleteMethod)
            RemoteOperationResult(status == HttpStatus.SC_NO_CONTENT, deleteMethod)
        } catch (e: Exception) {
            failure(e)
        } finally {
            deleteMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<Unit> =
        RemoteOperationResult<Unit>(e).also {
            Log_OC.e(TAG, "Deleting from the trash bin failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = DeleteTrashbinItemRemoteOperation::class.java.simpleName
        private const val TRASHBIN = "/trashbin"
        private const val TRASH = "/trash"
    }
}
