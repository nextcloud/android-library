/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.ReadFileRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import com.owncloud.android.lib.resources.files.model.RemoteFile
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemTagOperationsIT : AbstractIT() {
    @Test
    fun createAssignListAndUnassign() {
        val name = "tag-${System.currentTimeMillis()}"
        val path = "/$name.jpg"
        assertTrue(
            UploadFileRemoteOperation(getFile("gps.jpg").absolutePath, path, "image/jpeg", RANDOM_MTIME)
                .execute(client)
                .isSuccess
        )
        val fileId = (ReadFileRemoteOperation(path).execute(client).data[0] as RemoteFile).localId

        val tag = CreateSystemTagRemoteOperation(name).execute(nextcloudClient).resultData
        assertEquals(name, tag.name)
        assertEquals(HttpStatus.SC_CONFLICT, CreateSystemTagRemoteOperation(name).execute(nextcloudClient).httpCode)
        assertTrue(ReadSystemTagsRemoteOperation().execute(nextcloudClient).resultData.any { it.id == tag.id })

        assertTrue(AssignSystemTagRemoteOperation(fileId, tag.id).execute(nextcloudClient).isSuccess)
        // Again: already there.
        assertTrue(AssignSystemTagRemoteOperation(fileId, tag.id).execute(nextcloudClient).isSuccess)
        assertEquals(
            listOf(tag.id),
            ReadFileSystemTagsRemoteOperation(fileId).execute(nextcloudClient).resultData.map { it.id }
        )
        val inUse = ReadSystemTagsInUseRemoteOperation().execute(nextcloudClient).resultData.single { it.id == tag.id }
        assertEquals(1, inUse.filesAssigned)
        assertEquals(fileId, inUse.referenceFileId)
        assertEquals(
            listOf(path),
            ReadSystemTagFilesRemoteOperation(tag.id).execute(nextcloudClient).resultData.map { it.remotePath }
        )

        assertTrue(UnassignSystemTagRemoteOperation(fileId, tag.id).execute(nextcloudClient).isSuccess)
        assertTrue(UnassignSystemTagRemoteOperation(fileId, tag.id).execute(nextcloudClient).isSuccess)
        assertTrue(ReadSystemTagFilesRemoteOperation(tag.id).execute(nextcloudClient).resultData.isEmpty())
        assertFalse(AssignSystemTagRemoteOperation(fileId, Long.MAX_VALUE).execute(nextcloudClient).isSuccess)
    }
}
