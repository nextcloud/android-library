/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropPatchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.httpclient.HttpStatus
import java.util.Locale

/**
 * Changes when and where a photo was taken, as the Photos web app's "Edit date and location" does
 * (`PROPPATCH` of `nc:metadata-photos-original_date_time` and `nc:metadata-photos-gps`, Photos'
 * `MetadataPropPatchPlugin`, Nextcloud 35 and newer). The values are stored as the server's metadata of the file; the
 * file itself does not change. The server derives the place again from a new position.
 *
 * Nextcloud 33 and 34 refuse these properties (500 "you do not have enough rights to update
 * 'photos-original_date_time'"); a file the user may not change gives 403. Success only when the server reports
 * every property changed with 200.
 *
 * @param remotePath path relative to the user's files root
 * @param originalDateTime the new capture time (epoch seconds); `null` leaves it as it is
 * @param latitude new position in decimal degrees (-90…90), with [longitude]; `null` leaves the position
 * @param longitude new position in decimal degrees (-180…180), with [latitude]
 * @param removeLocation removes the position instead (and the place derived from it)
 */
class SetPhotoMetadataRemoteOperation
    @JvmOverloads
    constructor(
        private val remotePath: String,
        private val originalDateTime: Long? = null,
        private val latitude: Double? = null,
        private val longitude: Double? = null,
        private val removeLocation: Boolean = false
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val keys = changedKeys()
            if (keys.isEmpty()) return RemoteOperationResult(ResultCode.OK)
            val method =
                PropPatchMethod(
                    client.getFilesDavUri(remotePath),
                    requestBody().toRequestBody(XML_MEDIA_TYPE.toMediaType())
                )
            return try {
                val status = client.execute(method)
                // a 207 can still carry a failed status for a property
                val changed =
                    if (status == HttpStatus.SC_MULTI_STATUS) {
                        method
                            .getResponseBodyAsStream()
                            ?.use { DavMultiStatusParser.parse(it) }
                            ?.flatMap { it.properties.keys }
                            .orEmpty()
                            .toSet()
                    } else {
                        emptySet()
                    }
                RemoteOperationResult(keys.all { it in changed }, method)
            } catch (e: Exception) {
                failure(e)
            } finally {
                method.releaseConnection()
            }
        }

        private fun hasPosition() = !removeLocation && latitude != null && longitude != null

        private fun changedKeys(): List<String> =
            buildList {
                if (originalDateTime != null) add(DATE_TIME_KEY)
                if (removeLocation || hasPosition()) add(GPS_KEY)
            }

        /** The `d:propertyupdate` body (internal for tests). */
        internal fun requestBody(): String {
            val set = StringBuilder()
            originalDateTime?.let { set.append("<nc:$DATE_TIME>$it</nc:$DATE_TIME>") }
            if (hasPosition()) {
                set.append(
                    "<nc:$GPS><nc:latitude>${decimal(latitude!!)}</nc:latitude>" +
                        "<nc:longitude>${decimal(longitude!!)}</nc:longitude></nc:$GPS>"
                )
            }
            val body = StringBuilder(BODY_START)
            if (set.isNotEmpty()) body.append("<d:set><d:prop>").append(set).append("</d:prop></d:set>")
            if (removeLocation) body.append("<d:remove><d:prop><nc:$GPS/></d:prop></d:remove>")
            return body.append(BODY_END).toString()
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<Unit> =
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Setting the photo's metadata failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = SetPhotoMetadataRemoteOperation::class.java.simpleName
            private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"
            private const val DATE_TIME = "metadata-photos-original_date_time"
            private const val GPS = "metadata-photos-gps"
            private const val NC_NAMESPACE = "http://nextcloud.org/ns"
            private const val DATE_TIME_KEY = "{$NC_NAMESPACE}$DATE_TIME"
            private const val GPS_KEY = "{$NC_NAMESPACE}$GPS"
            private const val BODY_START =
                """<?xml version="1.0" encoding="UTF-8"?>""" +
                    """<d:propertyupdate xmlns:d="DAV:" xmlns:nc="$NC_NAMESPACE">"""
            private const val BODY_END = "</d:propertyupdate>"

            /** Plain decimal degrees, never in exponent notation or with a decimal comma. */
            private fun decimal(value: Double): String =
                String.format(Locale.ROOT, "%.7f", value).trimEnd('0').trimEnd('.')
        }
    }
