/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

/** Where albums live in the Photos DAV tree, `/remote.php/dav/photos/<user>/<segment>/`. */
enum class PhotoAlbumHome(
    internal val segment: String
) {
    /** The user's own albums. */
    OWN("albums"),

    /** Albums other users shared with the user, named `"<title> (<owner>)"`. */
    SHARED("sharedalbums")
}
