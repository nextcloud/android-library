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

/** Changes to people and the Recognize API key; status codes as Nextcloud 33 with Recognize 11 answers. */
class RecognizeWriteOperationsTest {
    private val faces = "$BASE_URL/remote.php/dav/recognize/admin/faces/"
    private val key = "0f1e2d3c4b5a69788796a5b4c3d2e1f0fakekey"

    private fun fixture(name: String): String = javaClass.getResource("/recognize/$name")!!.readText()

    @Test
    fun renamesWithMoveWithoutOverwriting() {
        val server = RecordingNextcloudClient(201)

        val result = RenameRecognizePersonRemoteOperation("2", "Bob Example", key).execute(server.client)

        val request = server.requests.single()
        assertEquals("MOVE", request.method)
        assertEquals("${faces}2", request.url.toString())
        assertEquals("${faces}Bob%20Example", request.header("Destination"))
        assertEquals("F", request.header("Overwrite"))
        assertEquals(key, request.header("X-Recognize-Api-Key"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun renameToATakenNameFails() {
        val server = RecordingNextcloudClient(412)

        val result = RenameRecognizePersonRemoteOperation("2", "Anna", key).execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(412, result.httpCode)
    }

    @Test
    fun createsAPerson() {
        val server = RecordingNextcloudClient(201)

        assertTrue(CreateRecognizePersonRemoteOperation("Carla", key).execute(server.client).isSuccess)

        assertEquals("MKCOL", server.requests.single().method)
        assertEquals(
            "${faces}Carla",
            server.requests
                .single()
                .url
                .toString()
        )
        val taken = RecordingNextcloudClient(405)
        assertFalse(CreateRecognizePersonRemoteOperation("Carla", key).execute(taken.client).isSuccess)
    }

    @Test
    fun deletesAPerson() {
        val server = RecordingNextcloudClient(204)

        assertTrue(DeleteRecognizePersonRemoteOperation("Carla", key).execute(server.client).isSuccess)

        assertEquals("DELETE", server.requests.single().method)
        assertEquals(
            "${faces}Carla",
            server.requests
                .single()
                .url
                .toString()
        )
    }

    @Test
    fun removesAFaceByDetectionIdAndFileName() {
        val server = RecordingNextcloudClient(204)

        val operation = RemoveFaceFromRecognizePersonRemoteOperation("Anna", "1-Nextcloud community.jpg", key)

        val result = operation.execute(server.client)

        val request = server.requests.single()
        assertEquals("DELETE", request.method)
        assertEquals("${faces}Anna/1-Nextcloud%20community.jpg", request.url.toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun movesAFaceToAnotherPersonOrFromTheUnassigned() {
        val server = RecordingNextcloudClient(201)

        val fromPerson = MoveRecognizeFaceRemoteOperation("4-Steps.jpg", "2", "Anna", key)
        val fromUnassigned = MoveRecognizeFaceRemoteOperation("5-Gorilla.jpg", null, "Anna", key)

        assertTrue(fromPerson.execute(server.client).isSuccess)
        assertTrue(fromUnassigned.execute(server.client).isSuccess)

        assertEquals("${faces}2/4-Steps.jpg", server.requests[0].url.toString())
        assertEquals("${faces}Anna/4-Steps.jpg", server.requests[0].header("Destination"))
        assertEquals(
            "$BASE_URL/remote.php/dav/recognize/admin/unassigned-faces/5-Gorilla.jpg",
            server.requests[1].url.toString()
        )
        assertEquals("${faces}Anna/5-Gorilla.jpg", server.requests[1].header("Destination"))
    }

    @Test
    fun moveToAPersonThatDoesNotExistFails() {
        val server = RecordingNextcloudClient(409)

        val result = MoveRecognizeFaceRemoteOperation("4-Steps.jpg", "2", "Nope", key).execute(server.client)

        assertEquals(409, result.httpCode)
    }

    @Test
    fun readsTheKeyFromThePhotosPage() {
        val server = RecordingNextcloudClient(200, fixture("photos_page.html"))

        val result = GetRecognizeApiKeyRemoteOperation(useCompanionApi = false).execute(server.client)

        assertEquals(
            "$BASE_URL/index.php/apps/photos/",
            server.requests
                .single()
                .url
                .toString()
        )
        assertEquals(RecognizeApiKey(key), result.resultData)
    }

    @Test
    fun aPageWithoutKeyGivesNone() {
        val server = RecordingNextcloudClient(200, fixture("photos_page_without_key.html"))

        val result = GetRecognizeApiKeyRemoteOperation(useCompanionApi = false).execute(server.client)

        assertTrue(result.isSuccess)
        assertNull(result.resultData)
    }

    @Test
    fun readsTheKeyFromTheCompanionEndpoint() {
        val body = """{"ocs":{"meta":{"status":"ok","statuscode":200},"data":{"key":"abc","expires":1795440000}}}"""
        val server = RecordingNextcloudClient(200, body)

        val result = GetRecognizeApiKeyRemoteOperation().execute(server.client)

        val request = server.requests.single()
        assertEquals("$BASE_URL/ocs/v2.php/apps/photos/api/v1/recognize/key?format=json", request.url.toString())
        assertEquals("true", request.header("OCS-APIRequest"))
        assertEquals(RecognizeApiKey("abc", 1_795_440_000), result.resultData)
    }

    @Test
    fun withoutCompanionEndpointAndPageItFails() {
        val server = RecordingNextcloudClient(404)

        val result = GetRecognizeApiKeyRemoteOperation().execute(server.client)

        assertEquals(2, server.requests.size)
        assertFalse(result.isSuccess)
    }
}
