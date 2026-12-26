/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users

import com.nextcloud.android.lib.resources.users.model.User
import com.nextcloud.android.lib.resources.users.model.UserField
import com.owncloud.android.lib.common.operations.RemoteOperationResult

interface UserRepository {
    /** `GET /ocs/v2.php/cloud/user` */
    suspend fun getCurrentUser(): RemoteOperationResult<User>

    /** `PUT /ocs/v2.php/cloud/users/{userId}` for the logged-in user */
    suspend fun editUser(
        field: UserField,
        value: String
    ): RemoteOperationResult<Unit>
}
