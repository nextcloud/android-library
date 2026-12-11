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
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyRemoteOperationTest {
    @Test
    fun copiesWithoutOverwrite() {
        val server = RecordingNextcloudClient(201)

        val result = CopyRemoteOperation("/Photos/a.jpg", "/Family/b c.jpg").execute(server.client)

        val request = server.requests.single()
        assertEquals("COPY", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/a.jpg", request.url.toString())
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Family/b%20c.jpg", request.header("Destination"))
        assertEquals("F", request.header("Overwrite"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun overwrites() {
        val server = RecordingNextcloudClient(204)

        val result = CopyRemoteOperation("/a.jpg", "/b.jpg", overwrite = true).execute(server.client)

        assertEquals("T", server.requests.single().header("Overwrite"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun existingTargetFails() {
        val result = CopyRemoteOperation("/a.jpg", "/b.jpg").execute(RecordingNextcloudClient(412).client)

        assertFalse(result.isSuccess)
        assertEquals(412, result.httpCode)
    }

    @Test
    fun missingParentFails() {
        val result = CopyRemoteOperation("/a.jpg", "/Nope/b.jpg").execute(RecordingNextcloudClient(409).client)

        assertFalse(result.isSuccess)
        assertEquals(409, result.httpCode)
    }
}
