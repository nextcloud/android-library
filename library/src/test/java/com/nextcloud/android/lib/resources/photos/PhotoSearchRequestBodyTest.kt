/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchCursor
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.xml.parsers.DocumentBuilderFactory

class PhotoSearchRequestBodyTest {
    private val query = PhotoSearchQuery(listOf("/Photos", "/Camera Uploads/ä&ö"), listOf("image/jpeg", "video/mp4"))

    private fun build(query: PhotoSearchQuery) =
        PhotoSearchRequestBody.build(query, USER).also {
            // must be well-formed XML
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it.byteInputStream())
        }

    @Test
    fun firstPageHasScopesMimeTypesOrderAndLimit() {
        val body = build(query)

        assertTrue(body.contains("<d:scope><d:href>/files/admin/Photos</d:href><d:depth>infinity</d:depth></d:scope>"))
        // A plain path: Nextcloud does not decode it ("Camera%20Uploads" finds nothing); only XML is escaped.
        assertTrue(body, body.contains("<d:href>/files/admin/Camera Uploads/ä&amp;ö</d:href>"))
        assertTrue(
            body.contains(
                "<d:or><d:eq><d:prop><d:getcontenttype/></d:prop><d:literal>image/jpeg</d:literal></d:eq>" +
                    "<d:eq><d:prop><d:getcontenttype/></d:prop><d:literal>video/mp4</d:literal></d:eq></d:or>"
            )
        )
        assertTrue(
            body.contains("<d:is-defined><d:prop><nc:metadata-photos-original_date_time/></d:prop></d:is-defined>")
        )
        assertTrue(
            body.contains(
                "<d:orderby><d:order><d:prop><nc:metadata-photos-original_date_time/></d:prop>" +
                    "<d:descending/></d:order></d:orderby>"
            )
        )
        assertTrue(body.contains("<d:nresults>1000</d:nresults><ns:firstresult>0</ns:firstresult>"))
        assertFalse(body.contains("<d:lte>"))
        assertFalse(body.contains("<oc:favorite/></d:prop><d:literal>"))
    }

    @Test
    fun propertySetsSelectTheirProperties() {
        val full = build(query)
        val reconciliation = build(query.copy(propertySet = PhotoPropertySet.RECONCILIATION))
        val minimal = build(query.copy(propertySet = PhotoPropertySet.MINIMAL))

        PhotoDavProperty.entries.forEach { assertTrue(full.contains("<${it.element}/>")) }
        assertEquals(
            "<oc:fileid/><d:getetag/><oc:favorite/><nc:metadata-photos-place/><nc:metadata-photos-caption/>" +
                "<nc:metadata-photos-original_date_time/>",
            selected(reconciliation)
        )
        assertEquals("<oc:fileid/><oc:favorite/><nc:metadata-photos-original_date_time/>", selected(minimal))
    }

    @Test
    fun favoritesAndChangedSinceAddFilters() {
        val body = build(query.copy(favoritesOnly = true, changedSince = 1700000000))

        assertTrue(body.contains("<d:eq><d:prop><oc:favorite/></d:prop><d:literal>1</d:literal></d:eq>"))
        assertTrue(
            body.contains(
                "<d:or><d:gt><d:prop><d:getlastmodified/></d:prop><d:literal>1700000000</d:literal></d:gt>" +
                    "<d:gt><d:prop><nc:upload_time/></d:prop><d:literal>1700000000</d:literal></d:gt></d:or>"
            )
        )
    }

    @Test
    fun cursorExcludesFilesAlreadyReturnedAtItsTime() {
        val body = build(query.copy(pageSize = 2, cursor = PhotoSearchCursor(1341072915, listOf(12, 85))))

        assertTrue(
            body.contains(
                "<d:lte><d:prop><nc:metadata-photos-original_date_time/></d:prop>" +
                    "<d:literal>1341072915</d:literal></d:lte>" +
                    "<d:not><d:or><d:eq><d:prop><oc:fileid/></d:prop><d:literal>12</d:literal></d:eq>" +
                    "<d:eq><d:prop><oc:fileid/></d:prop><d:literal>85</d:literal></d:eq></d:or></d:not>"
            )
        )
        assertTrue(body.contains("<d:nresults>2</d:nresults><ns:firstresult>0</ns:firstresult>"))
    }

    @Test
    fun cursorSkipsByOffsetWhenTooManyFilesShareItsTime() {
        val ids = (1L..PhotoSearchRequestBody.MAX_EXCLUDED_FILE_IDS + 1L).toList()
        val body = build(query.copy(cursor = PhotoSearchCursor(1341072915, ids)))

        assertTrue(body.contains("<d:literal>1341072915</d:literal></d:lte>"))
        assertFalse(body.contains("<d:not>"))
        assertTrue(body.contains("<ns:firstresult>${ids.size}</ns:firstresult>"))
    }

    @Test
    fun escapesLiterals() {
        val body = build(query.copy(mimeTypes = listOf("image/<x>&\"")))

        assertTrue(body.contains("<d:literal>image/&lt;x&gt;&amp;&quot;</d:literal>"))
    }

    @Test
    fun nextCursorIsNullAfterAShortPage() {
        val entries = listOf(entry(1, 300), entry(2, 200))

        assertNull(PhotoSearchRequestBody.nextCursor(entries, query.copy(pageSize = 3)))
    }

    @Test
    fun nextCursorHoldsTheOldestTimeAndItsFileIds() {
        val entries = listOf(entry(1, 300), entry(5, 200), entry(3, 200))

        assertEquals(
            PhotoSearchCursor(200, listOf(5, 3)),
            PhotoSearchRequestBody.nextCursor(entries, query.copy(pageSize = 3))
        )
    }

    @Test
    fun nextCursorAddsToTheFileIdsOfAPageWithTheSameTime() {
        val previous = query.copy(pageSize = 2, cursor = PhotoSearchCursor(200, listOf(5, 3)))
        val entries = listOf(entry(2, 200), entry(1, 200))

        assertEquals(
            PhotoSearchCursor(200, listOf(5L, 3L, 2L, 1L)),
            PhotoSearchRequestBody.nextCursor(entries, previous)
        )
    }

    private fun selected(body: String): String = body.substringAfter("<d:select><d:prop>").substringBefore("</d:prop>")

    private fun entry(
        fileId: Long,
        originalDateTime: Long
    ) = PhotoEntry(fileId, "/Photos/$fileId.jpg", "$fileId.jpg", originalDateTime = originalDateTime)

    private companion object {
        const val USER = "admin"
    }
}
