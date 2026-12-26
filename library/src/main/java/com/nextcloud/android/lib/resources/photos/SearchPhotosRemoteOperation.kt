/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoSearchPage
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchQuery
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.SearchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * One page of the Photos timeline: a WebDAV SEARCH for media in the given folders, newest original date time first.
 * Page through the library by passing [PhotoSearchPage.nextCursor] into the next [PhotoSearchQuery] until it is `null`.
 * A folder that does not exist fails the request with 404. Files without `nc:metadata-photos-original_date_time`
 * (metadata not generated yet) are not returned.
 */
class SearchPhotosRemoteOperation(
    private val query: PhotoSearchQuery
) : RemoteOperation<PhotoSearchPage>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<PhotoSearchPage> {
        val body = PhotoSearchRequestBody.build(query, client.getUserIdEncoded())
        val searchMethod = SearchMethod(client.davUri.toString(), body.toRequestBody(XML_MEDIA_TYPE.toMediaType()))
        return try {
            val status = client.execute(searchMethod)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, searchMethod)
            }
            val userId = client.getUserIdPlain()
            val entries = searchMethod.getResponseBodyAsStream()?.use { PhotoEntryParser.parse(it, userId) }.orEmpty()
            val page = PhotoSearchPage(entries, PhotoSearchRequestBody.nextCursor(entries, query))
            RemoteOperationResult<PhotoSearchPage>(true, searchMethod).apply { resultData = page }
        } catch (e: Exception) {
            failure(e)
        } finally {
            searchMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<PhotoSearchPage> =
        RemoteOperationResult<PhotoSearchPage>(e).also {
            Log_OC.e(TAG, "Photos search failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = SearchPhotosRemoteOperation::class.java.simpleName
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    }
}
