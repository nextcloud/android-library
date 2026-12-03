/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MoveMethod
import com.owncloud.android.lib.common.network.WebdavUtils
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.SEPARATOR
import org.apache.commons.httpclient.HttpStatus

/**
 * Restores an item from the trash bin to its original location (MOVE into `trashbin/<user>/restore`).
 *
 * @param trashbinPath path of the item below the user's trash, i.e. its name there such as `IMG_1.jpg.d1700000000`
 *   (`TrashbinFile.remotePath`)
 */
class RestoreTrashbinItemRemoteOperation(
    private val trashbinPath: String
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val trashbinUri = client.davUri.toString() + TRASHBIN + SEPARATOR + client.getUserIdEncoded()
        val path = WebdavUtils.encodePath(trashbinPath)
        val moveMethod = MoveMethod(trashbinUri + TRASH + path, trashbinUri + RESTORE + path, true)
        return try {
            val status = client.execute(moveMethod)
            RemoteOperationResult(status == HttpStatus.SC_CREATED || status == HttpStatus.SC_NO_CONTENT, moveMethod)
        } catch (e: Exception) {
            failure(e)
        } finally {
            moveMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<Unit> =
        RemoteOperationResult<Unit>(e).also {
            Log_OC.e(TAG, "Restore from trash bin failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = RestoreTrashbinItemRemoteOperation::class.java.simpleName
        private const val TRASHBIN = "/trashbin"
        private const val TRASH = "/trash"
        private const val RESTORE = "/restore"
    }
}
