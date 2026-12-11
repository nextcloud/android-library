/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Birthdays read from vCards (the iOS Photos app's `VCardBirthdayTests`). */
class VCardBirthdayTest {
    @Test
    fun readsTheFormsClientsWrite() {
        val card =
            "BEGIN:VCARD\r\nVERSION:4.0\r\nUID:abc-1\r\nFN:Anna Schmidt\r\nN:Schmidt;Anna;;;\r\n" +
                "NICKNAME:Anni,Annchen\r\nBDAY:19850412\r\nEND:VCARD\r\n"

        assertEquals(
            ContactBirthday("abc-1", "Anna Schmidt", "Anna", listOf("Anni", "Annchen"), 4, 12, 1985),
            VCardBirthday.parse(card, fallbackUid = "x")
        )
        assertEquals(Triple(4, 12, 1985), VCardBirthday.date("1985-04-12", omitYear = false))
        assertEquals(Triple(4, 12, null), VCardBirthday.date("--0412", omitYear = false))
        assertEquals(Triple(4, 12, null), VCardBirthday.date("--04-12", omitYear = false))
        assertEquals(Triple(4, 12, 1985), VCardBirthday.date("1985-04-12T00:00:00Z", omitYear = false))
        // Apple's "no year".
        assertEquals(Triple(4, 12, null), VCardBirthday.date("1604-04-12", omitYear = true))
        assertEquals(Triple(4, 12, null), VCardBirthday.date("1604-04-12", omitYear = false))
        assertNull(VCardBirthday.date("1985-13-12", omitYear = false))
        assertNull(VCardBirthday.date("circa 1800", omitYear = false))
    }

    @Test
    fun foldedLinesGroupsAndParametersAreUnderstood() {
        val card =
            "BEGIN:VCARD\nVERSION:3.0\nFN:Benjamin\n  Müller\n" +
                "item1.BDAY;X-APPLE-OMIT-YEAR=1604;VALUE=date:1604-11-27\nEND:VCARD"
        val href = "/remote.php/dav/addressbooks/users/u/contacts/ben.vcf"

        val ben = VCardBirthday.parse(card, fallbackUid = href)!!

        assertEquals("Benjamin Müller", ben.name)
        assertEquals(href, ben.uid)
        assertEquals(Triple(11, 27, null), Triple(ben.month, ben.day, ben.year))
        // No birthday, or a text one: nothing.
        assertNull(VCardBirthday.parse("BEGIN:VCARD\nFN:Carla\nEND:VCARD", "c"))
        assertNull(VCardBirthday.parse("BEGIN:VCARD\nFN:Carla\nBDAY;VALUE=text:circa 1800\nEND:VCARD", "c"))
        // No FN: the name from N.
        val dora = VCardBirthday.parse("BEGIN:VCARD\nN:Weber;Dora;;;\nBDAY:2001-02-03\nEND:VCARD", "d")
        assertEquals("Dora Weber", dora?.name)
        assertEquals("Dora", dora?.givenName)
    }
}
