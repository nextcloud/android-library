/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.android.lib.resources.photos.albums.write
import com.nextcloud.android.lib.resources.recognize.RecognizeDav.withKey
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * "Not this person": takes a face from a person (`DELETE` of `faces/<name>/<detectionId>-<filename>`); success = 204,
 * 404 when the face is not the person's (any more). Recognize remembers it, so the face is not put back with the person
 * later. The photo itself stays.
 *
 * @param childName [RecognizeFacePhoto.childName]
 */
class RemoveFaceFromRecognizePersonRemoteOperation(
    private val person: String,
    private val childName: String,
    private val apiKey: String?
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
        client.write(DeleteMethod(RecognizeDav.faceUri(client, person, childName), false).withKey(apiKey), TAG) {
            it == HttpStatus.SC_NO_CONTENT
        }

    companion object {
        private val TAG = RemoveFaceFromRecognizePersonRemoteOperation::class.java.simpleName
    }
}
