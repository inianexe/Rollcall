package com.iniexe.rollcall;

import org.junit.Test;
import static org.junit.Assert.*;

public class AttendanceEventNotifierTest {
    @Test public void attendanceTargetBoundaryCountsAsMeetingTarget() {
        assertFalse(AttendanceEventNotifier.targetSide(74.99, 75));
        assertTrue(AttendanceEventNotifier.targetSide(75.0, 75));
    }

    @Test public void onlyOdDecisionsAreAlertableStates() {
        assertTrue(AttendanceEventNotifier.isDecision("Approved"));
        assertTrue(AttendanceEventNotifier.isDecision("Rejected"));
        assertFalse(AttendanceEventNotifier.isDecision("Pending"));
        assertFalse(AttendanceEventNotifier.isDecision("Submitted"));
    }

    @Test public void scheduleChangesDescribeWhatChanged() {
        LiveSnapshotStore.ClassSession original = session(1000, "Room A", false);
        assertEquals("Class time changed", AttendanceEventNotifier.scheduleTitle(original, session(2000, "Room A", false)));
        assertEquals("Class room changed", AttendanceEventNotifier.scheduleTitle(original, session(1000, "Room B", false)));
        assertEquals("Class cancelled", AttendanceEventNotifier.scheduleTitle(original, session(1000, "Room A", true)));
    }

    private static LiveSnapshotStore.ClassSession session(long start, String room, boolean cancelled) {
        return new LiveSnapshotStore.ClassSession("id", "CS", "Course", "Teacher", room, "class",
                start, start + 1000, false, cancelled);
    }
}
