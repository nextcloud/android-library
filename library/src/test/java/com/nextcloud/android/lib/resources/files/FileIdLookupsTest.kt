/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileIdLookupsTest {
    private fun multistatus(vararg responses: String) =
        """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">""" +
            responses.joinToString("") + "</d:multistatus>"

    private fun file(
        href: String,
        fileId: Long?
    ) = "<d:response><d:href>$href</d:href><d:propstat><d:prop><d:resourcetype/>" +
        (fileId?.let { "<oc:fileid>$it</oc:fileid>" } ?: "") +
        "</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>"

    private fun folder(
        href: String,
        fileId: Long
    ) = "<d:response><d:href>$href</d:href><d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype>" +
        "<oc:fileid>$fileId</oc:fileid></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>"

    @Test
    fun searchesTheFileIdsOverTheWholeTree() {
        val server =
            RecordingNextcloudClient(
                207,
                multistatus(
                    file("/remote.php/dav/files/admin/Photos/a.jpg", 12),
                    file("/remote.php/dav/files/admin/b", 99)
                )
            )

        val result = SearchFileIdsRemoteOperation(listOf(12, 13, 99)).execute(server.client)

        assertTrue(result.isSuccess)
        assertEquals(setOf(12L, 99L), result.resultData)
        val request = server.requests.single()
        assertEquals("SEARCH", request.method)
        assertEquals("$BASE_URL/remote.php/dav", request.url.toString())
        val body = request.bodyAsString()
        assertTrue(body, body.contains("<d:href>/files/admin</d:href><d:depth>infinity</d:depth>"))
        assertTrue(body.contains("<d:or><d:eq><d:prop><oc:fileid/></d:prop><d:literal>12</d:literal></d:eq>"))
        assertTrue(body.contains("<d:literal>99</d:literal></d:eq></d:or>"))
        assertTrue(body.contains("<d:nresults>13</d:nresults>"))
    }

    @Test
    fun oneFileIdNeedsNoOr() {
        val body = SearchFileIdsRemoteOperation.body("admin", listOf(7))
        assertFalse(body.contains("<d:or>"))
        assertTrue(
            body.contains("<d:where><d:eq><d:prop><oc:fileid/></d:prop><d:literal>7</d:literal></d:eq></d:where>")
        )
    }

    @Test
    fun aFailedSearchFails() {
        val result = SearchFileIdsRemoteOperation(listOf(1)).execute(RecordingNextcloudClient(500).client)
        assertFalse(result.isSuccess)
    }

    @Test
    fun readsTheTrashBinInDepth() {
        val server =
            RecordingNextcloudClient(
                207,
                multistatus(
                    folder("/remote.php/dav/trashbin/admin/trash/", 1),
                    folder("/remote.php/dav/trashbin/admin/trash/Holiday.d1/", 20),
                    file("/remote.php/dav/trashbin/admin/trash/Holiday.d1/a.jpg", 21),
                    file("/remote.php/dav/trashbin/admin/trash/b.jpg.d2", 30)
                )
            )

        val result = ReadTrashbinFileIdsRemoteOperation().execute(server.client)

        assertTrue(result.isSuccess)
        assertEquals(setOf(20L, 21L, 30L), result.resultData)
        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("$BASE_URL/remote.php/dav/trashbin/admin/trash/", request.url.toString())
        assertEquals("infinity", request.header("Depth"))
    }

    /** A server that refuses infinite depth is read folder by folder. */
    @Test
    fun readsFolderByFolderWhereDepthIsRefused() {
        val root = "/remote.php/dav/trashbin/admin/trash/"
        val server =
            RecordingNextcloudClient(
                500,
                answers =
                    listOf(
                        403 to "",
                        207 to multistatus(folder(root, 1), folder("${root}Holiday.d1/", 20), file("${root}b.d2", 30)),
                        207 to multistatus(folder("${root}Holiday.d1/", 20), file("${root}Holiday.d1/a.jpg", 21))
                    )
            )

        val result = ReadTrashbinFileIdsRemoteOperation().execute(server.client)

        assertTrue(result.isSuccess)
        assertEquals(setOf(20L, 21L, 30L), result.resultData)
        assertEquals(listOf("infinity", "1", "1"), server.requests.map { it.header("Depth") })
        assertEquals("$BASE_URL${root}Holiday.d1/", server.requests[2].url.toString())
    }

    @Test
    fun tooManyFoldersFail() {
        val root = "/remote.php/dav/trashbin/admin/trash/"
        val server =
            RecordingNextcloudClient(
                207,
                multistatus(folder(root, 1), folder("${root}a.d1/", 2)),
                answers = listOf(403 to "")
            )

        val result = ReadTrashbinFileIdsRemoteOperation(folderLimit = 3).execute(server.client)

        assertFalse(result.isSuccess)
    }

    @Test
    fun withoutATrashBinNothingIsTrashed() {
        val result = ReadTrashbinFileIdsRemoteOperation().execute(RecordingNextcloudClient(404).client)
        assertTrue(result.isSuccess)
        assertTrue(result.resultData.isEmpty())
    }

    @Test
    fun aFailedListingFails() {
        val result = ReadTrashbinFileIdsRemoteOperation().execute(RecordingNextcloudClient(500).client)
        assertFalse(result.isSuccess)
    }
}
