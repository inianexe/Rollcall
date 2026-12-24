package com.iniexe.rollcall;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public final class LeaveAtlasStoreIdentityTest {
    @Test public void localPlansAreScopedToMyCamuStudentAndTerm() {
        String first = LeaveAtlasStore.localOwnerKey("KCT", "42", "3", "2026");
        String sameStudent = LeaveAtlasStore.localOwnerKey("KCT", "42", "3", "2026");
        String otherStudent = LeaveAtlasStore.localOwnerKey("KCT", "43", "3", "2026");
        String otherTerm = LeaveAtlasStore.localOwnerKey("KCT", "42", "4", "2026");

        assertTrue(!first.isEmpty());
        assertEquals(first, sameStudent);
        assertNotEquals(first, otherStudent);
        assertNotEquals(first, otherTerm);
        assertEquals("", LeaveAtlasStore.localOwnerKey("KCT", "", "3", "2026"));
    }
}
