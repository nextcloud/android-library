/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * @property nextCursor pass it as [PhotoSearchQuery.cursor] for the next page; `null` when this was the last page
 */
data class PhotoSearchPage(
    val entries: List<PhotoEntry>,
    val nextCursor: PhotoSearchCursor?
)
