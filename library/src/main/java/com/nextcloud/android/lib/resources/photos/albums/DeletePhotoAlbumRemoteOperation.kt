/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.DeleteMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Deletes an own album, or leaves an album shared with the user (`DELETE`); success = 204, a missing album 404. The
 * photos themselves are not deleted.
 */
class DeletePhotoAlbumRemoteOperation
    @JvmOverloads
    constructor(
        private val name: String,
        private val home: PhotoAlbumHome = PhotoAlbumHome.OWN
    ) : RemoteOperation<Unit>() {
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
            client.write(DeleteMethod(PhotoAlbumDav.albumUri(client, home, name), false), TAG) {
                it == HttpStatus.SC_NO_CONTENT
            }

        companion object {
            private val TAG = DeletePhotoAlbumRemoteOperation::class.java.simpleName
        }
    }
