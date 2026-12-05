/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadRemoteOperationsTest {
    private val uploads = "$BASE_URL/remote.php/dav/uploads/admin/upload-1"
    private val target = "$BASE_URL/remote.php/dav/files/admin/Photos/a%20b.jpg"

    @Test
    fun putSendsTimesAndNeverOverwritesByDefault() {
        val server =
            RecordingNextcloudClient(
                201,
                headers = mapOf("OC-FileId" to "00000042ocabc", "OC-ETag" to "\"e1\"")
            )

        val result =
            PutFileRemoteOperation("/Photos/a b.jpg", "data".toRequestBody(), 1_700_000_000, 1_600_000_000)
                .execute(server.client)

        val request = server.requests.single()
        assertEquals("PUT", request.method)
        assertEquals(target, request.url.toString())
        assertEquals("data", request.bodyAsString())
        assertEquals("1700000000", request.header("X-OC-MTime"))
        assertEquals("1600000000", request.header("X-OC-CTime"))
        assertEquals("*", request.header("If-None-Match"))
        assertEquals("1", request.header("X-NC-WebDAV-Auto-Mkcol"))
        assertTrue(result.isSuccess)
        assertEquals(UploadedFile(42, "e1"), result.resultData)
    }

    @Test
    fun putWithOverwriteAndWithoutTimes() {
        val server = RecordingNextcloudClient(204)

        PutFileRemoteOperation("/a.jpg", "x".toRequestBody(), overwrite = true, createParents = false)
            .execute(server.client)

        val request = server.requests.single()
        assertNull(request.header("If-None-Match"))
        assertNull(request.header("X-OC-MTime"))
        assertNull(request.header("X-NC-WebDAV-Auto-Mkcol"))
    }

    @Test
    fun putWithIfMatchReplacesOnlyThatVersion() {
        val server = RecordingNextcloudClient(204, headers = mapOf("ETag" to "\"e2\""))

        val result = PutFileRemoteOperation("/a.json", "x".toRequestBody(), ifMatch = "e1").execute(server.client)

        val request = server.requests.single()
        assertEquals("\"e1\"", request.header("If-Match"))
        assertNull(request.header("If-None-Match"))
        assertTrue(result.isSuccess)
        assertEquals("e2", result.resultData.etag)
    }

    @Test
    fun putOnExistingFileFails() {
        val result = PutFileRemoteOperation("/a.jpg", "x".toRequestBody()).execute(RecordingNextcloudClient(412).client)

        assertFalse(result.isSuccess)
        assertEquals(412, result.httpCode)
    }

    @Test
    fun createsUploadFolderWithDestination() {
        val server = RecordingNextcloudClient(201)

        assertTrue(CreateChunkedUploadRemoteOperation("upload-1", "/Photos/a b.jpg").execute(server.client).isSuccess)

        val request = server.requests.single()
        assertEquals("MKCOL", request.method)
        assertEquals(uploads, request.url.toString())
        assertEquals(target, request.header("Destination"))
    }

    @Test
    fun existingUploadFolderIsFine() {
        val server = RecordingNextcloudClient(405)

        assertTrue(CreateChunkedUploadRemoteOperation("upload-1", "/a.jpg").execute(server.client).isSuccess)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUploadIdsWithSlashes() {
        CreateChunkedUploadRemoteOperation("../x", "/a.jpg").run(RecordingNextcloudClient(201).client)
    }

    @Test
    fun putsChunkWithTotalLength() {
        val server = RecordingNextcloudClient(201)

        val result =
            PutChunkRemoteOperation("upload-1", 3, "chunk".toRequestBody(), "/Photos/a b.jpg", 12_345)
                .execute(server.client)

        val request = server.requests.single()
        assertEquals("PUT", request.method)
        assertEquals("$uploads/3", request.url.toString())
        assertEquals(target, request.header("Destination"))
        assertEquals("12345", request.header("OC-Total-Length"))
        assertTrue(result.isSuccess)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsChunkNumberZero() {
        PutChunkRemoteOperation("upload-1", 0, "x".toRequestBody(), "/a.jpg", 1)
    }

    @Test
    fun listsUploadedChunks() {
        val server = RecordingNextcloudClient(207, CHUNKS)

        val result = GetUploadedChunksRemoteOperation("upload-1").execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.header("Depth"))
        assertEquals(uploads, request.url.toString())
        assertEquals(listOf(UploadedChunk(1, 10), UploadedChunk(2, 10), UploadedChunk(10, 4)), result.resultData)
    }

    @Test
    fun missingUploadFolderFailsWith404() {
        val result = GetUploadedChunksRemoteOperation("upload-1").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun assemblesWithMoveWithoutOverwriting() {
        val server = RecordingNextcloudClient(201, headers = mapOf("OC-FileId" to "00000131ocx", "ETag" to "\"e2\""))

        val result =
            AssembleChunkedUploadRemoteOperation("upload-1", "/Photos/a b.jpg", 24, 1_700_000_000)
                .execute(server.client)

        val request = server.requests.single()
        assertEquals("MOVE", request.method)
        assertEquals("$uploads/.file", request.url.toString())
        assertEquals(target, request.header("Destination"))
        assertEquals("F", request.header("Overwrite"))
        assertEquals("24", request.header("OC-Total-Length"))
        assertEquals("1700000000", request.header("X-OC-MTime"))
        assertNull(request.header("If-None-Match"))
        assertEquals(UploadedFile(131, "e2"), result.resultData)
    }

    @Test
    fun deletesUploadFolder() {
        val server = RecordingNextcloudClient(404)

        assertTrue(DeleteChunkedUploadRemoteOperation("upload-1").execute(server.client).isSuccess)
        assertEquals("DELETE", server.requests.single().method)
        assertEquals(
            uploads,
            server.requests
                .single()
                .url
                .toString()
        )
    }

    @Test
    fun parsesFileIdHeader() {
        assertEquals(42L, UploadedFile.parseFileId("00000042oc6ft7g0sqe5ef"))
        assertNull(UploadedFile.parseFileId("ocabc"))
        assertNull(UploadedFile.parseFileId(null))
    }

    private companion object {
        val CHUNKS =
            """
            <?xml version="1.0"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response><d:href>/remote.php/dav/uploads/admin/upload-1/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop>
                <d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>
              <d:response><d:href>/remote.php/dav/uploads/admin/upload-1/.file</d:href>
                <d:propstat><d:prop><d:getcontentlength>24</d:getcontentlength><d:resourcetype/></d:prop>
                <d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>
              <d:response><d:href>/remote.php/dav/uploads/admin/upload-1/10</d:href>
                <d:propstat><d:prop><d:getcontentlength>4</d:getcontentlength><d:resourcetype/></d:prop>
                <d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>
              <d:response><d:href>/remote.php/dav/uploads/admin/upload-1/2</d:href>
                <d:propstat><d:prop><d:getcontentlength>10</d:getcontentlength><d:resourcetype/></d:prop>
                <d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>
              <d:response><d:href>/remote.php/dav/uploads/admin/upload-1/1</d:href>
                <d:propstat><d:prop><d:getcontentlength>10</d:getcontentlength><d:resourcetype/></d:prop>
                <d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>
            </d:multistatus>
            """.trimIndent()
    }
}
