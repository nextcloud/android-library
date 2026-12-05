/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GetFileContentRemoteOperationTest {
    @Test
    fun readsContentAndEtag() {
        val server =
            RecordingNextcloudClient(200, body = """{"version":1}""", headers = mapOf("ETag" to "\"abc\""))

        val result = GetFileContentRemoteOperation("/.nextcloud-photos/album-covers.json").execute(server.client)

        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/.nextcloud-photos/album-covers.json", request.url.toString())
        assertTrue(result.isSuccess)
        assertEquals("""{"version":1}""", String(result.resultData.data))
        assertEquals("abc", result.resultData.etag)
    }

    @Test
    fun prefersTheOcEtagAndDropsWeakPrefix() {
        val server =
            RecordingNextcloudClient(200, body = "x", headers = mapOf("ETag" to "W/\"weak\"", "OC-ETag" to "\"oc\""))

        assertEquals("oc", GetFileContentRemoteOperation("/a").execute(server.client).resultData.etag)
        val weak = RecordingNextcloudClient(200, body = "x", headers = mapOf("ETag" to "W/\"weak\""))
        assertEquals("weak", GetFileContentRemoteOperation("/a").execute(weak.client).resultData.etag)
    }

    @Test
    fun missingFileIsNotFound() {
        val result = GetFileContentRemoteOperation("/a").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
        assertEquals(ResultCode.FILE_NOT_FOUND, result.code)
    }

    @Test
    fun refusesFilesLargerThanTheLimit() {
        val result =
            GetFileContentRemoteOperation("/a", maxBytes = 3).execute(RecordingNextcloudClient(200, "1234").client)

        assertFalse(result.isSuccess)
        assertEquals(ResultCode.OUT_OF_MEMORY, result.code)
    }
}
