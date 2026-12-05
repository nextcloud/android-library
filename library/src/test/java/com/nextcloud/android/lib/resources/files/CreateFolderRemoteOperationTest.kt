/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateFolderRemoteOperationTest {
    private val root = "$BASE_URL/remote.php/dav/files/admin"

    @Test
    fun createsFolder() {
        val server = RecordingNextcloudClient(201)

        assertTrue(CreateFolderRemoteOperation("/Photos/2026/").execute(server.client).isSuccess)

        assertEquals(listOf("MKCOL $root/Photos/2026"), server.requests.map { "${it.method} ${it.url}" })
    }

    @Test
    fun existingFolderIsFine() {
        assertTrue(CreateFolderRemoteOperation("/Photos").execute(RecordingNextcloudClient(405).client).isSuccess)
    }

    @Test
    fun createsMissingParents() {
        val existing = mutableSetOf("$root/Photos")
        val server =
            RecordingNextcloudClient(201, codes = { request ->
                val parent = request.url.toString().substringBeforeLast('/')
                when {
                    request.url.toString() in existing -> 405
                    parent != root && parent !in existing -> 409
                    else -> 201.also { existing += request.url.toString() }
                }
            })

        assertTrue(CreateFolderRemoteOperation("/Photos/a/b").execute(server.client).isSuccess)

        assertEquals(
            listOf("$root/Photos/a/b", "$root/Photos/a", "$root/Photos/a/b"),
            server.requests.map { it.url.toString() }
        )
    }

    @Test
    fun missingParentFailsWithoutCreateParents() {
        val result =
            CreateFolderRemoteOperation("/a/b", createParents = false).execute(RecordingNextcloudClient(409).client)

        assertFalse(result.isSuccess)
        assertEquals(409, result.httpCode)
    }
}
