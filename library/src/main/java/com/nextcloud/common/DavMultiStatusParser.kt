/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.common

import org.w3c.dom.Element
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

internal object DavMultiStatusParser {
    private const val DAV_NAMESPACE = "DAV:"
    private const val RESPONSE = "response"
    private const val HREF = "href"
    private const val PROPSTAT = "propstat"
    private const val PROP = "prop"
    private const val STATUS = "status"
    private const val STATUS_OK = " 200 "

    /**
     * Parses a 207 multistatus body. Properties the server reported in a non-200 propstat (e.g. 404 for metadata
     * a file does not have) are left out, so callers see them as missing.
     */
    fun parse(input: InputStream): List<DavResponse> {
        val factory =
            DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isExpandEntityReferences = false
            }
        val root = factory.newDocumentBuilder().parse(input).documentElement
        return root.davChildren(RESPONSE).mapNotNull(::toResponse)
    }

    private fun toResponse(response: Element): DavResponse? =
        response
            .davChildren(HREF)
            .firstOrNull()
            ?.textContent
            ?.trim()
            ?.let { href -> DavResponse(href, okProperties(response)) }

    private fun okProperties(response: Element): Map<String, Element> =
        response
            .davChildren(PROPSTAT)
            .filter { propstat -> propstat.davChildren(STATUS).any { it.textContent.contains(STATUS_OK) } }
            .flatMap { propstat -> propstat.davChildren(PROP) }
            .flatMap { prop -> prop.childElements() }
            .associateBy { "{${it.namespaceURI.orEmpty()}}${it.localName}" }

    private fun Element.davChildren(name: String): List<Element> =
        childElements().filter { it.namespaceURI == DAV_NAMESPACE && it.localName == name }
}

internal fun Element.childElements(): List<Element> =
    (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()
