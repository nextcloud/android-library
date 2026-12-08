/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.recognize

import com.nextcloud.android.lib.resources.photos.NAMESPACES
import com.nextcloud.android.lib.resources.photos.PhotoSearchRequestBody
import com.nextcloud.android.lib.resources.photos.albums.PhotoAlbumDav
import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.common.NextcloudClient
import com.nextcloud.common.OkHttpMethodBase
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * URIs, request bodies and parsing of the Recognize app's DAV tree (`/remote.php/dav/recognize/<user>/`): `faces/`
 * with one collection per person and one child per face, and `unassigned-faces/`. Every request there needs the
 * Recognize API key ([API_KEY_HEADER]) unless the server's admin turned that off (Recognize 12 and later).
 */
internal object RecognizeDav {
    const val API_KEY_HEADER = "X-Recognize-Api-Key"

    private const val SEPARATOR = "/"
    private const val RECOGNIZE = "recognize"
    private const val FACES = "faces"
    private const val UNASSIGNED = "unassigned-faces"
    private const val XML_DECLARATION = """<?xml version="1.0" encoding="UTF-8"?>"""
    private const val XML_MEDIA_TYPE = "text/xml; charset=utf-8"

    fun facesUri(client: NextcloudClient): String =
        client.davUri.toString() + SEPARATOR + RECOGNIZE + SEPARATOR + client.getUserIdEncoded() + SEPARATOR + FACES +
            SEPARATOR

    fun personUri(
        client: NextcloudClient,
        name: String
    ): String = facesUri(client) + PhotoAlbumDav.encode(name)

    /** A face of a person, or of the unassigned faces when [person] is `null`. */
    fun faceUri(
        client: NextcloudClient,
        person: String?,
        childName: String
    ): String = containerUri(client, person) + SEPARATOR + PhotoAlbumDav.encode(childName)

    /** A person, or the unassigned faces when [person] is `null`. */
    fun containerUri(
        client: NextcloudClient,
        person: String?
    ): String =
        person?.let { personUri(client, it) }
            ?: (
                client.davUri.toString() + SEPARATOR + RECOGNIZE + SEPARATOR + client.getUserIdEncoded() + SEPARATOR +
                    UNASSIGNED
            )

    /** Sends the key with [method], where there is one. */
    fun <T : OkHttpMethodBase> T.withKey(apiKey: String?): T =
        apply { apiKey?.takeIf { it.isNotEmpty() }?.let { addRequestHeader(API_KEY_HEADER, it) } }

    /** What the Photos web app asks for in its people list. */
    fun peoplePropFind(): RequestBody = propFind("<nc:nbItems/><nc:face-preview-image/><d:resourcetype/>")

    /** What a photo grid needs (the properties of a full photos SEARCH), and where the face is. */
    fun facePhotosPropFind(): RequestBody =
        propFind(
            "<d:resourcetype/><nc:realpath/><nc:file-name/><nc:face-detections/>" +
                PhotoSearchRequestBody.properties(PhotoPropertySet.FULL).joinToString("") { "<${it.element}/>" }
        )

    /** Only the faces, for one file in the user's files. */
    fun detectionsPropFind(): RequestBody = propFind("<oc:fileid/><nc:face-detections/>")

    private fun propFind(properties: String): RequestBody {
        val namespaces = NAMESPACES.entries.joinToString(" ") { (prefix, uri) -> """xmlns:$prefix="$uri"""" }
        val body = """<d:propfind $namespaces><d:prop>$properties</d:prop></d:propfind>"""
        return (XML_DECLARATION + body).toRequestBody(XML_MEDIA_TYPE.toMediaType())
    }

    @Suppress("DEPRECATION")
    fun <T> failure(
        tag: String,
        e: Exception
    ): RemoteOperationResult<T> =
        RemoteOperationResult<T>(e).also { Log_OC.e(tag, "Recognize request failed: " + it.logMessage, it.exception) }
}
