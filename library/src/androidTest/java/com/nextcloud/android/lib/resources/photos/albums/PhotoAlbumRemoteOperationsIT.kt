/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.CreateFolderRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import org.apache.commons.httpclient.HttpStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Needs the Photos app on the test server; skipped without it. */
class PhotoAlbumRemoteOperationsIT : AbstractIT() {
    @Before
    fun before() {
        assumeTrue(
            "Photos app not installed",
            GetPhotoAlbumsRemoteOperation().execute(nextcloudClient).httpCode == HttpStatus.SC_MULTI_STATUS
        )
        assertTrue(CreateFolderRemoteOperation(FOLDER, true).execute(client).isSuccess)
    }

    @After
    fun deleteAlbums() {
        listOf(ALBUM, RENAMED).forEach { DeletePhotoAlbumRemoteOperation(it).execute(nextcloudClient) }
    }

    @Test
    fun createRenameAddRemoveDelete() {
        upload("$FOLDER/a b.jpg")

        assertTrue(CreatePhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).isSuccess)
        assertEquals(
            HttpStatus.SC_METHOD_NOT_ALLOWED,
            CreatePhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).httpCode
        )
        val update = UpdatePhotoAlbumRemoteOperation(ALBUM, location = "Lisbon & Porto")
        assertTrue(update.execute(nextcloudClient).isSuccess)
        assertTrue(AddToPhotoAlbumRemoteOperation(ALBUM, "$FOLDER/a b.jpg").execute(nextcloudClient).isSuccess)
        assertEquals(
            HttpStatus.SC_CONFLICT,
            AddToPhotoAlbumRemoteOperation(ALBUM, "$FOLDER/a b.jpg").execute(nextcloudClient).httpCode
        )

        val album = GetPhotoAlbumsRemoteOperation().execute(nextcloudClient).resultData!!.single { it.name == ALBUM }
        assertEquals(1, album.itemCount)
        assertEquals("Lisbon & Porto", album.location)

        assertTrue(RenamePhotoAlbumRemoteOperation(ALBUM, RENAMED).execute(nextcloudClient).isSuccess)
        val item = GetPhotoAlbumItemsRemoteOperation(RENAMED).execute(nextcloudClient).resultData!!.single()
        assertEquals("$FOLDER/a b.jpg", item.ownerPath)
        assertEquals(PhotoAlbumItem.ORIGIN_USER, item.origin)
        assertEquals("${item.fileId}-a b.jpg", item.childName)

        assertTrue(RemoveFromPhotoAlbumRemoteOperation(RENAMED, item.childName).execute(nextcloudClient).isSuccess)
        assertTrue(GetPhotoAlbumItemsRemoteOperation(RENAMED).execute(nextcloudClient).resultData!!.isEmpty())

        assertTrue(DeletePhotoAlbumRemoteOperation(RENAMED).execute(nextcloudClient).isSuccess)
        assertFalse(GetPhotoAlbumRemoteOperation(RENAMED).execute(nextcloudClient).isSuccess)
    }

    private fun upload(remotePath: String) {
        val localPath = getFile("gps.jpg").absolutePath
        assertTrue(
            UploadFileRemoteOperation(localPath, remotePath, "image/jpeg", RANDOM_MTIME).execute(client).isSuccess
        )
    }

    private companion object {
        const val FOLDER = "/photosAlbums"
        const val ALBUM = "Album ä & co"
        const val RENAMED = "Album renamed"
    }
}
