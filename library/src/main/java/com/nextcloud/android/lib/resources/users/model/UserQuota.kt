/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users.model

import kotlinx.serialization.Serializable

@Serializable
data class UserQuota(
    val free: Long = 0,
    val used: Long = 0,
    val total: Long = 0,
    val relative: Double = 0.0,
    val quota: Long = 0
) {
    companion object {
        const val SPACE_NOT_COMPUTED = -1L
        const val SPACE_UNKNOWN = -2L
        const val SPACE_UNLIMITED = -3L

        /** Set by the library when the server sends no quota or a quota of 0. */
        const val QUOTA_LIMIT_INFO_NOT_AVAILABLE = Long.MIN_VALUE
    }
}
