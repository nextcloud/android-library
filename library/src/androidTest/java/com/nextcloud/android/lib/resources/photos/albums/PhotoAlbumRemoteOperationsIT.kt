/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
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

    @Test
    fun publicLinkIsCreatedReadBackAndRemoved() {
        assertTrue(CreatePhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).isSuccess)
        val link = PhotoAlbumCollaborator("", "Public link", PhotoAlbumCollaborator.TYPE_LINK)
        assertTrue(setCollaborators(listOf(link)))

        val shared = collaborators().single()
        assertEquals(PhotoAlbumCollaborator.TYPE_LINK, shared.type)
        assertEquals(LINK_TOKEN_LENGTH, shared.id.length)

        assertTrue(setCollaborators(emptyList()))
        assertTrue(collaborators().isEmpty())
    }

    @Test
    fun publicAlbumIsReadWithoutAnAccount() {
        upload("$FOLDER/a b.jpg")
        assertTrue(CreatePhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).isSuccess)
        assertTrue(AddToPhotoAlbumRemoteOperation(ALBUM, "$FOLDER/a b.jpg").execute(nextcloudClient).isSuccess)
        assertTrue(
            setCollaborators(listOf(PhotoAlbumCollaborator("", "Public link", PhotoAlbumCollaborator.TYPE_LINK)))
        )
        val token = collaborators().single().id
        val anonymous = NextcloudClient(nextcloudClient.baseUri, token, PublicPhotoAlbum.credentials(token), context)

        val public = GetPublicPhotoAlbumRemoteOperation(token).execute(anonymous).resultData!!

        assertEquals(ALBUM, public.album.title)
        assertEquals(1, public.album.itemCount)
        val item = public.items.single()
        assertEquals("a b.jpg", item.name)
        assertEquals(null, item.ownerPath)

        assertTrue(setCollaborators(emptyList()))
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            GetPublicPhotoAlbumRemoteOperation(token).execute(anonymous).httpCode
        )
    }

    @Test
    fun filtersAreStoredAndReadBack() {
        assertTrue(CreatePhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).isSuccess)
        val filters = """{"date-range":[{"start":1735689600000,"end":1738281600000}],"places":["Lisbon"]}"""
        assertTrue(UpdatePhotoAlbumRemoteOperation(ALBUM, filters = filters).execute(nextcloudClient).isSuccess)

        val album = GetPhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).resultData!!
        assertTrue(album.filters, album.filters!!.contains("\"places\":[\"Lisbon\"]"))
    }

    @Test
    fun sharesWithAUserFoundBySearch() {
        val other = client2.userId
        val self = nextcloudClient.getUserIdPlain()
        val search = SearchPhotoAlbumShareesRemoteOperation(other).execute(nextcloudClient)
        assertTrue(search.isSuccess)
        val sharee = search.resultData!!.first { it.id == other }
        assertTrue(search.resultData!!.none { it.type == PhotoAlbumCollaborator.TYPE_USER && it.id == self })

        assertTrue(CreatePhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).isSuccess)
        assertTrue(setCollaborators(listOf(sharee)))

        val collaborator = collaborators().single()
        assertEquals(other, collaborator.id)
        assertEquals(PhotoAlbumCollaborator.TYPE_USER, collaborator.type)
    }

    private fun setCollaborators(collaborators: List<PhotoAlbumCollaborator>): Boolean =
        UpdatePhotoAlbumRemoteOperation(ALBUM, collaborators = collaborators).execute(nextcloudClient).isSuccess

    private fun collaborators(): List<PhotoAlbumCollaborator> =
        GetPhotoAlbumRemoteOperation(ALBUM).execute(nextcloudClient).resultData!!.collaborators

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
        const val LINK_TOKEN_LENGTH = 32
    }
}
