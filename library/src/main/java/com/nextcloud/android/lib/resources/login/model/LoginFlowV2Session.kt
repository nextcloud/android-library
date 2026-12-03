/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.login.model

data class LoginFlowV2Session(
    val loginUrl: String,
    val pollToken: String,
    val pollEndpoint: String
)
