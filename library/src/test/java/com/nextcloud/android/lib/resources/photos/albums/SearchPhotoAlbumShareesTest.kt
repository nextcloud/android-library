/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPhotoAlbumShareesTest {
    // Shaped as Nextcloud 33's core/autocomplete/get (some fields left out), plus an entry of another source
    private val body =
        """{"ocs":{"meta":{"status":"ok","statuscode":200,"message":"OK"},"data":[""" +
            """{"id":"admin","label":"admin","icon":"icon-user","source":"users","status":[],"subline":""},""" +
            """{"id":"bob","label":"Bob Example","icon":"icon-user","source":"users","status":[],"subline":""},""" +
            """{"id":"family","label":"Family","icon":"","source":"groups","status":[],"subline":""},""" +
            """{"id":"x@example.org","label":"x","icon":"","source":"emails"}]}}"""

    @Test
    fun asksForUsersAndGroups() {
        val server = RecordingNextcloudClient(200, body)

        val result = SearchPhotoAlbumShareesRemoteOperation("bo b&").execute(server.client)

        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals(
            "$BASE_URL/ocs/v2.php/core/autocomplete/get?search=bo+b%26&itemType=share-recipients" +
                "&shareTypes%5B%5D=0&shareTypes%5B%5D=1&limit=20&format=json",
            request.url.toString()
        )
        assertEquals("true", request.header("OCS-APIRequest"))
        assertTrue(result.isSuccess)
        assertEquals(
            listOf(
                PhotoAlbumCollaborator("bob", "Bob Example", PhotoAlbumCollaborator.TYPE_USER),
                PhotoAlbumCollaborator("family", "Family", PhotoAlbumCollaborator.TYPE_GROUP)
            ),
            result.resultData
        )
    }

    @Test
    fun emptyDataIsNoSharees() {
        val empty = """{"ocs":{"meta":{"status":"ok","statuscode":200},"data":[]}}"""
        assertEquals(emptyList<PhotoAlbumCollaborator>(), SearchPhotoAlbumShareesRemoteOperation.parse(empty, "admin"))
    }

    @Test
    fun failsOnError() {
        assertFalse(SearchPhotoAlbumShareesRemoteOperation("b").execute(RecordingNextcloudClient(401).client).isSuccess)
    }
}
