/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * One page of a [MediaTimeSearchQuery]. [nextOffset] is the offset of the next page, `null` after the last one.
 */
data class MediaTimeSearchPage(
    val entries: List<PhotoEntry>,
    val nextOffset: Int?
)
