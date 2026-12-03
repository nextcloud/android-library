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

class SetFavoriteRemoteOperationTest {
    private fun multiStatus(status: String) =
        """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">""" +
            """<d:response><d:href>/remote.php/dav/files/admin/a.jpg</d:href><d:propstat>""" +
            """<d:prop><oc:favorite/></d:prop><d:status>HTTP/1.1 $status</d:status>""" +
            """</d:propstat></d:response></d:multistatus>"""

    @Test
    fun setsFavorite() {
        val server = RecordingNextcloudClient(207, multiStatus("200 OK"))

        val result = SetFavoriteRemoteOperation("/a.jpg", true).execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPPATCH", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/a.jpg", request.url.toString())
        assertTrue(request.bodyAsString().contains("<d:set><d:prop><oc:favorite>1</oc:favorite></d:prop></d:set>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun unsetsFavorite() {
        val server = RecordingNextcloudClient(207, multiStatus("200 OK"))

        val result = SetFavoriteRemoteOperation("/a.jpg", false).execute(server.client)

        assertTrue(
            server.requests
                .single()
                .bodyAsString()
                .contains("<oc:favorite>0</oc:favorite>")
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun failedPropertyStatusFails() {
        val result =
            SetFavoriteRemoteOperation("/a.jpg", true)
                .execute(RecordingNextcloudClient(207, multiStatus("403 Forbidden")).client)

        assertFalse(result.isSuccess)
    }

    @Test
    fun missingFileFails() {
        val result = SetFavoriteRemoteOperation("/a.jpg", true).execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }
}
