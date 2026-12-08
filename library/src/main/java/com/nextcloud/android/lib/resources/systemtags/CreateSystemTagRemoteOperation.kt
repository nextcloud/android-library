/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.google.gson.Gson
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PostMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * Creates a visible system tag that users can give (POST on `/remote.php/dav/systemtags/`) and returns it with the id
 * the server gave it (from the `Content-Location` header). A name that is taken fails with 409 (`httpCode`); the
 * existing tag is then in [ReadSystemTagsRemoteOperation]'s listing. Only admins may create restricted or invisible
 * tags (403). Works with SSO clients.
 */
class CreateSystemTagRemoteOperation(
    private val name: String
) : RemoteOperation<SystemTag>() {
    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<SystemTag> {
        val body =
            Gson()
                .toJson(mapOf(NAME to name, USER_VISIBLE to true, USER_ASSIGNABLE to true, CAN_ASSIGN to true))
                .toRequestBody(SystemTagDav.JSON_MEDIA_TYPE.toMediaType())
        val method = PostMethod(client.davUri.toString() + SystemTagDav.SYSTEMTAGS, false, body)
        return try {
            val status = client.execute(method)
            val id =
                method
                    .getResponseHeader(CONTENT_LOCATION)
                    ?.trimEnd('/')
                    ?.substringAfterLast('/')
                    ?.toLongOrNull()
            if (status == HttpStatus.SC_CREATED && id != null) {
                RemoteOperationResult<SystemTag>(true, method).apply { resultData = SystemTag(id, name) }
            } else {
                RemoteOperationResult(false, method)
            }
        } catch (e: Exception) {
            SystemTagDav.failure(e)
        } finally {
            method.releaseConnection()
        }
    }

    private companion object {
        const val CONTENT_LOCATION = "Content-Location"
        const val NAME = "name"
        const val USER_VISIBLE = "userVisible"
        const val USER_ASSIGNABLE = "userAssignable"
        const val CAN_ASSIGN = "canAssign"
    }
}
