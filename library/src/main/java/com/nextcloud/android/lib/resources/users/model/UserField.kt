/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */

package com.nextcloud.android.lib.resources.users.model

enum class UserField(
    val key: String
) {
    EMAIL("email"),
    DISPLAYNAME("displayname"),
    PHONE("phone"),
    ADDRESS("address"),
    WEBSITE("website"),
    TWITTER("twitter")
}
