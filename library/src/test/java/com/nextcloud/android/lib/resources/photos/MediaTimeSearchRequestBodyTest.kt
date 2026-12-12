/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.MediaTimeSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.xml.parsers.DocumentBuilderFactory

class MediaTimeSearchRequestBodyTest {
    private val query = MediaTimeSearchQuery(from = 1714560000, to = 1714570000)

    private fun build(query: MediaTimeSearchQuery) =
        MediaTimeSearchRequestBody.build(query, "admin").also {
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it.byteInputStream())
        }

    @Test
    fun searchesTheWholeHomeForMediaInTheWindowOfEitherTime() {
        val body = build(query)

        assertTrue(body.contains("<d:scope><d:href>/files/admin</d:href><d:depth>infinity</d:depth></d:scope>"))
        assertTrue(
            body.contains(
                "<d:or><d:like><d:prop><d:getcontenttype/></d:prop><d:literal>image/%</d:literal></d:like>" +
                    "<d:like><d:prop><d:getcontenttype/></d:prop><d:literal>video/%</d:literal></d:like></d:or>"
            )
        )
        assertTrue(
            body.contains(
                "<d:or><d:and><d:gte><d:prop><nc:metadata-photos-original_date_time/></d:prop>" +
                    "<d:literal>1714560000</d:literal></d:gte><d:lte><d:prop><nc:metadata-photos-original_date_time/>" +
                    "</d:prop><d:literal>1714570000</d:literal></d:lte></d:and><d:and><d:gte><d:prop>" +
                    "<d:getlastmodified/></d:prop><d:literal>1714560000</d:literal></d:gte><d:lte><d:prop>" +
                    "<d:getlastmodified/></d:prop><d:literal>1714570000</d:literal></d:lte></d:and></d:or>"
            )
        )
        assertTrue(
            body.contains(
                "<d:orderby><d:order><d:prop><d:getlastmodified/></d:prop><d:ascending/></d:order></d:orderby>"
            )
        )
        assertTrue(body.contains("<d:nresults>1000</d:nresults><ns:firstresult>0</ns:firstresult>"))
        listOf("oc:size", "oc:checksums", "nc:metadata-photos-size", "d:getetag", "nc:mount-type").forEach {
            assertTrue(it, body.contains("<$it/>"))
        }
    }

    @Test
    fun folderAndOffset() {
        val body = build(query.copy(folder = "/Camera Uploads/ä", pageSize = 50, offset = 100))

        // A plain path: Nextcloud does not decode it ("Camera%20Uploads" finds nothing).
        assertTrue(body, body.contains("<d:href>/files/admin/Camera Uploads/ä</d:href>"))
        assertTrue(body.contains("<d:nresults>50</d:nresults><ns:firstresult>100</ns:firstresult>"))
    }

    @Test
    fun scopeIsAPlainPathWithOnlyTheXmlEscaped() {
        val body =
            MediaTimeSearchRequestBody.build(query.copy(folder = "Anna's <photos>/ä & b/"), "user name").also {
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it.byteInputStream())
            }

        assertTrue(body, body.contains("<d:href>/files/user name/Anna's &lt;photos&gt;/ä &amp; b</d:href>"))
        assertTrue(body, !body.contains("%20"))
    }

    @Test
    fun nextOffsetOnlyAfterAFullPage() {
        val page = query.copy(pageSize = 2, offset = 4)

        assertEquals(6, MediaTimeSearchRequestBody.nextOffset(2, page))
        assertNull(MediaTimeSearchRequestBody.nextOffset(1, page))
    }
}
