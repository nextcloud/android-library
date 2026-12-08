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
import com.nextcloud.operations.MoveMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Gives a face to another person (`MOVE` of the face to `faces/<to>/<childName>`): from a person, or from the
 * unassigned faces when [from] is `null`; success = 201. The person [to] must exist (409 otherwise; create it with
 * [CreateRecognizePersonRemoteOperation]); 404 when the face is not there. Merging two people is moving every face of
 * one to the other, then deleting it.
 *
 * @param childName [RecognizeFacePhoto.childName]
 */
class MoveRecognizeFaceRemoteOperation(
    private val childName: String,
    private val from: String?,
    private val to: String,
    private val apiKey: String?
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val method =
            MoveMethod(
                RecognizeDav.faceUri(client, from, childName),
                RecognizeDav.faceUri(client, to, childName),
                overwrite = false
            ).withKey(apiKey)
        return client.write(method, TAG) { it == HttpStatus.SC_CREATED || it == HttpStatus.SC_NO_CONTENT }
    }

    companion object {
        private val TAG = MoveRecognizeFaceRemoteOperation::class.java.simpleName
    }
}
