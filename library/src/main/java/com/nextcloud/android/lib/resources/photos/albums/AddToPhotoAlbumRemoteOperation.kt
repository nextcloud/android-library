/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.CopyMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import org.apache.commons.httpclient.HttpStatus

/**
 * Adds a file to an album (`COPY` from the user's files into the album); success = 201. Only files the user owns
 * can be added (403 otherwise, also for folders). 409 means the file is in the album already, or that there is no
 * such album: the server answers both the same. With [PhotoAlbumHome.SHARED] it adds the user's own file to an
 * album another user shared with them (`albumName` is then `"<title> (<owner>)"`).
 *
 * @param remotePath path of the file relative to the user's files root
 */
class AddToPhotoAlbumRemoteOperation
    @JvmOverloads
    constructor(
        private val albumName: String,
        private val remotePath: String,
        private val home: PhotoAlbumHome = PhotoAlbumHome.OWN
    ) : RemoteOperation<Unit>() {
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val fileName = remotePath.substringAfterLast('/')
            if (fileName.isEmpty()) return RemoteOperationResult(ResultCode.INVALID_CHARACTER_IN_NAME)
            val method =
                CopyMethod(
                    client.getFilesDavUri(remotePath),
                    PhotoAlbumDav.childUri(client, home, albumName, fileName),
                    overwrite = false
                )
            return client.write(method, TAG) { it == HttpStatus.SC_CREATED }
        }

        companion object {
            private val TAG = AddToPhotoAlbumRemoteOperation::class.java.simpleName
        }
    }
