/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import com.nextcloud.common.NextcloudClient
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult

/**
 * The system tags on the user's files of one media type (PROPFIND, depth 1, on
 * `/remote.php/dav/systemtags-assigned/<mediaType>/`), each with on how many of them it is
 * ([SystemTag.filesAssigned]) and one of them ([SystemTag.referenceFileId]) for a cover. What the Photos web app's
 * Tags view lists. Works with SSO clients.
 *
 * @param mediaType the start of the MIME types counted, `image` by default (as the Photos web app); empty for all files
 */
class ReadSystemTagsInUseRemoteOperation(
    private val mediaType: String = IMAGE
) : RemoteOperation<List<SystemTag>>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<List<SystemTag>> {
        val path = if (mediaType.isEmpty()) "" else "$mediaType/"
        return SystemTagDav.readTags(client, client.davUri.toString() + SystemTagDav.SYSTEMTAGS_ASSIGNED + path)
    }

    companion object {
        const val IMAGE = "image"
    }
}
