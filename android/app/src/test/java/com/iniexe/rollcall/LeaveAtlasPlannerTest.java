package com.iniexe.rollcall;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LeaveAtlasPlannerTest {
    @Test public void forecastsOnlyDatedFuturePeriodsWithinTheVerifiedWeek() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long sync = localDate(2026, Calendar.NOVEMBER, 16, 7);
        List<LeaveAtlasPlanner.Session> sessions = Arrays.asList(
                session("m1", "OS", 2026, Calendar.NOVEMBER, 16, 9),
                session("t1", "OS", 2026, Calendar.NOVEMBER, 17, 9),
                session("t2", "OS", 2026, Calendar.NOVEMBER, 17, 10),
                session("w1", "OS", 2026, Calendar.NOVEMBER, 18, 9),
                session("thu1", "OS", 2026, Calendar.NOVEMBER, 19, 9));

        LeaveAtlasPlanner.Evaluation result = LeaveAtlasPlanner.evaluate(
                Collections.singletonList(new LeaveAtlasPlanner.Course("OS", "Operating Systems", 36, 40)),
                sessions, 75, sync, localDate(2026, Calendar.NOVEMBER, 17, 0),
                localDate(2026, Calendar.NOVEMBER, 18, 0), now);

        assertEquals(LeaveAtlasPlanner.Confidence.VERIFIED, result.confidence);
        assertEquals(3, result.affectedSessions);
        LeaveAtlasPlanner.Impact impact = result.impacts.get(0);
        assertEquals(3, impact.missedSessions);
        assertEquals(4, impact.futureSessions);
        assertEquals(100.0 * 40 / 44, impact.attendAllPercent, 0.000001);
        assertEquals(84.0909090909091, impact.projectedPercent, 0.000001);
        assertEquals(0, impact.recoverySessions);
    }

    @Test public void returnsUnavailableOutsideTheFetchedWeekAndPartialForCrossingRange() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long sync = localDate(2026, Calendar.NOVEMBER, 16, 7);
        List<LeaveAtlasPlanner.Course> courses = Collections.singletonList(course());
        assertEquals(LeaveAtlasPlanner.Confidence.UNAVAILABLE, evaluate(courses, sync,
                localDate(2026, Calendar.NOVEMBER, 24, 0), localDate(2026, Calendar.NOVEMBER, 24, 0), now).confidence);
        assertEquals(LeaveAtlasPlanner.Confidence.PARTIAL, evaluate(courses, sync,
                localDate(2026, Calendar.NOVEMBER, 21, 0), localDate(2026, Calendar.NOVEMBER, 22, 0), now).confidence);
    }

    @Test public void staleAndUnmappedDataDoNotProducePercentages() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long staleSync = now - 3L * 24 * 60 * 60 * 1000;
        assertEquals(LeaveAtlasPlanner.Confidence.STALE, evaluate(
                Collections.singletonList(course()), staleSync,
                localDate(2026, Calendar.NOVEMBER, 17, 0), localDate(2026, Calendar.NOVEMBER, 17, 0), now).confidence);

        LeaveAtlasPlanner.Evaluation unmapped = LeaveAtlasPlanner.evaluate(
                Collections.singletonList(course()),
                Collections.singletonList(session("x", "UNKNOWN", 2026, Calendar.NOVEMBER, 17, 9)),
                75, localDate(2026, Calendar.NOVEMBER, 16, 7),
                localDate(2026, Calendar.NOVEMBER, 17, 0), localDate(2026, Calendar.NOVEMBER, 17, 0), now);
        assertEquals(LeaveAtlasPlanner.Confidence.PARTIAL, unmapped.confidence);
        assertFalse(unmapped.hasExactProjection());
        assertTrue(unmapped.impacts.isEmpty());
    }

    @Test public void verifiedEmptyDayMeansNoScheduledClassesAndDoesNotInventAbsences() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        LeaveAtlasPlanner.Evaluation result = LeaveAtlasPlanner.evaluate(
                Collections.singletonList(course()), Collections.emptyList(), 75,
                localDate(2026, Calendar.NOVEMBER, 16, 7),
                localDate(2026, Calendar.NOVEMBER, 21, 0), localDate(2026, Calendar.NOVEMBER, 21, 0), now);
        assertEquals(LeaveAtlasPlanner.Confidence.VERIFIED, result.confidence);
        assertEquals(0, result.affectedSessions);
        assertTrue(result.impacts.isEmpty());
    }

    @Test public void dateRangeCanCrossMonthAndYearWithoutChangingItsDayCount() {
        long now = localDate(2026, Calendar.DECEMBER, 30, 8);
        long sync = localDate(2026, Calendar.DECEMBER, 30, 7);
        LeaveAtlasPlanner.Evaluation result = LeaveAtlasPlanner.evaluate(
                Collections.singletonList(course()), Collections.emptyList(), 75, sync,
                localDate(2026, Calendar.DECEMBER, 31, 0), localDate(2027, Calendar.JANUARY, 1, 0), now);
        assertEquals(LeaveAtlasPlanner.Confidence.VERIFIED, result.confidence);
        assertEquals(2, result.selectedDays);
    }

    @Test public void incompleteTimetableNeverLooksLikeAConfirmedClassFreeDate() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long sync = localDate(2026, Calendar.NOVEMBER, 16, 7);
        LeaveAtlasPlanner.Evaluation result = LeaveAtlasPlanner.evaluate(
                Collections.singletonList(course()), Collections.emptyList(), 75, sync, false,
                localDate(2026, Calendar.NOVEMBER, 17, 0),
                localDate(2026, Calendar.NOVEMBER, 17, 0), now);
        assertEquals(LeaveAtlasPlanner.Confidence.UNAVAILABLE, result.confidence);
        assertTrue(result.reason.contains("could not confirm"));
    }

    @Test public void recoveryFormulaMatchesIndependentReferenceAcrossHundredsOfInputs() {
        for (int target = 1; target <= 100; target++) {
            for (int total = 0; total <= 20; total++) {
                for (int attended = 0; attended <= total; attended++) {
                    assertEquals("target=" + target + " attended=" + attended + " total=" + total,
                            referenceRecovery(attended, total, target),
                            LeaveAtlasPlanner.recoverySessions(attended, total, target));
                }
            }
        }
        assertEquals(Integer.MAX_VALUE, LeaveAtlasPlanner.recoverySessions(4, 5, 100));
        assertEquals(0, LeaveAtlasPlanner.recoverySessions(5, 5, 100));
    }

    @Test public void projectedAttendanceMatchesIndependentReferenceAcross300Scenarios() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long sync = localDate(2026, Calendar.NOVEMBER, 16, 7);
        long start = localDate(2026, Calendar.NOVEMBER, 17, 0);
        long end = localDate(2026, Calendar.NOVEMBER, 18, 0);
        for (int scenario = 0; scenario < 300; scenario++) {
            int attended = scenario % 21;
            int total = attended + scenario % 12;
            int missed = 1 + scenario % 4;
            int attendedFuture = scenario % 3;
            List<LeaveAtlasPlanner.Session> sessions = new ArrayList<>();
            for (int i = 0; i < attendedFuture; i++)
                sessions.add(session("before" + i, "OS", 2026, Calendar.NOVEMBER, 16, 9 + i));
            for (int i = 0; i < missed; i++)
                sessions.add(session("leave" + i, "OS", 2026, Calendar.NOVEMBER, 17, 9 + i));
            LeaveAtlasPlanner.Evaluation result = LeaveAtlasPlanner.evaluate(
                    Collections.singletonList(new LeaveAtlasPlanner.Course("OS", "Operating Systems", attended, total)),
                    sessions, 60 + scenario % 41, sync, start, end, now);
            double expected = 100.0 * (attended + attendedFuture) / (total + attendedFuture + missed);
            assertEquals("scenario=" + scenario, expected, result.impacts.get(0).projectedPercent, 0.000001);
        }
    }

    @Test public void alternativeWindowsComeOnlyFromVerifiedCoverageAndReduceMissedPeriods() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long sync = localDate(2026, Calendar.NOVEMBER, 16, 7);
        long start = localDate(2026, Calendar.NOVEMBER, 17, 0);
        long end = localDate(2026, Calendar.NOVEMBER, 18, 0);
        List<LeaveAtlasPlanner.Session> sessions = Arrays.asList(
                session("t1", "OS", 2026, Calendar.NOVEMBER, 17, 9),
                session("w1", "OS", 2026, Calendar.NOVEMBER, 18, 9));
        List<LeaveAtlasPlanner.Alternative> alternatives = LeaveAtlasPlanner.alternatives(
                Collections.singletonList(course()), sessions, 75, sync, start, end, now);
        assertFalse(alternatives.isEmpty());
        for (LeaveAtlasPlanner.Alternative alternative : alternatives) {
            assertTrue(alternative.scheduledPeriods < 2);
            assertTrue(alternative.startDay >= localDate(2026, Calendar.NOVEMBER, 15, 0));
            assertTrue(alternative.endDay <= localDate(2026, Calendar.NOVEMBER, 21, 0));
        }
    }

    @Test public void deduplicatesPeriodsAndExcludesCancelledAndAllDayRecords() {
        long now = localDate(2026, Calendar.NOVEMBER, 16, 8);
        long date = localDate(2026, Calendar.NOVEMBER, 17, 9);
        List<LeaveAtlasPlanner.Session> sessions = Arrays.asList(
                new LeaveAtlasPlanner.Session("same", "OS", "OS", date, date + 3600000, false, false),
                new LeaveAtlasPlanner.Session("same", "OS", "OS duplicate", date, date + 3600000, false, false),
                new LeaveAtlasPlanner.Session("cancel", "OS", "OS", date + 3600000, date + 7200000, false, true),
                new LeaveAtlasPlanner.Session("event", "", "Exam", date + 7200000, date + 10800000, true, false));
        LeaveAtlasPlanner.Evaluation result = LeaveAtlasPlanner.evaluate(
                Collections.singletonList(course()), sessions, 75,
                localDate(2026, Calendar.NOVEMBER, 16, 7), date, date, now);
        assertEquals(1, result.affectedSessions);
        assertEquals(1, result.impacts.get(0).missedSessions);
    }

    @Test public void savedPlanOwnerKeyBindsGoogleAndMyCamuIdentityWithoutStoringIds() {
        String owner = LeaveAtlasStore.ownerKey("firebase-a", "college-1", "student-1", "sem-3", "2026");
        assertEquals(owner, LeaveAtlasStore.ownerKey("firebase-a", "college-1", "student-1", "sem-3", "2026"));
        assertFalse(owner.contains("firebase-a"));
        assertFalse(owner.contains("student-1"));
        assertFalse(owner.equals(LeaveAtlasStore.ownerKey("firebase-b", "college-1", "student-1", "sem-3", "2026")));
        assertFalse(owner.equals(LeaveAtlasStore.ownerKey("firebase-a", "college-1", "student-2", "sem-3", "2026")));
        assertEquals("", LeaveAtlasStore.ownerKey("firebase-a", "", "student-1", "sem-3", "2026"));
    }

    private static LeaveAtlasPlanner.Evaluation evaluate(List<LeaveAtlasPlanner.Course> courses,
            long sync, long start, long end, long now) {
        return LeaveAtlasPlanner.evaluate(courses, Collections.emptyList(), 75, sync, start, end, now);
    }

    private static LeaveAtlasPlanner.Course course() {
        return new LeaveAtlasPlanner.Course("OS", "Operating Systems", 36, 40);
    }

    private static LeaveAtlasPlanner.Session session(String id, String code, int year, int month, int day, int hour) {
        long start = localDate(year, month, day, hour);
        return new LeaveAtlasPlanner.Session(id, code, code, start, start + 3600000, false, false);
    }

    private static long localDate(int year, int month, int day, int hour) {
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
        calendar.clear();
        calendar.set(year, month, day, hour, 0, 0);
        return calendar.getTimeInMillis();
    }

    private static int referenceRecovery(int attended, int total, int target) {
        if (total == 0 || 100.0 * attended / Math.max(1, total) >= target) return 0;
        if (target == 100) return Integer.MAX_VALUE;
        int sessions = 0;
        while (100.0 * (attended + sessions) / (total + sessions) < target) sessions++;
        return sessions;
    }
}
