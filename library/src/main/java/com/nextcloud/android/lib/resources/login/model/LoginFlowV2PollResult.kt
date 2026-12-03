/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login.model

sealed interface LoginFlowV2PollResult {
    /** The user has not granted access in the browser yet; poll again later. */
    data object Pending : LoginFlowV2PollResult

    data class Granted(
        val credentials: LoginFlowV2Credentials
    ) : LoginFlowV2PollResult
}
