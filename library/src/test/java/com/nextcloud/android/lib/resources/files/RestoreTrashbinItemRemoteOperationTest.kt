/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import android.net.Uri
import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic

class RestoreTrashbinItemRemoteOperationTest {
    private lateinit var uri: MockedStatic<Uri>

    @Before
    fun setUp() {
        // WebdavUtils.encodePath uses android.net.Uri, which is a stub in unit tests
        uri = mockStatic(Uri::class.java)
        uri.`when`<String> { Uri.encode(anyString(), anyString()) }.thenAnswer {
            it.getArgument<String>(0).replace(" ", "%20")
        }
    }

    @After
    fun tearDown() {
        uri.close()
    }

    @Test
    fun movesFromTrashToRestore() {
        val server = RecordingNextcloudClient(201)

        val result = RestoreTrashbinItemRemoteOperation("a b.jpg.d1700000000").execute(server.client)

        val request = server.requests.single()
        assertEquals("MOVE", request.method)
        assertEquals("$BASE_URL/remote.php/dav/trashbin/admin/trash/a%20b.jpg.d1700000000", request.url.toString())
        assertEquals(
            "$BASE_URL/remote.php/dav/trashbin/admin/restore/a%20b.jpg.d1700000000",
            request.header("Destination")
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun missingItemFails() {
        val result = RestoreTrashbinItemRemoteOperation("gone.d1").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }
}
