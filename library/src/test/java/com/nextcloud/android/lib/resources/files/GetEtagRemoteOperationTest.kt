/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GetEtagRemoteOperationTest {
    @Test
    fun propfindsDepthZeroAndStripsQuotes() {
        val server = RecordingNextcloudClient(207, javaClass.getResource("/dav/propfind_etag.xml")!!.readText())

        val result = GetEtagRemoteOperation("/Photos").execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos", request.url.toString())
        assertEquals("0", request.header("Depth"))
        assertTrue(request.bodyAsString().contains("<d:prop><d:getetag/></d:prop>"))
        assertTrue(result.isSuccess)
        assertEquals("6b11596b73bce", result.resultData)
    }

    @Test
    fun notFoundFails() {
        val result = GetEtagRemoteOperation("/missing").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun responseWithoutEtagFails() {
        val body =
            """<d:multistatus xmlns:d="DAV:"><d:response><d:href>/x</d:href></d:response></d:multistatus>"""

        val result = GetEtagRemoteOperation("/x").execute(RecordingNextcloudClient(207, body).client)

        assertFalse(result.isSuccess)
    }
}
