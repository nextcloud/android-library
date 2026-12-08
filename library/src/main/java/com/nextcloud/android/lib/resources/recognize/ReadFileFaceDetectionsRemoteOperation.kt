/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * The faces Recognize found in one of the user's files (`nc:face-detections` on `/remote.php/dav/files/<user>/<path>`).
 * This needs no Recognize API key. Without Recognize the list is empty. Faces that belong to nobody are included; see
 * [RecognizeFaceDetection.clusterId].
 *
 * @param remotePath the file's path relative to the user's files root, starting with `/`
 */
class ReadFileFaceDetectionsRemoteOperation(
    private val remotePath: String
) : RemoteOperation<List<RecognizeFaceDetection>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<RecognizeFaceDetection>> {
        val method = PropFindMethod(client.getFilesDavUri(remotePath), RecognizeDav.detectionsPropFind(), 0)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val detections = method.getResponseBodyAsStream()?.use { RecognizeParser.detections(it) }.orEmpty()
            RemoteOperationResult<List<RecognizeFaceDetection>>(true, method).apply { resultData = detections }
        } catch (e: Exception) {
            RecognizeDav.failure(TAG, e)
        } finally {
            method.releaseConnection()
        }
    }

    companion object {
        private val TAG = ReadFileFaceDetectionsRemoteOperation::class.java.simpleName
    }
}
