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
 * The system tags of one file that the user can see (PROPFIND, depth 1, on
 * `/remote.php/dav/systemtags-relations/files/<fileId>/`). A file the user cannot read fails with 404. Works with SSO
 * clients.
 */
class ReadFileSystemTagsRemoteOperation(
    private val fileId: Long
) : RemoteOperation<List<SystemTag>>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<List<SystemTag>> =
        SystemTagDav.readTags(client, client.davUri.toString() + SystemTagDav.RELATIONS + fileId + "/")
}
