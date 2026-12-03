/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginFlowV2Credentials(
    val server: String,
    val loginName: String,
    val appPassword: String
) {
    // keep the app password out of logs
    override fun toString(): String = "LoginFlowV2Credentials(server=$server, loginName=$loginName, appPassword=***)"
}
