/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@Suppress("TooManyFunctions") // one test per request shape
class PhotoAlbumWriteOperationsTest {
    private val albums = "$BASE_URL/remote.php/dav/photos/admin/albums"
    private val sharedAlbum = "$BASE_URL/remote.php/dav/photos/admin/sharedalbums/Trip%20%28bob%29"

    @Test
    fun createsWithMkcol() {
        val server = RecordingNextcloudClient(201)

        val result = CreatePhotoAlbumRemoteOperation("Trip & more").execute(server.client)

        val request = server.requests.single()
        assertEquals("MKCOL", request.method)
        assertEquals("$albums/Trip%20%26%20more", request.url.toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun createOfExistingNameFails() {
        val result = CreatePhotoAlbumRemoteOperation("Trip").execute(RecordingNextcloudClient(405).client)

        assertFalse(result.isSuccess)
        assertEquals(405, result.httpCode)
    }

    @Test
    fun renamesWithMoveWithoutOverwrite() {
        val server = RecordingNextcloudClient(201)

        val result = RenamePhotoAlbumRemoteOperation("Trip", "Trip 2").execute(server.client)

        val request = server.requests.single()
        assertEquals("MOVE", request.method)
        assertEquals("$albums/Trip", request.url.toString())
        assertEquals("$albums/Trip%202", request.header("Destination"))
        assertEquals("F", request.header("Overwrite"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun renameOntoExistingAlbumFails() {
        assertFalse(RenamePhotoAlbumRemoteOperation("a", "b").execute(RecordingNextcloudClient(412).client).isSuccess)
    }

    @Test
    fun deletes() {
        val server = RecordingNextcloudClient(204)

        val result = DeletePhotoAlbumRemoteOperation("Trip").execute(server.client)

        assertEquals("DELETE", server.requests.single().method)
        assertEquals(
            "$albums/Trip",
            server.requests
                .single()
                .url
                .toString()
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun addsWithCopyFromFiles() {
        val server = RecordingNextcloudClient(201)

        val result = AddToPhotoAlbumRemoteOperation("Trip", "/Photos/2024/IMG 1.jpg").execute(server.client)

        val request = server.requests.single()
        assertEquals("COPY", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/2024/IMG%201.jpg", request.url.toString())
        assertEquals("$albums/Trip/IMG%201.jpg", request.header("Destination"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun addsOwnFileToSharedAlbum() {
        val server = RecordingNextcloudClient(201)

        val result =
            AddToPhotoAlbumRemoteOperation("Trip (bob)", "/Photos/a.jpg", PhotoAlbumHome.SHARED)
                .execute(server.client)

        val request = server.requests.single()
        assertEquals("COPY", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/a.jpg", request.url.toString())
        assertEquals(
            "$sharedAlbum/a.jpg",
            request.header("Destination")
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun leavesSharedAlbumWithDelete() {
        val server = RecordingNextcloudClient(204)

        val result = DeletePhotoAlbumRemoteOperation("Trip (bob)", PhotoAlbumHome.SHARED).execute(server.client)

        assertEquals(
            "$BASE_URL/remote.php/dav/photos/admin/sharedalbums/Trip%20%28bob%29",
            server.requests
                .single()
                .url
                .toString()
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun addOfFileInAlbumAlreadyReports409() {
        val result = AddToPhotoAlbumRemoteOperation("Trip", "/a.jpg").execute(RecordingNextcloudClient(409).client)

        assertFalse(result.isSuccess)
        assertEquals(409, result.httpCode)
    }

    @Test
    fun removesTheChild() {
        val server = RecordingNextcloudClient(204)

        val result = RemoveFromPhotoAlbumRemoteOperation("Trip", "12-Frog 1.jpg").execute(server.client)

        val request = server.requests.single()
        assertEquals("DELETE", request.method)
        assertEquals("$albums/Trip/12-Frog%201.jpg", request.url.toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun updatesLocationEscaped() {
        val response =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>/remote.php/dav/photos/admin/albums/Trip</d:href><d:propstat><d:prop>""" +
                """<nc:location/></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>""" +
                """</d:multistatus>"""
        val server = RecordingNextcloudClient(207, response)

        val result = UpdatePhotoAlbumRemoteOperation("Trip", location = "Lisbon & <Porto>").execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPPATCH", request.method)
        assertTrue(request.bodyAsString().contains("<nc:location>Lisbon &amp; &lt;Porto&gt;</nc:location>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun updateFailsWhenAPropertyWasRefused() {
        val response =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>/remote.php/dav/photos/admin/albums/Trip</d:href>""" +
                """<d:propstat><d:prop><nc:location/></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>""" +
                """<d:propstat><d:prop><nc:cover/></d:prop><d:status>HTTP/1.1 404 Not Found</d:status></d:propstat>""" +
                """</d:response></d:multistatus>"""

        val result =
            UpdatePhotoAlbumRemoteOperation("Trip", location = "x", coverFileId = 3)
                .execute(RecordingNextcloudClient(207, response).client)

        assertFalse(result.isSuccess)
    }

    @Test
    fun setsCollaboratorsAsJsonInXml() {
        val response =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>/remote.php/dav/photos/admin/albums/Trip</d:href><d:propstat><d:prop>""" +
                """<nc:collaborators/></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>""" +
                """</d:multistatus>"""
        val server = RecordingNextcloudClient(207, response)
        val collaborators =
            listOf(
                PhotoAlbumCollaborator("bob", "Bob \"B\"", PhotoAlbumCollaborator.TYPE_USER),
                PhotoAlbumCollaborator("family", "Family", PhotoAlbumCollaborator.TYPE_GROUP),
                PhotoAlbumCollaborator("", "Public link", PhotoAlbumCollaborator.TYPE_LINK)
            )

        val result = UpdatePhotoAlbumRemoteOperation("Trip", collaborators = collaborators).execute(server.client)

        val body = server.requests.single().bodyAsString()
        val json =
            """[{"id":"bob","label":"Bob \"B\"","type":0},{"id":"family","label":"Family","type":1},""" +
                """{"id":"","label":"Public link","type":3}]"""
        assertTrue(body, body.contains("<nc:collaborators>" + json.replace("\"", "&quot;") + "</nc:collaborators>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun setsFiltersAsJsonInXml() {
        val response =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>/remote.php/dav/photos/admin/albums/Trip</d:href><d:propstat><d:prop>""" +
                """<nc:filters/></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>""" +
                """</d:multistatus>"""
        val server = RecordingNextcloudClient(207, response)
        val filters = """{"date-range":[{"start":1735689600000,"end":1738281600000}],"places":["Lisbon"]}"""

        val result = UpdatePhotoAlbumRemoteOperation("Trip", filters = filters).execute(server.client)

        val body = server.requests.single().bodyAsString()
        assertTrue(body, body.contains("<nc:filters>" + filters.replace("\"", "&quot;") + "</nc:filters>"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun emptyCollaboratorsUnshareEverything() {
        assertEquals("[]", UpdatePhotoAlbumRemoteOperation.collaboratorsJson(emptyList()))
    }
}
