/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * A SEARCH for images and videos below [folder] (depth infinity) whose `nc:metadata-photos-original_date_time` **or**
 * `d:getlastmodified` lies between [from] and [to] (unix seconds, both inclusive). A backup uses it to find files that
 * are already on the server, wherever they are, before uploading a device photo again.
 *
 * Results come oldest modification time first, [pageSize] at a time from [offset].
 *
 * @property folder path relative to the user's files root; `/` is the whole home
 */
data class MediaTimeSearchQuery(
    val from: Long,
    val to: Long,
    val folder: String = ROOT,
    val pageSize: Int = DEFAULT_PAGE_SIZE,
    val offset: Int = 0
) {
    companion object {
        const val ROOT = "/"
        const val DEFAULT_PAGE_SIZE = 1000
    }
}
