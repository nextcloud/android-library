/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.common

import android.net.Uri
import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.anyOrNull
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/**
 * A mocked [NextcloudClient] for user [USER] on [BASE_URL] whose requests never leave the test: each one is recorded
 * in [requests] and answered with [code], [body] and [headers] — or, while there are any, with the next of [answers]
 * (status and body), in order.
 */
class RecordingNextcloudClient(
    code: Int,
    body: String = "",
    headers: Map<String, String> = emptyMap(),
    answers: List<Pair<Int, String>> = emptyList()
) {
    private val queued = ArrayDeque(answers)

    val requests = mutableListOf<Request>()

    private val okHttpClient =
        OkHttpClient
            .Builder()
            .addInterceptor { chain ->
                requests.add(chain.request())
                val (answerCode, answerBody) = queued.removeFirstOrNull() ?: (code to body)
                Response
                    .Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(answerCode)
                    .message("")
                    .body(answerBody.toResponseBody())
                    .apply { headers.forEach { (name, value) -> header(name, value) } }
                    .build()
            }.build()

    private val davUri = mock<Uri>().also { whenever(it.toString()).thenReturn("$BASE_URL/remote.php/dav") }

    private val baseUri = mock<Uri>().also { whenever(it.toString()).thenReturn(BASE_URL) }

    val client: NextcloudClient =
        mock<NextcloudClient>().also {
            whenever(it.client).thenReturn(okHttpClient)
            whenever(it.credentials).thenReturn(CREDENTIALS)
            whenever(it.followRedirects).thenReturn(false)
            whenever(it.davUri).thenReturn(davUri)
            whenever(it.baseUri).thenReturn(baseUri)
            whenever(it.getUserIdEncoded()).thenReturn(USER)
            whenever(it.getUserIdPlain()).thenReturn(USER)
            whenever(it.getFilesDavUri(anyOrNull())).thenAnswer { call ->
                "$BASE_URL/remote.php/dav/files/$USER" + call.getArgument<String>(0).replace(" ", "%20")
            }
            whenever(it.execute(any<OkHttpMethodBase>())).thenCallRealMethod()
        }

    companion object {
        const val BASE_URL = "https://cloud.example.com"
        const val USER = "admin"
        private const val CREDENTIALS = "Basic YWRtaW46YWRtaW4="

        fun Request.bodyAsString(): String = Buffer().also { body!!.writeTo(it) }.readUtf8()
    }
}
