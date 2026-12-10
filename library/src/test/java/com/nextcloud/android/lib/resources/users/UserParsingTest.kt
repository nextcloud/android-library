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
import com.owncloud.android.lib.ocs.OcsKotlinResponse
import com.owncloud.android.lib.ocs.ocsJson
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserParsingTest {
    @Test
    fun parsesCurrentUserResponse() {
        val json =
            """
            {
              "ocs": {
                "meta": { "status": "ok", "statuscode": 200, "message": "OK" },
                "data": {
                  "id": "user1",
                  "enabled": true,
                  "storageLocation": "/var/www/data/user1",
                  "display-name": "User One",
                  "email": "user1@example.com",
                  "phone": "",
                  "address": "NoName Street 123",
                  "website": "https://nextcloud.com",
                  "twitter": "Nextclouders",
                  "quota": {
                    "free": 100,
                    "used": 50,
                    "total": 150,
                    "relative": 33.3,
                    "quota": -3
                  },
                  "groups": ["admin", "users"],
                  "language": "en"
                }
              }
            }
            """.trimIndent()

        val user = decode(json)

        assertEquals("user1", user.id)
        assertEquals(true, user.enabled)
        assertEquals("User One", user.displayName)
        assertEquals("user1@example.com", user.email)
        assertEquals("", user.phone)
        assertEquals("NoName Street 123", user.address)
        assertEquals("https://nextcloud.com", user.website)
        assertEquals("Nextclouders", user.twitter)
        assertEquals(UserQuota(100, 50, 150, 33.3, UserQuota.SPACE_UNLIMITED), user.quota)
        assertEquals(listOf("admin", "users"), user.groups)
    }

    @Test
    fun parsesMinimalUserResponse() {
        val user = decode("""{ "ocs": { "data": { "id": "user2", "email": null } } }""")

        assertEquals("user2", user.id)
        assertNull(user.displayName)
        assertNull(user.email)
        assertNull(user.quota)
        assertTrue(user.groups.isEmpty())
    }

    @Test(expected = SerializationException::class)
    fun failsWithoutUserId() {
        decode("""{ "ocs": { "data": { "display-name": "No Id" } } }""")
    }

    @Test
    fun encodesEditUserRequest() {
        val json = ocsJson.encodeToString(EditUserRequest(UserField.DISPLAYNAME.key, "newName"))

        assertEquals("""{"key":"displayname","value":"newName"}""", json)
    }

    @Test
    fun fieldKeysMatchServerKeys() {
        assertEquals(
            listOf("email", "displayname", "phone", "address", "website", "twitter"),
            UserField.entries.map { it.key }
        )
    }

    private fun decode(json: String): User = ocsJson.decodeFromString<OcsKotlinResponse<User>>(json).ocs.data
}
