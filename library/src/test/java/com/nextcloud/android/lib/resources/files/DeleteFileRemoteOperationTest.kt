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

class DeleteFileRemoteOperationTest {
    @Test
    fun deletes() {
        val server = RecordingNextcloudClient(204)

        val result = DeleteFileRemoteOperation("/Photos/a b.jpg").execute(server.client)

        val request = server.requests.single()
        assertEquals("DELETE", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/a%20b.jpg", request.url.toString())
        assertNull(request.header("If-Match"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun sendsQuotedEtagAsIfMatch() {
        val server = RecordingNextcloudClient(204)

        DeleteFileRemoteOperation("/a.jpg", "abc").execute(server.client)
        DeleteFileRemoteOperation("/a.jpg", "\"abc\"").execute(server.client)

        assertEquals(listOf("\"abc\"", "\"abc\""), server.requests.map { it.header("If-Match") })
    }

    @Test
    fun changedEtagFails() {
        val result = DeleteFileRemoteOperation("/a.jpg", "abc").execute(RecordingNextcloudClient(412).client)

        assertFalse(result.isSuccess)
        assertEquals(412, result.httpCode)
    }
}
