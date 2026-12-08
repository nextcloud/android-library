/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.photos

import com.nextcloud.android.lib.resources.photos.model.PhotoEntry
import com.nextcloud.android.lib.resources.photos.model.PhotoPropertySet
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchCursor
import com.nextcloud.android.lib.resources.photos.model.PhotoSearchQuery
import com.owncloud.android.lib.ocs.SEPARATOR
import java.net.URLEncoder

/**
 * Builds the SEARCH body for a [PhotoSearchQuery] (photos-server-api §5.1).
 *
 * Paging is by keyset on `nc:metadata-photos-original_date_time`. Nextcloud can neither sort by `oc:fileid` nor compare
 * it with anything but `eq` (`FileSearchBackend`), so the tie rule "same time and a smaller file id" is not possible.
 * Instead the next page asks for `time <= cursor time` and excludes the files with exactly the cursor time that were
 * already returned. When more than [MAX_EXCLUDED_FILE_IDS] files share that time, it skips them by offset instead,
 * which relies on the database returning equal times in the same order twice.
 *
 * Files without an original date time (metadata not generated yet) are left out, so all databases page alike.
 */
internal object PhotoSearchRequestBody {
    const val MAX_EXCLUDED_FILE_IDS = 50

    private const val FILES = "files"
    private const val FAVORITE_LITERAL = "1"
    private const val UTF_8 = "UTF-8"
    private const val ENCODED_SPACE = "%20"
    private const val PLUS = "+"

    private val FULL =
        PhotoDavProperty.entries

    private val RECONCILIATION =
        listOf(
            PhotoDavProperty.FILE_ID,
            PhotoDavProperty.ETAG,
            PhotoDavProperty.FAVORITE,
            PhotoDavProperty.PLACE,
            PhotoDavProperty.CAPTION,
            PhotoDavProperty.ORIGINAL_DATE_TIME
        )

    private val MINIMAL =
        listOf(
            PhotoDavProperty.FILE_ID,
            PhotoDavProperty.FAVORITE,
            PhotoDavProperty.ORIGINAL_DATE_TIME
        )

    /**
     * @param userId the user id as it appears in DAV paths (URL-encoded)
     */
    fun build(
        query: PhotoSearchQuery,
        userId: String
    ): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""")
            append("<d:searchrequest")
            NAMESPACES.forEach { (prefix, uri) -> append(""" xmlns:$prefix="$uri"""") }
            append("><d:basicsearch>")
            append("<d:select><d:prop>")
            properties(query.propertySet).forEach { append("<${it.element}/>") }
            append("</d:prop></d:select>")
            append("<d:from>")
            query.folders.forEach { append(scope(userId, it)) }
            append("</d:from>")
            append("<d:where><d:and>")
            append(mimeTypes(query.mimeTypes))
            append(isDefined(PhotoDavProperty.ORIGINAL_DATE_TIME))
            if (query.favoritesOnly) {
                append(comparison("eq", PhotoDavProperty.FAVORITE, FAVORITE_LITERAL))
            }
            query.changedSince?.let { append(changedSince(it)) }
            query.cursor?.let { append(cursor(it)) }
            append("</d:and></d:where>")
            append("<d:orderby><d:order>")
            append(prop(PhotoDavProperty.ORIGINAL_DATE_TIME))
            append("<d:descending/></d:order></d:orderby>")
            append("<d:limit><d:nresults>${query.pageSize}</d:nresults>")
            append("<ns:firstresult>${firstResult(query.cursor)}</ns:firstresult>")
            append("</d:limit>")
            append("</d:basicsearch></d:searchrequest>")
        }

    /**
     * Cursor for the page after [entries], or `null` when [entries] is shorter than the page size and so the last page.
     */
    fun nextCursor(
        entries: List<PhotoEntry>,
        query: PhotoSearchQuery
    ): PhotoSearchCursor? =
        entries
            .takeIf { it.size >= query.pageSize }
            ?.mapNotNull { it.originalDateTime }
            ?.minOrNull()
            ?.let { oldest ->
                val earlier =
                    query.cursor
                        ?.takeIf { it.originalDateTime == oldest }
                        ?.fileIdsAtDateTime
                        .orEmpty()
                val now = entries.filter { it.originalDateTime == oldest }.map { it.fileId }
                PhotoSearchCursor(oldest, earlier + now)
            }

    internal fun properties(set: PhotoPropertySet): List<PhotoDavProperty> =
        when (set) {
            PhotoPropertySet.FULL -> FULL
            PhotoPropertySet.RECONCILIATION -> RECONCILIATION
            PhotoPropertySet.MINIMAL -> MINIMAL
        }

    private fun scope(
        userId: String,
        folder: String
    ): String {
        val path =
            folder
                .split(SEPARATOR)
                .filter { it.isNotEmpty() }
                .joinToString("") { SEPARATOR + URLEncoder.encode(it, UTF_8).replace(PLUS, ENCODED_SPACE) }
        return "<d:scope><d:href>$SEPARATOR$FILES$SEPARATOR$userId$path</d:href><d:depth>infinity</d:depth></d:scope>"
    }

    private fun mimeTypes(mimeTypes: List<String>): String =
        mimeTypes.joinToString("", "<d:or>", "</d:or>") { comparison("eq", PhotoDavProperty.CONTENT_TYPE, it) }

    private fun changedSince(time: Long): String =
        "<d:or>" +
            comparison("gt", PhotoDavProperty.LAST_MODIFIED, time.toString()) +
            comparison("gt", PhotoDavProperty.UPLOAD_TIME, time.toString()) +
            "</d:or>"

    private fun cursor(cursor: PhotoSearchCursor): String {
        val olderOrSame = comparison("lte", PhotoDavProperty.ORIGINAL_DATE_TIME, cursor.originalDateTime.toString())
        val excluded = cursor.fileIdsAtDateTime
        if (excluded.isEmpty() || excluded.size > MAX_EXCLUDED_FILE_IDS) {
            return olderOrSame
        }
        val alreadyReturned =
            excluded.joinToString("", "<d:not><d:or>", "</d:or></d:not>") {
                comparison("eq", PhotoDavProperty.FILE_ID, it.toString())
            }
        return olderOrSame + alreadyReturned
    }

    private fun firstResult(cursor: PhotoSearchCursor?): Int =
        cursor?.fileIdsAtDateTime?.size?.takeIf { it > MAX_EXCLUDED_FILE_IDS } ?: 0

    private fun comparison(
        operator: String,
        property: PhotoDavProperty,
        literal: String
    ): String = "<d:$operator>${prop(property)}<d:literal>${escape(literal)}</d:literal></d:$operator>"

    private fun isDefined(property: PhotoDavProperty): String = "<d:is-defined>${prop(property)}</d:is-defined>"

    private fun prop(property: PhotoDavProperty): String = "<d:prop><${property.element}/></d:prop>"

    private fun escape(text: String): String =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
