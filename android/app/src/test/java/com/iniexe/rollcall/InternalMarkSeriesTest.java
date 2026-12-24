package com.iniexe.rollcall;

import org.junit.Test;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;

public class InternalMarkSeriesTest {
    @Test public void groupsOnlyPublishedScoresAndUsesWeightedTotalsPerCourseAndSemester() {
        List<InternalMark> marks = InternalMark.fromValues(Arrays.asList(
                mark("Semester 1", "OS", "OS", "CIA 1", 18, 20, "published"),
                mark("Semester 1", "OS", "OS", "CIA 2", 16, 20, "published"),
                mark("Semester 1", "JAVA", "Java", "CIA 1", 15, 20, "published"),
                mark("Semester 1", "CP", "CP", "CIA 1", 12, 20, "published"),
                mark("Semester 1", "MATH", "Math", "CIA 1", null, null, "withheld"),
                mark("Semester 2", "OS", "OS", "CIA 1", 10, 20, "published")));
        Map<String, List<InternalMarkSeries.CourseScore>> result = InternalMarkSeries.bySemester(marks);
        assertEquals(2, result.size());
        assertEquals("Semester 2", result.keySet().iterator().next());
        InternalMarkSeries.CourseScore os = result.get("Semester 1").get(2);
        assertEquals("OS", os.course);
        assertEquals(34d, os.score, 0);
        assertEquals(40d, os.maximum, 0);
        assertEquals(85d, os.percent(), 0);
        assertEquals(3, result.get("Semester 1").size());
    }

    private static Map<String, Object> mark(String semester, String code, String course,
                                             String assessment, Number score, Number maximum, String status) {
        Map<String, Object> row = new HashMap<>();
        row.put("semester", semester); row.put("courseCode", code); row.put("course", course);
        row.put("assessment", assessment); row.put("score", score); row.put("maximum", maximum);
        row.put("status", status);
        return row;
    }
}
