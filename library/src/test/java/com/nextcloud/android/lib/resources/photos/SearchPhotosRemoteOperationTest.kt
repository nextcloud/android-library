/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchCursor
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchQuery
import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPhotosRemoteOperationTest {
    private val query = PhotoSearchQuery(listOf("/Photos"), listOf("image/jpeg"), PhotoPropertySet.MINIMAL)

    private fun fixture(name: String): String = javaClass.getResource("/photos/$name")!!.readText()

    @Test
    fun sendsSearchToDavRootAndParsesPage() {
        val server = RecordingNextcloudClient(207, fixture("search_favorites.xml"))

        val result = SearchPhotosRemoteOperation(query.copy(pageSize = 1)).execute(server.client)

        val request = server.requests.single()
        assertEquals("SEARCH", request.method)
        assertEquals("$BASE_URL/remote.php/dav", request.url.toString())
        assertEquals("text/xml; charset=utf-8", request.body!!.contentType().toString())
        assertEquals(PhotoSearchRequestBody.build(query.copy(pageSize = 1), "admin"), request.bodyAsString())
        assertTrue(result.isSuccess)
        assertEquals(listOf(12L), result.resultData!!.entries.map { it.fileId })
        assertEquals(PhotoSearchCursor(1341072915, listOf(12)), result.resultData!!.nextCursor)
    }

    @Test
    fun shortPageHasNoNextCursor() {
        val server = RecordingNextcloudClient(207, fixture("search_full.xml"))

        val result = SearchPhotosRemoteOperation(query).execute(server.client)

        assertEquals(10, result.resultData!!.entries.size)
        assertNull(result.resultData!!.nextCursor)
    }

    @Test
    fun missingFolderFails() {
        val server = RecordingNextcloudClient(404, "File with name /Photos could not be located")

        val result = SearchPhotosRemoteOperation(query).execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun malformedResponseFails() {
        val server = RecordingNextcloudClient(207, "<d:multistatus")

        val result = SearchPhotosRemoteOperation(query).execute(server.client)

        assertFalse(result.isSuccess)
    }
}
