/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

/**
 * A collaborative system tag (`/remote.php/dav/systemtags/`), as the server shows it to the user.
 *
 * @param userVisible `oc:user-visible`: false for invisible tags, which only admins see
 * @param userAssignable `oc:user-assignable`: false for restricted tags (for example the object and scene tags of the
 *   Recognize app), which only admins or members of the tag's groups may give
 * @param canAssign `oc:can-assign`: whether this user may give or take the tag
 * @param color `nc:color` as `#rrggbb`, where the server has tag colours (Nextcloud 31+)
 * @param filesAssigned `nc:files-assigned`: on how many of the user's files of the asked media type the tag is; only
 *   in the listing of tags in use ([ReadSystemTagsInUseRemoteOperation])
 * @param referenceFileId `nc:reference-fileid`: one of those files, for a cover; only in that listing
 */
data class SystemTag(
    val id: Long,
    val name: String,
    val userVisible: Boolean = true,
    val userAssignable: Boolean = true,
    val canAssign: Boolean = true,
    val color: String? = null,
    val filesAssigned: Int? = null,
    val referenceFileId: Long? = null
)
