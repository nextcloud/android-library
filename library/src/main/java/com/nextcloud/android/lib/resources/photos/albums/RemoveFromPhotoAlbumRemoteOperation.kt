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
 * Takes a file out of an album (`DELETE` of the album child); success = 204, 404 when it is not in the album. The file
 * itself stays. Files the album's filters pulled in ([PhotoAlbumItem.ORIGIN_FILTERS]) cannot be removed.
 *
 * @param childName [PhotoAlbumItem.childName], `<fileid>-<filename>`
 */
class RemoveFromPhotoAlbumRemoteOperation
    @JvmOverloads
    constructor(
        private val albumName: String,
        private val childName: String,
        private val home: PhotoAlbumHome = PhotoAlbumHome.OWN
    ) : RemoteOperation<Unit>() {
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
            client.write(DeleteMethod(PhotoAlbumDav.childUri(client, home, albumName, childName), false), TAG) {
                it == HttpStatus.SC_NO_CONTENT
            }

        companion object {
            private val TAG = RemoveFromPhotoAlbumRemoteOperation::class.java.simpleName
        }
    }
