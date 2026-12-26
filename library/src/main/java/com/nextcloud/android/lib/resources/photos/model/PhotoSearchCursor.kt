/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * Position after a page: the oldest original date time on it and the ids of the files with exactly that time that
 * were already returned. Take it from [PhotoSearchPage.nextCursor]; it is plain data so it can be stored to resume a
 * sync.
 */
data class PhotoSearchCursor(
    val originalDateTime: Long,
    val fileIdsAtDateTime: List<Long>
)
