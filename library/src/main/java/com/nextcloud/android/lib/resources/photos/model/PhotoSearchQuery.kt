/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * A Photos timeline SEARCH over [folders] (one `d:scope` each, depth infinity), newest original date time first.
 *
 * The server allows at most 100 operators per query: every MIME type is one, the cursor adds up to 52, the other
 * filters one or two. Keep [mimeTypes] to about 40 entries.
 *
 * @property folders paths relative to the user's files root, e.g. `/Photos`
 * @property mimeTypes exact MIME types, e.g. `image/jpeg`
 * @property favoritesOnly only files with `oc:favorite = 1`
 * @property changedSince unix seconds; only files with `d:getlastmodified` or `nc:upload_time` after it
 * @property cursor `null` for the first page, else [PhotoSearchPage.nextCursor] of the previous page
 */
data class PhotoSearchQuery(
    val folders: List<String>,
    val mimeTypes: List<String>,
    val propertySet: PhotoPropertySet = PhotoPropertySet.FULL,
    val favoritesOnly: Boolean = false,
    val changedSince: Long? = null,
    val pageSize: Int = DEFAULT_PAGE_SIZE,
    val cursor: PhotoSearchCursor? = null
) {
    companion object {
        const val DEFAULT_PAGE_SIZE = 1000
    }
}
