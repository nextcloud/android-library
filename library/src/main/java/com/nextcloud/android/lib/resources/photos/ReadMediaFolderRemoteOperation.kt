/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.SEPARATOR
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * The files directly in a folder (PROPFIND, depth 1) with what a backup compares: size, modification time, original
 * date time, pixel size and checksums. Subfolders and the folder itself are left out. A missing folder fails with 404
 * (`FILE_NOT_FOUND`).
 *
 * @param remotePath path relative to the user's files root, e.g. `/InstantUpload/Camera/2024/05`
 */
class ReadMediaFolderRemoteOperation(
    private val remotePath: String
) : RemoteOperation<List<PhotoEntry>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<PhotoEntry>> {
        val folder = remotePath.trimEnd(SEPARATOR.single()) + SEPARATOR
        val propFindMethod =
            PropFindMethod(
                client.getFilesDavUri(folder),
                PROPFIND_BODY.toRequestBody(XML_MEDIA_TYPE.toMediaType()),
                1
            )
        return try {
            val status = client.execute(propFindMethod)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, propFindMethod)
            }
            val userId = client.getUserIdPlain()
            val files =
                propFindMethod
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    .orEmpty()
                    .filterNot(::isFolder)
                    .mapNotNull { PhotoEntryParser.entry(it, PhotoEntryParser.remotePath(it.href, userId)) }
            RemoteOperationResult<List<PhotoEntry>>(true, propFindMethod).apply { resultData = files }
        } catch (e: Exception) {
            failure(e)
        } finally {
            propFindMethod.releaseConnection()
        }
    }

    private fun isFolder(response: DavResponse): Boolean =
        response.href.endsWith(SEPARATOR) ||
            (response.properties[RESOURCE_TYPE]?.getElementsByTagNameNS(DAV_NAMESPACE, COLLECTION)?.length ?: 0) > 0

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<List<PhotoEntry>> =
        RemoteOperationResult<List<PhotoEntry>>(e).also {
            Log_OC.e(TAG, "Read media folder failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = ReadMediaFolderRemoteOperation::class.java.simpleName
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
        private const val DAV_NAMESPACE = "DAV:"
        private const val COLLECTION = "collection"
        private const val RESOURCE_TYPE = "{DAV:}resourcetype"
        private val PROPFIND_BODY =
            buildString {
                append("""<?xml version="1.0" encoding="UTF-8"?><d:propfind""")
                NAMESPACES.forEach { (prefix, uri) -> append(""" xmlns:$prefix="$uri"""") }
                append("><d:prop><d:resourcetype/>")
                MediaTimeSearchRequestBody.PROPERTIES.forEach { append("<${it.element}/>") }
                append("</d:prop></d:propfind>")
            }
    }
}
