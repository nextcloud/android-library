/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users

import com.nextcloud.android.lib.resources.users.model.EditUserRequest
import com.nextcloud.android.lib.resources.users.model.User
import com.nextcloud.android.lib.resources.users.model.UserField
import com.nextcloud.android.lib.resources.users.model.UserQuota
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.nextcloud.operations.PutMethod
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.OcsKotlinResponse
import com.owncloud.android.lib.ocs.ocsJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

class UserRemoteRepository(
    private val client: NextcloudClient,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : UserRepository {
    override suspend fun getCurrentUser(): RemoteOperationResult<User> = withContext(dispatcher) { fetchCurrentUser() }

    override suspend fun editUser(
        field: UserField,
        value: String
    ): RemoteOperationResult<Unit> = withContext(dispatcher) { putUserField(field, value) }

    @Suppress("TooGenericExceptionCaught")
    private fun fetchCurrentUser(): RemoteOperationResult<User> {
        val getMethod = GetMethod(client.baseUri.toString() + ENDPOINT_CURRENT_USER + JSON_FORMAT, true)
        return try {
            val status = client.execute(getMethod)
            if (status != HttpStatus.SC_OK) {
                Log_OC.e(TAG, "Get current user failed with status code: $status")
                return RemoteOperationResult(false, getMethod)
            }
            val user =
                ocsJson
                    .decodeFromString<OcsKotlinResponse<User>>(getMethod.getResponseBodyAsString())
                    .ocs
                    .data
            RemoteOperationResult<User>(true, getMethod).apply { resultData = user.withKnownQuota() }
        } catch (e: Exception) {
            failure(e, "Get current user failed: ")
        } finally {
            getMethod.releaseConnection()
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun putUserField(
        field: UserField,
        value: String
    ): RemoteOperationResult<Unit> {
        val body = ocsJson.encodeToString(EditUserRequest(field.key, value)).toRequestBody(JSON_MEDIA_TYPE)
        val putMethod =
            PutMethod(
                client.baseUri.toString() + ENDPOINT_USERS + client.getUserIdEncoded() + JSON_FORMAT,
                true,
                body
            )
        return try {
            val status = client.execute(putMethod)
            if (status != HttpStatus.SC_OK) {
                Log_OC.e(TAG, "Edit user field ${field.key} failed with status code: $status")
                return RemoteOperationResult(false, putMethod)
            }
            RemoteOperationResult(true, putMethod)
        } catch (e: Exception) {
            failure(e, "Edit user field ${field.key} failed: ")
        } finally {
            putMethod.releaseConnection()
        }
    }

    // The server reports 0 when no quota information is available; callers rely on the explicit marker.
    private fun User.withKnownQuota(): User =
        if (quota == null || quota.quota == 0L) {
            copy(quota = UserQuota(quota = UserQuota.QUOTA_LIMIT_INFO_NOT_AVAILABLE))
        } else {
            this
        }

    @Suppress("DEPRECATION")
    private fun <T> failure(
        e: Exception,
        message: String
    ): RemoteOperationResult<T> =
        RemoteOperationResult<T>(e).also {
            Log_OC.e(TAG, message + it.logMessage, it.exception)
        }

    companion object {
        private val TAG = UserRemoteRepository::class.java.simpleName
        private const val ENDPOINT_CURRENT_USER = "/ocs/v2.php/cloud/user"
        private const val ENDPOINT_USERS = "/ocs/v2.php/cloud/users/"
        private const val JSON_FORMAT = "?format=json"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
