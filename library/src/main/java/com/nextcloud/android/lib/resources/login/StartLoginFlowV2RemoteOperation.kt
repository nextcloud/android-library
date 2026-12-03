/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login

import com.nextcloud.android.lib.resources.login.model.LoginFlowV2Response
import com.nextcloud.android.lib.resources.login.model.LoginFlowV2Session
import com.nextcloud.common.PlainClient
import com.nextcloud.operations.PostMethod
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.SEPARATOR
import com.owncloud.android.lib.ocs.ocsJson
import okhttp3.FormBody
import org.apache.commons.httpclient.HttpStatus

// There is no account yet, so this runs on the unauthenticated PlainClient instead of a NextcloudClient.
// The User-Agent sent is the one configured via OwnCloudClientManagerFactory.setUserAgent; the server shows it
// as the name of the app password it creates.
class StartLoginFlowV2RemoteOperation(
    private val serverUrl: String
) {
    @Suppress("TooGenericExceptionCaught")
    fun execute(client: PlainClient): RemoteOperationResult<LoginFlowV2Session> {
        val postMethod = PostMethod(serverUrl.removeSuffix(SEPARATOR) + ENDPOINT, false, FormBody.Builder().build())
        return try {
            val status = client.execute(postMethod)
            if (status != HttpStatus.SC_OK) {
                Log_OC.e(TAG, "Start login flow v2 failed with status code: $status")
                return RemoteOperationResult(false, postMethod)
            }
            val data =
                ocsJson
                    .decodeFromString<LoginFlowV2Response>(postMethod.getResponseBodyAsString())
                    .toSession()
            RemoteOperationResult<LoginFlowV2Session>(true, postMethod).apply { resultData = data }
        } catch (e: Exception) {
            failure(e)
        } finally {
            postMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<LoginFlowV2Session> =
        RemoteOperationResult<LoginFlowV2Session>(e).also {
            Log_OC.e(TAG, "Start login flow v2 failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = StartLoginFlowV2RemoteOperation::class.java.simpleName
        private const val ENDPOINT = "/index.php/login/v2"
    }
}
