/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.android.lib.resources.recognize.RecognizeDav.withKey
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * The photos of a person (`PROPFIND` Depth 1 on `/remote.php/dav/recognize/<user>/faces/<name>`), or the faces that
 * belong to nobody (`unassigned-faces/`) when [person] is `null`: one [RecognizeFacePhoto] per face, with the
 * properties of a full photos SEARCH and the file's path. The server does not page. 404 for an unknown person.
 *
 * @param person [RecognizePerson.name], or `null` for the unassigned faces
 * @param apiKey the Recognize API key; `null` where the server does not need one
 */
class GetRecognizeFacePhotosRemoteOperation(
    private val person: String?,
    private val apiKey: String?
) : RemoteOperation<List<RecognizeFacePhoto>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<RecognizeFacePhoto>> {
        val method =
            PropFindMethod(RecognizeDav.containerUri(client, person), RecognizeDav.facePhotosPropFind(), 1)
                .withKey(apiKey)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val photos =
                method
                    .getResponseBodyAsStream()
                    ?.use { RecognizeParser.facePhotos(it, client.getUserIdPlain()) }
                    .orEmpty()
            RemoteOperationResult<List<RecognizeFacePhoto>>(true, method).apply { resultData = photos }
        } catch (e: Exception) {
            RecognizeDav.failure(TAG, e)
        } finally {
            method.releaseConnection()
        }
    }

    companion object {
        private val TAG = GetRecognizeFacePhotosRemoteOperation::class.java.simpleName
    }
}
