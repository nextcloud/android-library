/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.MediaTimeSearchQuery
import com.owncloud.android.lib.ocs.SEPARATOR

/**
 * Builds the SEARCH body for a [MediaTimeSearchQuery]: media types by prefix, and either time in the window. Files
 * whose metadata is not generated yet have no original date time; the modification time still finds them.
 */
internal object MediaTimeSearchRequestBody {
    private const val FILES = "files"
    private val MEDIA_TYPE_PATTERNS = listOf("image/%", "video/%")

    /** What a backup compares: identity, size, both times, pixel size and checksums. */
    val PROPERTIES =
        listOf(
            PhotoDavProperty.FILE_ID,
            PhotoDavProperty.CONTENT_TYPE,
            PhotoDavProperty.SIZE,
            PhotoDavProperty.ETAG,
            PhotoDavProperty.LAST_MODIFIED,
            PhotoDavProperty.UPLOAD_TIME,
            PhotoDavProperty.ORIGINAL_DATE_TIME,
            PhotoDavProperty.PHOTO_SIZE,
            PhotoDavProperty.MOUNT_TYPE,
            PhotoDavProperty.CHECKSUMS
        )

    /**
     * @param userId the user id as it is (not URL-encoded)
     */
    fun build(
        query: MediaTimeSearchQuery,
        userId: String
    ): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""")
            append("<d:searchrequest")
            NAMESPACES.forEach { (prefix, uri) -> append(""" xmlns:$prefix="$uri"""") }
            append("><d:basicsearch>")
            append("<d:select><d:prop>")
            PROPERTIES.forEach { append("<${it.element}/>") }
            append("</d:prop></d:select>")
            append("<d:from>").append(scope(userId, query.folder)).append("</d:from>")
            append("<d:where><d:and>")
            append(
                MEDIA_TYPE_PATTERNS.joinToString("", "<d:or>", "</d:or>") { like(PhotoDavProperty.CONTENT_TYPE, it) }
            )
            append("<d:or>")
            append(between(PhotoDavProperty.ORIGINAL_DATE_TIME, query.from, query.to))
            append(between(PhotoDavProperty.LAST_MODIFIED, query.from, query.to))
            append("</d:or>")
            append("</d:and></d:where>")
            append("<d:orderby><d:order>")
            append(prop(PhotoDavProperty.LAST_MODIFIED))
            append("<d:ascending/></d:order></d:orderby>")
            append("<d:limit><d:nresults>${query.pageSize}</d:nresults>")
            append("<ns:firstresult>${query.offset}</ns:firstresult>")
            append("</d:limit>")
            append("</d:basicsearch></d:searchrequest>")
        }

    /** The offset of the page after one of [count] entries, or `null` when it was shorter than the page size. */
    fun nextOffset(
        count: Int,
        query: MediaTimeSearchQuery
    ): Int? = if (count >= query.pageSize) query.offset + count else null

    /**
     * The scope of one folder. Nextcloud reads `d:href` as a plain path (`/files/<user>/<folder>`), not URL-encoded:
     * an encoded `Camera%20Uploads` matches nothing. Only the XML is escaped.
     */
    private fun scope(
        userId: String,
        folder: String
    ): String {
        val path = folder.split(SEPARATOR).filter { it.isNotEmpty() }.joinToString("") { SEPARATOR + it }
        val href = escape(SEPARATOR + FILES + SEPARATOR + userId + path)
        return "<d:scope><d:href>$href</d:href><d:depth>infinity</d:depth></d:scope>"
    }

    private fun between(
        property: PhotoDavProperty,
        from: Long,
        to: Long
    ): String =
        "<d:and>" +
            "<d:gte>${prop(property)}<d:literal>$from</d:literal></d:gte>" +
            "<d:lte>${prop(property)}<d:literal>$to</d:literal></d:lte>" +
            "</d:and>"

    private fun like(
        property: PhotoDavProperty,
        pattern: String
    ): String = "<d:like>${prop(property)}<d:literal>$pattern</d:literal></d:like>"

    private fun prop(property: PhotoDavProperty): String = "<d:prop><${property.element}/></d:prop>"

    private fun escape(text: String): String =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
