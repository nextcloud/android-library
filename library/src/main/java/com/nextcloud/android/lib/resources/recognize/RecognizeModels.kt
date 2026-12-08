/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry

/**
 * Where a face is in a photo, as fractions (0 to 1) of the photo's width and height from its top left corner, as the
 * Recognize app stores it.
 */
data class RecognizeFaceBox(
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double
)

/**
 * A person of the Recognize app: a cluster of faces with at least one face.
 *
 * @property name what addresses the person in the DAV tree: its title, or the cluster's numeric id while it has none
 *   (see [isUnnamed])
 * @property itemCount `nc:nbItems`, the person's faces
 * @property coverFileId the photo of `nc:face-preview-image`, for the person's cover
 * @property coverBox the face on that photo, to crop the cover to it
 * @property clusterId the cluster's id from `nc:face-preview-image`; stays the same when the person is renamed
 */
data class RecognizePerson(
    val name: String,
    val itemCount: Int = 0,
    val coverFileId: Long? = null,
    val coverBox: RecognizeFaceBox? = null,
    val clusterId: Long? = null
) {
    /** Recognize names untitled clusters by their numeric id; a title cannot be all digits. */
    val isUnnamed: Boolean get() = name.isNotEmpty() && name.all(Char::isDigit)
}

/**
 * One face that Recognize found in a photo (`nc:face-detections`).
 *
 * @property clusterId the person's cluster; `null` or -1 when the face belongs to nobody
 * @property title the person's name; Recognize sends the cluster id for untitled clusters
 */
data class RecognizeFaceDetection(
    val id: Long,
    val fileId: Long?,
    val box: RecognizeFaceBox,
    val clusterId: Long? = null,
    val title: String? = null
)

/**
 * A photo of a person, or an unassigned face: one per face, so a photo with two faces of the person comes twice.
 *
 * @property childName `<detectionId>-<filename>`, what addresses this face under the person (never the bare file name,
 *   which the server does not find)
 * @property photo the file, with [PhotoEntry.remotePath] relative to the user's files root (from `nc:realpath`)
 * @property box where this face is in the photo
 * @property detections all faces Recognize found in the photo
 */
data class RecognizeFacePhoto(
    val detectionId: Long,
    val childName: String,
    val photo: PhotoEntry,
    val box: RecognizeFaceBox? = null,
    val detections: List<RecognizeFaceDetection> = emptyList()
)
