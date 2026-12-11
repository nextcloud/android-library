/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.contacts

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.DavResponse
import com.nextcloud.common.NextcloudClient
import com.nextcloud.common.OkHttpMethodBase
import com.nextcloud.operations.PropFindMethod
import com.nextcloud.operations.ReportMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus

/**
 * The birthdays in the user's address books (CardDAV, read-only; as the iOS Photos app's `contactBirthdays`): one
 * PROPFIND of the address books under `/remote.php/dav/addressbooks/users/<user>/`, then one `addressbook-query`
 * REPORT per book for the cards that have a `BDAY`, with only `UID`, `FN`, `N`, `NICKNAME` and `BDAY` (no photos). The
 * books the server generates (its accounts, "Recently contacted") are left out. Cards without a usable birthday or
 * name are skipped. Works with SSO clients.
 */
class GetContactBirthdaysRemoteOperation : RemoteOperation<List<ContactBirthday>>() {
    override fun run(client: NextcloudClient): RemoteOperationResult<List<ContactBirthday>> {
        val home = homeUri(client)
        val books = mutableListOf<String>()
        var result = multiStatus(client, PropFindMethod(home, BOOKS_PROPFIND.xml(), 1)) { books += addressBooks(it) }
        val birthdays = mutableListOf<ContactBirthday>()
        val remaining = books.iterator()
        while (result.isSuccess && remaining.hasNext()) {
            val query = ReportMethod(home + remaining.next() + SEPARATOR, BIRTHDAY_QUERY.xml())
            query.addRequestHeader(DEPTH, "1")
            result = multiStatus(client, query) { birthdays += birthdays(it) }
        }
        if (result.isSuccess) result.resultData = birthdays
        return result
    }

    /** Runs [method] and hands its 207 answer to [read]; any other answer fails. */
    @Suppress("TooGenericExceptionCaught")
    private fun multiStatus(
        client: NextcloudClient,
        method: OkHttpMethodBase,
        read: (List<DavResponse>) -> Unit
    ): RemoteOperationResult<List<ContactBirthday>> =
        try {
            if (client.execute(method) == HttpStatus.SC_MULTI_STATUS) {
                method.getResponseBodyAsStream()?.use { read(DavMultiStatusParser.parse(it)) }
                RemoteOperationResult(true, method)
            } else {
                RemoteOperationResult(false, method)
            }
        } catch (e: Exception) {
            @Suppress("DEPRECATION")
            RemoteOperationResult<List<ContactBirthday>>(e).also {
                Log_OC.e(TAG, "Reading birthdays failed: " + it.logMessage, it.exception)
            }
        } finally {
            method.releaseConnection()
        }

    private fun String.xml() = toRequestBody(XML_MEDIA_TYPE.toMediaType())

    internal companion object {
        private val TAG = GetContactBirthdaysRemoteOperation::class.java.simpleName
        private const val SEPARATOR = "/"
        private const val DEPTH = "Depth"
        private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
        private const val CARDDAV = "urn:ietf:params:xml:ns:carddav"
        private const val ADDRESS_BOOK = "addressbook"
        private const val ADDRESS_DATA = "{$CARDDAV}address-data"
        private const val RESOURCE_TYPE = "{DAV:}resourcetype"
        private val GENERATED = listOf("z-server-generated", "z-app-generated")

        const val BOOKS_PROPFIND =
            """<?xml version="1.0" encoding="UTF-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/></d:prop>""" +
                "</d:propfind>"

        /** Cards with a birthday, with the fields birthdays need (no photos: they can be large). */
        const val BIRTHDAY_QUERY =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<c:addressbook-query xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:carddav">""" +
                "<d:prop><c:address-data>" +
                """<c:prop name="UID"/><c:prop name="FN"/><c:prop name="N"/><c:prop name="NICKNAME"/>""" +
                """<c:prop name="BDAY"/>""" +
                "</c:address-data></d:prop>" +
                """<c:filter><c:prop-filter name="BDAY"/></c:filter>""" +
                "</c:addressbook-query>"

        fun homeUri(client: NextcloudClient): String =
            client.davUri.toString() + "/addressbooks/users/" + client.getUserIdEncoded() + SEPARATOR

        /** The address books' names (their last path segment, as sent), not the generated ones. */
        fun addressBooks(responses: List<DavResponse>): List<String> =
            responses
                .filter { response ->
                    (response.properties[RESOURCE_TYPE]?.getElementsByTagNameNS(CARDDAV, ADDRESS_BOOK)?.length ?: 0) > 0
                }.map { it.href.trimEnd('/').substringAfterLast('/') }
                .filter { name -> GENERATED.none { name.startsWith(it) } }

        fun birthdays(responses: List<DavResponse>): List<ContactBirthday> =
            responses.mapNotNull { card ->
                card.properties[ADDRESS_DATA]?.textContent?.let { VCardBirthday.parse(it, fallbackUid = card.href) }
            }
    }
}
