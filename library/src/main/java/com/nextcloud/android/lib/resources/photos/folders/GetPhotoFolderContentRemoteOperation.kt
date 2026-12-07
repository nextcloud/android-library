/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.folders

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.SEPARATOR
import org.apache.commons.httpclient.HttpStatus
import java.net.URLEncoder

/**
 * The Photos app's folder listing, as its Folders and "Shared with you" views read it:
 * `GET /index.php/apps/photos/api/v1/albums/<path>` (the user's own folders) or `…/shared/<path>` (received shares and
 * group folders). Only subfolders that hold photos or videos within four levels and no `.nomedia` or `.noimage` file
 * are listed, with the folder's own photos and videos. Both answers are read: the older one of Nextcloud 33 to 35
 * (`fileid`, `lastmod`, `etag`) and the newer one (`id`, `mtime`, `attributes`, `owner`; with the extended API also
 * `attributes.previews`). A missing folder fails with 404 (`FILE_NOT_FOUND`). The server walks the folder on every
 * call; there is no ETag.
 *
 * @param remotePath path relative to the user's files root, e.g. `/Photos/2024`; `/` (or empty) for the root
 * @param shared true for "Shared with you"
 */
class GetPhotoFolderContentRemoteOperation(
    private val remotePath: String,
    private val shared: Boolean
) : RemoteOperation<PhotoFolderContent>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<PhotoFolderContent> {
        val method = GetMethod(url(client.baseUri.toString(), remotePath, shared), true)
        method.addRequestHeader(ACCEPT, JSON)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_OK) return RemoteOperationResult(false, method)
            val content = parse(method.getResponseBodyAsString())
            RemoteOperationResult<PhotoFolderContent>(true, method).apply { resultData = content }
        } catch (e: Exception) {
            failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    @Suppress("DEPRECATION")
    private fun failure(e: Exception): RemoteOperationResult<PhotoFolderContent> =
        RemoteOperationResult<PhotoFolderContent>(e).also {
            Log_OC.e(TAG, "Reading the photo folder failed: " + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = GetPhotoFolderContentRemoteOperation::class.java.simpleName
        private const val ALBUMS = "/index.php/apps/photos/api/v1/albums"
        private const val SHARED = "/index.php/apps/photos/api/v1/shared"
        private const val ACCEPT = "Accept"
        private const val JSON = "application/json"
        private const val DIRECTORY = "dir"
        private const val DIRECTORY_MIME = "httpd/unix-directory"
        private const val ATTRIBUTES = "attributes"
        private const val UTF_8 = "UTF-8"
        private const val PLUS = "+"
        private const val SPACE = "%20"

        internal fun url(
            baseUrl: String,
            remotePath: String,
            shared: Boolean
        ): String {
            val path = remotePath.trim(SEPARATOR.single())
            val endpoint = if (shared) SHARED else ALBUMS
            return baseUrl + endpoint + SEPARATOR +
                path.split(SEPARATOR).joinToString(SEPARATOR) { URLEncoder.encode(it, UTF_8).replace(PLUS, SPACE) }
        }

        /** The JSON array of the answer: the folder first, then its children. */
        internal fun parse(body: String): PhotoFolderContent {
            val nodes =
                JsonParser
                    .parseString(body)
                    .takeIf { it.isJsonArray }
                    ?.asJsonArray
                    ?.mapNotNull { (it as? JsonObject)?.let(::node) }
                    .orEmpty()
            return PhotoFolderContent(folder = nodes.firstOrNull(), children = nodes.drop(1))
        }

        private fun node(entry: JsonObject): PhotoFolderNode? {
            val fileId = (entry.string("id") ?: entry.string("fileid"))?.toLongOrNull()
            val path = entry.string("filename")
            return if (fileId == null || path == null) null else node(entry, fileId, path)
        }

        private fun node(
            entry: JsonObject,
            fileId: Long,
            path: String
        ): PhotoFolderNode {
            val attributes = entry.get(ATTRIBUTES)?.takeIf { it.isJsonObject }?.asJsonObject
            val mime = entry.string("mime")
            return PhotoFolderNode(
                fileId = fileId,
                remotePath = path,
                name = entry.string("basename") ?: path.trimEnd(SEPARATOR.single()).substringAfterLast(SEPARATOR),
                isFolder = entry.string("type") == DIRECTORY || mime == DIRECTORY_MIME,
                mimeType = mime,
                etag = entry.string("etag") ?: attributes?.string("etag"),
                lastModified = (entry.string("mtime") ?: entry.string("lastmod"))?.toLongOrNull(),
                size = entry.string("size")?.toLongOrNull(),
                permissions = entry.string("permissions"),
                ownerId = entry.string("owner"),
                favorite = attributes?.string("favorite")?.let { it == "1" || it == "true" },
                previews = attributes?.get("previews")?.let(::previews).orEmpty()
            )
        }

        private fun previews(element: JsonElement): List<PhotoFolderPreview> =
            if (!element.isJsonArray) {
                emptyList()
            } else {
                element.asJsonArray.mapNotNull { preview ->
                    val entry = preview as? JsonObject ?: return@mapNotNull null
                    entry.string("id")?.toLongOrNull()?.let { PhotoFolderPreview(it, entry.string("etag")) }
                }
            }

        private fun JsonObject.string(name: String): String? =
            get(name)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotEmpty() }
    }
}
