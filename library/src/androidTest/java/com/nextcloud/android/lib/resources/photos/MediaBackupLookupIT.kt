/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.MediaTimeSearchQuery
import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.CreateFolderRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import com.owncloud.android.lib.resources.status.NextcloudVersion
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MediaBackupLookupIT : AbstractIT() {
    @Before
    fun before() {
        // metadata (original date time) is searchable since Nextcloud 28
        testOnlyOnServer(NextcloudVersion.nextcloud_28)
        assertTrue(CreateFolderRemoteOperation("$FOLDER/2024", true).execute(client).isSuccess)
    }

    @Test
    fun searchFindsMediaByModificationOrCaptureTime() {
        upload("gps.jpg", "$FOLDER/IMG_1.jpg", MTIME)

        val byModification =
            SearchMediaByTimeRemoteOperation(MediaTimeSearchQuery(MTIME - 1, MTIME + 1)).execute(nextcloudClient)
        val byCapture =
            SearchMediaByTimeRemoteOperation(
                MediaTimeSearchQuery(GPS_JPG_ORIGINAL_DATE_TIME, GPS_JPG_ORIGINAL_DATE_TIME, folder = FOLDER)
            ).execute(nextcloudClient)
        val elsewhere =
            SearchMediaByTimeRemoteOperation(
                MediaTimeSearchQuery(MTIME + HOUR, MTIME + 2 * HOUR, folder = FOLDER)
            ).execute(nextcloudClient)

        assertTrue(byModification.isSuccess)
        val found = byModification.resultData!!.entries.single { it.remotePath == "$FOLDER/IMG_1.jpg" }
        assertEquals(MTIME, found.lastModified)
        assertEquals(getFile("gps.jpg").length(), found.size)
        assertEquals(
            "$FOLDER/IMG_1.jpg",
            byCapture.resultData!!
                .entries
                .single()
                .remotePath
        )
        assertTrue(elsewhere.resultData!!.entries.isEmpty())
    }

    @Test
    fun folderListsItsFilesOnly() {
        upload("gps.jpg", "$FOLDER/IMG_1.jpg", MTIME)
        upload("imageFile.png", "$FOLDER/2024/IMG_2.png", MTIME)

        val result = ReadMediaFolderRemoteOperation(FOLDER).execute(nextcloudClient)

        assertTrue(result.isSuccess)
        val file = result.resultData!!.single()
        assertEquals("$FOLDER/IMG_1.jpg", file.remotePath)
        assertEquals(MTIME, file.lastModified)
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            ReadMediaFolderRemoteOperation("/does-not-exist").execute(nextcloudClient).httpCode
        )
        assertFalse(ReadMediaFolderRemoteOperation("/does-not-exist").execute(nextcloudClient).isSuccess)
    }

    private fun upload(
        asset: String,
        remotePath: String,
        mtime: Long
    ) {
        val localPath = getFile(asset).absolutePath
        assertTrue(UploadFileRemoteOperation(localPath, remotePath, "image/jpeg", mtime).execute(client).isSuccess)
    }

    private companion object {
        const val FOLDER = "/mediaBackupLookup"
        const val MTIME = 1_700_000_000L
        const val GPS_JPG_ORIGINAL_DATE_TIME = 1680191447L
        const val HOUR = 3600L
    }
}
