/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.ExistenceCheckRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import com.owncloud.android.lib.resources.trashbin.EmptyTrashbinRemoteOperation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrashbinRemoteOperationsIT : AbstractIT() {
    @Test
    fun listRestoreDeleteAndEmpty() {
        assertTrue(EmptyTrashbinRemoteOperation().execute(nextcloudClient).isSuccess)
        assertTrue(ReadTrashbinItemsRemoteOperation().execute(nextcloudClient).resultData.isEmpty())
        val first = "/trash one.jpg"
        val second = "/trash two.jpg"
        listOf(first, second).forEach { path ->
            assertTrue(
                UploadFileRemoteOperation(createFile("trash"), path, "image/jpeg", RANDOM_MTIME)
                    .execute(client)
                    .isSuccess
            )
            assertTrue(DeleteFileRemoteOperation(path).execute(nextcloudClient).isSuccess)
        }

        val items = ReadTrashbinItemsRemoteOperation().execute(nextcloudClient).resultData
        assertEquals(setOf("trash one.jpg", "trash two.jpg"), items.map { it.originalName }.toSet())
        assertTrue(items.all { it.mimeType == "image/jpeg" && !it.isFolder && it.deletionTime != null })
        val one = items.single { it.originalName == "trash one.jpg" }
        assertEquals("trash one.jpg", one.originalLocation)

        assertTrue(RestoreTrashbinItemRemoteOperation(one.trashName).execute(nextcloudClient).isSuccess)
        assertTrue(exists(first))

        val two = items.single { it.originalName == "trash two.jpg" }
        assertTrue(DeleteTrashbinItemRemoteOperation(two.trashName).execute(nextcloudClient).isSuccess)
        assertTrue(ReadTrashbinItemsRemoteOperation().execute(nextcloudClient).resultData.isEmpty())
        assertFalse(exists(second))

        assertTrue(DeleteFileRemoteOperation(first).execute(nextcloudClient).isSuccess)
        assertEquals(1, ReadTrashbinItemsRemoteOperation().execute(nextcloudClient).resultData.size)
        assertTrue(EmptyTrashbinRemoteOperation().execute(nextcloudClient).isSuccess)
        assertTrue(ReadTrashbinItemsRemoteOperation().execute(nextcloudClient).resultData.isEmpty())
    }

    private fun exists(remotePath: String): Boolean =
        ExistenceCheckRemoteOperation(remotePath, false).execute(client).isSuccess
}
