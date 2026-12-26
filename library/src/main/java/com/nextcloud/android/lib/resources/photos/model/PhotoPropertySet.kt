/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.model

/**
 * Which properties a Photos SEARCH asks for. Every set includes the file id and the original date time, which paging
 * needs.
 */
enum class PhotoPropertySet {
    /** Everything [PhotoEntry] holds; for the initial and the incremental sync. */
    FULL,

    /** File id, etag, favourite, place and caption; to compare the whole library with the local index cheaply. */
    RECONCILIATION,

    /** File id and favourite; e.g. for the favourites check when nothing else changed. */
    MINIMAL
}
