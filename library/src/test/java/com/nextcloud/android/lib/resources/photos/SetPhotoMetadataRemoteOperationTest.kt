/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetPhotoMetadataRemoteOperationTest {
    /** A PROPPATCH answer with [props] (`nc:` names) in a propstat of [status]. */
    private fun multiStatus(
        status: String,
        vararg props: String
    ) = """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
        """<d:response><d:href>/remote.php/dav/files/admin/Photos/a.jpg</d:href><d:propstat><d:prop>""" +
        props.joinToString("") { "<nc:$it/>" } +
        """</d:prop><d:status>HTTP/1.1 $status</d:status></d:propstat></d:response></d:multistatus>"""

    @Test
    fun setsDateAndPosition() {
        val server = RecordingNextcloudClient(207, multiStatus("200 OK", DATE, GPS))

        val result =
            SetPhotoMetadataRemoteOperation("/Photos/a.jpg", 1_736_774_100L, 38.7174, -9.1331)
                .execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPPATCH", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/a.jpg", request.url.toString())
        val body = request.bodyAsString()
        assertTrue(body, body.contains("<nc:$DATE>1736774100</nc:$DATE>"))
        assertTrue(
            body,
            body.contains("<nc:$GPS><nc:latitude>38.7174</nc:latitude><nc:longitude>-9.1331</nc:longitude></nc:$GPS>")
        )
        assertFalse(body.contains("<d:remove>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun removesPosition() {
        val server = RecordingNextcloudClient(207, multiStatus("200 OK", GPS))

        val result = SetPhotoMetadataRemoteOperation("/a.jpg", removeLocation = true).execute(server.client)

        val body = server.requests.single().bodyAsString()
        assertTrue(body, body.contains("<d:remove><d:prop><nc:$GPS/></d:prop></d:remove>"))
        assertFalse(body.contains("<d:set>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun setsDateAndRemovesPositionInOneRequest() {
        val server = RecordingNextcloudClient(207, multiStatus("200 OK", DATE, GPS))

        val result =
            SetPhotoMetadataRemoteOperation("/a.jpg", 100L, 1.0, 2.0, removeLocation = true).execute(server.client)

        val body = server.requests.single().bodyAsString()
        assertTrue(body.contains("<d:set><d:prop><nc:$DATE>100</nc:$DATE></d:prop></d:set>"))
        assertTrue(body.contains("<d:remove><d:prop><nc:$GPS/></d:prop></d:remove>"))
        assertFalse(body.contains("<nc:latitude>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun writesSmallAndLargeDegreesWithoutExponent() {
        val body = SetPhotoMetadataRemoteOperation("/a.jpg", latitude = 0.00001, longitude = 179.99999).requestBody()

        assertTrue(body, body.contains("<nc:latitude>0.00001</nc:latitude><nc:longitude>179.99999</nc:longitude>"))
    }

    @Test
    fun nothingToChangeSendsNothing() {
        val server = RecordingNextcloudClient(207, multiStatus("200 OK"))

        val result = SetPhotoMetadataRemoteOperation("/a.jpg", latitude = 1.0).execute(server.client)

        assertTrue(server.requests.isEmpty())
        assertTrue(result.isSuccess)
    }

    @Test
    fun refusedPropertyFails() {
        val answer =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>/remote.php/dav/files/admin/a.jpg</d:href>""" +
                """<d:propstat><d:prop><nc:$DATE/></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>""" +
                """<d:propstat><d:prop><nc:$GPS/></d:prop><d:status>HTTP/1.1 403 Forbidden</d:status></d:propstat>""" +
                """</d:response></d:multistatus>"""

        val partly =
            SetPhotoMetadataRemoteOperation("/a.jpg", 100L, 1.0, 2.0)
                .execute(RecordingNextcloudClient(207, answer).client)

        assertFalse(partly.isSuccess)
    }

    @Test
    fun olderServersFail() {
        // Nextcloud 33 and 34: FilesMetadataException "you do not have enough rights to update ..."
        val result = SetPhotoMetadataRemoteOperation("/a.jpg", 100L).execute(RecordingNextcloudClient(500).client)

        assertFalse(result.isSuccess)
        assertEquals(500, result.httpCode)
    }

    @Test
    fun readOnlyFileFails() {
        val result = SetPhotoMetadataRemoteOperation("/a.jpg", 100L).execute(RecordingNextcloudClient(403).client)

        assertFalse(result.isSuccess)
        assertEquals(403, result.httpCode)
    }

    private companion object {
        const val DATE = "metadata-photos-original_date_time"
        const val GPS = "metadata-photos-gps"
    }
}
