/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files.upload

import com.nextcloud.common.NextcloudClient

/**
 * Nextcloud's chunked upload v2: an upload folder below `/remote.php/dav/uploads/<user>/` collects numbered chunks,
 * which a MOVE of its `.file` assembles into the target. The folder survives app restarts, so an interrupted upload
 * goes on with the chunks the server does not have yet ([GetUploadedChunksRemoteOperation]); the server removes upload
 * folders that were not used for a while.
 *
 * 1. [CreateChunkedUploadRemoteOperation] creates the upload folder,
 * 2. [PutChunkRemoteOperation] uploads chunks 1, 2, … (at least 5 MB each except the last, at most 10 000 chunks),
 * 3. [AssembleChunkedUploadRemoteOperation] assembles them,
 * 4. [DeleteChunkedUploadRemoteOperation] cancels an upload and removes its chunks.
 */
object ChunkedUpload {
    /** Lowest chunk number the server accepts. */
    const val FIRST_CHUNK = 1

    /** Highest chunk number the server accepts. */
    const val LAST_CHUNK = 10_000

    /** URL of the upload folder [uploadId] (letters, digits, `-` and `_`). */
    internal fun folderUri(
        client: NextcloudClient,
        uploadId: String
    ): String {
        require(uploadId.isNotEmpty() && uploadId.all { it.isLetterOrDigit() || it == '-' || it == '_' }) {
            "Invalid upload id"
        }
        return "${client.uploadUri}/${client.getUserIdEncoded()}/$uploadId"
    }
}

/** A chunk the server already has. */
data class UploadedChunk(
    val number: Int,
    val size: Long
)
