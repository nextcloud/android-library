/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.common.NextcloudClient
import com.nextcloud.common.OkHttpMethodBase
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.apache.commons.httpclient.HttpStatus
import java.util.Base64

/**
 * The Recognize API key a client sends with every request under `/remote.php/dav/recognize/`
 * (`X-Recognize-Api-Key`). The server makes it for the Photos web app; it is valid for 24 hours.
 *
 * Asks the Photos companion endpoint first (`GET /ocs/v2.php/apps/photos/api/v1/recognize/key`, only on servers that
 * have it, when [useCompanionApi]), else reads it from the Photos web page (initial state `recognizeApiKey`). The
 * result data is `null` when the page has no key: Recognize is missing, or its admin turned the key off (Recognize
 * 12 and later), so requests can be tried without one. Fails when the page cannot be read.
 */
class GetRecognizeApiKeyRemoteOperation
    @JvmOverloads
    constructor(
        private val useCompanionApi: Boolean = true
    ) : RemoteOperation<RecognizeApiKey?>() {
        override fun run(client: NextcloudClient): RemoteOperationResult<RecognizeApiKey?> {
            if (useCompanionApi) {
                fromCompanion(client)?.let { key ->
                    return RemoteOperationResult<RecognizeApiKey?>(RemoteOperationResult.ResultCode.OK).apply {
                        resultData = key
                    }
                }
            }
            return fromPage(client)
        }

        @Suppress("TooGenericExceptionCaught")
        private fun fromPage(client: NextcloudClient): RemoteOperationResult<RecognizeApiKey?> {
            val method = GetMethod(client.baseUri.toString() + PAGE_PATH, false)
            return try {
                val ok = client.execute(method) == HttpStatus.SC_OK
                val key = if (ok) fromPage(method.getResponseBodyAsString())?.let { RecognizeApiKey(it) } else null
                RemoteOperationResult<RecognizeApiKey?>(ok, method).apply { resultData = key }
            } catch (e: Exception) {
                RecognizeDav.failure(TAG, e)
            } finally {
                method.releaseConnection()
            }
        }

        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        private fun fromCompanion(client: NextcloudClient): RecognizeApiKey? {
            val method: OkHttpMethodBase = GetMethod(client.baseUri.toString() + COMPANION_PATH, true)
            return try {
                if (client.execute(method) == HttpStatus.SC_OK) fromOcs(method.getResponseBodyAsString()) else null
            } catch (e: Exception) {
                // Older servers do not have the endpoint; the web page has the key too.
                null
            } finally {
                method.releaseConnection()
            }
        }

        internal companion object {
            private val TAG = GetRecognizeApiKeyRemoteOperation::class.java.simpleName
            private const val COMPANION_PATH = "/ocs/v2.php/apps/photos/api/v1/recognize/key?format=json"
            private const val PAGE_PATH = "/index.php/apps/photos/"
            private val INPUT = Regex("""<input[^>]*id="initial-state-photos-recognizeApiKey"[^>]*value="([^"]*)"""")
            private val json = Json { ignoreUnknownKeys = true }

            /** The key of the companion endpoint's OCS answer `{"key": "…", "expires": <unix seconds>}`. */
            fun fromOcs(body: String): RecognizeApiKey? =
                runCatching {
                    val data =
                        (json.parseToJsonElement(body) as? JsonObject)
                            ?.let { it["ocs"] as? JsonObject }
                            ?.let { it["data"] as? JsonObject }
                    val key = (data?.get("key") as? JsonPrimitive)?.content?.takeIf { it.isNotEmpty() }
                    key?.let { RecognizeApiKey(it, (data["expires"] as? JsonPrimitive)?.longOrNull) }
                }.getOrNull()

            /** The key of the web page's initial state: a base64 JSON string; `null` when the page has none. */
            fun fromPage(html: String): String? =
                INPUT
                    .find(html)
                    ?.groupValues
                    ?.get(1)
                    ?.let { value ->
                        runCatching {
                            val decoded = String(Base64.getDecoder().decode(value), Charsets.UTF_8)
                            (json.parseToJsonElement(decoded) as? JsonPrimitive)?.takeIf { it.isString }?.content
                        }.getOrNull()
                    }?.takeIf { it.isNotEmpty() }
        }
    }

/**
 * A Recognize API key.
 *
 * @property expires when it stops working (unix seconds), where the server says; the web page's key works for 24
 *   hours from when the page was made
 */
data class RecognizeApiKey(
    val key: String,
    val expires: Long? = null
)
