/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.files.GetEtagRemoteOperation
import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchQuery
import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.CreateFolderRemoteOperation
import com.owncloud.android.lib.resources.files.ToggleFavoriteRemoteOperation
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation
import com.owncloud.android.lib.resources.status.NextcloudVersion
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SearchPhotosRemoteOperationIT : AbstractIT() {
    private val query = PhotoSearchQuery(listOf(FOLDER), MIME_TYPES)

    @Before
    fun before() {
        // metadata (original date time) is searchable since Nextcloud 28
        testOnlyOnServer(NextcloudVersion.nextcloud_28)
        assertTrue(CreateFolderRemoteOperation(FOLDER, true).execute(client).isSuccess)
    }

    @Test
    fun searchReturnsFullProperties() {
        upload("gps.jpg", "$FOLDER/gps.jpg", "image/jpeg")

        val result = SearchPhotosRemoteOperation(query).execute(nextcloudClient)

        assertTrue(result.isSuccess)
        val photo = result.resultData!!.entries.single()
        assertEquals("$FOLDER/gps.jpg", photo.remotePath)
        assertEquals("gps.jpg", photo.name)
        assertEquals("image/jpeg", photo.mimeType)
        assertEquals(GPS_JPG_ORIGINAL_DATE_TIME, photo.originalDateTime)
        assertEquals(GPS_JPG_WIDTH, photo.width)
        assertEquals(GPS_JPG_HEIGHT, photo.height)
        assertNotNull(photo.latitude)
        assertNotNull(photo.longitude)
        assertNotNull(photo.etag)
        assertEquals(false, photo.favorite)
        assertEquals(false, photo.hidden)
    }

    @Test
    fun keysetPagingReturnsEveryFileOnce() {
        // the copies share their original date time, so pages end within a group of equal times
        repeat(COPIES) { upload("gps.jpg", "$FOLDER/copy $it.jpg", "image/jpeg") }
        upload("imageFile.png", "$FOLDER/image.png", "image/png")
        upload("videoFile.mp4", "$FOLDER/video.mp4", "video/mp4")

        val all = searchAll(query.copy(propertySet = PhotoPropertySet.MINIMAL, pageSize = 2))
        val single = SearchPhotosRemoteOperation(query).execute(nextcloudClient).resultData!!.entries

        assertEquals(COPIES + 2, all.size)
        assertEquals(single.map { it.fileId }.toSet(), all.map { it.fileId }.toSet())
        assertEquals(all.size, all.map { it.fileId }.toSet().size)
    }

    @Test
    fun favoritesOnly() {
        upload("gps.jpg", "$FOLDER/a.jpg", "image/jpeg")
        upload("gps.jpg", "$FOLDER/b.jpg", "image/jpeg")
        assertTrue(ToggleFavoriteRemoteOperation(true, "$FOLDER/b.jpg").execute(client).isSuccess)

        val result =
            SearchPhotosRemoteOperation(query.copy(propertySet = PhotoPropertySet.MINIMAL, favoritesOnly = true))
                .execute(nextcloudClient)

        assertTrue(result.isSuccess)
        val favorite = result.resultData!!.entries.single()
        assertEquals("$FOLDER/b.jpg", favorite.remotePath)
        assertEquals(true, favorite.favorite)
    }

    @Test
    fun changedSince() {
        val before = System.currentTimeMillis() / MILLI_TO_SECOND - HOUR
        upload("gps.jpg", "$FOLDER/new.jpg", "image/jpeg")

        val changed =
            SearchPhotosRemoteOperation(
                query.copy(propertySet = PhotoPropertySet.RECONCILIATION, changedSince = before)
            ).execute(nextcloudClient)
        val later =
            SearchPhotosRemoteOperation(query.copy(changedSince = before + 2 * HOUR)).execute(nextcloudClient)

        assertEquals(
            "$FOLDER/new.jpg",
            changed.resultData!!
                .entries
                .single()
                .remotePath
        )
        assertTrue(later.resultData!!.entries.isEmpty())
    }

    @Test
    fun missingFolderFails() {
        val result =
            SearchPhotosRemoteOperation(
                query.copy(folders = listOf("/does-not-exist"))
            ).execute(nextcloudClient)

        assertFalse(result.isSuccess)
        assertEquals(HttpStatus.SC_NOT_FOUND, result.httpCode)
    }

    @Test
    fun folderEtagChangesWithContent() {
        val first = GetEtagRemoteOperation(FOLDER).execute(nextcloudClient)
        upload("gps.jpg", "$FOLDER/etag.jpg", "image/jpeg")
        val second = GetEtagRemoteOperation(FOLDER).execute(nextcloudClient)

        assertTrue(first.isSuccess)
        assertTrue(second.isSuccess)
        assertFalse(first.resultData!!.contains("\""))
        assertNotEquals(first.resultData, second.resultData)
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            GetEtagRemoteOperation("/does-not-exist").execute(nextcloudClient).httpCode
        )
    }

    private fun searchAll(first: PhotoSearchQuery): List<PhotoEntry> {
        val entries = mutableListOf<PhotoEntry>()
        var query: PhotoSearchQuery? = first
        while (query != null) {
            val result = SearchPhotosRemoteOperation(query).execute(nextcloudClient)
            assertTrue(result.isSuccess)
            entries += result.resultData!!.entries
            query = result.resultData!!.nextCursor?.let { query!!.copy(cursor = it) }
        }
        return entries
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
        const val FOLDER = "/photosSearch"
        val MIME_TYPES = listOf("image/jpeg", "image/png", "image/heic", "video/mp4", "video/quicktime")
        const val COPIES = 3
        const val GPS_JPG_ORIGINAL_DATE_TIME = 1680191447L
        const val GPS_JPG_WIDTH = 451
        const val GPS_JPG_HEIGHT = 529
        const val HOUR = 3600L
    }
}
