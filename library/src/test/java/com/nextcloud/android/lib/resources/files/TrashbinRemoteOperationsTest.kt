/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import android.net.Uri
import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic

class TrashbinRemoteOperationsTest {
    private lateinit var uri: MockedStatic<Uri>

    @Before
    fun setUp() {
        // WebdavUtils.encodePath uses android.net.Uri, which is a stub in unit tests
        uri = mockStatic(Uri::class.java)
        uri.`when`<String> { Uri.encode(anyString(), anyString()) }.thenAnswer {
            it.getArgument<String>(0).replace(" ", "%20")
        }
    }

    @After
    fun tearDown() {
        uri.close()
    }

    private fun fixture(name: String): String = javaClass.getResource("/dav/$name")!!.readText()

    @Test
    fun readsTheTrashBinNewestDeletionFirst() {
        val server = RecordingNextcloudClient(207, fixture("trashbin.xml"))

        val result = ReadTrashbinItemsRemoteOperation().execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("$BASE_URL/remote.php/dav/trashbin/admin/trash/", request.url.toString())
        assertEquals("1", request.header("Depth"))
        val body = request.bodyAsString()
        listOf("trashbin-filename", "trashbin-original-location", "trashbin-deletion-time", "fileid", "has-preview")
            .forEach { assertTrue(it, body.contains(it)) }
        assertTrue(result.isSuccess)
        val items = result.resultData
        assertEquals(listOf(983L, 972L, 974L), items.map { it.fileId })
        val video = items[0]
        assertEquals("IMG 1.mov.d1796667960", video.trashName)
        assertEquals("IMG 1.mov", video.originalName)
        assertEquals("Photos/2026/IMG 1.mov", video.originalLocation)
        assertEquals(1_796_667_960L, video.deletionTime)
        assertEquals("video/quicktime", video.mimeType)
        assertEquals(1_048_576L, video.size)
        assertEquals(true, video.hasPreview)
        assertEquals("admin", video.deletedBy)
        assertFalse(video.isFolder)
        val folder = items[1]
        assertTrue(folder.isFolder)
        assertEquals("Holiday + friends.d1796666989", folder.trashName)
        assertNull(folder.mimeType)
    }

    @Test
    fun anEmptyTrashBinHasNoItems() {
        val body =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:"><d:response>""" +
                "<d:href>/remote.php/dav/trashbin/admin/trash/</d:href><d:propstat><d:prop><d:resourcetype>" +
                "<d:collection/></d:resourcetype></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>" +
                "</d:response></d:multistatus>"

        val result = ReadTrashbinItemsRemoteOperation().execute(RecordingNextcloudClient(207, body).client)

        assertTrue(result.isSuccess)
        assertTrue(result.resultData.isEmpty())
    }

    @Test
    fun readingFailsWithoutTheTrashBin() {
        val result = ReadTrashbinItemsRemoteOperation().execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun deletesOneItemForGood() {
        val server = RecordingNextcloudClient(204)

        val result = DeleteTrashbinItemRemoteOperation("a b.jpg.d1700000000").execute(server.client)

        val request = server.requests.single()
        assertEquals("DELETE", request.method)
        assertEquals("$BASE_URL/remote.php/dav/trashbin/admin/trash/a%20b.jpg.d1700000000", request.url.toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun deletingAMissingItemFails() {
        val result = DeleteTrashbinItemRemoteOperation("gone.d1").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }
}
