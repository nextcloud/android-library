/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.contacts

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures recorded from Nextcloud 33 (its example contact Leon Green and two added ones). */
class GetContactBirthdaysRemoteOperationTest {
    private val home = "$BASE_URL/remote.php/dav/addressbooks/users/admin/"

    private fun fixture(name: String): String = javaClass.getResource("/contacts/$name")!!.readText()

    @Test
    fun readsTheBirthdaysOfTheUsersOwnAddressBooks() {
        val server =
            RecordingNextcloudClient(
                207,
                answers = listOf(207 to fixture("address_books_nc33.xml"), 207 to fixture("birthdays_nc33.xml"))
            )

        val result = GetContactBirthdaysRemoteOperation().execute(server.client)

        assertTrue(result.isSuccess)
        // The generated books (accounts, recently contacted) are not asked.
        assertEquals(2, server.requests.size)
        val (books, query) = server.requests
        assertEquals("PROPFIND", books.method)
        assertEquals(home, books.url.toString())
        assertEquals("1", books.header("Depth"))
        assertEquals("REPORT", query.method)
        assertEquals("${home}contacts/", query.url.toString())
        val body = query.bodyAsString()
        assertTrue(body.contains("""<c:prop-filter name="BDAY"/>"""))
        assertFalse(body.contains("PHOTO"))
        assertEquals(
            listOf(
                ContactBirthday("anna-1", "Anna Schmidt", "Anna", listOf("Anni"), 4, 12, 1985),
                ContactBirthday("ben-1", "Ben", null, emptyList(), 11, 27, null),
                ContactBirthday("0db5eba6-ff1c-4ecc-a842-4a0464fcc567", "Leon Green", null, emptyList(), 1, 1, 2000)
            ),
            result.resultData
        )
    }

    @Test
    fun aRefusedRequestFails() {
        val server = RecordingNextcloudClient(404)

        val result = GetContactBirthdaysRemoteOperation().execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
        assertEquals(1, server.requests.size)
    }
}
