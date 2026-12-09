/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users

import com.nextcloud.android.lib.resources.users.model.UserField
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserMockRepositoryTest {
    @Test
    fun getCurrentUserReturnsSeededUser() =
        runTest {
            val result = UserMockRepository().getCurrentUser()

            assertTrue(result.isSuccess)
            assertEquals(UserMockRepository.DEFAULT_USER, result.resultData)
        }

    @Test
    fun editUserIsVisibleInNextGet() =
        runTest {
            val repository = UserMockRepository()

            UserField.entries.forEach { field ->
                assertTrue(repository.editUser(field, "value-${field.key}").isSuccess)
            }

            val user = repository.getCurrentUser().resultData
            assertEquals("value-email", user.email)
            assertEquals("value-displayname", user.displayName)
            assertEquals("value-phone", user.phone)
            assertEquals("value-address", user.address)
            assertEquals("value-website", user.website)
            assertEquals("value-twitter", user.twitter)
        }

    @Test
    fun failWithFailsAllCallsWithoutChangingUser() =
        runTest {
            val repository = UserMockRepository(failWith = ResultCode.UNAUTHORIZED)

            val edit = repository.editUser(UserField.EMAIL, "new@mail.com")
            val get = repository.getCurrentUser()

            assertFalse(edit.isSuccess)
            assertEquals(ResultCode.UNAUTHORIZED, edit.code)
            assertFalse(get.isSuccess)
            assertEquals(ResultCode.UNAUTHORIZED, get.code)
            assertEquals(UserMockRepository.DEFAULT_USER, repository.user)
        }
}
