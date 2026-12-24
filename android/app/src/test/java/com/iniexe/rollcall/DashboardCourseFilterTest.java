package com.iniexe.rollcall;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DashboardCourseFilterTest {
    @Test public void filtersCoursesAroundTheAttendanceTarget() {
        DashboardView.Course below = course(74.5f, true, 20);
        DashboardView.Course onTarget = course(75f, false, 20);
        DashboardView.Course above = course(82f, false, 20);
        DashboardView.Course unavailable = course(0f, false, 0);

        assertTrue(DashboardView.matchesCourseFilter(below, 0, 75));
        assertTrue(DashboardView.matchesCourseFilter(unavailable, 0, 75));
        assertTrue(DashboardView.matchesCourseFilter(below, 1, 75));
        assertFalse(DashboardView.matchesCourseFilter(onTarget, 1, 75));
        assertTrue(DashboardView.matchesCourseFilter(above, 2, 75));
        assertFalse(DashboardView.matchesCourseFilter(onTarget, 2, 75));
        assertTrue(DashboardView.matchesCourseFilter(onTarget, 3, 75));
        assertFalse(DashboardView.matchesCourseFilter(unavailable, 3, 75));
    }

    @Test public void belowFilterUsesCurrentTargetInsteadOfCachedStatus() {
        assertTrue(DashboardView.matchesCourseFilter(course(79f, false, 20), 1, 80));
        assertFalse(DashboardView.matchesCourseFilter(course(79f, true, 20), 1, 75));
    }

    @Test public void onTargetRequiresAnExactPercentage() {
        assertTrue(DashboardView.matchesCourseFilter(course(75f, false, 20), 3, 75));
        assertFalse(DashboardView.matchesCourseFilter(course(75.005f, false, 20), 3, 75));
        assertFalse(DashboardView.matchesCourseFilter(null, 0, 75));
    }

    private static DashboardView.Course course(float percent, boolean below, int total) {
        DashboardView.Course course = new DashboardView.Course();
        course.percent = percent;
        course.below = below;
        course.total = total;
        course.countsKnown = total > 0;
        return course;
    }
}
