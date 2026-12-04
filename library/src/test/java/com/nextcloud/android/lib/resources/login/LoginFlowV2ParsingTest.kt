/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login

import com.nextcloud.android.lib.resources.login.model.LoginFlowV2Credentials
import com.nextcloud.android.lib.resources.login.model.LoginFlowV2Response
import com.owncloud.android.lib.ocs.ocsJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LoginFlowV2ParsingTest {
    @Test
    fun parsesStartResponse() {
        val json =
            """
            {
              "poll": {
                "token": "mQUYQdffOSAMJYtm8pVpkOsVqXt5hglnuSpO5EMbgJMNEPFGaiDe8OUjvrJ2WcYc",
                "endpoint": "https://cloud.example.com/login/v2/poll"
              },
              "login": "https://cloud.example.com/login/v2/flow/guyjGtcKPTKCi4epIRIupIexgJ8wNInMFSfHabACRPZUkmEa"
            }
            """.trimIndent()

        val session = ocsJson.decodeFromString<LoginFlowV2Response>(json).toSession()

        assertEquals(
            "https://cloud.example.com/login/v2/flow/guyjGtcKPTKCi4epIRIupIexgJ8wNInMFSfHabACRPZUkmEa",
            session.loginUrl
        )
        assertEquals("https://cloud.example.com/login/v2/poll", session.pollEndpoint)
        assertEquals("mQUYQdffOSAMJYtm8pVpkOsVqXt5hglnuSpO5EMbgJMNEPFGaiDe8OUjvrJ2WcYc", session.pollToken)
    }

    @Test
    fun parsesPollResponse() {
        val json =
            """
            {
              "server": "https://cloud.example.com",
              "loginName": "username",
              "appPassword": "yKTVA4zgxjfivy52WqD8kW3M2pKGQr6srmUXMipRd"
            }
            """.trimIndent()

        val credentials = ocsJson.decodeFromString<LoginFlowV2Credentials>(json)

        assertEquals("https://cloud.example.com", credentials.server)
        assertEquals("username", credentials.loginName)
        assertEquals("yKTVA4zgxjfivy52WqD8kW3M2pKGQr6srmUXMipRd", credentials.appPassword)
        assertFalse(credentials.toString().contains(credentials.appPassword))
    }
}
