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
import com.owncloud.android.lib.resources.trashbin.ReadTrashbinFolderRemoteOperation
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteFileRemoteOperationIT : AbstractIT() {
    @Test
    fun deleteToTrashAndRestore() {
        assertTrue(EmptyTrashbinRemoteOperation().execute(nextcloudClient).isSuccess)
        val remotePath = "/delete me.txt"
        assertTrue(
            UploadFileRemoteOperation(createFile("delete"), remotePath, "text/plain", RANDOM_MTIME)
                .execute(client)
                .isSuccess
        )
        val etag = GetEtagRemoteOperation(remotePath).execute(nextcloudClient).resultData

        val wrongEtag = DeleteFileRemoteOperation(remotePath, "wrong").execute(nextcloudClient)
        assertEquals(HttpStatus.SC_PRECONDITION_FAILED, wrongEtag.httpCode)
        assertTrue(exists(remotePath))

        assertTrue(DeleteFileRemoteOperation(remotePath, etag).execute(nextcloudClient).isSuccess)
        assertFalse(exists(remotePath))

        val trashed = ReadTrashbinFolderRemoteOperation("/").execute(client).resultData.single()
        assertTrue(RestoreTrashbinItemRemoteOperation(trashed.remotePath).execute(nextcloudClient).isSuccess)
        assertTrue(exists(remotePath))
    }

    @Test
    fun missingFileFails() {
        val result = DeleteFileRemoteOperation("/does-not-exist.txt").execute(nextcloudClient)

        assertFalse(result.isSuccess)
        assertEquals(HttpStatus.SC_NOT_FOUND, result.httpCode)
    }

    private fun exists(remotePath: String): Boolean =
        ExistenceCheckRemoteOperation(remotePath, false).execute(client).isSuccess
}
