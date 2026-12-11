/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.folders

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoFolderOperationsTest {
    private fun fixture(name: String): String = javaClass.getResource("/photos/folders/$name")!!.readText()

    @Test
    fun readsFolderWithSubfoldersAndFiles() {
        val server = RecordingNextcloudClient(207, fixture("folder_listing.xml"))

        val result = ReadPhotoFolderRemoteOperation("/FsFixture").execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.header("Depth"))
        assertEquals("$BASE_URL/remote.php/dav/files/admin/FsFixture/", request.url.toString())
        val body = request.bodyAsString()
        assertTrue(body.contains("<d:resourcetype/>"))
        assertTrue(body.contains("<oc:owner-display-name/>"))
        assertTrue(body.contains("<nc:metadata-photos-original_date_time/>"))
        assertFalse(body.contains("checksums"))

        val listing = result.resultData!!
        assertEquals(
            PhotoFolder(
                908,
                "/FsFixture",
                "FsFixture",
                "6b16e905af349",
                1796663557,
                "RGDNVCK",
                null,
                "admin",
                "admin",
                false
            ),
            listing.folder
        )
        assertEquals(
            listOf("/FsFixture/Trip", "/FsFixture/Docs", "/FsFixture/Hidden"),
            listing.subfolders.map {
                it.remotePath
            }
        )
        assertEquals(listOf("Trip", "Docs", "Hidden"), listing.subfolders.map { it.name })
        val file = listing.files.single()
        assertEquals(912L, file.fileId)
        assertEquals("/FsFixture/top.jpg", file.remotePath)
        assertEquals("image/jpeg", file.mimeType)
        assertEquals(true, file.hasPreview)
    }

    @Test
    fun readsWhoSharedAFolder() {
        val server = RecordingNextcloudClient(207, fixture("shared_folder_listing.xml"))

        val listing = ReadPhotoFolderRemoteOperation("/BobTrip/").execute(server.client).resultData!!

        assertEquals("shared", listing.folder.mountType)
        assertEquals("bob", listing.folder.ownerId)
        assertEquals("Bob Example", listing.folder.ownerDisplayName)
        assertEquals("shared", listing.files.single().mountType)
        assertTrue(listing.subfolders.isEmpty())
    }

    @Test
    fun readsHowFoldersAreShared() {
        val server = RecordingNextcloudClient(207, fixture("root_share_types.xml"))

        val listing = ReadPhotoFolderRemoteOperation("/").execute(server.client).resultData!!

        assertTrue(
            server.requests
                .single()
                .bodyAsString()
                .contains("<oc:share-types/>")
        )
        assertEquals(emptyList<Int>(), listing.folder.shareTypes)
        assertEquals(
            mapOf("Family" to listOf(0, 3), "Links" to listOf(3), "BobTrip" to emptyList()),
            listing.subfolders.associate { it.name to it.shareTypes }
        )
        val received = listing.subfolders.single { it.name == "BobTrip" }
        assertEquals("shared", received.mountType)
        assertEquals("Bob Example", received.ownerDisplayName)
        assertEquals("SRGDNVCK", received.permissions)
    }

    @Test
    fun readsTheRoot() {
        val server = RecordingNextcloudClient(207, fixture("folder_listing.xml"))

        ReadPhotoFolderRemoteOperation("/").execute(server.client)

        assertEquals(
            "$BASE_URL/remote.php/dav/files/admin/",
            server.requests
                .single()
                .url
                .toString()
        )
    }

    @Test
    fun missingFolderFails() {
        val server = RecordingNextcloudClient(404, "")

        val result = ReadPhotoFolderRemoteOperation("/Nope").execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(ResultCode.FILE_NOT_FOUND, result.code)
    }

    @Test
    fun emptyMultistatusFails() {
        val server = RecordingNextcloudClient(207, """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:"/>""")

        assertFalse(ReadPhotoFolderRemoteOperation("/FsFixture").execute(server.client).isSuccess)
    }

    @Test
    fun listsOwnFoldersOfTheOlderAnswer() {
        val server = RecordingNextcloudClient(200, fixture("folder_content_nc33.json"))

        val result = GetPhotoFolderContentRemoteOperation("/FsFixture", shared = false).execute(server.client)

        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$BASE_URL/index.php/apps/photos/api/v1/albums/FsFixture", request.url.toString())
        assertEquals("true", request.header("OCS-APIRequest"))
        assertEquals("application/json", request.header("Accept"))
        val content = result.resultData!!
        assertEquals(
            PhotoFolderNode(
                908,
                "/FsFixture",
                "FsFixture",
                true,
                "httpd/unix-directory",
                "6b16e905af349",
                1796663557,
                8574,
                "CKGWDR"
            ),
            content.folder
        )
        val (trip, photo) = content.children
        assertEquals("/FsFixture/Trip", trip.remotePath)
        assertTrue(trip.isFolder)
        assertEquals(909L, trip.fileId)
        assertEquals("top.jpg", photo.name)
        assertFalse(photo.isFolder)
        assertEquals("image/jpeg", photo.mimeType)
        assertNull(photo.ownerId)
    }

    @Test
    fun listsSharedFoldersAtTheRoot() {
        val server = RecordingNextcloudClient(200, fixture("shared_root_nc33.json"))

        val content = GetPhotoFolderContentRemoteOperation("/", shared = true).execute(server.client).resultData!!

        assertEquals(
            "$BASE_URL/index.php/apps/photos/api/v1/shared/",
            server.requests
                .single()
                .url
                .toString()
        )
        assertEquals("/", content.folder!!.remotePath)
        assertEquals(listOf("/BobTrip"), content.children.map { it.remotePath })
    }

    @Test
    fun readsTheNewerAnswerWithPreviews() {
        val server = RecordingNextcloudClient(200, fixture("folder_content_nc36.json"))

        val content =
            GetPhotoFolderContentRemoteOperation(
                "/Photos",
                shared = false
            ).execute(server.client).resultData!!

        val (folder, photo) = content.children
        assertEquals("Lisbon 2025", folder.name)
        assertEquals("6b02f66f8b100", folder.etag)
        assertEquals("admin", folder.ownerId)
        assertEquals(true, folder.favorite)
        assertEquals(1795356200L, folder.lastModified)
        assertEquals(listOf(2702L, 2703L, 2704L, 2705L), folder.previews.map { it.fileId })
        assertEquals("a1", folder.previews.first().etag)
        assertEquals(2690L, photo.fileId)
        assertEquals("image/heic", photo.mimeType)
        assertTrue(photo.previews.isEmpty())
    }

    @Test
    fun encodesThePath() {
        assertEquals(
            "$BASE_URL/index.php/apps/photos/api/v1/shared/Shared/Lisbon%202025/a%2Bb",
            GetPhotoFolderContentRemoteOperation.url(BASE_URL, "/Shared/Lisbon 2025/a+b/", shared = true)
        )
    }

    @Test
    fun missingFolderOfTheListingFails() {
        val server = RecordingNextcloudClient(404, "[]")

        val result = GetPhotoFolderContentRemoteOperation("/Nope", shared = false).execute(server.client)

        assertEquals(ResultCode.FILE_NOT_FOUND, result.code)
    }

    @Test
    fun unexpectedAnswerIsEmpty() {
        assertEquals(PhotoFolderContent(null, emptyList()), GetPhotoFolderContentRemoteOperation.parse("{}"))
    }
}
