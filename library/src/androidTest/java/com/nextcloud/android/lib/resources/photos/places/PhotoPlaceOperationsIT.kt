/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.places

import com.owncloud.android.AbstractIT
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The server fills the places in a background job after an upload, so these tests only check the requests; the
 * places of a geotagged photo are covered by the unit tests' fixtures, recorded from Nextcloud 33.
 */
class PhotoPlaceOperationsIT : AbstractIT() {
    @Test
    fun listsPlaces() {
        val result = GetPhotoPlacesRemoteOperation().execute(nextcloudClient)

        assertTrue(result.isSuccess)
        assertTrue(result.resultData!!.all { it.name.isNotEmpty() })
    }

    @Test
    fun unknownPlaceFails() {
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            GetPhotoPlaceItemsRemoteOperation("No such place 4f1c").execute(nextcloudClient).httpCode
        )
    }
}
