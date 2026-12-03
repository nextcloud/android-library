/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveRemoteOperationTest {
    @Test
    fun movesWithoutOverwrite() {
        val server = RecordingNextcloudClient(201)

        val result = MoveRemoteOperation("/Photos/a.jpg", "/Archive/b c.jpg").execute(server.client)

        val request = server.requests.single()
        assertEquals("MOVE", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/a.jpg", request.url.toString())
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Archive/b%20c.jpg", request.header("Destination"))
        assertEquals("F", request.header("Overwrite"))
        assertNull(request.header("If-Match"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun overwritesWithEtag() {
        val server = RecordingNextcloudClient(204)

        val result = MoveRemoteOperation("/a.jpg", "/b.jpg", etag = "abc", overwrite = true).execute(server.client)

        val request = server.requests.single()
        assertEquals("T", request.header("Overwrite"))
        assertEquals("\"abc\"", request.header("If-Match"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun existingTargetOrChangedEtagFails() {
        val result = MoveRemoteOperation("/a.jpg", "/b.jpg").execute(RecordingNextcloudClient(412).client)

        assertFalse(result.isSuccess)
        assertEquals(412, result.httpCode)
    }
}
