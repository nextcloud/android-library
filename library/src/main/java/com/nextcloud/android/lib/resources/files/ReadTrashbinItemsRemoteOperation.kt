/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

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
import java.net.URLDecoder

/**
 * Lists the top of the user's trash bin (PROPFIND, depth 1, on `/remote.php/dav/trashbin/<user>/trash/`) with the
 * trash bin's properties: original name and location, deletion time, file id, type, size and whether the server has
 * a preview (`/index.php/apps/files_trashbin/preview?fileId=…`). Newest deletion first. Works with SSO clients.
 *
 * For the "Recently deleted" view of Nextcloud Photos, which shows the trashed photos and videos and restores them
 * with [RestoreTrashbinItemRemoteOperation].
 */
class ReadTrashbinItemsRemoteOperation : RemoteOperation<List<TrashbinItem>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<TrashbinItem>> {
        val trashUri = client.davUri.toString() + TRASHBIN + SEPARATOR + client.getUserIdEncoded() + TRASH
        val propFindMethod =
            PropFindMethod(trashUri, PROPFIND_BODY.toRequestBody(XML_MEDIA_TYPE.toMediaType()), 1)
        return try {
            val status = client.execute(propFindMethod)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, propFindMethod)
            }
            val responses =
                propFindMethod
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    .orEmpty()
            RemoteOperationResult<List<TrashbinItem>>(true, propFindMethod).apply { resultData = items(responses) }
        } catch (e: Exception) {
            failure(e)
        } finally {
            propFindMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<List<TrashbinItem>> =
        RemoteOperationResult<List<TrashbinItem>>(e).also {
            Log_OC.e(TAG, "Reading the trash bin failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = ReadTrashbinItemsRemoteOperation::class.java.simpleName
        private const val TRASHBIN = "/trashbin"
        private const val TRASH = "/trash/"
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
        private const val DAV = "{DAV:}"
        private const val OC = "{http://owncloud.org/ns}"
        private const val NC = "{http://nextcloud.org/ns}"
        private const val RESOURCE_TYPE = DAV + "resourcetype"
        private const val CONTENT_TYPE = DAV + "getcontenttype"
        private const val FILE_ID = OC + "fileid"
        private const val SIZE = OC + "size"
        private const val FILENAME = NC + "trashbin-filename"
        private const val ORIGINAL_LOCATION = NC + "trashbin-original-location"
        private const val DELETION_TIME = NC + "trashbin-deletion-time"
        private const val DELETED_BY = NC + "trashbin-deleted-by-id"
        private const val HAS_PREVIEW = NC + "has-preview"
        private const val COLLECTION = "collection"
        private const val DAV_NAMESPACE = "DAV:"
        private const val UTF_8 = "UTF-8"
        private const val PLUS = "+"
        private const val ENCODED_PLUS = "%2B"
        private const val TRUE = "true"
        private const val ONE = "1"

        private val PROPFIND_BODY =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<d:propfind xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.org/ns">""" +
                "<d:prop><d:resourcetype/><d:getcontenttype/><oc:fileid/><oc:size/><nc:trashbin-filename/>" +
                "<nc:trashbin-original-location/><nc:trashbin-deletion-time/><nc:trashbin-deleted-by-id/>" +
                "<nc:has-preview/></d:prop></d:propfind>"

        /** The items of a depth-1 multistatus whose first response is the trash bin itself, newest deletion first. */
        internal fun items(responses: List<DavResponse>): List<TrashbinItem> =
            responses
                .drop(1)
                .mapNotNull(::item)
                .sortedByDescending { it.deletionTime ?: Long.MIN_VALUE }

        private fun item(response: DavResponse): TrashbinItem? {
            val fileId = response.text(FILE_ID)?.toLongOrNull() ?: return null
            val trashName =
                URLDecoder
                    .decode(response.href.replace(PLUS, ENCODED_PLUS), UTF_8)
                    .trimEnd(SEPARATOR.single())
                    .substringAfterLast(SEPARATOR)
            val folder =
                response.href.endsWith(SEPARATOR) ||
                    (
                        response.properties[RESOURCE_TYPE]
                            ?.getElementsByTagNameNS(DAV_NAMESPACE, COLLECTION)
                            ?.length ?: 0
                    ) > 0
            return TrashbinItem(
                trashName = trashName,
                fileId = fileId,
                originalName = response.text(FILENAME) ?: trashName,
                originalLocation = response.text(ORIGINAL_LOCATION).orEmpty(),
                deletionTime = response.text(DELETION_TIME)?.toLongOrNull(),
                mimeType = if (folder) null else response.text(CONTENT_TYPE),
                size = response.text(SIZE)?.toLongOrNull(),
                isFolder = folder,
                hasPreview = response.text(HAS_PREVIEW)?.let { it == TRUE || it == ONE },
                deletedBy = response.text(DELETED_BY)
            )
        }
    }
}
