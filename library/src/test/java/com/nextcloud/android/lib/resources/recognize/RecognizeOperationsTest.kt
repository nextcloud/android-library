/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures recorded from Nextcloud 33 with Recognize 11 (scripts/recognize-faces.sh of photos-android). */
class RecognizeOperationsTest {
    private val faces = "$BASE_URL/remote.php/dav/recognize/admin/faces/"
    private val key = "0f1e2d3c4b5a69788796a5b4c3d2e1f0fakekey"

    private fun fixture(name: String): String = javaClass.getResource("/recognize/$name")!!.readText()

    @Test
    fun listsPeopleMostFacesFirstWithTheirCover() {
        val server = RecordingNextcloudClient(207, fixture("people_nc33.xml"))

        val result = GetRecognizePeopleRemoteOperation(key).execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.header("Depth"))
        assertEquals(faces, request.url.toString())
        assertEquals(key, request.header("X-Recognize-Api-Key"))
        assertTrue(request.bodyAsString().contains("<nc:face-preview-image/>"))
        val people = result.resultData!!
        assertEquals(listOf("Anna", "2"), people.map { it.name })
        assertEquals(RecognizePerson("Anna", 2, 19, RecognizeFaceBox(0.4, 0.3, 0.2, 0.25), 1), people[0])
        assertFalse(people[0].isUnnamed)
        assertTrue(people[1].isUnnamed)
        assertEquals(14L, people[1].coverFileId)
    }

    @Test
    fun withoutKeyNoHeaderAndTheServerRefuses() {
        val server = RecordingNextcloudClient(403, fixture("no_key_nc33.xml"))

        val result = GetRecognizePeopleRemoteOperation(null).execute(server.client)

        assertNull(server.requests.single().header("X-Recognize-Api-Key"))
        assertFalse(result.isSuccess)
        assertEquals(403, result.httpCode)
    }

    @Test
    fun readsAPersonsPhotosOneFacePerChild() {
        val server = RecordingNextcloudClient(207, fixture("person_photos_nc33.xml"))

        val result = GetRecognizeFacePhotosRemoteOperation("Anna", key).execute(server.client)

        val request = server.requests.single()
        assertEquals("${faces}Anna", request.url.toString())
        assertEquals(key, request.header("X-Recognize-Api-Key"))
        val body = request.bodyAsString()
        assertTrue(body.contains("<nc:realpath/>"))
        assertTrue(body.contains("<nc:face-detections/>"))
        assertTrue(body.contains("<nc:metadata-photos-original_date_time/>"))
        val photos = result.resultData!!
        assertEquals(listOf("1-Nextcloud community.jpg", "2-Library.jpg"), photos.map { it.childName })
        val first = photos[0]
        assertEquals(1L, first.detectionId)
        assertEquals(16L, first.photo.fileId)
        assertEquals("/Photos/Nextcloud community.jpg", first.photo.remotePath)
        assertEquals("Nextcloud community.jpg", first.photo.name)
        assertEquals("image/jpeg", first.photo.mimeType)
        assertEquals(3000, first.photo.width)
        assertEquals(RecognizeFaceBox(0.1, 0.2, 0.15, 0.2), first.box)
        assertEquals(listOf(1L, 2L), first.detections.map { it.clusterId })
        assertEquals("2", first.detections[1].title)
    }

    @Test
    fun readsUnassignedFaces() {
        val server = RecordingNextcloudClient(207, fixture("unassigned_faces_nc33.xml"))

        val result = GetRecognizeFacePhotosRemoteOperation(null, key).execute(server.client)

        val unassigned = "$BASE_URL/remote.php/dav/recognize/admin/unassigned-faces"
        assertEquals(
            unassigned,
            server.requests
                .single()
                .url
                .toString()
        )
        val face = result.resultData!!.single()
        assertEquals("5-Gorilla.jpg", face.childName)
        assertEquals("/Photos/Gorilla.jpg", face.photo.remotePath)
        assertEquals(-1L, face.detections.single().clusterId)
        assertNull(face.detections.single().title)
        assertTrue(RecognizeParser.ofPeople(face.detections).isEmpty())
    }

    @Test
    fun unknownPersonFails() {
        val result = GetRecognizeFacePhotosRemoteOperation("Nobody", key).execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun readsTheFacesOfAFileWithoutKey() {
        val server = RecordingNextcloudClient(207, fixture("file_detections_nc33.xml"))

        val result = ReadFileFaceDetectionsRemoteOperation("/Photos/Nextcloud community.jpg").execute(server.client)

        val request = server.requests.single()
        assertEquals("$BASE_URL/remote.php/dav/files/admin/Photos/Nextcloud%20community.jpg", request.url.toString())
        assertEquals("0", request.header("Depth"))
        assertNull(request.header("X-Recognize-Api-Key"))
        assertEquals(
            listOf(
                RecognizeFaceDetection(1, 16, RecognizeFaceBox(0.1, 0.2, 0.15, 0.2), 1, "Anna"),
                RecognizeFaceDetection(3, 16, RecognizeFaceBox(0.6, 0.2, 0.15, 0.2), 2, "2")
            ),
            result.resultData
        )
    }
}
