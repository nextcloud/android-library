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
import com.nextcloud.operations.SearchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus
import java.net.URI

/** Names shared by the file id lookups. */
internal object FileIdDav {
    const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    const val FILE_ID = "{http://owncloud.org/ns}fileid"
    const val RESOURCE_TYPE = "{DAV:}resourcetype"
    const val DAV_NAMESPACE = "DAV:"
    const val COLLECTION = "collection"

    fun fileId(response: DavResponse): Long? = response.text(FILE_ID)?.toLongOrNull()

    fun isFolder(response: DavResponse): Boolean =
        response.href.endsWith("/") ||
            (response.properties[RESOURCE_TYPE]?.getElementsByTagNameNS(DAV_NAMESPACE, COLLECTION)?.length ?: 0) > 0
}

/**
 * Which of [fileIds] are files the user can reach anywhere in their files: one WebDAV SEARCH by `oc:fileid` over the
 * whole tree (`/files/<user>`, depth infinity), so a file moved into a shared, group or external folder is found too.
 * Answers the found ids; at most [MAX_IDS] per request (the server's SEARCH has a limit on its conditions).
 *
 * For telling which files are gone for good (an app's data kept by file id, as the photos clients' edit recipes): put
 * a file id that is known to exist among [fileIds] and check that it is found, since a SEARCH that cannot see a part of
 * the tree answers without an error.
 */
class SearchFileIdsRemoteOperation(
    private val fileIds: List<Long>
) : RemoteOperation<Set<Long>>() {
    @Suppress("TooGenericExceptionCaught", "ReturnCount")
    override fun run(client: NextcloudClient): RemoteOperationResult<Set<Long>> {
        require(fileIds.size <= MAX_IDS) { "At most $MAX_IDS file ids per search" }
        if (fileIds.isEmpty()) {
            return RemoteOperationResult<Set<Long>>(RemoteOperationResult.ResultCode.OK).apply {
                resultData = emptySet()
            }
        }
        val body = body(client.getUserIdEncoded(), fileIds)
        val method = SearchMethod(client.davUri.toString(), body.toRequestBody(FileIdDav.XML_MEDIA_TYPE.toMediaType()))
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val found =
                method
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    .orEmpty()
                    .mapNotNull(FileIdDav::fileId)
                    .toSet()
            RemoteOperationResult<Set<Long>>(true, method).apply { resultData = found }
        } catch (e: Exception) {
            @Suppress("DEPRECATION")
            RemoteOperationResult<Set<Long>>(e).also {
                Log_OC.e(TAG, "Searching file ids failed: " + it.logMessage, it.exception)
            }
        } finally {
            method.releaseConnection()
        }
    }

    companion object {
        private val TAG = SearchFileIdsRemoteOperation::class.java.simpleName

        /** The most file ids one search asks for (the photos clients' batch size). */
        const val MAX_IDS = 90

        internal fun body(
            userId: String,
            fileIds: List<Long>
        ): String {
            val conditions =
                fileIds.joinToString("") {
                    "<d:eq><d:prop><oc:fileid/></d:prop><d:literal>$it</d:literal></d:eq>"
                }
            val where = if (fileIds.size == 1) conditions else "<d:or>$conditions</d:or>"
            return """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<d:searchrequest xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">""" +
                "<d:basicsearch><d:select><d:prop><oc:fileid/></d:prop></d:select>" +
                "<d:from><d:scope><d:href>/files/$userId</d:href><d:depth>infinity</d:depth></d:scope></d:from>" +
                "<d:where>$where</d:where><d:orderby/>" +
                "<d:limit><d:nresults>${fileIds.size + LIMIT_SLACK}</d:nresults></d:limit>" +
                "</d:basicsearch></d:searchrequest>"
        }

        private const val LIMIT_SLACK = 10
    }
}

/**
 * Every file id in the user's trash bin, also of files inside trashed folders: one `PROPFIND Depth: infinity` of the
 * trash bin, else (a server that refuses infinite depth) folder by folder, at most [folderLimit] folders — more fails
 * the operation, so a caller never takes a partial answer for the whole. A server without the trash bin app (404)
 * answers an empty set: deleted files are gone at once there.
 */
class ReadTrashbinFileIdsRemoteOperation(
    private val folderLimit: Int = DEFAULT_FOLDER_LIMIT
) : RemoteOperation<Set<Long>>() {
    @Suppress("ReturnCount")
    override fun run(client: NextcloudClient): RemoteOperationResult<Set<Long>> {
        val root = client.davUri.toString() + "/trashbin/" + client.getUserIdEncoded() + "/trash/"
        val deep = propfind(client, root, INFINITY)
        if (deep.status == HttpStatus.SC_NOT_FOUND) return success(emptySet())
        deep.responses?.let { return success(ids(it)) }
        // Not listed in depth: folder by folder.
        val found = mutableSetOf<Long>()
        val folders = ArrayDeque(listOf(root))
        var read = 0
        while (folders.isNotEmpty()) {
            val folder = folders.removeLast()
            read++
            if (read > folderLimit) {
                Log_OC.w(TAG, "The trash bin has more than $folderLimit folders")
                return RemoteOperationResult(RemoteOperationResult.ResultCode.UNHANDLED_HTTP_CODE)
            }
            val listing = propfind(client, folder, ONE)
            val responses = listing.responses ?: return listing.failure
            found += ids(responses)
            responses.drop(1).filter(FileIdDav::isFolder).forEach { folders.addLast(resolve(folder, it.href)) }
        }
        return success(found)
    }

    /** One PROPFIND: its status, its responses (null unless a multistatus) and the result for a failure. */
    private class Listing(
        val status: Int,
        val responses: List<DavResponse>?,
        val failure: RemoteOperationResult<Set<Long>>
    )

    @Suppress("TooGenericExceptionCaught")
    private fun propfind(
        client: NextcloudClient,
        url: String,
        depth: String
    ): Listing {
        val method =
            PropFindMethod(url, BODY.toRequestBody(FileIdDav.XML_MEDIA_TYPE.toMediaType()), 1).apply {
                addRequestHeader(DEPTH, depth)
            }
        return try {
            val status = client.execute(method)
            val responses =
                if (status == HttpStatus.SC_MULTI_STATUS) {
                    method.getResponseBodyAsStream()?.use { DavMultiStatusParser.parse(it) }.orEmpty()
                } else {
                    null
                }
            Listing(status, responses, RemoteOperationResult(false, method))
        } catch (e: Exception) {
            @Suppress("DEPRECATION")
            val failure =
                RemoteOperationResult<Set<Long>>(e).also {
                    Log_OC.e(TAG, "Reading the trash bin failed: " + it.logMessage, it.exception)
                }
            Listing(-1, null, failure)
        } finally {
            method.releaseConnection()
        }
    }

    private fun success(ids: Set<Long>) =
        RemoteOperationResult<Set<Long>>(RemoteOperationResult.ResultCode.OK).apply { resultData = ids }

    companion object {
        private val TAG = ReadTrashbinFileIdsRemoteOperation::class.java.simpleName
        const val DEFAULT_FOLDER_LIMIT = 300
        private const val DEPTH = "Depth"
        private const val INFINITY = "infinity"
        private const val ONE = "1"
        private const val BODY =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<d:propfind xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">""" +
                "<d:prop><d:resourcetype/><oc:fileid/></d:prop></d:propfind>"

        /** The file ids of a listing, without the listed folder itself (its first response). */
        internal fun ids(responses: List<DavResponse>): Set<Long> =
            responses.drop(1).mapNotNull(FileIdDav::fileId).toSet()

        internal fun resolve(
            folder: String,
            href: String
        ): String = URI(folder).resolve(href).toString()
    }
}
