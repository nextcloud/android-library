/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.notifications

import com.google.gson.JsonParser
import com.nextcloud.common.RecordingNextcloudClient
import com.nextcloud.common.RecordingNextcloudClient.Companion.BASE_URL
import com.nextcloud.common.RecordingNextcloudClient.Companion.bodyAsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The web push operations against answers recorded from Nextcloud 34 (notifications 7). */
class WebPushOperationsTest {
    private val route = "$BASE_URL/ocs/v2.php/apps/notifications/api/v2/webpush"

    private fun fixture(name: String): String = javaClass.getResource("/notifications/webpush/$name")!!.readText()

    private fun register(endpoint: String = "https://push.example.org/up/abc") =
        RegisterWebPushRemoteOperation(endpoint, "key", "auth")

    @Test
    fun readsTheVapidKey() {
        val server = RecordingNextcloudClient(200, fixture("vapid_nc34.json"))

        val result = GetWebPushVapidKeyRemoteOperation().execute(server.client)

        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$route/vapid?format=json", request.url.toString())
        assertEquals("true", request.header("OCS-APIRequest"))
        assertTrue(result.isSuccess)
        assertEquals(
            "BDBjgrrl_tg2kS65iR8i3C-J856KrM3XMwv5s2NxXA4i0-A-WhKd9O08_WezNOK6X-ZzGrMtZgIhaR56CMhOSq0",
            result.resultData
        )
    }

    @Test
    fun noVapidKeyWithoutTheRoute() {
        val server = RecordingNextcloudClient(404, "")

        val result = GetWebPushVapidKeyRemoteOperation().execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun registersASubscription() {
        val server = RecordingNextcloudClient(201, fixture("register_created_nc34.json"))

        val result =
            RegisterWebPushRemoteOperation(
                endpoint = "https://push.example.org/up/abc",
                uaPublicKey = "BMr4ceeuSZA2nV13TA_L3I3570BR2OmLTyEqi0t2sugiygr0LzpB9nSG_khWsgGKh3Z8aCBYgA3mxpo-sxXPVsA",
                auth = "Cc_fWPqtGLaFcnCk14XrZQ",
                appTypes = "photos"
            ).execute(server.client)

        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("$route?format=json", request.url.toString())
        val body = JsonParser.parseString(request.bodyAsString()).asJsonObject
        assertEquals("https://push.example.org/up/abc", body["endpoint"].asString)
        assertEquals(
            "BMr4ceeuSZA2nV13TA_L3I3570BR2OmLTyEqi0t2sugiygr0LzpB9nSG_khWsgGKh3Z8aCBYgA3mxpo-sxXPVsA",
            body["uaPublicKey"].asString
        )
        assertEquals("Cc_fWPqtGLaFcnCk14XrZQ", body["auth"].asString)
        assertEquals("photos", body["appTypes"].asString)
        assertTrue(result.isSuccess)
        assertEquals(WebPushRegistration.ACTIVATION_PENDING, result.resultData)
    }

    @Test
    fun anActiveSubscriptionStaysActive() {
        val server = RecordingNextcloudClient(200, fixture("register_active_nc34.json"))

        val result = register().execute(server.client)

        assertEquals(WebPushRegistration.ACTIVE, result.resultData)
        val body = JsonParser.parseString(server.requests.single().bodyAsString()).asJsonObject
        assertEquals("all", body["appTypes"].asString)
    }

    @Test
    fun registrationFailuresKeepTheServersReason() {
        val disabled = RecordingNextcloudClient(403, fixture("register_disabled_nc34.json"))
        val invalid = RecordingNextcloudClient(400, fixture("register_invalid_endpoint_nc34.json"))

        val off = register().execute(disabled.client)
        val http = register("http://push.example.org/up/abc").execute(invalid.client)

        assertFalse(off.isSuccess)
        assertEquals(403, off.httpCode)
        assertEquals("WEBPUSH_DISABLED", off.message)
        assertFalse(http.isSuccess)
        assertEquals("INVALID_ENDPOINT", http.message)
    }

    @Test
    fun activatesWithTheToken() {
        val server = RecordingNextcloudClient(202, fixture("activate_ok_nc34.json"))

        val result = ActivateWebPushRemoteOperation("40e28f21-73f3-4de5-bf4a-ab837c6fd4a7").execute(server.client)

        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("$route/activate?format=json", request.url.toString())
        assertEquals(
            "40e28f21-73f3-4de5-bf4a-ab837c6fd4a7",
            JsonParser.parseString(request.bodyAsString()).asJsonObject["activationToken"].asString
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun aWrongTokenDoesNotActivate() {
        val server = RecordingNextcloudClient(400, fixture("activate_invalid_nc34.json"))

        val result = ActivateWebPushRemoteOperation("00000000-0000-4000-8000-000000000000").execute(server.client)

        assertFalse(result.isSuccess)
        assertEquals("INVALID_ACTIVATION_TOKEN", result.message)
    }

    @Test
    fun unregisters() {
        val removed = RecordingNextcloudClient(202, fixture("unregister_removed_nc34.json"))
        val none = RecordingNextcloudClient(200, fixture("unregister_none_nc34.json"))

        val first = UnregisterWebPushRemoteOperation().execute(removed.client)
        val second = UnregisterWebPushRemoteOperation().execute(none.client)

        assertEquals("DELETE", removed.requests.single().method)
        assertEquals(
            "$route?format=json",
            removed.requests
                .single()
                .url
                .toString()
        )
        assertTrue(first.isSuccess)
        assertEquals(true, first.resultData)
        assertTrue(second.isSuccess)
        assertEquals(false, second.resultData)
    }
}
