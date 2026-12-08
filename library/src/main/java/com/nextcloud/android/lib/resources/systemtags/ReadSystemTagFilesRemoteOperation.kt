/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.nextcloud.android.lib.resources.photos.NAMESPACES
import com.nextcloud.android.lib.resources.photos.PhotoEntryParser
import com.nextcloud.android.lib.resources.photos.PhotoSearchRequestBody
import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.ReportMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.ocs.SEPARATOR
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * The user's files that have a system tag (REPORT `oc:filter-files` with `oc:systemtag` on the user's files root, as
 * the Photos web app's tag view), in any folder and of any type: filter by MIME type yourself. Folders are left out.
 * No paging: the server answers with all of them. Works with SSO clients.
 *
 * @param propertySet [PhotoPropertySet.FULL] for a photo grid (the properties of a full photos SEARCH),
 *   [PhotoPropertySet.MINIMAL] when only the file ids are needed (for example to know which photos have the tag)
 */
class ReadSystemTagFilesRemoteOperation(
    private val tagId: Long,
    private val propertySet: PhotoPropertySet = PhotoPropertySet.FULL
) : RemoteOperation<List<PhotoEntry>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoEntry>> {
        val method =
            ReportMethod(
                client.getFilesDavUri(SEPARATOR),
                body(tagId, propertySet).toRequestBody(SystemTagDav.XML_MEDIA_TYPE.toMediaType())
            )
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val responses =
                method
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    .orEmpty()
            RemoteOperationResult<List<PhotoEntry>>(true, method).apply {
                resultData = entries(responses, client.getUserIdPlain())
            }
        } catch (e: Exception) {
            SystemTagDav.failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    internal companion object {
        private const val DAV_NAMESPACE = "DAV:"
        private const val COLLECTION = "collection"
        private const val RESOURCE_TYPE = "{DAV:}resourcetype"

        fun body(
            tagId: Long,
            propertySet: PhotoPropertySet
        ): String =
            buildString {
                append("""<?xml version="1.0" encoding="UTF-8"?><oc:filter-files""")
                NAMESPACES.forEach { (prefix, uri) -> append(""" xmlns:$prefix="$uri"""") }
                append("><d:prop><d:resourcetype/>")
                PhotoSearchRequestBody.properties(propertySet).forEach { append("<${it.element}/>") }
                append("</d:prop><oc:filter-rules><oc:systemtag>")
                append(tagId)
                append("</oc:systemtag></oc:filter-rules></oc:filter-files>")
            }

        fun entries(
            responses: List<DavResponse>,
            userId: String
        ): List<PhotoEntry> =
            responses
                .filterNot(::isFolder)
                .mapNotNull { PhotoEntryParser.entry(it, PhotoEntryParser.remotePath(it.href, userId)) }

        private fun isFolder(response: DavResponse): Boolean =
            response.href.endsWith(SEPARATOR) ||
                (response.properties[RESOURCE_TYPE]?.getElementsByTagNameNS(DAV_NAMESPACE, COLLECTION)?.length ?: 0) > 0
    }
}
