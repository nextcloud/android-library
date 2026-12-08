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
 * Deletes a person (`DELETE` of `faces/<name>`); success = 204, 404 when there is none. The photos stay; their faces
 * then belong to nobody.
 */
class DeleteRecognizePersonRemoteOperation(
    private val name: String,
    private val apiKey: String?
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
        client.write(DeleteMethod(RecognizeDav.personUri(client, name), false).withKey(apiKey), TAG) {
            it == HttpStatus.SC_NO_CONTENT
        }

    companion object {
        private val TAG = DeleteRecognizePersonRemoteOperation::class.java.simpleName
    }
}
