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

class PhotoAlbumReadOperationsTest {
    private val albums = "$BASE_URL/remote.php/dav/photos/admin/albums"

    private fun fixture(name: String): String = javaClass.getResource("/photos/$name")!!.readText()

    @Test
    fun listsOwnAlbums() {
        val server = RecordingNextcloudClient(207, fixture("albums_list.xml"))

        val result = GetPhotoAlbumsRemoteOperation().execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("$albums/", request.url.toString())
        assertEquals("1", request.header("Depth"))
        val body = request.bodyAsString()
        listOf("nc:last-photo", "nc:nbItems", "nc:location", "nc:dateRange", "nc:collaborators", "nc:cover")
            .forEach { assertTrue(it, body.contains("<$it/>")) }
        assertTrue(result.isSuccess)
        assertEquals(2, result.resultData!!.size)
    }

    @Test
    fun listsSharedAlbums() {
        val server = RecordingNextcloudClient(207, fixture("albums_list.xml"))

        GetPhotoAlbumsRemoteOperation(PhotoAlbumHome.SHARED).execute(server.client)

        assertEquals(
            "$BASE_URL/remote.php/dav/photos/admin/sharedalbums/",
            server.requests
                .single()
                .url
                .toString()
        )
    }

    @Test
    fun readsOneAlbum() {
        val server = RecordingNextcloudClient(207, fixture("albums_list.xml"))

        val result = GetPhotoAlbumRemoteOperation("Lisbon 2025 ä").execute(server.client)

        val request = server.requests.single()
        assertEquals("$albums/Lisbon%202025%20%C3%A4", request.url.toString())
        assertEquals("0", request.header("Depth"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun readsAlbumItems() {
        val server = RecordingNextcloudClient(207, fixture("album_items.xml"))

        val result = GetPhotoAlbumItemsRemoteOperation("Lisbon 2025 ä").execute(server.client)

        val request = server.requests.single()
        assertEquals("$albums/Lisbon%202025%20%C3%A4", request.url.toString())
        assertEquals("1", request.header("Depth"))
        assertTrue(request.bodyAsString().contains("<nc:photos-collection-file-original-filename/>"))
        assertEquals(listOf(12L), result.resultData!!.map { it.fileId })
    }

    @Test
    fun missingAlbumFails() {
        val result = GetPhotoAlbumItemsRemoteOperation("Gone").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }
}
