/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.ReadFileRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import com.owncloud.android.lib.resources.files.model.RemoteFile
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetFavoriteRemoteOperationIT : AbstractIT() {
    @Test
    fun setAndUnsetFavorite() {
        val remotePath = "/favorite.txt"
        assertTrue(
            UploadFileRemoteOperation(createFile("favorite"), remotePath, "text/plain", RANDOM_MTIME)
                .execute(client)
                .isSuccess
        )

        assertTrue(SetFavoriteRemoteOperation(remotePath, true).execute(nextcloudClient).isSuccess)
        assertTrue(isFavorite(remotePath))

        assertTrue(SetFavoriteRemoteOperation(remotePath, false).execute(nextcloudClient).isSuccess)
        assertFalse(isFavorite(remotePath))
    }

    @Test
    fun missingFileFails() {
        val result = SetFavoriteRemoteOperation("/does-not-exist.txt", true).execute(nextcloudClient)

        assertFalse(result.isSuccess)
        assertEquals(HttpStatus.SC_NOT_FOUND, result.httpCode)
    }

    private fun isFavorite(remotePath: String): Boolean =
        (ReadFileRemoteOperation(remotePath).execute(client).data[0] as RemoteFile).isFavorite
}
