/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.places

/**
 * A place of the Photos app: a city name the server's reverse geocoding gave the user's photos
 * (`nc:metadata-photos-place`). Two cities of the same name in different countries are one place. Only images in the
 * user's own storage count.
 *
 * @property name the city name, which addresses the place in the DAV tree
 * @property itemCount `nc:nbItems`
 * @property lastPhotoFileId `nc:last-photo`, a photo of the place for its cover; `null` when the server has none
 * @property countryCode ISO 3166-1 alpha-2 (`nc:place-country`), only from Photos with the extended API; `null` when
 *   the server does not have it, empty when the country is unknown
 */
data class PhotoPlace(
    val name: String,
    val itemCount: Int? = null,
    val lastPhotoFileId: Long? = null,
    val countryCode: String? = null
)
