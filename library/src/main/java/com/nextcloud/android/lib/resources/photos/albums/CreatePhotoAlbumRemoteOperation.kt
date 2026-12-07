/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.MkColMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import org.apache.commons.httpclient.HttpStatus

/**
 * Creates an empty own album (`MKCOL`); success = 201. An album with this name exists already: 405. Set its location
 * afterwards with [UpdatePhotoAlbumRemoteOperation].
 */
class CreatePhotoAlbumRemoteOperation(
    private val name: String
) : RemoteOperation<Unit>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<Unit> =
        client.write(MkColMethod(PhotoAlbumDav.albumUri(client, PhotoAlbumHome.OWN, name)), TAG) {
            it == HttpStatus.SC_CREATED
        }

    companion object {
        private val TAG = CreatePhotoAlbumRemoteOperation::class.java.simpleName
    }
}
