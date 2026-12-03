/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login

import com.nextcloud.android.lib.resources.login.model.LoginFlowV2Credentials
import com.nextcloud.android.lib.resources.login.model.LoginFlowV2PollResult
import com.nextcloud.android.lib.resources.login.model.LoginFlowV2Session
import com.nextcloud.common.PlainClient
import com.nextcloud.operations.PostMethod
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.ocsJson
import okhttp3.FormBody
import org.apache.commons.httpclient.HttpStatus

// Polls once; the caller decides how often to repeat it until the result is no longer Pending.
class PollLoginFlowV2RemoteOperation(
    private val pollEndpoint: String,
    private val pollToken: String
) {
    constructor(session: LoginFlowV2Session) : this(session.pollEndpoint, session.pollToken)

    @Suppress("TooGenericExceptionCaught")
    fun execute(client: PlainClient): RemoteOperationResult<LoginFlowV2PollResult> {
        val body = FormBody.Builder().add(TOKEN, pollToken).build()
        val postMethod = PostMethod(pollEndpoint, false, body)
        return try {
            when (val status = client.execute(postMethod)) {
                HttpStatus.SC_OK -> {
                    val credentials =
                        ocsJson.decodeFromString<LoginFlowV2Credentials>(postMethod.getResponseBodyAsString())
                    success(postMethod, LoginFlowV2PollResult.Granted(credentials))
                }

                // the server answers 404 until the user has granted access in the browser
                HttpStatus.SC_NOT_FOUND -> {
                    success(postMethod, LoginFlowV2PollResult.Pending)
                }

                else -> {
                    Log_OC.e(TAG, "Poll login flow v2 failed with status code: $status")
                    RemoteOperationResult(false, postMethod)
                }
            }
        } catch (e: Exception) {
            failure(e)
        } finally {
            postMethod.releaseConnection()
        }
    }

    private fun success(
        postMethod: PostMethod,
        data: LoginFlowV2PollResult
    ): RemoteOperationResult<LoginFlowV2PollResult> =
        RemoteOperationResult<LoginFlowV2PollResult>(true, postMethod).apply { resultData = data }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<LoginFlowV2PollResult> =
        RemoteOperationResult<LoginFlowV2PollResult>(e).also {
            Log_OC.e(TAG, "Poll login flow v2 failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = PollLoginFlowV2RemoteOperation::class.java.simpleName
        private const val TOKEN = "token"
    }
}
