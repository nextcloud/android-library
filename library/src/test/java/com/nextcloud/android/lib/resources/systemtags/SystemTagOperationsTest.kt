/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.systemtags

import android.net.Uri
import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic

/** The answers are recorded from Nextcloud 33 (`tags_of_bob.xml` with a colour on the first tag, as Nextcloud 31+). */
@Suppress("TooManyFunctions") // one test per answer of each operation
class SystemTagOperationsTest {
    private lateinit var uri: MockedStatic<Uri>

    @Before
    fun setUp() {
        // WebdavUtils.encodePath uses android.net.Uri, which is a stub in unit tests
        uri = mockStatic(Uri::class.java)
        uri.`when`<String> { Uri.encode(anyString(), anyString()) }.thenAnswer {
            it.getArgument<String>(0).replace(" ", "%20")
        }
    }

    @After
    fun tearDown() {
        uri.close()
    }

    private fun fixture(name: String): String = javaClass.getResource("/systemtags/$name")!!.readText()

    @Test
    fun readsAllTagsWithWhoMayGiveThem() {
        val server = RecordingNextcloudClient(207, fixture("tags_of_bob.xml"))

        val result = ReadSystemTagsRemoteOperation().execute(server.client)

        val request = server.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("$BASE_URL/remote.php/dav/systemtags/", request.url.toString())
        assertEquals("1", request.header("Depth"))
        val body = request.bodyAsString()
        listOf("oc:id", "oc:display-name", "oc:user-visible", "oc:user-assignable", "oc:can-assign", "nc:color")
            .forEach { assertTrue(it, body.contains(it)) }
        assertTrue(result.isSuccess)
        val (beach, dog) = result.resultData
        assertEquals(SystemTag(1, "fixture beach", color = "#0082c9"), beach)
        // A restricted tag, as the Recognize app's: visible, but not for this user to give.
        assertEquals("fixture dog", dog.name)
        assertTrue(dog.userVisible)
        assertFalse(dog.userAssignable)
        assertFalse(dog.canAssign)
        assertNull(dog.color)
        // The full listing has no counts (the server sends -1).
        assertNull(dog.filesAssigned)
        assertNull(dog.referenceFileId)
    }

    @Test
    fun readsTheTagsInUseOnImagesWithCountsAndCovers() {
        val server = RecordingNextcloudClient(207, fixture("tags_in_use.xml"))

        val result = ReadSystemTagsInUseRemoteOperation().execute(server.client)

        assertEquals(
            "$BASE_URL/remote.php/dav/systemtags-assigned/image/",
            server.requests
                .single()
                .url
                .toString()
        )
        val tags = result.resultData
        assertEquals(listOf(1L, 2L), tags.map { it.id })
        assertEquals(listOf(1, 1), tags.map { it.filesAssigned })
        assertEquals(listOf(1001L, 1001L), tags.map { it.referenceFileId })
        // An admin may give restricted tags.
        assertTrue(tags[1].canAssign)
        assertFalse(tags[1].userAssignable)
    }

    @Test
    fun readsTheTagsInUseOnAllFiles() {
        val server = RecordingNextcloudClient(207, fixture("tags_in_use.xml"))

        ReadSystemTagsInUseRemoteOperation("").execute(server.client)

        assertEquals(
            "$BASE_URL/remote.php/dav/systemtags-assigned/",
            server.requests
                .single()
                .url
                .toString()
        )
    }

    @Test
    fun readsTheTagsOfAFile() {
        val server = RecordingNextcloudClient(207, fixture("file_tags.xml"))

        val result = ReadFileSystemTagsRemoteOperation(1001).execute(server.client)

        assertEquals(
            "$BASE_URL/remote.php/dav/systemtags-relations/files/1001/",
            server.requests
                .single()
                .url
                .toString()
        )
        assertEquals(listOf("fixture beach", "fixture dog"), result.resultData.map { it.name })
    }

    @Test
    fun readingTheTagsOfAnUnknownFileFails() {
        val result = ReadFileSystemTagsRemoteOperation(5).execute(RecordingNextcloudClient(404).client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun readsTheFilesOfATagWithoutFolders() {
        val server = RecordingNextcloudClient(207, fixture("tagged_files.xml"))

        val result = ReadSystemTagFilesRemoteOperation(1).execute(server.client)

        val request = server.requests.single()
        assertEquals("REPORT", request.method)
        assertEquals("$BASE_URL/remote.php/dav/files/admin/", request.url.toString())
        val body = request.bodyAsString()
        assertTrue(body.contains("<oc:filter-rules><oc:systemtag>1</oc:systemtag></oc:filter-rules>"))
        assertTrue(body.contains("<nc:metadata-photos-original_date_time/>"))
        assertTrue(body.contains("<nc:metadata-blurhash/>"))
        val photo = result.resultData.single()
        assertEquals(1001L, photo.fileId)
        assertEquals("/TagFixture/Beach 1.jpg", photo.remotePath)
        assertEquals("image/jpeg", photo.mimeType)
        assertEquals(64, photo.width)
        assertEquals("3503216e09cca2317b796afd48690c9d", photo.etag)
        assertEquals("RGDNVW", photo.permissions)
    }

    @Test
    fun readsOnlyTheFileIdsOfATag() {
        val server = RecordingNextcloudClient(207, fixture("tagged_files.xml"))

        ReadSystemTagFilesRemoteOperation(7, PhotoPropertySet.MINIMAL).execute(server.client)

        val body = server.requests.single().bodyAsString()
        assertTrue(body.contains("<oc:fileid/>"))
        assertFalse(body.contains("blurhash"))
        assertTrue(body.contains("<oc:systemtag>7</oc:systemtag>"))
    }

    @Test
    fun assignsATag() {
        val server = RecordingNextcloudClient(201)

        val result = AssignSystemTagRemoteOperation(1001, 3).execute(server.client)

        val request = server.requests.single()
        assertEquals("PUT", request.method)
        assertEquals("$BASE_URL/remote.php/dav/systemtags-relations/files/1001/3", request.url.toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun aTagThatIsThereAlreadyIsAssigned() {
        assertTrue(AssignSystemTagRemoteOperation(1001, 3).execute(RecordingNextcloudClient(409).client).isSuccess)
    }

    @Test
    fun assigningFailsWithoutPermission() {
        val result = AssignSystemTagRemoteOperation(1001, 3).execute(RecordingNextcloudClient(403).client)

        assertFalse(result.isSuccess)
        assertEquals(403, result.httpCode)
    }

    @Test
    fun assigningAMissingTagFails() {
        val result = AssignSystemTagRemoteOperation(1001, 999).execute(RecordingNextcloudClient(412).client)

        assertFalse(result.isSuccess)
        assertEquals(412, result.httpCode)
    }

    @Test
    fun unassignsATag() {
        val server = RecordingNextcloudClient(204)

        val result = UnassignSystemTagRemoteOperation(1001, 3).execute(server.client)

        val request = server.requests.single()
        assertEquals("DELETE", request.method)
        assertEquals("$BASE_URL/remote.php/dav/systemtags-relations/files/1001/3", request.url.toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun aTagThatIsNotThereIsUnassigned() {
        assertTrue(UnassignSystemTagRemoteOperation(1001, 3).execute(RecordingNextcloudClient(404).client).isSuccess)
    }

    @Test
    fun unassigningFailsWithoutPermission() {
        val result = UnassignSystemTagRemoteOperation(1001, 3).execute(RecordingNextcloudClient(403).client)

        assertFalse(result.isSuccess)
        assertEquals(403, result.httpCode)
    }

    @Test
    fun createsATagThatUsersCanGive() {
        val server =
            RecordingNextcloudClient(201, headers = mapOf("Content-Location" to "/remote.php/dav/systemtags/12"))

        val result = CreateSystemTagRemoteOperation("Summer \"25\"").execute(server.client)

        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("$BASE_URL/remote.php/dav/systemtags/", request.url.toString())
        assertTrue(
            request.body!!
                .contentType()
                .toString()
                .startsWith("application/json")
        )
        val body = request.bodyAsString()
        assertTrue(body, body.contains("\"name\":\"Summer \\\"25\\\"\""))
        assertTrue(body.contains("\"userVisible\":true"))
        assertTrue(body.contains("\"userAssignable\":true"))
        assertTrue(result.isSuccess)
        assertEquals(SystemTag(12, "Summer \"25\""), result.resultData)
    }

    @Test
    fun creatingATakenNameFails() {
        val result = CreateSystemTagRemoteOperation("Beach").execute(RecordingNextcloudClient(409).client)

        assertFalse(result.isSuccess)
        assertEquals(409, result.httpCode)
    }

    @Test
    fun creatingFailsWithoutTheNewId() {
        assertFalse(CreateSystemTagRemoteOperation("Beach").execute(RecordingNextcloudClient(201).client).isSuccess)
    }
}
