/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.MediaTimeSearchPage
import com.nextcloud.android.lib.resources.photos.model.MediaTimeSearchQuery
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.SearchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Images and videos captured or modified in a time window, anywhere below a folder (by default the whole home). A
 * backup asks this before uploading, so a photo that another app (for example the Files app's auto upload) or another
 * device already put on the server is not uploaded once more. Page with [MediaTimeSearchPage.nextOffset].
 */
class SearchMediaByTimeRemoteOperation(
    private val query: MediaTimeSearchQuery
) : RemoteOperation<MediaTimeSearchPage>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<MediaTimeSearchPage> {
        val body = MediaTimeSearchRequestBody.build(query, client.getUserIdEncoded())
        val searchMethod = SearchMethod(client.davUri.toString(), body.toRequestBody(XML_MEDIA_TYPE.toMediaType()))
        return try {
            val status = client.execute(searchMethod)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, searchMethod)
            }
            val userId = client.getUserIdPlain()
            val entries = searchMethod.getResponseBodyAsStream()?.use { PhotoEntryParser.parse(it, userId) }.orEmpty()
            val page = MediaTimeSearchPage(entries, MediaTimeSearchRequestBody.nextOffset(entries.size, query))
            RemoteOperationResult<MediaTimeSearchPage>(true, searchMethod).apply { resultData = page }
        } catch (e: Exception) {
            failure(e)
        } finally {
            searchMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<MediaTimeSearchPage> =
        RemoteOperationResult<MediaTimeSearchPage>(e).also {
            Log_OC.e(TAG, "Media time search failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = SearchMediaByTimeRemoteOperation::class.java.simpleName
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    }
}
