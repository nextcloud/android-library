/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos.albums

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.nextcloud.common.DavMultiStatusParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PropPatchMethod
import com.owncloud.android.lib.common.operations.RemoteOperation
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.operations.RemoteOperationResult.ResultCode
import com.owncloud.android.lib.common.utils.Log_OC
import org.apache.commons.httpclient.HttpStatus

/**
 * Sets properties of an own album (`PROPPATCH`); `null` leaves one as it is. Success only when the server reports
 * every property set with 200. Shared albums refuse it.
 *
 * @param location free text, `""` clears it
 * @param description up to 2000 characters; Photos with the extended API only
 * @param coverFileId a file in the album, or -1 for none; Photos with the extended API only
 * @param collaborators the whole list of users, groups and the public link the album is shared with (SH-1, SH-2).
 *   The server compares it with what it has: users and groups not in it lose the album (with the photos they added),
 *   new ones get it. A [PhotoAlbumCollaborator.TYPE_LINK] entry keeps the link; send one with an empty id to create
 *   it, then read the token back with [GetPhotoAlbumRemoteOperation]. Unknown users or groups fail the update.
 * @param filters the album's smart filters as the JSON text the Photos app stores (`nc:filters`), for example
 *   `{"date-range":[{"start":1735689600000,"end":1738281600000}],"places":["Lisbon"]}` (AL-6). The server adds the
 *   photos that match them (origin [PhotoAlbumItem.ORIGIN_FILTERS]); `{}` or empty lists remove the filters.
 */
class UpdatePhotoAlbumRemoteOperation
    @Suppress("LongParameterList") // one optional parameter per album property
    @JvmOverloads
    constructor(
        private val name: String,
        private val location: String? = null,
        private val description: String? = null,
        private val coverFileId: Long? = null,
        private val collaborators: List<PhotoAlbumCollaborator>? = null,
        private val filters: String? = null
    ) : RemoteOperation<Unit>() {
        @Suppress("TooGenericExceptionCaught")
        override fun run(client: NextcloudClient): RemoteOperationResult<Unit> {
            val values =
                buildMap {
                    location?.let { put(LOCATION, it) }
                    description?.let { put(DESCRIPTION, it) }
                    coverFileId?.let { put(COVER, it.toString()) }
                    collaborators?.let { put(COLLABORATORS, collaboratorsJson(it)) }
                    filters?.let { put(FILTERS, it) }
                }
            if (values.isEmpty()) return RemoteOperationResult(ResultCode.OK)
            val method =
                PropPatchMethod(
                    PhotoAlbumDav.albumUri(client, PhotoAlbumHome.OWN, name),
                    PhotoAlbumDav.propertyUpdate(values)
                )
            return try {
                val status = client.execute(method)
                // a 207 can still carry a failed status for a property
                val set =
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
                RemoteOperationResult(values.keys.all { KEYS.getValue(it) in set }, method)
            } catch (e: Exception) {
                failure(e)
            } finally {
                method.releaseConnection()
            }
        }

        @Suppress("DEPRECATION")
        private fun failure(e: Exception): RemoteOperationResult<Unit> =
            RemoteOperationResult<Unit>(e).also {
                Log_OC.e(TAG, "Updating the album failed: " + it.logMessage, it.exception)
            }

        companion object {
            private val TAG = UpdatePhotoAlbumRemoteOperation::class.java.simpleName
            private const val LOCATION = "nc:location"
            private const val DESCRIPTION = "nc:description"
            private const val COVER = "nc:cover"
            private const val COLLABORATORS = "nc:collaborators"
            private const val FILTERS = "nc:filters"
            private val KEYS =
                mapOf(
                    LOCATION to PhotoAlbumDav.LOCATION,
                    DESCRIPTION to PhotoAlbumDav.DESCRIPTION,
                    COVER to PhotoAlbumDav.COVER,
                    COLLABORATORS to PhotoAlbumDav.COLLABORATORS,
                    FILTERS to PhotoAlbumDav.FILTERS
                )

            /** The JSON list the Photos web app sends: `[{"id":"bob","label":"Bob","type":0}]`. */
            internal fun collaboratorsJson(collaborators: List<PhotoAlbumCollaborator>): String {
                val array = JsonArray()
                collaborators.forEach {
                    array.add(
                        JsonObject().apply {
                            addProperty("id", it.id)
                            addProperty("label", it.label)
                            addProperty("type", it.type)
                        }
                    )
                }
                return array.toString()
            }
        }
    }
