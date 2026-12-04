/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MoveMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Renames an own album (`MOVE` with `Overwrite: F`); success = 201. Another album has the new name: 412; no album
 * [name]: 404.
 */
class RenamePhotoAlbumRemoteOperation(
    private val name: String,
    private val newName: String
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
        val method =
            MoveMethod(
                PhotoAlbumDav.albumUri(client, PhotoAlbumHome.OWN, name),
                PhotoAlbumDav.albumUri(client, PhotoAlbumHome.OWN, newName),
                overwrite = false
            )
        return client.write(method, TAG) { it == HttpStatus.SC_CREATED || it == HttpStatus.SC_NO_CONTENT }
    }

    companion object {
        private val TAG = RenamePhotoAlbumRemoteOperation::class.java.simpleName
    }
}
