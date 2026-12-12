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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicPhotoAlbumTest {
    private fun fixture(name: String): String = javaClass.getResource("/photos/$name")!!.readText()

    @Test
    fun readsAlbumAndItemsInOneRequest() {
        val server = RecordingNextcloudClient(207, fixture("public_album.xml"))

        val result = GetPublicPhotoAlbumRemoteOperation(TOKEN).execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("$BASE_URL/remote.php/dav/photospublic/$TOKEN/", request.url.toString())
        assertEquals("1", request.header("Depth"))
        val body = request.bodyAsString()
        listOf("nc:original-name", "nc:nbItems", "nc:file-name", "nc:metadata-blurhash", "oc:fileid")
            .forEach { assertTrue(it, body.contains("<$it/>")) }
        assertTrue(result.isSuccess)
        val album = result.resultData!!
        assertEquals(TOKEN, album.album.name)
        assertEquals("PubTest", album.album.title)
        assertEquals(1, album.album.itemCount)
        val item = album.items.single()
        assertEquals(1301L, item.fileId)
        assertEquals("1301-pubtest1.jpg", item.childName)
        assertEquals("pubtest1.jpg", item.name)
        assertEquals("image/jpeg", item.mimeType)
        assertNull(item.ownerPath)
    }

    @Test
    fun unknownLinkFails() {
        val result = GetPublicPhotoAlbumRemoteOperation(TOKEN).execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun answerWithoutTheAlbumFails() {
        val result = GetPublicPhotoAlbumRemoteOperation(TOKEN).execute(RecordingNextcloudClient(207, EMPTY).client)

        assertFalse(result.isSuccess)
    }

    @Test
    fun previewAndOriginalAddresses() {
        assertEquals(
            "https://cloud.example.com/nc/index.php/apps/photos/api/v1/publicPreview/1301?x=256&y=256&token=$TOKEN",
            PublicPhotoAlbum.previewUri("https://cloud.example.com/nc/", TOKEN, 1301, 256)
        )
        assertEquals(
            "https://cloud.example.com/remote.php/dav/photospublic/$TOKEN/1301-a%20b.jpg",
            PublicPhotoAlbum.originalUri("https://cloud.example.com", TOKEN, "1301-a b.jpg")
        )
    }

    @Test
    fun credentialsAreTheTokenWithoutPassword() {
        // base64("1jFYKRYuDfTeN7SEvUGLYWUCc4o75TQT:")
        assertEquals("Basic MWpGWUtSWXVEZlRlTjdTRXZVR0xZV1VDYzRvNzVUUVQ6", PublicPhotoAlbum.credentials(TOKEN))
    }

    private companion object {
        const val TOKEN = "1jFYKRYuDfTeN7SEvUGLYWUCc4o75TQT"
        const val EMPTY = """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:"></d:multistatus>"""
    }
}
