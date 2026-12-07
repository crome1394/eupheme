package com.novadial.phone.helpers

import com.novadial.phone.helpers.StarredGroups.GroupAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StarredGroupsTest {

    @Test
    fun `an existing starred group is always used`() {
        assertEquals(GroupAction.USE_EXISTING, StarredGroups.groupAction("com.google", true))
        assertEquals(GroupAction.USE_EXISTING, StarredGroups.groupAction("at.bitfire.davdroid.address_book", true))
    }

    @Test
    fun `a CardDAV account without one gets a new group`() {
        assertEquals(GroupAction.CREATE, StarredGroups.groupAction("at.bitfire.davdroid.address_book", false))
        assertEquals(GroupAction.CREATE, StarredGroups.groupAction("bitfire.at.davdroid", false))
    }

    @Test
    fun `Google, device and SIM accounts only use the starred flag`() {
        assertEquals(GroupAction.NONE, StarredGroups.groupAction("com.google", false))
        assertEquals(GroupAction.NONE, StarredGroups.groupAction(null, false))
        assertEquals(GroupAction.NONE, StarredGroups.groupAction("com.android.sim", false))
    }

    @Test
    fun `CardDAV accounts are recognised`() {
        assertTrue(StarredGroups.isCardDav("at.bitfire.davdroid.address_book"))
        assertTrue(StarredGroups.isCardDav("com.davx5.address_book"))
        assertFalse(StarredGroups.isCardDav("com.google"))
        assertFalse(StarredGroups.isCardDav(null))
    }
}
