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
import com.nextcloud.operations.MkColMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Creates a person without faces (`MKCOL` of `faces/<name>`), to move faces to; success = 201. The name is taken:
 * 405; all digits: 403. A person without faces does not show in the people list.
 */
class CreateRecognizePersonRemoteOperation(
    private val name: String,
    private val apiKey: String?
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
        client.write(MkColMethod(RecognizeDav.personUri(client, name)).withKey(apiKey), TAG) {
            it == HttpStatus.SC_CREATED
        }

    companion object {
        private val TAG = CreateRecognizePersonRemoteOperation::class.java.simpleName
    }
}
