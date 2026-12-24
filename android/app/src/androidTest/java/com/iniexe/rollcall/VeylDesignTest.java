package com.iniexe.rollcall;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Before;
import org.junit.Test;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class VeylDesignTest {
    @Before public void isolatedInstallOnly() {
        Context context = ApplicationProvider.getApplicationContext();
        assumeTrue(context.getPackageName().endsWith(".v1qa"));
    }

    @Test public void veylHasFourReadableDestinationsAndWorkingPlanner() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, DashboardTestActivity.class).putExtra("theme", AppPalette.VEYL);
        try (ActivityScenario<DashboardTestActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                activity.dashboard.update(fixture());
                for (String label : new String[]{"Home", "Courses", "Week", "What if?", "More"}) {
                    TextView tab = text(activity.dashboard.findViewWithTag("rollcall-floating-navigation"), label);
                    assertNotNull(label, tab);
                    assertEquals(View.VISIBLE, tab.getVisibility());
                }
                assertEquals("Alex", find(activity.dashboard, ShuffleTextView.class).settledText());
                assertNull(description(activity.dashboard, "Marks and academics"));
            });
            screenshot("home");
            scenario.onActivity(activity -> description(activity.dashboard, "Courses").performClick());
            screenshot("courses");
            scenario.onActivity(activity -> description(activity.dashboard, "Week").performClick());
            screenshot("week");
            scenario.onActivity(activity -> {
                description(activity.dashboard, "What if?").performClick();
            });
            screenshot("what-if");
            scenario.onActivity(activity -> {
                View planner = description(activity.dashboard, "Leave Planner. Plan dates");
                assertNotNull(planner);
                assertTrue(planner.performClick());
            });
            screenshot("leave-planner");
            String today = new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(new Date());
            android.view.accessibility.AccessibilityNodeInfo calendar = InstrumentationRegistry
                    .getInstrumentation().getUiAutomation().getRootInActiveWindow();
            java.util.List<android.view.accessibility.AccessibilityNodeInfo> dates = calendar.findAccessibilityNodeInfosByText(today);
            assertFalse(dates.isEmpty());
            assertTrue(dates.get(0).performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK));
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            calendar = InstrumentationRegistry.getInstrumentation().getUiAutomation().getRootInActiveWindow();
            assertTrue(calendar.findAccessibilityNodeInfosByText(today).get(0)
                    .getContentDescription().toString().contains("selected"));
            screenshot("leave-planner-selected");
        }
    }

    @Test public void defaultStyleIsSignalAndEveryExistingStyleStillSwitches() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        MainActivity.preferences(context)
                .edit().remove("color_theme").remove("dark_palette").commit();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> assertEquals(AppPalette.SIGNAL,
                    activity.getPreferences(Context.MODE_PRIVATE).getInt("color_theme", -1)));
            screenshot("welcome");
            scenario.onActivity(activity -> showSettings(activity));
            screenshot("settings");
            for (int style : new int[]{AppPalette.SIGNAL, AppPalette.CUPERTINO,
                    AppPalette.GRAPHITE, AppPalette.ATELIER, AppPalette.VEYL}) {
                scenario.onActivity(activity -> {
                    View preview = description(activity.getWindow().getDecorView(), AppPalette.nameFor(style) + " theme,");
                    assertNotNull(AppPalette.nameFor(style), preview);
                    preview.performClick();
                    assertEquals(style, activity.getPreferences(Context.MODE_PRIVATE).getInt("color_theme", -1));
                });
            }
            scenario.recreate();
            scenario.onActivity(activity -> assertEquals(AppPalette.VEYL,
                    activity.getPreferences(Context.MODE_PRIVATE).getInt("color_theme", -1)));
        }
    }

    @Test public void legacySavedAppearanceIsNotResetToTheNewDefault() {
        Context context = ApplicationProvider.getApplicationContext();
        MainActivity.preferences(context).edit()
                .remove("color_theme").putInt("dark_palette", AppPalette.ATELIER)
                .putInt("rollback_design_version", 0).commit();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> assertEquals(AppPalette.ATELIER,
                    activity.getPreferences(Context.MODE_PRIVATE).getInt("color_theme", -1)));
        }
    }

    @Test public void odToggleChangesCurrentCountsWithoutChangingCamu() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, DashboardTestActivity.class).putExtra("theme", AppPalette.VEYL);
        DashboardView.State state = fixture();
        DashboardView.Course course = state.rows.get(0);
        course.odCount = 2; course.odCredit = 2; course.odReconciled = true;
        try (ActivityScenario<DashboardTestActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                activity.dashboard.update(state);
                description(activity.dashboard, "What if?").performClick();
                assertNotNull(text(activity.dashboard, "16 / 20 · Camu"));
                text(activity.dashboard, "Include approved OD (2)").performClick();
                assertNotNull(text(activity.dashboard, "18 / 22 · with OD"));
                assertNotNull(text(activity.dashboard, "81.8%"));
                assertEquals(16, course.attended);
                assertEquals(20, course.total);
            });
            screenshot("od-prediction");
            scenario.onActivity(activity -> {
                course.attended = 18; course.percent = 90; course.odCredit = 0;
                activity.dashboard.update(state);
                assertNotNull(text(activity.dashboard, "18 / 20 · Camu"));

                course.odReconciled = false;
                activity.dashboard.update(state);
                assertNotNull(text(activity.dashboard, "18 / 20 · Camu"));
                course.countsKnown = false;
                activity.dashboard.update(state);
                assertNotNull(text(activity.dashboard, "Counts unavailable"));
            });
        }
    }

    private void showSettings(MainActivity activity) {
        try {
            Method method = MainActivity.class.getDeclaredMethod("showAbout");
            method.setAccessible(true);
            method.invoke(activity);
        } catch (Exception error) { throw new AssertionError(error); }
    }

    private DashboardView.State fixture() {
        DashboardView.State state = new DashboardView.State();
        AppPalette palette = AppPalette.get(AppPalette.VEYL);
        state.name = "Alex"; state.initials = "A"; state.localOnly = true;
        state.attendanceLoaded = true; state.timetableLoaded = true; state.timetableCoverageKnown = true;
        state.attendanceUpdatedAt = state.timetableUpdatedAt = System.currentTimeMillis();
        state.syncSucceeded = true; state.status = "Attendance updated just now";
        state.target = 75; state.courses = 1; state.onTrack = 1;
        DashboardView.Course course = new DashboardView.Course();
        course.code = "CS101"; course.name = "Programming fundamentals";
        course.percent = 80; course.percentLabel = "80%"; course.attended = 16; course.total = 20;
        course.countsKnown = true; course.status = "Above target"; course.color = palette.green;
        course.guidance = "You can miss 1 more class"; course.targetCount = "Can miss 1";
        state.rows.add(course);
        DashboardView.ScheduleItem item = new DashboardView.ScheduleItem();
        item.code = "CS101"; item.name = "Programming fundamentals";
        item.startsAt = System.currentTimeMillis() + 60 * 60_000L; item.endsAt = item.startsAt + 60 * 60_000L;
        item.date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(item.startsAt));
        item.time = new SimpleDateFormat("h:mm a", Locale.ROOT).format(new Date(item.startsAt));
        state.timetable.add(item);
        return state;
    }

    private void screenshot(String name) throws Exception {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        android.os.SystemClock.sleep(300);
        Context context = ApplicationProvider.getApplicationContext();
        Bitmap bitmap = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        File folder = context.getExternalFilesDir("veyl");
        try (FileOutputStream output = new FileOutputStream(new File(folder, name + ".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        }
        bitmap.recycle();
    }

    private static View description(View view, String prefix) {
        if (view.getContentDescription() != null && view.getContentDescription().toString().startsWith(prefix)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View result = description(group.getChildAt(i), prefix);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static TextView text(View view, String value) {
        if (view instanceof TextView && value.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView result = text(group.getChildAt(i), value);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static <T> T find(View view, Class<T> type) {
        if (type.isInstance(view)) return type.cast(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                T result = find(group.getChildAt(i), type);
                if (result != null) return result;
            }
        }
        return null;
    }
}
