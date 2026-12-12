/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.owncloud.android.lib.resources.shares

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** [GetSharesRemoteOperation] on NextcloudClient; the answer's parsing is covered by GetSharesRemoteOperationIT. */
class GetSharesNextcloudClientTest {
    @Test
    fun asksForSharesWithMe() {
        val server = RecordingNextcloudClient(404)

        GetSharesRemoteOperation(true).execute(server.client)

        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$SHARES?shared_with_me=true", request.url.toString())
        assertEquals("true", request.header("OCS-APIRequest"))
    }

    @Test
    fun asksForOwnSharesWithTags() {
        val server = RecordingNextcloudClient(404)

        GetSharesRemoteOperation().execute(server.client)

        assertEquals(
            "$SHARES?include_tags=true",
            server.requests
                .single()
                .url
                .toString()
        )
    }

    @Test
    fun failureIsReported() {
        val result = GetSharesRemoteOperation(true).execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    private companion object {
        const val SHARES = "$BASE_URL/ocs/v2.php/apps/files_sharing/api/v1/shares"
    }
}
