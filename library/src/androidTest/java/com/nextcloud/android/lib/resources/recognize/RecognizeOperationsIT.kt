/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.owncloud.android.AbstractIT
import org.apache.commons.httpclient.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Runs only where the server has the Recognize app (the test servers usually do not); its face recognition needs not
 * have run. The faces of real photos are covered by the unit tests' fixtures, recorded from Nextcloud 33.
 */
class RecognizeOperationsIT : AbstractIT() {
    private fun key(): String? {
        val result = GetRecognizeApiKeyRemoteOperation().execute(nextcloudClient)
        assertTrue(result.isSuccess)
        return result.resultData?.key
    }

    @Test
    fun listsPeopleWithTheKey() {
        val key = key()
        val people = GetRecognizePeopleRemoteOperation(key).execute(nextcloudClient)
        assumeTrue("Recognize is not installed", people.httpCode != HttpStatus.SC_NOT_FOUND)

        assertTrue(people.isSuccess)
        assertTrue(people.resultData!!.all { it.name.isNotEmpty() })
    }

    @Test
    fun createsRenamesAndDeletesAPerson() {
        val key = key()
        assumeTrue(
            "Recognize is not installed",
            GetRecognizePeopleRemoteOperation(key).execute(nextcloudClient).isSuccess
        )

        assertTrue(CreateRecognizePersonRemoteOperation("IT person 7c1d", key).execute(nextcloudClient).isSuccess)
        assertTrue(
            RenameRecognizePersonRemoteOperation("IT person 7c1d", "IT person 7c1e", key)
                .execute(nextcloudClient)
                .isSuccess
        )
        assertEquals(
            HttpStatus.SC_NOT_FOUND,
            GetRecognizeFacePhotosRemoteOperation("No such person 7c1d", key).execute(nextcloudClient).httpCode
        )
        assertTrue(DeleteRecognizePersonRemoteOperation("IT person 7c1e", key).execute(nextcloudClient).isSuccess)
    }
}
