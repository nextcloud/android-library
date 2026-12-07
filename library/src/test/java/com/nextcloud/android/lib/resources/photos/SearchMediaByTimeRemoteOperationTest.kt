/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.MediaTimeSearchQuery
import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMediaByTimeRemoteOperationTest {
    private val query = MediaTimeSearchQuery(from = 1700000000, to = 1714566645)

    private fun fixture(name: String): String = javaClass.getResource("/photos/$name")!!.readText()

    @Test
    fun sendsSearchAndParsesCandidates() {
        val server = RecordingNextcloudClient(207, fixture("search_media_by_time.xml"))

        val result = SearchMediaByTimeRemoteOperation(query).execute(server.client)

        val request = server.requests.single()
        assertEquals("SEARCH", request.method)
        assertEquals("$BASE_URL/remote.php/dav", request.url.toString())
        assertEquals(MediaTimeSearchRequestBody.build(query, "admin"), request.bodyAsString())
        assertTrue(result.isSuccess)
        val entries = result.resultData!!.entries
        assertEquals(listOf("IMG_B.jpg", "IMG_C.jpg", "IMG_A.jpg"), entries.map { it.name })
        val a = entries.last()
        assertEquals("/InstantUpload/Camera/IMG_A.jpg", a.remotePath)
        assertEquals(365L, a.size)
        assertEquals(1714566645L, a.lastModified)
        assertEquals(1714566645L, a.originalDateTime)
        assertEquals(16, a.width)
        val c = entries[1]
        assertEquals(listOf("SHA256:4a837db6d6a21a9bdfccff6ca21f72d1d4a671b59a5df76158629ff5f6b22ddf"), c.checksums)
        assertNull(result.resultData!!.nextOffset)
    }

    @Test
    fun fullPageHasNextOffset() {
        val server = RecordingNextcloudClient(207, fixture("search_media_by_time.xml"))

        val result = SearchMediaByTimeRemoteOperation(query.copy(pageSize = 3, offset = 3)).execute(server.client)

        assertEquals(6, result.resultData!!.nextOffset)
    }

    @Test
    fun missingFolderFails() {
        val server = RecordingNextcloudClient(404, "File with name /Photos could not be located")

        val result = SearchMediaByTimeRemoteOperation(query.copy(folder = "/Photos")).execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }
}
