package com.iniexe.rollcall;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class InternalMarkSeries {
    static final class CourseScore {
        final String code, course;
        final double score, maximum;

        CourseScore(String code, String course, double score, double maximum) {
            this.code = code;
            this.course = course;
            this.score = score;
            this.maximum = maximum;
        }

        double percent() { return 100d * score / maximum; }
    }

    private static final class Totals {
        String code, course;
        double score, maximum;
    }

    private InternalMarkSeries() { }

    static Map<String, List<CourseScore>> bySemester(List<InternalMark> marks) {
        LinkedHashMap<String, LinkedHashMap<String, Totals>> grouped = new LinkedHashMap<>();
        if (marks != null) for (InternalMark mark : marks) {
            if (mark == null || !mark.scoreAvailable || !"published".equals(mark.status)
                    || mark.semester.isEmpty() || mark.maximum <= 0) continue;
            String key = mark.courseCode.isEmpty() ? mark.course.toLowerCase(Locale.ROOT) : mark.courseCode.toLowerCase(Locale.ROOT);
            LinkedHashMap<String, Totals> courses = grouped.computeIfAbsent(mark.semester, ignored -> new LinkedHashMap<>());
            Totals totals = courses.computeIfAbsent(key, ignored -> new Totals());
            totals.code = mark.courseCode;
            totals.course = mark.course;
            totals.score += mark.score;
            totals.maximum += mark.maximum;
        }
        ArrayList<String> semesters = new ArrayList<>(grouped.keySet());
        semesters.sort((a, b) -> Integer.compare(AcademicRecords.semesterNumber(b), AcademicRecords.semesterNumber(a)));
        LinkedHashMap<String, List<CourseScore>> result = new LinkedHashMap<>();
        for (String semester : semesters) {
            ArrayList<CourseScore> courses = new ArrayList<>();
            for (Totals t : grouped.get(semester).values())
                courses.add(new CourseScore(t.code, t.course, t.score, t.maximum));
            courses.sort(Comparator.comparing(c -> c.course.toLowerCase(Locale.ROOT)));
            result.put(semester, Collections.unmodifiableList(courses));
        }
        return result;
    }
}
