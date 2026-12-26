/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// search_*.xml are SEARCH responses recorded from Nextcloud 33 with Photos, for the bodies the builder sends
class PhotoEntryParserTest {
    private fun parse(fixture: String): List<PhotoEntry> =
        javaClass.getResourceAsStream("/photos/$fixture")!!.use { PhotoEntryParser.parse(it, USER) }

    private fun List<PhotoEntry>.byName(name: String): PhotoEntry = single { it.name == name }

    @Test
    fun parsesFullPropertiesOfAPhoto() {
        val entries = parse("search_full.xml")

        assertEquals(10, entries.size)
        val photo = entries.byName("gps.jpg")
        assertEquals(90L, photo.fileId)
        assertEquals("/Photos/AgentProbe/gps.jpg", photo.remotePath)
        assertEquals("image/jpeg", photo.mimeType)
        assertEquals(57023L, photo.size)
        assertEquals("de8e11893d445ce59a0014407c354d75", photo.etag)
        assertEquals(1796299281L, photo.lastModified)
        assertEquals(1796299282L, photo.uploadTime)
        assertEquals(false, photo.favorite)
        assertEquals("RGDNVW", photo.permissions)
        assertEquals("", photo.mountType)
        assertEquals(USER, photo.ownerId)
        assertEquals(true, photo.hasPreview)
        assertEquals(false, photo.hidden)
        assertEquals(1680191447L, photo.originalDateTime)
        assertEquals(451, photo.width)
        assertEquals(529, photo.height)
        assertEquals(49.996791666667, photo.latitude!!, DELTA)
        assertEquals(8.6719861111111, photo.longitude!!, DELTA)
        assertEquals(226.11, photo.altitude!!, DELTA)
        assertEquals("Langen", photo.place)
        assertEquals("LGEyV\$9G~pRj01xuIUt7n%xtIVR*", photo.blurhash)
        assertEquals(listOf("SHA1:03798183d553ae853743acba88233baa62e05abd"), photo.checksums)
        assertNull(photo.livePhotoPeerFileId)
        assertNull(photo.placeCountry)
        assertNull(photo.caption)
    }

    @Test
    fun parsesLivePhotoPair() {
        val entries = parse("search_full.xml")

        val still = entries.byName("Live.jpg")
        val video = entries.byName("Live.mov")
        assertEquals(video.fileId, still.livePhotoPeerFileId)
        assertEquals(still.fileId, video.livePhotoPeerFileId)
        assertEquals(false, still.hidden)
        assertEquals(true, video.hidden)
        assertEquals("video/quicktime", video.mimeType)
        assertNull(video.width)
        assertNull(video.latitude)
        assertNull(video.checksums)
    }

    @Test
    fun decodesHrefIntoRemotePath() {
        val entry = parse("search_full.xml").single { it.fileId == 85L }

        assertEquals("/Photos/AgentProbe/Frog copy 1.jpg", entry.remotePath)
        assertEquals("Frog copy 1.jpg", entry.name)
    }

    @Test
    fun parsesReconciliationProperties() {
        val photo = parse("search_reconciliation.xml").byName("gps.jpg")

        assertEquals(90L, photo.fileId)
        assertEquals("de8e11893d445ce59a0014407c354d75", photo.etag)
        assertEquals(false, photo.favorite)
        assertEquals("Langen", photo.place)
        assertEquals(1680191447L, photo.originalDateTime)
        assertNull(photo.mimeType)
        assertNull(photo.size)
        assertNull(photo.mountType)
    }

    @Test
    fun parsesFavorites() {
        val entries = parse("search_favorites.xml")

        assertEquals(1, entries.size)
        assertEquals(12L, entries[0].fileId)
        assertEquals(true, entries[0].favorite)
        assertEquals("/Photos/Frog.jpg", entries[0].remotePath)
    }

    @Test
    fun parsesExtendedApiPropertiesAndSkipsBrokenValues() {
        // hand-written: place-country and caption come from the Photos extended API, which stock servers lack
        val xml =
            """
            <?xml version="1.0"?>
            <d:multistatus xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.org/ns">
             <d:response>
              <d:href>/nextcloud/remote.php/dav/files/$USER/Photos/a%2Bb%20%C3%A4.jpg</d:href>
              <d:propstat><d:prop>
               <oc:fileid>7</oc:fileid>
               <nc:metadata-photos-place-country>Portugal</nc:metadata-photos-place-country>
               <nc:metadata-photos-caption>Tram 28</nc:metadata-photos-caption>
               <nc:metadata-photos-size><width>wide</width></nc:metadata-photos-size>
               <d:getlastmodified>yesterday</d:getlastmodified>
               <oc:checksums><oc:checksum>SHA1:aa MD5:bb</oc:checksum></oc:checksums>
              </d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
             </d:response>
             <d:response>
              <d:href>/remote.php/dav/files/$USER/Photos/no-id.jpg</d:href>
              <d:propstat><d:prop><oc:fileid>abc</oc:fileid></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
             </d:response>
            </d:multistatus>
            """.trimIndent()

        val entries = PhotoEntryParser.parse(xml.byteInputStream(), USER)

        val entry = entries.single()
        assertEquals("/Photos/a+b ä.jpg", entry.remotePath)
        assertEquals("Portugal", entry.placeCountry)
        assertEquals("Tram 28", entry.caption)
        assertEquals(listOf("SHA1:aa", "MD5:bb"), entry.checksums)
        assertNull(entry.width)
        assertNull(entry.lastModified)
        assertTrue(entry.etag == null && entry.favorite == null)
    }

    private companion object {
        const val USER = "admin"
        const val DELTA = 0.0000001
    }
}
