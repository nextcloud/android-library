/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoAlbumParserTest {
    private fun fixture(name: String) = javaClass.getResourceAsStream("/photos/$name")!!

    @Test
    fun parsesAlbumListOfNextcloud33() {
        val albums = fixture("albums_list.xml").use { PhotoAlbumParser.albums(it) }

        assertEquals(listOf("Lisbon 2025 ä", "Empty"), albums.map { it.name })
        val lisbon = albums.first()
        assertEquals(
            PhotoAlbum(
                name = "Lisbon 2025 ä",
                title = "Lisbon 2025 ä",
                lastPhotoFileId = 12,
                itemCount = 1,
                location = "Lisbon & Porto",
                dateRangeStart = 1796288078,
                dateRangeEnd = 1796288078,
                collaborators =
                    listOf(
                        PhotoAlbumCollaborator(
                            "Hch2tRjMQQthtw2b06qcdBQdBdmj2izz",
                            "Public link",
                            PhotoAlbumCollaborator.TYPE_LINK
                        )
                    )
            ),
            lisbon
        )
        // An empty album: last-photo -1, null dates, empty location.
        assertEquals(PhotoAlbum(name = "Empty", title = "Empty", itemCount = 0), albums[1])
    }

    @Test
    fun parsesExtendedProperties() {
        val xml =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>/remote.php/dav/photos/bob/albums/Trip/</d:href><d:propstat><d:prop>""" +
                """<nc:cover>42</nc:cover><nc:description>Summer &lt;3</nc:description>""" +
                """<nc:filters>{"places":["Lisbon"]}</nc:filters>""" +
                """<d:getlastmodified>Mon, 13 Jan 2025 13:15:00 GMT</d:getlastmodified>""" +
                """<d:resourcetype><d:collection/></d:resourcetype></d:prop>""" +
                """<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>"""

        val album = PhotoAlbumParser.album(xml.byteInputStream())!!

        assertEquals(42L, album.coverFileId)
        assertEquals("Summer <3", album.description)
        assertEquals("""{"places":["Lisbon"]}""", album.filters)
        assertEquals(1736774100L, album.lastModified)
        assertNull(album.itemCount)
    }

    @Test
    fun parsesAlbumItemsOfNextcloud33() {
        val items = fixture("album_items.xml").use { PhotoAlbumParser.items(it) }

        assertEquals(
            listOf(
                PhotoAlbumItem(
                    fileId = 12,
                    childName = "12-Frog.jpg",
                    name = "Frog.jpg",
                    ownerPath = "/Photos/Frog.jpg",
                    origin = PhotoAlbumItem.ORIGIN_USER,
                    mimeType = "image/jpeg",
                    size = 457744,
                    etag = "b151c96ab96de4bccdf03d606a6f2749",
                    lastModified = 1796288078,
                    favorite = false,
                    permissions = "GDNVW",
                    hasPreview = true,
                    hidden = false,
                    originalDateTime = 1341072915,
                    width = 1600,
                    height = 1067,
                    blurhash = "LRFEu.MxI[Ip~AR*WDj@Iqj[xZxY"
                )
            ),
            items
        )
    }

    @Test
    fun itemOfSomeoneElseHasNoOwnerPath() {
        val xml =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns" """ +
                """xmlns:nc="http://nextcloud.org/ns"><d:response>""" +
                """<d:href>/remote.php/dav/photos/bob/sharedalbums/Trip%20(alice)/7-a%2Bb.jpg</d:href>""" +
                """<d:propstat><d:prop><oc:fileid>7</oc:fileid><d:resourcetype/>""" +
                """<nc:photos-album-file-origin>filters</nc:photos-album-file-origin></d:prop>""" +
                """<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>"""

        val item = PhotoAlbumParser.items(xml.byteInputStream()).single()

        assertEquals("7-a+b.jpg", item.childName)
        assertEquals("a+b.jpg", item.name)
        assertNull(item.ownerPath)
        assertEquals(PhotoAlbumItem.ORIGIN_FILTERS, item.origin)
    }
}
