/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.android.lib.resources.files.CreateFolderRemoteOperation
import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.files.ReadFileRemoteOperation
import com.owncloud.android.lib.resources.files.model.RemoteFile
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class UploadRemoteOperationsIT : AbstractIT() {
    @Test
    fun putCreatesParentsAndNeverOverwrites() {
        val path = "/upload-it/a/b/put.txt"

        val first = PutFileRemoteOperation(path, "first".toRequestBody(), MTIME).execute(nextcloudClient)
        assertTrue(first.isSuccess)
        assertNotNull(first.resultData.fileId)

        val second = PutFileRemoteOperation(path, "second".toRequestBody()).execute(nextcloudClient)
        assertEquals(HttpStatus.SC_PRECONDITION_FAILED, second.httpCode)

        val file = ReadFileRemoteOperation(path).execute(client).data[0] as RemoteFile
        assertEquals("first".length.toLong(), file.length)
        assertEquals(MTIME * MILLIS, file.modifiedTimestamp)
    }

    @Test
    fun chunkedUploadResumesAndAssembles() {
        val data = Random.nextBytes(CHUNK * 2 + LAST_CHUNK_SIZE)
        val path = "/upload-it/chunked.bin"
        val id = "it-" + System.currentTimeMillis()
        assertTrue(CreateFolderRemoteOperation("/upload-it").execute(nextcloudClient).isSuccess)
        assertTrue(CreateChunkedUploadRemoteOperation(id, path).execute(nextcloudClient).isSuccess)
        assertTrue(putChunk(id, 1, data, path).isSuccess)

        // Interrupted here: the server reports the chunk it has, and the upload goes on with the next one.
        val uploaded = GetUploadedChunksRemoteOperation(id).execute(nextcloudClient).resultData
        assertEquals(listOf(UploadedChunk(1, CHUNK.toLong())), uploaded)
        assertTrue(CreateChunkedUploadRemoteOperation(id, path).execute(nextcloudClient).isSuccess)
        assertTrue(putChunk(id, 2, data, path).isSuccess)
        assertTrue(putChunk(id, THIRD, data, path).isSuccess)

        val result =
            AssembleChunkedUploadRemoteOperation(id, path, data.size.toLong(), MTIME).execute(nextcloudClient)
        assertTrue(result.isSuccess)
        assertNotNull(result.resultData.fileId)
        assertEquals(data.size.toLong(), (ReadFileRemoteOperation(path).execute(client).data[0] as RemoteFile).length)
    }

    @Test
    fun assemblingOverAnExistingFileFailsAndKeepsTheChunks() {
        val data = Random.nextBytes(CHUNK)
        val path = "/upload-it/existing.bin"
        assertTrue(PutFileRemoteOperation(path, "x".toRequestBody()).execute(nextcloudClient).isSuccess)
        val id = "it-existing-" + System.currentTimeMillis()
        assertTrue(CreateChunkedUploadRemoteOperation(id, path).execute(nextcloudClient).isSuccess)
        assertTrue(putChunk(id, 1, data, path).isSuccess)

        val refused = AssembleChunkedUploadRemoteOperation(id, path, data.size.toLong()).execute(nextcloudClient)
        assertEquals(HttpStatus.SC_PRECONDITION_FAILED, refused.httpCode)

        val renamed = "/upload-it/existing (2).bin"
        assertTrue(
            AssembleChunkedUploadRemoteOperation(id, renamed, data.size.toLong()).execute(nextcloudClient).isSuccess
        )
        assertTrue(DeleteChunkedUploadRemoteOperation(id).execute(nextcloudClient).isSuccess)
    }

    private fun putChunk(
        id: String,
        number: Int,
        data: ByteArray,
        path: String
    ) = PutChunkRemoteOperation(
        id,
        number,
        data.copyOfRange((number - 1) * CHUNK, minOf(number * CHUNK, data.size)).toRequestBody(),
        path,
        data.size.toLong()
    ).execute(nextcloudClient)

    private companion object {
        const val CHUNK = 5 * 1024 * 1024
        const val MTIME = 1_600_000_000L
        const val MILLIS = 1000L
        const val LAST_CHUNK_SIZE = 3
        const val THIRD = 3
    }
}
