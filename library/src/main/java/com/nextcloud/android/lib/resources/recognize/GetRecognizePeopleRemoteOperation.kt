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
 * Lists the people the Recognize app found in the user's photos (`PROPFIND` Depth 1 on
 * `/remote.php/dav/recognize/<user>/faces/`), most faces first, with the cover the Photos web app shows. 404 without
 * Recognize; 403 without a valid [apiKey] (see [GetRecognizeApiKeyRemoteOperation]).
 *
 * @param apiKey the Recognize API key; `null` where the server does not need one
 */
class GetRecognizePeopleRemoteOperation(
    private val apiKey: String?
) : RemoteOperation<List<RecognizePerson>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<RecognizePerson>> {
        val method = PropFindMethod(RecognizeDav.facesUri(client), RecognizeDav.peoplePropFind(), 1).withKey(apiKey)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val people = method.getResponseBodyAsStream()?.use { RecognizeParser.people(it) }.orEmpty()
            RemoteOperationResult<List<RecognizePerson>>(true, method).apply { resultData = people }
        } catch (e: Exception) {
            RecognizeDav.failure(TAG, e)
        } finally {
            method.releaseConnection()
        }
    }

    companion object {
        private val TAG = GetRecognizePeopleRemoteOperation::class.java.simpleName
    }
}
