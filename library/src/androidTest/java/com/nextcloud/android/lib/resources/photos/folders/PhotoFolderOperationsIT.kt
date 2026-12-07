/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.folders

import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.CreateFolderRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PhotoFolderOperationsIT : AbstractIT() {
    @Before
    fun before() {
        assertTrue(CreateFolderRemoteOperation("$FOLDER/Trip/", true).execute(client).isSuccess)
        assertTrue(CreateFolderRemoteOperation("$FOLDER/Docs/", true).execute(client).isSuccess)
        upload("gps.jpg", "$FOLDER/top.jpg", "image/jpeg")
        upload("gps.jpg", "$FOLDER/Trip/a.jpg", "image/jpeg")
        upload("textFile.txt", "$FOLDER/Docs/notes.txt", "text/plain")
    }

    @Test
    fun readFolderListsSubfoldersAndPhotos() {
        val result = ReadPhotoFolderRemoteOperation(FOLDER).execute(nextcloudClient)

        assertTrue(result.isSuccess)
        val listing = result.resultData!!
        assertEquals(FOLDER, listing.folder.remotePath)
        assertEquals(setOf("Trip", "Docs"), listing.subfolders.map { it.name }.toSet())
        val photo = listing.files.single()
        assertEquals("$FOLDER/top.jpg", photo.remotePath)
        assertEquals(GPS_JPG_WIDTH, photo.width)
    }

    @Test
    fun photosListingLeavesOutFoldersWithoutMedia() {
        val result = GetPhotoFolderContentRemoteOperation(FOLDER, shared = false).execute(nextcloudClient)

        assertTrue(result.isSuccess)
        val content = result.resultData!!
        assertEquals(FOLDER, content.folder!!.remotePath)
        assertEquals(setOf("$FOLDER/Trip", "$FOLDER/top.jpg"), content.children.map { it.remotePath }.toSet())
        assertTrue(
            GetPhotoFolderContentRemoteOperation(FOLDER, shared = true)
                .execute(nextcloudClient)
                .resultData!!
                .children
                .isEmpty()
        )
    }

    @Test
    fun missingFolderFails() {
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            ReadPhotoFolderRemoteOperation("/does-not-exist").execute(nextcloudClient).httpCode
        )
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            GetPhotoFolderContentRemoteOperation("/does-not-exist", shared = false).execute(nextcloudClient).httpCode
        )
    }

    private fun upload(
        asset: String,
        remotePath: String,
        mimeType: String
    ) {
        val localPath = getFile(asset).absolutePath
        assertTrue(UploadFileRemoteOperation(localPath, remotePath, mimeType, RANDOM_MTIME).execute(client).isSuccess)
    }

    private companion object {
        const val FOLDER = "/photoFolders"
        const val GPS_JPG_WIDTH = 451
    }
}
