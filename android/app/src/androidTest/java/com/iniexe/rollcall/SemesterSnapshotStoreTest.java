package com.iniexe.rollcall;

import static org.junit.Assert.*;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.Arrays;

@RunWith(AndroidJUnit4.class)
public class SemesterSnapshotStoreTest {
    @Test public void promotionArchivesCoursesAndStartsWithEmptySemester() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        LiveSnapshotStore.clear(context);
        JSONObject third = new JSONObject().put("StuID", "test-student")
                .put("InId", "test-school").put("PrID", "test-program")
                .put("AcYr", "2026").put("SemID", "3");
        JSONObject fourth = new JSONObject(third.toString()).put("SemID", "4");
        SemesterSnapshotStore.switchCurrent(context, third, "", "Semester 3 · 2026");
        LiveSnapshotStore.attendance(context, Collections.singletonList(new Attendance("OLD", "Old course", 8, 10)));
        SemesterSnapshotStore.saveCurrent(context);
        SemesterSnapshotStore.switchCurrent(context, fourth, third.toString(), "Semester 4 · 2026");
        assertEquals(0, LiveSnapshotStore.get().attendance.size());
        assertEquals(SemesterSnapshotStore.key(fourth), SemesterSnapshotStore.currentKey(context));
        assertEquals("OLD", SemesterSnapshotStore.snapshot(context, SemesterSnapshotStore.key(third))
                .attendance.get(0).code);
        assertEquals(2, SemesterSnapshotStore.keys(context).size());
        LiveSnapshotStore.clear(context);
    }

    @Test public void weeklyRefreshPreservesOtherWeeksAndRemovesCancelledSlots() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        LiveSnapshotStore.clear(context);
        long[] window = LiveSnapshotStore.timetableWindow(System.currentTimeMillis());
        LiveSnapshotStore.ClassSession old = new LiveSnapshotStore.ClassSession("old", "OLD", "Old", "", "", "class", window[0] + 3600000, window[0] + 7200000, false, false);
        LiveSnapshotStore.ClassSession later = new LiveSnapshotStore.ClassSession("later", "NEW", "Later", "", "", "class", window[1] + 3600000, window[1] + 7200000, false, false);
        LiveSnapshotStore.ClassSession changed = new LiveSnapshotStore.ClassSession("changed", "NEW", "Changed", "", "", "class", window[0] + 3600000, window[0] + 7200000, false, false);
        LiveSnapshotStore.timetable(context, Arrays.asList(old, later));
        LiveSnapshotStore.timetableWindow(context, Collections.singletonList(changed), window[0], window[1], true);
        assertEquals(2, LiveSnapshotStore.get().timetable.size());
        assertEquals("changed", LiveSnapshotStore.get().timetable.get(0).id);
        assertEquals("later", LiveSnapshotStore.get().timetable.get(1).id);
        LiveSnapshotStore.clear(context);
    }

    @Test public void failedRefreshKeepsCachedAttendanceAndScheduleMarkedUnverified() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        LiveSnapshotStore.clear(context);
        long now = System.currentTimeMillis();
        LiveSnapshotStore.timetable(context, Collections.singletonList(
                new LiveSnapshotStore.ClassSession("cached", "CS", "Cached class", "", "", "class",
                        now + 3_600_000L, now + 7_200_000L, false, false)));
        LiveSnapshotStore.attendance(context, Collections.singletonList(
                new Attendance("CS", "Cached class", 8, 10)));

        LiveSnapshotStore.timetableUnavailable(context);
        LiveSnapshotStore.syncError(context, "Offline");

        assertEquals(1, LiveSnapshotStore.get().timetable.size());
        assertEquals(8, LiveSnapshotStore.get().attendance.get(0).attended);
        assertFalse(LiveSnapshotStore.get().timetableCoverageKnown);
        assertEquals("Offline", LiveSnapshotStore.get().syncError);
        LiveSnapshotStore.clear(context);
    }
}
