/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.folders

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry

/**
 * A folder as a PROPFIND of the user's files describes it.
 *
 * @param remotePath path relative to the user's files root, e.g. `/Photos/2024` (no trailing slash; `/` for the root)
 * @param mountType `nc:mount-type`: empty for own storage, `shared` for a received share, `group` for a group
 * folder, `external` for external storage
 * @param shareTypes `oc:share-types`: how the user shares the folder (`ShareType` values: 0 user, 1 group, 3 link, 4
 * email, 6 federated, 7 Team…); empty when it is not shared by the user
 */
data class PhotoFolder(
    val fileId: Long,
    val remotePath: String,
    val name: String,
    val etag: String? = null,
    val lastModified: Long? = null,
    val permissions: String? = null,
    val mountType: String? = null,
    val ownerId: String? = null,
    val ownerDisplayName: String? = null,
    val favorite: Boolean? = null,
    val shareTypes: List<Int> = emptyList()
)

/** One folder's own entry, its subfolders and its files (a PROPFIND with depth 1). */
data class PhotoFolderListing(
    val folder: PhotoFolder,
    val subfolders: List<PhotoFolder>,
    /** Every file directly in the folder, media or not, with the properties of a full photos SEARCH. */
    val files: List<PhotoEntry>
)

/** A preview photo of a folder's mosaic (Photos with the extended API, `attributes.previews`). */
data class PhotoFolderPreview(
    val fileId: Long,
    val etag: String? = null
)

/**
 * A node of the Photos app's folder listing (`/apps/photos/api/v1/albums/<path>` or `…/shared/<path>`).
 *
 * @param remotePath relative to the user's files root, e.g. `/Photos/2024`
 * @param previews up to four photos of a folder for its mosaic; only servers with the Photos extended API send them
 * @param ownerId only newer servers (Nextcloud 36) send it
 */
data class PhotoFolderNode(
    val fileId: Long,
    val remotePath: String,
    val name: String,
    val isFolder: Boolean,
    val mimeType: String? = null,
    val etag: String? = null,
    val lastModified: Long? = null,
    val size: Long? = null,
    val permissions: String? = null,
    val ownerId: String? = null,
    val favorite: Boolean? = null,
    val previews: List<PhotoFolderPreview> = emptyList()
)

/** The Photos app's listing of a folder: the folder itself and what of it holds photos or videos. */
data class PhotoFolderContent(
    val folder: PhotoFolderNode?,
    /**
     * Subfolders with a photo or video within four levels and without a `.nomedia` or `.noimage` file, and the
     * folder's photos and videos; for "shared" only received shares and group folders, otherwise only the rest.
     */
    val children: List<PhotoFolderNode>
)
