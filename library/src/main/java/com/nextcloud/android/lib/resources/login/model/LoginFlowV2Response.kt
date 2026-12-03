/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login.model

import kotlinx.serialization.Serializable

@Serializable
internal data class LoginFlowV2Response(
    val poll: LoginFlowV2Poll,
    val login: String
) {
    fun toSession(): LoginFlowV2Session = LoginFlowV2Session(login, poll.token, poll.endpoint)
}
