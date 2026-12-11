/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.folders

import com.nextcloud.android.lib.resources.photos.NAMESPACES
import com.nextcloud.android.lib.resources.photos.PhotoDavProperty
import com.nextcloud.android.lib.resources.photos.PhotoEntryParser
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.NextcloudClient
import com.nextcloud.common.childElements
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.SEPARATOR
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * A folder of the user's files with its subfolders and the files directly in it (PROPFIND, depth 1), files with the
 * properties of a full photos SEARCH (capture time, size in pixels, place, BlurHash, Live Photo peer, …) and folders
 * with who shared them and how the user shares them (`oc:share-types`). For a folders view like the Photos web app's:
 * what the server's photos listing ([GetPhotoFolderContentRemoteOperation]) names, read with everything a photo grid
 * needs. A missing folder fails with 404 (`FILE_NOT_FOUND`).
 *
 * @param remotePath path relative to the user's files root, e.g. `/Photos/2024`; `/` for the root
 */
class ReadPhotoFolderRemoteOperation(
    private val remotePath: String
) : RemoteOperation<PhotoFolderListing>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<PhotoFolderListing> {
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
            val responses =
                propFindMethod
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    .orEmpty()
            val listing = listing(responses, client.getUserIdPlain())
            if (listing == null) {
                RemoteOperationResult(false, propFindMethod)
            } else {
                RemoteOperationResult<PhotoFolderListing>(true, propFindMethod).apply { resultData = listing }
            }
        } catch (e: Exception) {
            failure(e)
        } finally {
            propFindMethod.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<PhotoFolderListing> =
        RemoteOperationResult<PhotoFolderListing>(e).also {
            Log_OC.e(TAG, "Read photo folder failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = ReadPhotoFolderRemoteOperation::class.java.simpleName
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
        private const val DAV_NAMESPACE = "DAV:"
        private const val COLLECTION = "collection"
        private const val RESOURCE_TYPE = "{DAV:}resourcetype"
        private const val OWNER_DISPLAY_NAME = "{http://owncloud.org/ns}owner-display-name"
        private const val SHARE_TYPES = "{http://owncloud.org/ns}share-types"
        private const val SHARE_TYPE = "share-type"
        private const val QUOTE = "\""
        private const val TRUE = "true"
        private const val ONE = "1"

        /** Everything of a full photos SEARCH but the checksums, and who owns a shared folder. */
        private val PROPERTIES = PhotoDavProperty.entries - PhotoDavProperty.CHECKSUMS

        private val PROPFIND_BODY =
            buildString {
                append("""<?xml version="1.0" encoding="UTF-8"?><d:propfind""")
                NAMESPACES.forEach { (prefix, uri) -> append(""" xmlns:$prefix="$uri"""") }
                append("><d:prop><d:resourcetype/><oc:owner-display-name/><oc:share-types/>")
                PROPERTIES.forEach { append("<${it.element}/>") }
                append("</d:prop></d:propfind>")
            }

        /** The listing of a depth-1 multistatus whose first response is the folder itself; null without it. */
        internal fun listing(
            responses: List<DavResponse>,
            userId: String
        ): PhotoFolderListing? {
            val own = responses.firstOrNull()?.let { folder(it, userId) } ?: return null
            val children = responses.drop(1)
            return PhotoFolderListing(
                folder = own,
                subfolders = children.filter(::isFolder).mapNotNull { folder(it, userId) },
                files =
                    children.filterNot(::isFolder).mapNotNull {
                        PhotoEntryParser.entry(it, PhotoEntryParser.remotePath(it.href, userId))
                    }
            )
        }

        private fun folder(
            response: DavResponse,
            userId: String
        ): PhotoFolder? {
            val fileId = response.text(PhotoDavProperty.FILE_ID.key)?.toLongOrNull() ?: return null
            val path = PhotoEntryParser.remotePath(response.href, userId).trimEnd(SEPARATOR.single())
            return PhotoFolder(
                fileId = fileId,
                remotePath = path.ifEmpty { SEPARATOR },
                name = path.substringAfterLast(SEPARATOR),
                etag = response.text(PhotoDavProperty.ETAG.key)?.removeSurrounding(QUOTE),
                lastModified = PhotoEntryParser.lastModified(response),
                permissions = response.text(PhotoDavProperty.PERMISSIONS.key),
                mountType = response.text(PhotoDavProperty.MOUNT_TYPE.key),
                ownerId = response.text(PhotoDavProperty.OWNER_ID.key),
                ownerDisplayName = response.text(OWNER_DISPLAY_NAME),
                favorite = response.text(PhotoDavProperty.FAVORITE.key)?.let { it == TRUE || it == ONE },
                shareTypes = shareTypes(response)
            )
        }

        /** The `oc:share-type` values inside `oc:share-types`, in the server's order. */
        private fun shareTypes(response: DavResponse): List<Int> =
            response.properties[SHARE_TYPES]
                ?.childElements()
                ?.filter { it.localName == SHARE_TYPE }
                ?.mapNotNull { it.textContent?.trim()?.toIntOrNull() }
                .orEmpty()

        private fun isFolder(response: DavResponse): Boolean =
            response.href.endsWith(SEPARATOR) ||
                (response.properties[RESOURCE_TYPE]?.getElementsByTagNameNS(DAV_NAMESPACE, COLLECTION)?.length ?: 0) > 0
    }
}
