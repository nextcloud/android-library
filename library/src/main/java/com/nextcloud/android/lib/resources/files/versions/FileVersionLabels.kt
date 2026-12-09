/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.versions

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.nextcloud.operations.PropPatchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * One version of a file (`files_versions`), with the name the user (or an app) gave it.
 *
 * @param id the version's id as the server names it: the Unix time of its modification
 * @param label its name (`nc:version-label`), null when it has none
 */
data class LabeledFileVersion(
    val id: String,
    val label: String?,
    val size: Long?,
    val lastModified: String?
)

/** Names and URLs of the versions API (`/remote.php/dav/versions/<user>/versions/<fileId>`). */
internal object FileVersionsDav {
    const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    const val NC_NAMESPACE = "http://nextcloud.org/ns"
    const val LABEL = "version-label"
    const val LABEL_KEY = "{$NC_NAMESPACE}$LABEL"
    const val LENGTH_KEY = "{DAV:}getcontentlength"
    const val MODIFIED_KEY = "{DAV:}getlastmodified"

    fun collection(
        client: NextcloudClient,
        fileId: Long
    ): String = "${client.davUri}/versions/${client.getUserIdEncoded()}/versions/$fileId"

    fun escape(text: String): String =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}

/**
 * Every version of a file, the current one included (Nextcloud 26+ lists it, its id is the file's modification time),
 * with their names (`nc:version-label`), newest first. For keeping an original as a named version: Nextcloud never
 * expires a named version, neither by age nor when space runs out. A server without versions answers 404 or 405.
 *
 * @param fileId the file's id (`oc:fileid`)
 */
class ReadLabeledFileVersionsRemoteOperation(
    private val fileId: Long
) : RemoteOperation<List<LabeledFileVersion>>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<List<LabeledFileVersion>> {
        val collection = FileVersionsDav.collection(client, fileId)
        val method =
            PropFindMethod(collection, BODY.toRequestBody(FileVersionsDav.XML_MEDIA_TYPE.toMediaType()), 1)
        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_MULTI_STATUS) {
                return RemoteOperationResult(false, method)
            }
            val versions =
                method
                    .getResponseBodyAsStream()
                    ?.use { DavMultiStatusParser.parse(it) }
                    .orEmpty()
                    .filter { !it.href.endsWith("/") }
                    .map { response ->
                        LabeledFileVersion(
                            id = response.href.substringAfterLast('/'),
                            label =
                                response.properties[FileVersionsDav.LABEL_KEY]
                                    ?.textContent
                                    ?.trim()
                                    ?.takeIf { it.isNotEmpty() },
                            size =
                                response.properties[FileVersionsDav.LENGTH_KEY]
                                    ?.textContent
                                    ?.trim()
                                    ?.toLongOrNull(),
                            lastModified = response.properties[FileVersionsDav.MODIFIED_KEY]?.textContent?.trim()
                        )
                    }.sortedByDescending { it.id.toLongOrNull() ?: 0L }
            RemoteOperationResult<List<LabeledFileVersion>>(true, method).apply { resultData = versions }
        } catch (e: Exception) {
            @Suppress("DEPRECATION")
            RemoteOperationResult<List<LabeledFileVersion>>(e).also {
                Log_OC.e(TAG, "Reading the file's versions failed: " + it.logMessage, it.exception)
            }
        } finally {
            method.releaseConnection()
        }
    }

    companion object {
        private val TAG = ReadLabeledFileVersionsRemoteOperation::class.java.simpleName
        private val BODY =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<d:propfind xmlns:d="DAV:" xmlns:nc="${FileVersionsDav.NC_NAMESPACE}"><d:prop>""" +
                "<d:getcontentlength/><d:getlastmodified/><nc:${FileVersionsDav.LABEL}/>" +
                "</d:prop></d:propfind>"
    }
}

/**
 * Names a version of a file (`PROPPATCH` of `nc:version-label`), or removes its name with an empty [label].
 * Success only when the server reports the property changed with 200.
 *
 * @param fileId the file's id (`oc:fileid`)
 * @param versionId the version's id, as [ReadLabeledFileVersionsRemoteOperation] lists it
 */
class SetFileVersionLabelRemoteOperation(
    private val fileId: Long,
    private val versionId: String,
    private val label: String
) : RemoteOperation<Unit>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val url = FileVersionsDav.collection(client, fileId) + "/" + versionId
        val method = PropPatchMethod(url, requestBody().toRequestBody(FileVersionsDav.XML_MEDIA_TYPE.toMediaType()))
        return try {
            val status = client.execute(method)
            val changed =
                status == HttpStatus.SC_MULTI_STATUS &&
                    method
                        .getResponseBodyAsStream()
                        ?.use { DavMultiStatusParser.parse(it) }
                        .orEmpty()
                        .any { FileVersionsDav.LABEL_KEY in it.properties }
            RemoteOperationResult(changed, method)
        } catch (e: Exception) {
            @Suppress("DEPRECATION")
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Naming the file version failed: " + it.logMessage, it.exception)
            }
        } finally {
            method.releaseConnection()
        }
    }

    /** The `d:propertyupdate` body (internal for tests). */
    internal fun requestBody(): String =
        """<?xml version="1.0" encoding="UTF-8"?>""" +
            """<d:propertyupdate xmlns:d="DAV:" xmlns:nc="${FileVersionsDav.NC_NAMESPACE}">""" +
            "<d:set><d:prop><nc:${FileVersionsDav.LABEL}>${FileVersionsDav.escape(label)}" +
            "</nc:${FileVersionsDav.LABEL}></d:prop></d:set></d:propertyupdate>"

    companion object {
        private val TAG = SetFileVersionLabelRemoteOperation::class.java.simpleName
    }
}
