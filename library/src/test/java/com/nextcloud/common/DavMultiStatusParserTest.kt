/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class DavMultiStatusParserTest {
    @Test
    fun parsesRecordedPropfindForEtag() {
        // recorded from Nextcloud 33: PROPFIND depth 0 for d:getetag of a folder
        val responses = javaClass.getResourceAsStream("/dav/propfind_etag.xml")!!.use { DavMultiStatusParser.parse(it) }

        assertEquals(1, responses.size)
        assertEquals("/remote.php/dav/files/admin/Photos/", responses[0].href)
        assertEquals("\"6b11596b73bce\"", responses[0].text("{DAV:}getetag"))
    }

    @Test
    fun leavesOutPropertiesWithoutStatus200() {
        val xml =
            """
            <d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">
             <d:response><d:href>/a</d:href>
              <d:propstat>
               <d:prop><nc:mount-type></nc:mount-type></d:prop><d:status>HTTP/1.1 200 OK</d:status>
              </d:propstat>
              <d:propstat>
               <d:prop><nc:metadata-blurhash/></d:prop><d:status>HTTP/1.1 404 Not Found</d:status>
              </d:propstat>
             </d:response>
            </d:multistatus>
            """.trimIndent()

        val response = DavMultiStatusParser.parse(xml.byteInputStream()).single()

        assertFalse(response.properties.containsKey("{http://nextcloud.org/ns}metadata-blurhash"))
        assertEquals("", response.rawText("{http://nextcloud.org/ns}mount-type"))
        assertNull(response.text("{http://nextcloud.org/ns}mount-type"))
    }
}
