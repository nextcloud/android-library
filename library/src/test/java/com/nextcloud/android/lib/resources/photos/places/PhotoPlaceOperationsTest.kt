/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.places

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoPlaceOperationsTest {
    private val places = "$BASE_URL/remote.php/dav/photos/admin/places/"

    private fun fixture(name: String): String = javaClass.getResource("/photos/places/$name")!!.readText()

    @Test
    fun listsPlacesWithCountAndCover() {
        val server = RecordingNextcloudClient(207, fixture("places_list_nc33.xml"))

        val result = GetPhotoPlacesRemoteOperation().execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.header("Depth"))
        assertEquals(places, request.url.toString())
        val body = request.bodyAsString()
        assertTrue(body.contains("<nc:last-photo/>"))
        assertTrue(body.contains("<nc:nbItems/>"))
        assertTrue(body.contains("<nc:place-country/>"))
        // Nextcloud 33 has no countries: nc:place-country comes back 404.
        assertEquals(
            listOf(PhotoPlace("Lisbon", 1, 1034, null), PhotoPlace("Mitte", 1, 1035, null)),
            result.resultData
        )
    }

    @Test
    fun readsCountriesOfTheExtendedApi() {
        val server = RecordingNextcloudClient(207, fixture("places_list_country.xml"))

        val result = GetPhotoPlacesRemoteOperation().execute(server.client)

        assertEquals(
            listOf(PhotoPlace("São Paulo", 2, 2001, "BR"), PhotoPlace("Nowhere", 1, 2002, "")),
            result.resultData
        )
    }

    @Test
    fun readsPlaceItems() {
        val server = RecordingNextcloudClient(207, fixture("place_items_nc33.xml"))

        val result = GetPhotoPlaceItemsRemoteOperation("São Paulo").execute(server.client)

        val request = server.requests.single()
        assertEquals("${places}S%C3%A3o%20Paulo", request.url.toString())
        assertEquals("1", request.header("Depth"))
        assertTrue(request.bodyAsString().contains("<nc:metadata-photos-gps/>"))
        val item = result.resultData!!.single()
        assertEquals(1034L, item.fileId)
        assertEquals("1034-lisbon.jpg", item.childName)
        assertEquals("lisbon.jpg", item.name)
        assertNull(item.ownerPath)
        assertEquals("Lisbon", item.place)
        assertEquals(38.7223, item.latitude!!, 0.0)
        assertEquals(1_714_564_800L, item.originalDateTime)
    }

    @Test
    fun missingPlaceFails() {
        val result = GetPhotoPlaceItemsRemoteOperation("Gone").execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun placesOffFails() {
        val result = GetPhotoPlacesRemoteOperation().execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }
}
