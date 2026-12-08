package com.novadial.phone.helpers

import org.junit.Assert.assertEquals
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
    fun `Meet offers Gmail addresses before others`() {
        assertEquals(
            listOf("a@gmail.com", "b@GoogleMail.com", "w@work.example"),
            ContactApps.meetEmailOrder(listOf("w@work.example", " a@gmail.com ", "b@GoogleMail.com", " "))
        )
        assertEquals(emptyList<String>(), ContactApps.meetEmailOrder(emptyList()))
    }
}
