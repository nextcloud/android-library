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
 * Names or renames a person (`MOVE` of `faces/<name>` with `Overwrite: F`); success = 201. Another person has
 * [newName] already: 412; no person [name]: 404. Do not send names that are all digits: they look like an unnamed
 * person's id.
 */
class RenameRecognizePersonRemoteOperation(
    private val name: String,
    private val newName: String,
    private val apiKey: String?
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val method =
            MoveMethod(
                RecognizeDav.personUri(client, name),
                RecognizeDav.personUri(client, newName),
                overwrite = false
            ).withKey(apiKey)
        return client.write(method, TAG) { it == HttpStatus.SC_CREATED || it == HttpStatus.SC_NO_CONTENT }
    }

    companion object {
        private val TAG = RenameRecognizePersonRemoteOperation::class.java.simpleName
    }
}
