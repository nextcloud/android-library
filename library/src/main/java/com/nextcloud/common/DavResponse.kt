/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.common

import org.w3c.dom.Element

/**
 * One `d:response` of a WebDAV multistatus: its href and the properties the server answered with 200 OK,
 * keyed by `{namespace}localName` (e.g. `{DAV:}getetag`).
 */
internal data class DavResponse(
    val href: String,
    val properties: Map<String, Element>
) {
    /** Trimmed text of [property]; `null` when it is missing or empty. */
    fun text(property: String): String? = rawText(property)?.ifEmpty { null }

    /** Trimmed text of [property]; empty when the server sent it empty, `null` only when it is missing. */
    fun rawText(property: String): String? = properties[property]?.textContent?.trim()

    /** Text of a child element of [property], e.g. `<width>` inside `nc:metadata-photos-size`. */
    fun childText(
        property: String,
        child: String
    ): String? =
        properties[property]
            ?.childElements()
            ?.firstOrNull { it.localName == child }
            ?.textContent
            ?.trim()
            ?.ifEmpty { null }
}
