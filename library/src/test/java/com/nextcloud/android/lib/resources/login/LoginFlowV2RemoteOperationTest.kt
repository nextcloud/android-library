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
import com.nextcloud.common.OkHttpMethodBase
import com.nextcloud.common.PlainClient
import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import com.owncloud.android.lib.common.OwnCloudClientManagerFactory
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginFlowV2RemoteOperationTest {
    private val requests = mutableListOf<Request>()

    private fun clientRespondingWith(
        code: Int,
        body: String = ""
    ): PlainClient {
        val okHttpClient =
            OkHttpClient
                .Builder()
                .addInterceptor { chain ->
                    requests.add(chain.request())
                    Response
                        .Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("")
                        .body(body.toResponseBody())
                        .build()
                }.build()
        return mock<PlainClient>().also {
            whenever(it.client).thenReturn(okHttpClient)
            whenever(it.execute(any<OkHttpMethodBase>())).thenCallRealMethod()
        }
    }

    private fun Request.bodyAsString(): String = Buffer().also { body!!.writeTo(it) }.readUtf8()

    @Test
    fun startPostsToLoginV2AndReturnsSession() {
        val client =
            clientRespondingWith(
                200,
                """{"poll":{"token":"abc","endpoint":"https://cloud.example.com/login/v2/poll"},""" +
                    """"login":"https://cloud.example.com/login/v2/flow/xyz"}"""
            )

        val result = StartLoginFlowV2RemoteOperation("https://cloud.example.com/").execute(client)

        assertTrue(result.isSuccess)
        assertEquals(
            LoginFlowV2Session(
                "https://cloud.example.com/login/v2/flow/xyz",
                "abc",
                "https://cloud.example.com/login/v2/poll"
            ),
            result.resultData
        )
        val request = requests.single()
        assertEquals("POST", request.method)
        assertEquals("https://cloud.example.com/index.php/login/v2", request.url.toString())
        assertEquals(OwnCloudClientManagerFactory.getUserAgent(), request.header("User-Agent"))
        assertNull(request.header("Authorization"))
    }

    @Test
    fun startFailsOnNonOkStatus() {
        val result = StartLoginFlowV2RemoteOperation("https://cloud.example.com").execute(clientRespondingWith(500))

        assertFalse(result.isSuccess)
        assertEquals(500, result.httpCode)
    }

    @Test
    fun startFailsOnMalformedBody() {
        val result =
            StartLoginFlowV2RemoteOperation("https://cloud.example.com").execute(clientRespondingWith(200, "{}"))

        assertFalse(result.isSuccess)
    }

    @Test
    fun pollPostsTokenAndReturnsPendingOn404() {
        val session = LoginFlowV2Session("https://cloud.example.com/login", "abc", "https://cloud.example.com/poll")

        val result = PollLoginFlowV2RemoteOperation(session).execute(clientRespondingWith(404))

        assertTrue(result.isSuccess)
        assertEquals(LoginFlowV2PollResult.Pending, result.resultData)
        val request = requests.single()
        assertEquals("POST", request.method)
        assertEquals("https://cloud.example.com/poll", request.url.toString())
        assertEquals("token=abc", request.bodyAsString())
    }

    @Test
    fun pollReturnsCredentialsOn200() {
        val client =
            clientRespondingWith(
                200,
                """{"server":"https://cloud.example.com","loginName":"user","appPassword":"secret"}"""
            )

        val result = PollLoginFlowV2RemoteOperation("https://cloud.example.com/poll", "abc").execute(client)

        assertTrue(result.isSuccess)
        assertEquals(
            LoginFlowV2PollResult.Granted(LoginFlowV2Credentials("https://cloud.example.com", "user", "secret")),
            result.resultData
        )
    }

    @Test
    fun pollFailsOnOtherStatus() {
        val result =
            PollLoginFlowV2RemoteOperation("https://cloud.example.com/poll", "abc").execute(clientRespondingWith(403))

        assertFalse(result.isSuccess)
        assertEquals(ResultCode.FORBIDDEN, result.code)
    }
}
