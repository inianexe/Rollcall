package com.iniexe.rollcall;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/** Leave forecasts use only dated MyCamu class-period rows from the fetched week. */
final class LeaveAtlasPlanner {
    enum Confidence { VERIFIED, PARTIAL, STALE, UNAVAILABLE }

    static final class Course {
        final String code, name;
        final int attended, total;
        final boolean countsKnown;
        Course(String code, String name, int attended, int total) {
            this.code = code == null ? "" : code.trim();
            this.name = name == null ? "" : name.trim();
            this.attended = attended;
            this.total = total;
            this.countsKnown = attended >= 0 && total >= attended;
        }
    }

    static final class Session {
        final String id, code, name;
        final long startsAt, endsAt;
        final boolean allDay, cancelled;
        Session(String id, String code, String name, long startsAt, long endsAt,
                boolean allDay, boolean cancelled) {
            this.id = id == null ? "" : id.trim();
            this.code = code == null ? "" : code.trim();
            this.name = name == null ? "" : name.trim();
            this.startsAt = startsAt;
            this.endsAt = endsAt;
            this.allDay = allDay;
            this.cancelled = cancelled;
        }
    }

    static final class Impact {
        final Course course;
        final int missedSessions, futureSessions, recoverySessions;
        final double currentPercent, attendAllPercent, projectedPercent;
        final boolean alreadyBelowTarget, impossibleRecovery;
        final long recoveryAt;
        Impact(Course course, int missedSessions, int futureSessions, int recoverySessions,
               double currentPercent, double attendAllPercent, double projectedPercent, boolean alreadyBelowTarget,
               boolean impossibleRecovery, long recoveryAt) {
            this.course = course;
            this.missedSessions = missedSessions;
            this.futureSessions = futureSessions;
            this.recoverySessions = recoverySessions;
            this.currentPercent = currentPercent; this.attendAllPercent = attendAllPercent;
            this.projectedPercent = projectedPercent;
            this.alreadyBelowTarget = alreadyBelowTarget;
            this.impossibleRecovery = impossibleRecovery;
            this.recoveryAt = recoveryAt;
        }
    }

    static final class Alternative {
        final long startDay, endDay;
        final int scheduledPeriods;
        Alternative(long startDay, long endDay, int scheduledPeriods) {
            this.startDay = startDay; this.endDay = endDay; this.scheduledPeriods = scheduledPeriods;
        }
    }

    static final class Evaluation {
        final Confidence confidence;
        final long coverageStart, coverageEnd;
        final int selectedDays, affectedSessions;
        final List<Impact> impacts;
        final List<Session> affected;
        final String reason;
        Evaluation(Confidence confidence, long coverageStart, long coverageEnd, int selectedDays,
                   int affectedSessions, List<Impact> impacts, String reason) {
            this(confidence, coverageStart, coverageEnd, selectedDays, affectedSessions, impacts,
                    Collections.emptyList(), reason);
        }
        Evaluation(Confidence confidence, long coverageStart, long coverageEnd, int selectedDays,
                   int affectedSessions, List<Impact> impacts, List<Session> affected, String reason) {
            this.confidence = confidence;
            this.coverageStart = coverageStart;
            this.coverageEnd = coverageEnd;
            this.selectedDays = selectedDays;
            this.affectedSessions = affectedSessions;
            this.impacts = Collections.unmodifiableList(new ArrayList<>(impacts));
            this.affected = Collections.unmodifiableList(new ArrayList<>(affected));
            this.reason = reason;
        }
        boolean hasExactProjection() { return confidence == Confidence.VERIFIED; }
    }

    private LeaveAtlasPlanner() { }

    static Evaluation evaluate(List<Course> courses, List<Session> sessions, int target,
                               long timetableUpdatedAt, long rangeStart, long rangeEnd, long now) {
        return evaluate(courses, sessions, target, timetableUpdatedAt, true, rangeStart, rangeEnd, now);
    }

    static Evaluation evaluate(List<Course> courses, List<Session> sessions, int target,
                               long timetableUpdatedAt, boolean coverageKnown,
                               long rangeStart, long rangeEnd, long now) {
        if (target < 1 || target > 100 || rangeStart <= 0 || rangeEnd < rangeStart)
            throw new IllegalArgumentException("Invalid leave plan");
        long start = dayStart(rangeStart), endExclusive = dayStart(rangeEnd) + dayLength(rangeEnd);
        int days = dayDistance(start, endExclusive);
        if (days < 1 || days > 31) throw new IllegalArgumentException("Choose between 1 and 31 days");
        long today = dayStart(now);
        if (start < today) throw new IllegalArgumentException("Past dates cannot be planned");
        if (timetableUpdatedAt <= 0) return new Evaluation(Confidence.UNAVAILABLE, 0, 0, days, 0,
                Collections.emptyList(), "Sync MyCamu to load a dated timetable.");

        long coverageStart = sundayStart(timetableUpdatedAt);
        long coverageEnd = addDays(coverageStart, 7);
        if (now - timetableUpdatedAt > 48L * 60 * 60 * 1000)
            return new Evaluation(Confidence.STALE, coverageStart, coverageEnd, days, 0,
                    Collections.emptyList(), "The saved timetable is over two days old. Sync MyCamu again.");
        if (dayStart(now) < coverageStart || dayStart(now) >= coverageEnd)
            return new Evaluation(Confidence.STALE, coverageStart, coverageEnd, days, 0,
                    Collections.emptyList(), "The saved timetable is from a different week. Sync MyCamu again.");
        if (!coverageKnown) return new Evaluation(Confidence.UNAVAILABLE, coverageStart, coverageEnd, days, 0,
                Collections.emptyList(), "MyCamu could not confirm a complete dated timetable. Sync again before planning.");
        if (start < coverageStart || endExclusive > coverageEnd) {
            boolean overlaps = start < coverageEnd && endExclusive > coverageStart;
            return new Evaluation(overlaps ? Confidence.PARTIAL : Confidence.UNAVAILABLE,
                    coverageStart, coverageEnd, days, 0, Collections.emptyList(),
                    "MyCamu currently verifies one week at a time. This date range is not fully covered.");
        }

        Map<String, Course> byCode = new HashMap<>();
        for (Course course : courses) {
            if (course == null || course.code.isEmpty() || course.name.isEmpty())
                return new Evaluation(Confidence.UNAVAILABLE, coverageStart, coverageEnd, days, 0,
                        Collections.emptyList(), "Attendance counts need a fresh MyCamu sync.");
            byCode.put(normalize(course.code), course);
        }
        Set<String> seen = new HashSet<>();
        List<Session> future = new ArrayList<>();
        for (Session session : sessions) {
            if (session == null || session.startsAt <= now || session.startsAt >= coverageEnd
                    || session.allDay || session.cancelled) continue;
            String key = session.id.isEmpty() ? normalize(session.code) + ":" + session.startsAt : session.id;
            if (!seen.add(key)) continue;
            Course matched = byCode.get(normalize(session.code));
            if (matched == null || !matched.countsKnown)
                return new Evaluation(Confidence.PARTIAL, coverageStart, coverageEnd, days, 0,
                        Collections.emptyList(), "A scheduled class could not be matched to current attendance counts.");
            future.add(session);
        }
        Collections.sort(future, Comparator.comparingLong(a -> a.startsAt));
        Map<String, Integer> missed = new HashMap<>();
        List<Session> affected = new ArrayList<>();
        for (Session session : future) {
            String code = normalize(session.code);
            if (session.startsAt >= start && session.startsAt < endExclusive) {
                missed.put(code, missed.getOrDefault(code, 0) + 1);
                affected.add(session);
            }
        }
        int affectedCount = affected.size();
        if (affectedCount == 0) return new Evaluation(Confidence.VERIFIED, coverageStart, coverageEnd, days,
                0, Collections.emptyList(), "No scheduled classes fall on these verified dates.");

        List<Impact> impacts = new ArrayList<>();
        for (Course course : courses) {
            String code = normalize(course.code);
            int absent = missed.getOrDefault(code, 0);
            if (absent == 0) continue;
            int totalFuture = 0;
            for (Session session : future)
                if (normalize(session.code).equals(code) && session.startsAt < endExclusive) totalFuture++;
            int attendedFuture = totalFuture - absent;
            int projectedAttended = course.attended + attendedFuture;
            int projectedTotal = course.total + totalFuture;
            double currentPercent = course.total == 0 ? Double.NaN : 100.0 * course.attended / course.total;
            double attendAllPercent = projectedTotal == 0 ? Double.NaN
                    : 100.0 * (course.attended + totalFuture) / projectedTotal;
            double projectedPercent = projectedTotal == 0 ? Double.NaN : 100.0 * projectedAttended / projectedTotal;
            int recovery = recoverySessions(projectedAttended, projectedTotal, target);
            boolean impossible = recovery == Integer.MAX_VALUE;
            long recoveryAt = 0;
            if (!impossible && recovery > 0) {
                int count = 0;
                for (Session session : future) {
                    if (normalize(session.code).equals(code) && session.startsAt >= endExclusive) {
                        if (++count == recovery) { recoveryAt = session.startsAt; break; }
                    }
                }
            }
            impacts.add(new Impact(course, absent, totalFuture, recovery, currentPercent, attendAllPercent, projectedPercent,
                    course.total > 0 && currentPercent < target, impossible, recoveryAt));
        }
        Collections.sort(impacts, (a, b) -> {
            int percent = Double.compare(a.projectedPercent, b.projectedPercent);
            if (percent != 0) return percent;
            return Integer.compare(b.missedSessions, a.missedSessions);
        });
        return new Evaluation(Confidence.VERIFIED, coverageStart, coverageEnd, days, affectedCount,
                impacts, affected, "Forecast uses dated MyCamu class-period records; recorded attendance is unchanged.");
    }

    static int recoverySessions(int attended, int total, int target) {
        if (attended < 0 || total < attended || target < 1 || target > 100)
            throw new IllegalArgumentException("Invalid attendance projection");
        long deficit = (long) target * total - 100L * attended;
        if (deficit <= 0) return 0;
        if (target == 100) return Integer.MAX_VALUE;
        long required = (deficit + (100 - target) - 1) / (100 - target);
        return required > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) required;
    }

    static List<Alternative> alternatives(List<Course> courses, List<Session> sessions, int target,
                                          long timetableUpdatedAt, long selectedStart, long selectedEnd, long now) {
        Evaluation selected = evaluate(courses, sessions, target, timetableUpdatedAt, selectedStart, selectedEnd, now);
        if (!selected.hasExactProjection() || selected.affectedSessions == 0) return Collections.emptyList();
        List<Alternative> result = new ArrayList<>();
        long duration = selected.selectedDays;
        for (long start = dayStart(now); addDays(start, (int) duration) <= selected.coverageEnd; start = addDays(start, 1)) {
            long end = addDays(start, (int) duration - 1);
            long candidateEndExclusive = addDays(start, (int) duration);
            long selectedEndExclusive = addDays(dayStart(selectedEnd), 1);
            if (start < selectedEndExclusive && candidateEndExclusive > dayStart(selectedStart)) continue;
            Evaluation candidate = evaluate(courses, sessions, target, timetableUpdatedAt, start, end, now);
            if (candidate.hasExactProjection() && candidate.affectedSessions < selected.affectedSessions)
                result.add(new Alternative(start, end, candidate.affectedSessions));
        }
        Collections.sort(result, (a, b) -> Integer.compare(a.scheduledPeriods, b.scheduledPeriods));
        if (result.size() > 3) return new ArrayList<>(result.subList(0, 3));
        return result;
    }

    static long dayStart(long value) {
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
        calendar.setTimeInMillis(value);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    static long dayLength(long value) {
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
        calendar.setTimeInMillis(dayStart(value));
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        return calendar.getTimeInMillis() - dayStart(value);
    }

    static int dayDistance(long start, long endExclusive) {
        int days = 0;
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
        calendar.setTimeInMillis(start);
        while (calendar.getTimeInMillis() < endExclusive && days <= 32) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            days++;
        }
        return days;
    }

    private static long sundayStart(long value) {
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
        calendar.setTimeInMillis(dayStart(value));
        calendar.add(Calendar.DAY_OF_MONTH, -(calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY));
        return calendar.getTimeInMillis();
    }

    private static long addDays(long value, int days) {
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
        calendar.setTimeInMillis(value);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTimeInMillis();
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

}
