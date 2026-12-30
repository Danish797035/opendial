package com.danish.opendial.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallLogResultTest {

    @Test
    fun noPermissionResultIsDistinctFromEmptySuccess() {
        val denied = CallLogResult(emptyList(), CallLogAccess.NO_PERMISSION)
        assertFalse(denied.hasPermission)
        assertFalse(denied.isRestricted)
        assertEquals(CallLogAccess.NO_PERMISSION, denied.access)

        val empty = CallLogResult(emptyList(), CallLogAccess.OK)
        assertTrue(empty.hasPermission)
        assertFalse(empty.isRestricted)
        assertEquals(CallLogAccess.OK, empty.access)
    }

    @Test
    fun restrictedResultKeepsPermissionFlagAndMarksRestricted() {
        val restricted = CallLogResult(emptyList(), CallLogAccess.RESTRICTED)
        assertTrue(restricted.hasPermission)
        assertTrue(restricted.isRestricted)
        assertEquals(CallLogAccess.RESTRICTED, restricted.access)
    }
}
