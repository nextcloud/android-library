/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.contacts

/**
 * A birthday from the user's Nextcloud Contacts (read-only, see [GetContactBirthdaysRemoteOperation]).
 *
 * @param uid the card's `UID`, or its href when it has none
 * @param name the formatted name (`FN`), else the given and family name of `N`
 * @param givenName the given name of `N`, when the card has one
 * @param nicknames the card's `NICKNAME`s
 * @param month 1 to 12
 * @param day 1 to 31
 * @param year the year of birth; `null` when only the day is known (`--0412`, Apple's year 1604, `X-APPLE-OMIT-YEAR`)
 */
data class ContactBirthday(
    val uid: String,
    val name: String,
    val givenName: String? = null,
    val nicknames: List<String> = emptyList(),
    val month: Int,
    val day: Int,
    val year: Int? = null
)
