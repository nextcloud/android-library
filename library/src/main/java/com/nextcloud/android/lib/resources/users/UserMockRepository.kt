/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users

import com.nextcloud.android.lib.resources.users.model.User
import com.nextcloud.android.lib.resources.users.model.UserField
import com.nextcloud.android.lib.resources.users.model.UserQuota
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode

/**
 * In-memory [UserRepository] for unit tests and previews. Edits are applied to the held [user];
 * set [failWith] to make every call fail with that result code.
 */
class UserMockRepository(
    var user: User = DEFAULT_USER,
    var failWith: ResultCode? = null
) : UserRepository {
    override suspend fun getCurrentUser(): RemoteOperationResult<User> = result { user }

    override suspend fun editUser(
        field: UserField,
        value: String
    ): RemoteOperationResult<Unit> =
        result {
            user = user.with(field, value)
        }

    private fun <T> result(onSuccess: () -> T): RemoteOperationResult<T> =
        failWith?.let { RemoteOperationResult<T>(it) }
            ?: RemoteOperationResult<T>(ResultCode.OK).apply { resultData = onSuccess() }

    private fun User.with(
        field: UserField,
        value: String
    ): User =
        when (field) {
            UserField.EMAIL -> copy(email = value)
            UserField.DISPLAYNAME -> copy(displayName = value)
            UserField.PHONE -> copy(phone = value)
            UserField.ADDRESS -> copy(address = value)
            UserField.WEBSITE -> copy(website = value)
            UserField.TWITTER -> copy(twitter = value)
        }

    companion object {
        val DEFAULT_USER =
            User(
                id = "user1",
                enabled = true,
                displayName = "User One",
                email = "user1@example.com",
                quota = UserQuota(quota = UserQuota.SPACE_UNLIMITED),
                groups = listOf("users")
            )
    }
}
