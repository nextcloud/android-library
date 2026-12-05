/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus
import java.net.URLEncoder

/**
 * Users and groups an album can be shared with, as the Photos web app finds them: `GET
 * /ocs/v2.php/core/autocomplete/get?itemType=share-recipients&shareTypes[]=0&shareTypes[]=1`. The result is ready to
 * become [PhotoAlbumCollaborator]s ([PhotoAlbumCollaborator.TYPE_USER] or [PhotoAlbumCollaborator.TYPE_GROUP]); the
 * user themselves is left out. The server returns nothing for a search shorter than its sharing
 * `minSearchStringLength`.
 */
class SearchPhotoAlbumShareesRemoteOperation
    @JvmOverloads
    constructor(
        private val search: String,
        private val limit: Int = DEFAULT_LIMIT
    ) : RemoteOperation<List<PhotoAlbumCollaborator>>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoAlbumCollaborator>> {
            val url =
                client.baseUri.toString() + ENDPOINT + "?search=" + URLEncoder.encode(search, UTF_8) +
                    "&itemType=share-recipients&shareTypes%5B%5D=0&shareTypes%5B%5D=1&limit=" + limit +
                    "&format=json"
            val method = GetMethod(url, true)
            return try {
                val status = client.execute(method)
                if (status != HttpStatus.SC_OK) return RemoteOperationResult(false, method)
                val sharees = parse(method.getResponseBodyAsString(), client.getUserIdPlain())
                RemoteOperationResult<List<PhotoAlbumCollaborator>>(true, method).apply { resultData = sharees }
            } catch (e: Exception) {
                failure(e)
            } finally {
                method.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<List<PhotoAlbumCollaborator>> =
            RemoteOperationResult<List<PhotoAlbumCollaborator>>(e).also {
                Log_OC.e(TAG, "Searching sharees failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = SearchPhotoAlbumShareesRemoteOperation::class.java.simpleName
            private const val ENDPOINT = "/ocs/v2.php/core/autocomplete/get"
            private const val UTF_8 = "UTF-8"
            private const val DEFAULT_LIMIT = 20
            private const val SOURCE_USERS = "users"
            private const val SOURCE_GROUPS = "groups"

            /** `ocs.data[].{id,label,source}`; entries of other sources and the user [self] are dropped. */
            internal fun parse(
                body: String,
                self: String?
            ): List<PhotoAlbumCollaborator> {
                val data =
                    JsonParser
                        .parseString(body)
                        .asJsonObject
                        .getAsJsonObject("ocs")
                        ?.get("data")
                if (data == null || !data.isJsonArray) return emptyList()
                return data.asJsonArray.mapNotNull { element ->
                    val entry = element as? JsonObject ?: return@mapNotNull null
                    val id = entry.string("id") ?: return@mapNotNull null
                    val type =
                        when (entry.string("source")) {
                            SOURCE_USERS -> PhotoAlbumCollaborator.TYPE_USER
                            SOURCE_GROUPS -> PhotoAlbumCollaborator.TYPE_GROUP
                            else -> return@mapNotNull null
                        }
                    if (type == PhotoAlbumCollaborator.TYPE_USER && id == self) return@mapNotNull null
                    PhotoAlbumCollaborator(id = id, label = entry.string("label") ?: id, type = type)
                }
            }

            private fun JsonObject.string(name: String): String? = get(name)?.takeIf { it.isJsonPrimitive }?.asString
        }
    }
