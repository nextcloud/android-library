/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.externalstorage

import com.nextcloud.android.lib.resources.externalstorage.model.AuthMechanism
import com.nextcloud.android.lib.resources.externalstorage.model.ExternalStorageCredentials
import com.nextcloud.android.lib.resources.externalstorage.model.ExternalStorageMount
import com.nextcloud.android.lib.resources.externalstorage.model.MountScope
import com.nextcloud.android.lib.resources.externalstorage.model.StorageStatus
import com.nextcloud.common.NextcloudClient
import com.owncloud.android.AbstractIT
import com.owncloud.android.lib.resources.status.NextcloudVersion
import okhttp3.Credentials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the external storage auth feature.
 * To avoid needing a real external storage (i.e. a SMB container in CI), a WebDAV external share is configured in CI
 * pointing back at the server's own WebDAV endpoint for user2, with `password::userprovided` auth and applied to user1.
 */
class ExternalStorageRemoteOperationIT : AbstractIT() {
    private val mountUserClient =
        NextcloudClient(url, MOUNT_USER, Credentials.basic(MOUNT_USER, MOUNT_USER), context)

    @Test
    fun listMounts() {
        val mount = findMount()

        assertEquals("dav", mount.backendClass)
        assertEquals(MountScope.SYSTEM, mount.scope)
        // config is not sent by older servers
        mount.config?.let { assertEquals(AuthMechanism.PasswordUserProvided, it.authMechanism) }
    }

    @Test
    fun authWithValidCredentials() {
        testOnlyOnServer(NextcloudVersion.nextcloud_30)

        val mount = findMount()

        val result =
            ExternalStorageAuthMountRemoteOperation(mount.id, ExternalStorageCredentials(TARGET_USER, TARGET_USER))
                .execute(mountUserClient)

        assertTrue(result.getLogMessage(context), result.isSuccess)
        val data = result.resultData
        assertEquals(mount.id, data.id)
        assertEquals(AuthMechanism.PasswordUserProvided, data.authMechanism)
        assertTrue(data.userProvided)
        assertEquals(MountScope.SYSTEM, data.type)
        assertEquals(data.statusMessage, StorageStatus.Success, data.status)
    }

    @Test
    fun authWithInvalidCredentialsIsStoredButNotValid() {
        testOnlyOnServer(NextcloudVersion.nextcloud_30)

        val mount = findMount()

        val result =
            ExternalStorageAuthMountRemoteOperation(mount.id, ExternalStorageCredentials(TARGET_USER, "wrong"))
                .execute(mountUserClient)

        assertTrue(result.getLogMessage(context), result.isSuccess)
        val status = result.resultData.status
        assertNotNull(status)
        assertNotEquals(StorageStatus.Success, status)
    }

    @Test
    fun authOnUnknownMountFails() {
        testOnlyOnServer(NextcloudVersion.nextcloud_30)

        val credentials = ExternalStorageCredentials(TARGET_USER, TARGET_USER)
        val result = ExternalStorageAuthMountRemoteOperation(UNKNOWN_MOUNT_ID, credentials).execute(mountUserClient)

        assertFalse(result.isSuccess)
    }

    private fun findMount(): ExternalStorageMount {
        val result = ExternalStorageListMountsRemoteOperation().execute(mountUserClient)
        assertTrue(result.getLogMessage(context), result.isSuccess)

        val mount = result.resultData.firstOrNull { it.name == MOUNT_NAME }
        assertNotNull("Mount $MOUNT_NAME not found in ${result.resultData}", mount)
        return mount!!
    }

    companion object {
        private const val MOUNT_NAME = "ExtDav"
        private const val MOUNT_USER = "user1"
        private const val TARGET_USER = "user2"
        private const val UNKNOWN_MOUNT_ID = 9999L
    }
}
