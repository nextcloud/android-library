/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login

import com.nextcloud.android.lib.resources.login.model.LoginFlowV2PollResult
import com.nextcloud.common.PlainClient
import com.owncloud.android.AbstractIT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginFlowV2IT : AbstractIT() {
    @Test
    fun startReturnsSessionAndPollIsPendingUntilGranted() {
        val plainClient = PlainClient(context)

        val startResult = StartLoginFlowV2RemoteOperation(url.toString()).execute(plainClient)

        assertTrue(startResult.isSuccess)
        val session = startResult.resultData
        assertTrue(session.loginUrl.isNotEmpty())
        assertTrue(session.pollEndpoint.isNotEmpty())
        assertTrue(session.pollToken.isNotEmpty())

        // nobody grants access in a browser here, so the flow stays pending
        val pollResult = PollLoginFlowV2RemoteOperation(session).execute(plainClient)

        assertTrue(pollResult.isSuccess)
        assertEquals(LoginFlowV2PollResult.Pending, pollResult.resultData)
    }
}
