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
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadMediaFolderRemoteOperationTest {
    private fun fixture(name: String): String = javaClass.getResource("/photos/$name")!!.readText()

    @Test
    fun listsTheFilesOfAFolderWithoutItselfAndSubfolders() {
        val server = RecordingNextcloudClient(207, fixture("media_folder.xml"))

        val result = ReadMediaFolderRemoteOperation("/InstantUpload/Camera").execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.header("Depth"))
        assertEquals("$BASE_URL/remote.php/dav/files/admin/InstantUpload/Camera/", request.url.toString())
        val body = request.bodyAsString()
        listOf("d:resourcetype", "oc:size", "d:getlastmodified", "oc:checksums").forEach {
            assertTrue(it, body.contains("<$it/>"))
        }
        assertTrue(result.isSuccess)
        val files = result.resultData!!
        assertEquals(listOf("IMG_A.jpg", "IMG_B.jpg", "IMG_C.jpg"), files.map { it.name })
        assertEquals("/InstantUpload/Camera/IMG_B.jpg", files[1].remotePath)
        assertEquals(291L, files[1].size)
        assertEquals(1700000000L, files[1].lastModified)
        assertNull(files[1].checksums)
        assertEquals(1, files[2].checksums!!.size)
    }

    @Test
    fun missingFolderFails() {
        val server = RecordingNextcloudClient(404, "")

        val result = ReadMediaFolderRemoteOperation("/InstantUpload/Camera/").execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(ResultCode.FILE_NOT_FOUND, result.code)
        val url =
            server.requests
                .single()
                .url
                .toString()
        assertEquals("$BASE_URL/remote.php/dav/files/admin/InstantUpload/Camera/", url)
    }
}
