package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContactAppsTest {
    @Test
    fun `entries are sorted into chat, voice and video by their type`() {
        assertEquals(ContactApps.Kind.VIDEO, ContactApps.kindOf("vnd.android.cursor.item/vnd.com.whatsapp.video.call"))
        assertEquals(ContactApps.Kind.VIDEO, ContactApps.kindOf("vnd.android.cursor.item/vnd.org.telegram.messenger.android.call.video"))
        assertEquals(ContactApps.Kind.VIDEO, ContactApps.kindOf("vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall"))
        assertEquals(ContactApps.Kind.VOICE, ContactApps.kindOf("vnd.android.cursor.item/vnd.com.whatsapp.voip.call"))
        assertEquals(ContactApps.Kind.VOICE, ContactApps.kindOf("vnd.android.cursor.item/vnd.org.telegram.messenger.android.call"))
        assertEquals(ContactApps.Kind.CHAT, ContactApps.kindOf("vnd.android.cursor.item/vnd.com.whatsapp.profile"))
        assertEquals(ContactApps.Kind.CHAT, ContactApps.kindOf("vnd.android.cursor.item/vnd.org.telegram.messenger.android.profile"))
    }

    @Test
    fun `Meet prefers a Gmail address`() {
        assertEquals("a@gmail.com", ContactApps.preferredMeetEmail(listOf("w@work.example", " a@gmail.com ")))
        assertEquals("b@GoogleMail.com", ContactApps.preferredMeetEmail(listOf("b@GoogleMail.com")))
        assertEquals("w@work.example", ContactApps.preferredMeetEmail(listOf("w@work.example")))
        assertNull(ContactApps.preferredMeetEmail(emptyList()))
    }
}
