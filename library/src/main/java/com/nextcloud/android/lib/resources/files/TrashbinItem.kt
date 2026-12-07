/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.files

/**
 * An item at the top of the user's trash bin, as [ReadTrashbinItemsRemoteOperation] reads it.
 *
 * @param trashName its name in the trash bin, e.g. `IMG_1.jpg.d1700000000`; what [RestoreTrashbinItemRemoteOperation]
 *   and [DeleteTrashbinItemRemoteOperation] take
 * @param originalName the name it had (`nc:trashbin-filename`)
 * @param originalLocation where it was, relative to the user's files root without a leading slash
 *   (`nc:trashbin-original-location`), e.g. `Photos/IMG_1.jpg`
 * @param deletionTime when it was deleted, in unix seconds (`nc:trashbin-deletion-time`)
 * @param mimeType `d:getcontenttype`; null for folders
 * @param size `oc:size` in bytes
 */
data class TrashbinItem(
    val trashName: String,
    val fileId: Long,
    val originalName: String,
    val originalLocation: String,
    val deletionTime: Long?,
    val mimeType: String?,
    val size: Long?,
    val isFolder: Boolean,
    val hasPreview: Boolean?,
    val deletedBy: String?
)
