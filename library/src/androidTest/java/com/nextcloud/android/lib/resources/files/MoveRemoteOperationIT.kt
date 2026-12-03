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
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveRemoteOperationIT : AbstractIT() {
    @Test
    fun renameAndMove() {
        upload("/a b.txt")
        val etag = GetEtagRemoteOperation("/a b.txt").execute(nextcloudClient).resultData

        val wrongEtag = MoveRemoteOperation("/a b.txt", "/renamed ä.txt", etag = "wrong").execute(nextcloudClient)
        assertEquals(HttpStatus.SC_PRECONDITION_FAILED, wrongEtag.httpCode)

        assertTrue(MoveRemoteOperation("/a b.txt", "/renamed ä.txt", etag = etag).execute(nextcloudClient).isSuccess)
        assertTrue(exists("/renamed ä.txt"))
        assertFalse(exists("/a b.txt"))
    }

    @Test
    fun existingTargetNeedsOverwrite() {
        upload("/source.txt")
        upload("/target.txt")

        val refused = MoveRemoteOperation("/source.txt", "/target.txt").execute(nextcloudClient)
        assertEquals(HttpStatus.SC_PRECONDITION_FAILED, refused.httpCode)

        assertTrue(
            MoveRemoteOperation("/source.txt", "/target.txt", overwrite = true).execute(nextcloudClient).isSuccess
        )
        assertFalse(exists("/source.txt"))
    }

    @Test
    fun missingParentFails() {
        upload("/orphan.txt")

        val result = MoveRemoteOperation("/orphan.txt", "/no-such-folder/orphan.txt").execute(nextcloudClient)

        assertEquals(HttpStatus.SC_CONFLICT, result.httpCode)
    }

    private fun upload(remotePath: String) {
        assertTrue(
            UploadFileRemoteOperation(createFile("move"), remotePath, "text/plain", RANDOM_MTIME)
                .execute(client)
                .isSuccess
        )
    }

    private fun exists(remotePath: String): Boolean =
        ExistenceCheckRemoteOperation(remotePath, false).execute(client).isSuccess
}
