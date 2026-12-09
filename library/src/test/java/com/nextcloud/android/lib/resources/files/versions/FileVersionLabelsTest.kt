/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.versions

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileVersionLabelsTest {
    private val prefix = "/remote.php/dav/versions/admin/versions/4711"

    /** A versions listing as Nextcloud 33 answers it: the collection, the current version (named) and an older one. */
    private val listing =
        """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
            """<d:response><d:href>$prefix/</d:href><d:propstat><d:prop/>""" +
            """<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>""" +
            """<d:response><d:href>$prefix/1700000000</d:href><d:propstat><d:prop>""" +
            """<d:getcontentlength>1200</d:getcontentlength><nc:version-label></nc:version-label></d:prop>""" +
            """<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>""" +
            """<d:response><d:href>$prefix/1800000000</d:href><d:propstat><d:prop>""" +
            """<d:getcontentlength>3400</d:getcontentlength>""" +
            """<d:getlastmodified>Fri, 15 Jan 2027 08:00:00 GMT</d:getlastmodified>""" +
            """<nc:version-label>Original (Nextcloud Photos)</nc:version-label></d:prop>""" +
            """<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>"""

    @Test
    fun readsTheVersionsWithTheirNamesNewestFirst() {
        val server = RecordingNextcloudClient(207, listing)

        val result = ReadLabeledFileVersionsRemoteOperation(4711).execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.header("Depth"))
        assertEquals("$BASE_URL$prefix", request.url.toString())
        assertTrue(request.bodyAsString().contains("<nc:version-label/>"))
        assertTrue(result.isSuccess)
        val versions = result.resultData
        assertEquals(listOf("1800000000", "1700000000"), versions.map { it.id })
        assertEquals("Original (Nextcloud Photos)", versions[0].label)
        assertEquals(3400L, versions[0].size)
        assertEquals("Fri, 15 Jan 2027 08:00:00 GMT", versions[0].lastModified)
        assertNull(versions[1].label)
    }

    @Test
    fun aServerWithoutVersionsFails() {
        val server = RecordingNextcloudClient(405)

        val result = ReadLabeledFileVersionsRemoteOperation(4711).execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(405, result.httpCode)
    }

    @Test
    fun namesAVersion() {
        val answer =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>$prefix/1800000000</d:href><d:propstat><d:prop><nc:version-label/>""" +
                """</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>"""
        val server = RecordingNextcloudClient(207, answer)

        val result =
            SetFileVersionLabelRemoteOperation(4711, "1800000000", "Original (Nextcloud Photos): <mine> & yours")
                .execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPPATCH", request.method)
        assertEquals("$BASE_URL$prefix/1800000000", request.url.toString())
        val body = request.bodyAsString()
        assertTrue(
            body,
            body.contains(
                "<nc:version-label>Original (Nextcloud Photos): &lt;mine&gt; &amp; yours</nc:version-label>"
            )
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun aRefusedNameFails() {
        val answer =
            """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns">""" +
                """<d:response><d:href>$prefix/1800000000</d:href><d:propstat><d:prop><nc:version-label/>""" +
                """</d:prop><d:status>HTTP/1.1 403 Forbidden</d:status></d:propstat></d:response></d:multistatus>"""
        val server = RecordingNextcloudClient(207, answer)

        val result = SetFileVersionLabelRemoteOperation(4711, "1800000000", "x").execute(server.client)

        assertFalse(result.isSuccess)
    }
}
