/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users

import androidx.test.platform.app.InstrumentationRegistry
import com.nextcloud.android.lib.resources.users.model.User
import com.nextcloud.android.lib.resources.users.model.UserField
import com.nextcloud.android.lib.resources.users.model.UserQuota
import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.status.GetCapabilitiesRemoteOperation
import com.owncloud.android.lib.resources.status.NextcloudVersion
import kotlinx.coroutines.runBlocking
import okhttp3.Credentials
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserRemoteRepositoryIT : AbstractIT() {
    private val repository get() = UserRemoteRepository(nextcloudClient)

    @Test
    fun getCurrentUserWithoutQuota() =
        runBlocking {
            nextcloudClient.credentials = Credentials.basic("user1", "user1")

            val result = repository.getCurrentUser()

            assertTrue(result.isSuccess)
            val user = result.resultData
            assertEquals("user1", user.id)
            assertEquals("User One", user.displayName)
            assertEquals(UserQuota.SPACE_UNLIMITED, user.quota?.quota)
        }

    @Test
    fun getCurrentUserWith1GbQuota() =
        runBlocking {
            nextcloudClient.credentials = Credentials.basic("user2", "user2")

            val result = repository.getCurrentUser()

            assertTrue(result.isSuccess)
            val user = result.resultData
            assertEquals("user2", user.id)
            assertEquals("User Two", user.displayName)
            assertEquals(QUOTA_1GB, user.quota?.quota)
        }

    @Test
    fun editEmail() = assertEditAndReset(UserField.EMAIL, "new@mail.com")

    @Test
    fun editDisplayName() = assertEditAndReset(UserField.DISPLAYNAME, "newName")

    @Test
    fun editPhone() {
        val capability = GetCapabilitiesRemoteOperation().execute(nextcloudClient)
        assertTrue(capability.isSuccess)
        val expected =
            if (capability.resultData.version.isNewerOrEqual(NextcloudVersion.nextcloud_21)) {
                "+4955512345"
            } else {
                "+49555-12345"
            }

        assertEditAndReset(UserField.PHONE, "+49555-12345", expected)
    }

    @Test
    fun editAddress() = assertEditAndReset(UserField.ADDRESS, "NoName Street 123")

    @Test
    fun editWebsite() = assertEditAndReset(UserField.WEBSITE, "https://nextcloud.com")

    @Test
    fun editTwitter() = assertEditAndReset(UserField.TWITTER, "Nextclouders")

    private fun assertEditAndReset(
        field: UserField,
        value: String,
        expected: String = value
    ) = runBlocking {
        val before = repository.getCurrentUser()
        assertTrue(before.isSuccess)
        val oldValue = before.resultData.valueOf(field)

        assertTrue(repository.editUser(field, value).isSuccess)

        val after = repository.getCurrentUser()
        assertTrue(after.isSuccess)
        assertEquals(expected, after.resultData.valueOf(field))

        assertTrue(repository.editUser(field, oldValue.orEmpty()).isSuccess)
    }

    private fun User.valueOf(field: UserField): String? =
        when (field) {
            UserField.EMAIL -> email
            UserField.DISPLAYNAME -> displayName
            UserField.PHONE -> phone
            UserField.ADDRESS -> address
            UserField.WEBSITE -> website
            UserField.TWITTER -> twitter
        }

    @After
    fun resetCredentials() {
        val arguments = InstrumentationRegistry.getArguments()
        val loginName = arguments.getString("TEST_SERVER_USERNAME")
        val password = arguments.getString("TEST_SERVER_PASSWORD")

        nextcloudClient.credentials = Credentials.basic(loginName.orEmpty(), password.orEmpty())
    }

    companion object {
        private const val QUOTA_1GB = 1073741824L
    }
}
