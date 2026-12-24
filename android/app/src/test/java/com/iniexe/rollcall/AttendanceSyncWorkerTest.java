package com.iniexe.rollcall;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AttendanceSyncWorkerTest {
    @Test public void onlyExplicitEmptyTimetableResponsesCanBecomeAConfirmedEmptyWeek() {
        assertTrue(AttendanceSyncWorker.isEmptyTimetableResponse("{\"errorMessage\":\"No classes scheduled for this week\"}"));
        assertTrue(AttendanceSyncWorker.isEmptyTimetableResponse("{\"statusMessage\":\"No timetable data found\"}"));
        assertTrue(AttendanceSyncWorker.isEmptyTimetableResponse("{\"output\":{\"errors\":{\"message\":\"No data were found\"}}}"));
        assertFalse(AttendanceSyncWorker.isEmptyTimetableResponse("{\"statusMessage\":\"Internal Server Error\"}"));
        assertFalse(AttendanceSyncWorker.isEmptyTimetableResponse("{\"errorMessage\":\"Cannot read property 'map' of undefined\"}"));
        assertFalse(AttendanceSyncWorker.isEmptyTimetableResponse("<html>500</html>"));
    }
}
