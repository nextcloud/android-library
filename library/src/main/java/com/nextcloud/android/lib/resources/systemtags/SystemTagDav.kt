/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropFindMethod
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/** What the system tag operations share: their URLs, the PROPFIND of tags and its parsing. */
internal object SystemTagDav {
    const val SYSTEMTAGS = "/systemtags/"
    const val SYSTEMTAGS_ASSIGNED = "/systemtags-assigned/"
    const val RELATIONS = "/systemtags-relations/files/"
    const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
    const val JSON_MEDIA_TYPE = "application/json"

    private const val OC = "{http://owncloud.org/ns}"
    private const val NC = "{http://nextcloud.org/ns}"
    private const val ID = OC + "id"
    private const val DISPLAY_NAME = OC + "display-name"
    private const val USER_VISIBLE = OC + "user-visible"
    private const val USER_ASSIGNABLE = OC + "user-assignable"
    private const val CAN_ASSIGN = OC + "can-assign"
    private const val COLOR = NC + "color"
    private const val FILES_ASSIGNED = NC + "files-assigned"
    private const val REFERENCE_FILE_ID = NC + "reference-fileid"
    private const val TRUE = "true"
    private const val ONE = "1"
    private const val HASH = "#"
    private const val TAG = "SystemTags"

    private val PROPFIND_BODY =
        """<?xml version="1.0" encoding="UTF-8"?>""" +
            """<d:propfind xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.org/ns">""" +
            "<d:prop><oc:id/><oc:display-name/><oc:user-visible/><oc:user-assignable/><oc:can-assign/>" +
            "<nc:color/><nc:files-assigned/><nc:reference-fileid/></d:prop></d:propfind>"

    /** PROPFIND (depth 1) of a collection of tags at [uri]; the collection itself is left out. */
    @Suppress("TooGenericExceptionCaught")
    fun readTags(
        client: NextcloudClient,
        uri: String
    ): RemoteOperationResult<List<SystemTag>> {
        val method = PropFindMethod(uri, PROPFIND_BODY.toRequestBody(XML_MEDIA_TYPE.toMediaType()), 1)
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
            RemoteOperationResult<List<SystemTag>>(true, method).apply { resultData = tags(responses) }
        } catch (e: Exception) {
            failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    /** The tags of a depth-1 multistatus: every response with an id and a name (the collection has neither). */
    fun tags(responses: List<DavResponse>): List<SystemTag> = responses.mapNotNull(::tag)

    private fun tag(response: DavResponse): SystemTag? {
        val id = response.text(ID)?.toLongOrNull()
        val name = response.rawText(DISPLAY_NAME)
        if (id == null || name == null) return null
        return SystemTag(
            id = id,
            name = name,
            userVisible = response.flag(USER_VISIBLE) ?: true,
            userAssignable = response.flag(USER_ASSIGNABLE) ?: true,
            canAssign = response.flag(CAN_ASSIGN) ?: true,
            color = response.text(COLOR)?.let { if (it.startsWith(HASH)) it else HASH + it },
            // Listings other than the tags in use send -1 for both.
            filesAssigned = response.text(FILES_ASSIGNED)?.toIntOrNull()?.takeIf { it >= 0 },
            referenceFileId = response.text(REFERENCE_FILE_ID)?.toLongOrNull()?.takeIf { it > 0 }
        )
    }

    private fun DavResponse.flag(property: String): Boolean? = text(property)?.let { it == TRUE || it == ONE }

    @Suppress("DEPRECATION")
    fun <T> failure(e: Exception): RemoteOperationResult<T> =
        RemoteOperationResult<T>(e).also {
            Log_OC.e(TAG, "System tag operation failed: " + it.logMessage, it.exception)
        }
}
