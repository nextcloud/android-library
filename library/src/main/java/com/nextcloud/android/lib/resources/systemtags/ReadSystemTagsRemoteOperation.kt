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
 * All system tags the user can see (PROPFIND, depth 1, on `/remote.php/dav/systemtags/`), with whether the user may
 * give them ([SystemTag.userAssignable], [SystemTag.canAssign]) and their colour. For a tag picker. Works with SSO
 * clients.
 */
class ReadSystemTagsRemoteOperation : RemoteOperation<List<SystemTag>>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<List<SystemTag>> =
        SystemTagDav.readTags(client, client.davUri.toString() + SystemTagDav.SYSTEMTAGS)
}
