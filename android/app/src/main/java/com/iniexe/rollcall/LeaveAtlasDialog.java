package com.iniexe.rollcall;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

final class LeaveAtlasDialog {
    private final Context context;
    private final ThemeTypography typography;
    private final AppPalette palette;
    private final DashboardView.State state;
    private final Runnable sync;
    private final Dialog dialog;
    private final LinearLayout root, content, calendarRows, resultRows;
    private final TextView monthLabel, selectedLabel, confidenceLabel;
    private final TextView saveButton, savedButton;
    private final Calendar month = Calendar.getInstance();
    private long selectedStart, selectedEnd;
    private LeaveAtlasStore.Plan activePlan;
    private boolean alternativesExpanded;
    private final int cellBackground;
    private final int dateText;
    private final int muted;
    private final int dp1;

    static void show(Context context, AppPalette palette, DashboardView.State state, Runnable sync) {
        LeaveAtlasDialog screen = new LeaveAtlasDialog(context, palette, state, sync);
        screen.dialog.show();
        Window window = screen.dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(palette.canvas));
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(palette.canvas);
            window.setNavigationBarColor(palette.canvas);
            if (!palette.dark && android.os.Build.VERSION.SDK_INT >= 23) {
                window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            }
        }
    }

    private LeaveAtlasDialog(Context context, AppPalette palette, DashboardView.State state, Runnable sync) {
        this.context = context;
        this.palette = palette;
        this.state = state;
        this.sync = sync;
        this.cellBackground = palette.soft;
        this.dateText = palette.ink;
        this.muted = palette.muted;
        this.dp1 = dp(1);
        typography = ThemeTypography.load(context, palette.themeIndex);
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(palette.canvas);
        root.setPadding(dp(16), dp(12), dp(16), dp(14));

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = text("‹", 32, palette.ink, Typeface.NORMAL);
        close.setGravity(Gravity.CENTER);
        close.setContentDescription("Back to What If");
        close.setMinWidth(dp(48)); close.setMinHeight(dp(48));
        close.setOnClickListener(v -> dialog.dismiss());
        header.addView(close, lp(dp(48), dp(48)));
        LinearLayout headerCopy = new LinearLayout(context);
        headerCopy.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("Leave Planner", 19, palette.ink, Typeface.BOLD);
        title.setTypeface(typography.display);
        headerCopy.addView(title);
        headerCopy.addView(text("Choose dates. See the impact.", 11, muted, Typeface.NORMAL));
        header.addView(headerCopy, new LinearLayout.LayoutParams(0, -2, 1));
        savedButton = text(palette.themeIndex == AppPalette.VEYL ? "Saved" : "SAVED", 10, palette.highlight, Typeface.BOLD);
        savedButton.setGravity(Gravity.CENTER);
        savedButton.setMinWidth(dp(66)); savedButton.setMinHeight(dp(48));
        savedButton.setOnClickListener(v -> showSavedPlans());
        header.addView(savedButton, lp(-2, dp(48)));
        root.addView(header, lp(-1, -2));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(8), 0, dp(14));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout monthNav = new LinearLayout(context);
        monthNav.setGravity(Gravity.CENTER_VERTICAL);
        TextView previous = navButton("‹", "Previous month");
        monthLabel = text("", 15, palette.ink, Typeface.BOLD);
        monthLabel.setGravity(Gravity.CENTER);
        TextView next = navButton("›", "Next month");
        previous.setOnClickListener(v -> { month.add(Calendar.MONTH, -1); renderCalendar(); });
        next.setOnClickListener(v -> { month.add(Calendar.MONTH, 1); renderCalendar(); });
        monthNav.addView(previous, lp(dp(48), dp(48)));
        monthNav.addView(monthLabel, new LinearLayout.LayoutParams(0, dp(48), 1));
        monthNav.addView(next, lp(dp(48), dp(48)));
        content.addView(monthNav);
        calendarRows = new LinearLayout(context);
        calendarRows.setOrientation(LinearLayout.VERTICAL);
        calendarRows.setPadding(dp(8), dp(8), dp(8), dp(8));
        calendarRows.setBackground(background(palette.surface, palette.border, palette.cardRadius));
        content.addView(calendarRows, topLp(-1, -2, 3));
        selectedLabel = text("Tap a start date, then an end date. Tap again to start over.", 12, muted, Typeface.NORMAL);
        selectedLabel.setPadding(dp(2), dp(10), dp(2), dp(2));
        content.addView(selectedLabel);

        confidenceLabel = text("Select dates to see their impact.", 14, palette.ink, Typeface.BOLD);
        confidenceLabel.setPadding(dp(14), dp(13), dp(14), dp(13));
        confidenceLabel.setBackground(background(palette.surface, palette.border, palette.cardRadius));
        content.addView(confidenceLabel, topLp(-1, -2, 14));
        resultRows = new LinearLayout(context);
        resultRows.setOrientation(LinearLayout.VERTICAL);
        content.addView(resultRows, topLp(-1, -2, 8));
        LinearLayout footer = new LinearLayout(context);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(0, dp(8), 0, 0);
        TextView reset = text(palette.themeIndex == AppPalette.VEYL ? "Reset" : "RESET", 11, muted, Typeface.BOLD);
        reset.setGravity(Gravity.CENTER);
        reset.setMinHeight(dp(48));
        reset.setOnClickListener(v -> { selectedStart = selectedEnd = 0; activePlan = null; alternativesExpanded = false; renderCalendar(); renderResults(); });
        footer.addView(reset, new LinearLayout.LayoutParams(0, dp(52), 1));
        saveButton = text(palette.themeIndex == AppPalette.VEYL ? "Save plan" : "SAVE PLAN", 12, palette.buttonText, Typeface.BOLD);
        saveButton.setGravity(Gravity.CENTER);
        saveButton.setBackground(background(palette.button, 0, 14));
        saveButton.setMinHeight(dp(50));
        saveButton.setOnClickListener(v -> savePlan());
        footer.addView(saveButton, new LinearLayout.LayoutParams(0, dp(52), 1.45f));
        root.addView(footer, lp(-1, -2));
        dialog.setContentView(root);
        updateSavedButton();
        renderCalendar();
    }

    private void renderCalendar() {
        month.set(Calendar.DAY_OF_MONTH, 1);
        monthLabel.setText(new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(month.getTime()));
        calendarRows.removeAllViews();
        LinearLayout weekdays = new LinearLayout(context);
        String[] names = {"M", "T", "W", "T", "F", "S", "S"};
        for (String name : names) {
            TextView day = text(name, 10, muted, Typeface.BOLD);
            day.setGravity(Gravity.CENTER);
            weekdays.addView(day, new LinearLayout.LayoutParams(0, dp(32), 1));
        }
        calendarRows.addView(weekdays);
        Calendar cursor = (Calendar) month.clone();
        int offset = (cursor.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        cursor.add(Calendar.DAY_OF_MONTH, -offset);
        for (int row = 0; row < 6; row++) {
            LinearLayout week = new LinearLayout(context);
            for (int col = 0; col < 7; col++) {
                Calendar date = (Calendar) cursor.clone();
                long value = LeaveAtlasPlanner.dayStart(date.getTimeInMillis());
                boolean inMonth = date.get(Calendar.MONTH) == month.get(Calendar.MONTH);
                TextView cell = text(inMonth ? Integer.toString(date.get(Calendar.DAY_OF_MONTH)) : "", 13,
                        dateText, Typeface.NORMAL);
                cell.setGravity(Gravity.CENTER);
                cell.setMinHeight(dp(42));
                boolean selected = selectedStart > 0 && value >= selectedStart && value <= selectedEnd;
                boolean endpoint = selected && (value == selectedStart || value == selectedEnd);
                boolean today = isToday(date);
                if (selected) cell.setBackground(background(endpoint ? palette.button : cellBackground,
                        today || palette.themeIndex == AppPalette.VEYL && endpoint ? palette.highlight : 0, endpoint ? 14 : 7));
                else if (today) cell.setBackground(background(cellBackground, palette.highlight, 14));
                int markerColor = calendarMarker(value);
                if (markerColor != 0) {
                    GradientDrawable marker = new GradientDrawable();
                    marker.setShape(GradientDrawable.OVAL);
                    marker.setColor(markerColor);
                    marker.setSize(dp(5), dp(5));
                    cell.setCompoundDrawables(null, null, null, marker);
                    cell.setCompoundDrawablePadding(dp(3));
                }
                if (endpoint) cell.setTextColor(palette.buttonText);
                if (today || endpoint) cell.setTypeface(palette.themeIndex == AppPalette.VEYL
                        ? typography.bodyBold : Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                cell.setEnabled(inMonth && value >= LeaveAtlasPlanner.dayStart(System.currentTimeMillis()));
                cell.setContentDescription(inMonth ? new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
                        .format(date.getTime()) + (selected ? ", selected" : "")
                        + (markerColor == palette.highlight ? ", class scheduled" : markerColor == palette.amber
                        ? ", leave or OD record" : "") : "");
                if (inMonth) cell.setOnClickListener(v -> selectDate(value));
                week.addView(cell, new LinearLayout.LayoutParams(0, dp(44), 1));
                cursor.add(Calendar.DAY_OF_MONTH, 1);
            }
            calendarRows.addView(week);
        }
        selectedLabel.setText(selectedStart > 0
                ? new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(selectedStart))
                    + (selectedEnd > selectedStart ? "  –  " + new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(selectedEnd)) : "")
                    + " · " + (LeaveAtlasPlanner.dayDistance(selectedStart, selectedEnd + LeaveAtlasPlanner.dayLength(selectedEnd)))
                    + ((LeaveAtlasPlanner.dayDistance(selectedStart, selectedEnd + LeaveAtlasPlanner.dayLength(selectedEnd)) == 1) ? " day" : " days")
                : "Tap a start date, then an end date. Tap again to start over.");
        renderResults();
    }

    private int calendarMarker(long day) {
        if (!state.timetableCoverageKnown) return 0;
        long end = day + LeaveAtlasPlanner.dayLength(day);
        for (DashboardView.LeaveItem leave : state.leaves) {
            if (leave.startsAt < end && leave.endsAt >= day)
                return Attendance.isApprovedOd(leave.type, leave.status) ? palette.green : palette.amber;
        }
        for (DashboardView.ScheduleItem session : state.timetable)
            if (!session.allDay && !session.cancelled && session.startsAt >= day && session.startsAt < end)
                return palette.highlight;
        return 0;
    }

    private void selectDate(long date) {
        if (selectedStart == 0 || selectedEnd > selectedStart) {
            selectedStart = selectedEnd = date;
        } else if (date > selectedStart) {
            selectedEnd = date;
        } else if (date < selectedStart) {
            selectedEnd = selectedStart;
            selectedStart = date;
        } else {
            selectedStart = selectedEnd = date;
        }
        activePlan = null;
        alternativesExpanded = false;
        root.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
        renderCalendar();
    }

    private void renderResults() {
        if (resultRows == null || confidenceLabel == null) return;
        resultRows.removeAllViews();
        if (selectedStart == 0) {
            confidenceLabel.setText("Select dates to explore their attendance impact.");
            confidenceLabel.setTextColor(palette.ink);
            if (saveButton != null) saveButton.setAlpha(state.planOwnerKey.isEmpty() ? .48f : 1f);
            return;
        }
        List<LeaveAtlasPlanner.Course> courses = new ArrayList<>();
        for (DashboardView.Course row : state.rows)
            courses.add(new LeaveAtlasPlanner.Course(row.code, row.name, row.countsKnown ? row.attended : -1,
                    row.countsKnown ? row.total : -1));
        List<LeaveAtlasPlanner.Session> sessions = new ArrayList<>();
        for (DashboardView.ScheduleItem row : state.timetable)
            sessions.add(new LeaveAtlasPlanner.Session(row.id, row.code, row.name, row.startsAt, row.endsAt,
                    row.allDay, row.cancelled));
        long end = selectedEnd;
        LeaveAtlasPlanner.Evaluation result;
        try {
            result = LeaveAtlasPlanner.evaluate(courses, sessions, state.target, state.timetableUpdatedAt,
                    state.timetableCoverageKnown,
                    selectedStart, end, System.currentTimeMillis());
        } catch (IllegalArgumentException invalid) {
            result = new LeaveAtlasPlanner.Evaluation(LeaveAtlasPlanner.Confidence.UNAVAILABLE, 0, 0, 0, 0,
                    Collections.emptyList(), invalid.getMessage());
        }
        boolean stalePlan = activePlan != null && activePlan.isStale(state.attendanceUpdatedAt,
                state.timetableUpdatedAt, state.target);
        confidenceLabel.setText(confidenceTitle(result.confidence, result.affectedSessions, result.impacts)
                + (stalePlan ? " · Rechecked with updated data" : ""));
        confidenceLabel.setTextColor(result.confidence == LeaveAtlasPlanner.Confidence.VERIFIED
                ? result.impacts.isEmpty() ? palette.highlight : impactColor(result.impacts)
                : palette.ink);
        card(result.reason, muted);
        if (result.confidence != LeaveAtlasPlanner.Confidence.VERIFIED) {
            if (state.timetableUpdatedAt == 0) syncCard("Sync MyCamu to load a dated schedule.");
            return;
        }
        if (result.affectedSessions == 0) {
            card("No scheduled classes fall on these verified dates. This is not an institutional leave approval.", palette.highlight);
            return;
        }
        if (state.syncError) card("Using the last saved timetable. Refresh failed; check its last sync time before relying on this estimate.", palette.amber);
        affectedSessions(result.affected);
        if (!result.impacts.isEmpty()) {
            LeaveAtlasPlanner.Impact tightest = result.impacts.get(0);
            card("Most affected · " + tightest.course.name + " · "
                    + percent(tightest.projectedPercent) + " after plan vs " + state.target + "% target.",
                    tightest.projectedPercent + .000001 < state.target ? palette.red : palette.highlight);
        }
        for (LeaveAtlasPlanner.Impact impact : result.impacts) impactCard(impact);
        showExistingLeaveRecords(selectedStart, selectedEnd);
        if (result.affectedSessions > 0) {
            TextView alternatives = text(alternativesExpanded ? "HIDE LOWER-IMPACT DATES  ↑" : "FIND LOWER-IMPACT DATES  →",
                    11, palette.highlight, Typeface.BOLD);
            alternatives.setGravity(Gravity.CENTER);
            alternatives.setMinHeight(dp(48));
            alternatives.setBackground(background(palette.surface, palette.border, 12));
            alternatives.setOnClickListener(v -> { alternativesExpanded = !alternativesExpanded; renderResults(); });
            resultRows.addView(alternatives, topLp(-1, -2, 10));
            if (alternativesExpanded) showAlternatives(courses, sessions, result);
        }
        card("Forecast only. RollCall does not submit leave requests or change recorded attendance. Existing OD gets no attendance credit in this estimate.", muted);
    }

    private String confidenceTitle(LeaveAtlasPlanner.Confidence confidence, int sessions,
                                   List<LeaveAtlasPlanner.Impact> impacts) {
        switch (confidence) {
            case VERIFIED:
                if (sessions == 0) return "No scheduled periods";
                boolean below = false, alreadyBelow = false;
                for (LeaveAtlasPlanner.Impact impact : impacts) {
                    below |= impact.projectedPercent + .000001 < state.target;
                    alreadyBelow |= impact.alreadyBelowTarget;
                }
                if (alreadyBelow) return below ? "Already below target · leave adds risk" : "Already below target";
                return below ? "At risk · a course falls below target" : "Within target";
            case PARTIAL: return "Partial timetable coverage";
            case STALE: return "Timetable needs a refresh";
            default: return "Cannot calculate yet";
        }
    }

    private int impactColor(List<LeaveAtlasPlanner.Impact> impacts) {
        for (LeaveAtlasPlanner.Impact impact : impacts)
            if (impact.projectedPercent + .000001 < state.target) return palette.red;
        return palette.green;
    }

    private void impactCard(LeaveAtlasPlanner.Impact impact) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackground(background(palette.surface, palette.border, palette.cardRadius));
        TextView name = text(impact.course.name, 14, palette.ink, Typeface.BOLD);
        name.setMaxLines(2);
        box.addView(name);
        TextView code = text(impact.course.code, 10, muted, Typeface.BOLD);
        box.addView(code, topLp(-1, -2, 2));
        LinearLayout numbers = new LinearLayout(context);
        numbers.setGravity(Gravity.CENTER_VERTICAL);
        TextView current = text(percent(impact.attendAllPercent), 21,
                impact.attendAllPercent + .000001 < state.target ? palette.red : palette.green, Typeface.BOLD);
        TextView arrow = text("→", 17, muted, Typeface.BOLD);
        TextView projected = text(percent(impact.projectedPercent), 21,
                impact.projectedPercent + .000001 < state.target ? palette.red : palette.green, Typeface.BOLD);
        numbers.addView(current, new LinearLayout.LayoutParams(0, -2, 1));
        numbers.addView(arrow, lp(-2, -2));
        numbers.addView(projected, new LinearLayout.LayoutParams(0, -2, 1));
        projected.setGravity(Gravity.RIGHT);
        box.addView(numbers, topLp(-1, -2, 8));
        box.addView(text("ATTEND ALL KNOWN CLASSES                 WITH LEAVE", 9, muted, Typeface.BOLD), topLp(-1, -2, 0));
        box.addView(text("Current " + percent(impact.currentPercent) + " · recorded counts remain unchanged",
                10, muted, Typeface.NORMAL), topLp(-1, -2, 5));
        box.addView(text(impact.missedSessions + (impact.missedSessions == 1 ? " scheduled period missed" : " scheduled periods missed")
                + " · " + state.target + "% target", 11, muted, Typeface.NORMAL), topLp(-1, -2, 8));
        String recovery;
        if (impact.impossibleRecovery) recovery = "A 100% target cannot be recovered after a counted absence.";
        else if (impact.recoverySessions == 0) recovery = "No additional recovery classes needed.";
        else recovery = impact.recoverySessions + (impact.recoverySessions == 1 ? " consecutive class" : " consecutive classes")
                + " to reach the target";
        box.addView(text(recovery, 12, impact.impossibleRecovery ? palette.red : palette.highlight, Typeface.BOLD), topLp(-1, -2, 5));
        if (impact.recoverySessions > 0) {
            String date = impact.recoveryAt > 0
                    ? "Earliest in verified timetable: " + new SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(new Date(impact.recoveryAt))
                        + " (if every class is attended)."
                    : "Recovery date unavailable — future timetable is not verified far enough.";
            box.addView(text(date, 10, muted, Typeface.NORMAL), topLp(-1, -2, 4));
        }
        resultRows.addView(box, topLp(-1, -2, 8));
    }

    private void affectedSessions(List<LeaveAtlasPlanner.Session> sessions) {
        if (sessions.isEmpty()) return;
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackground(background(palette.surface, palette.border, palette.cardRadius));
        box.addView(text("SCHEDULED CLASSES AFFECTED", 10, muted, Typeface.BOLD));
        SimpleDateFormat date = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());
        SimpleDateFormat time = new SimpleDateFormat("h:mm a", Locale.getDefault());
        String previousDate = "";
        for (LeaveAtlasPlanner.Session session : sessions) {
            String day = date.format(new Date(session.startsAt));
            if (!day.equals(previousDate)) {
                box.addView(text(day.toUpperCase(Locale.ROOT), 10, palette.highlight, Typeface.BOLD), topLp(-1, -2, 8));
                previousDate = day;
            }
            box.addView(text(time.format(new Date(session.startsAt)) + "  ·  " + session.name
                    + (session.code.isEmpty() ? "" : "  ·  " + session.code), 12, palette.ink, Typeface.NORMAL),
                    topLp(-1, -2, 3));
        }
        resultRows.addView(box, topLp(-1, -2, 8));
    }

    private void showAlternatives(List<LeaveAtlasPlanner.Course> courses,
                                  List<LeaveAtlasPlanner.Session> sessions,
                                  LeaveAtlasPlanner.Evaluation current) {
        List<LeaveAtlasPlanner.Alternative> alternatives = LeaveAtlasPlanner.alternatives(courses, sessions,
                state.target, state.timetableUpdatedAt, selectedStart, selectedEnd, System.currentTimeMillis());
        if (alternatives.isEmpty()) {
            card("No lower-impact window was found within this verified week.", muted);
            return;
        }
        card("Alternatives use only the same verified week. Dates outside it are not compared.", muted);
        for (LeaveAtlasPlanner.Alternative alternative : alternatives) {
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(8), dp(10), dp(8));
            row.setBackground(background(palette.surface, palette.border, 12));
            String label = dateRange(alternative.startDay, alternative.endDay) + "\n"
                    + (alternative.scheduledPeriods == 0 ? "No scheduled classes" : alternative.scheduledPeriods
                    + (alternative.scheduledPeriods == 1 ? " scheduled period" : " scheduled periods"));
            row.addView(text(label, 12, palette.ink, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, 1));
            TextView use = text("VIEW", 10, palette.highlight, Typeface.BOLD);
            use.setGravity(Gravity.CENTER); use.setMinWidth(dp(58)); use.setMinHeight(dp(44));
            use.setOnClickListener(v -> {
                selectedStart = alternative.startDay; selectedEnd = alternative.endDay;
                activePlan = null; alternativesExpanded = false;
                Calendar selectedMonth = Calendar.getInstance(); selectedMonth.setTimeInMillis(selectedStart);
                month.set(Calendar.YEAR, selectedMonth.get(Calendar.YEAR)); month.set(Calendar.MONTH, selectedMonth.get(Calendar.MONTH));
                renderCalendar();
            });
            row.addView(use);
            resultRows.addView(row, topLp(-1, -2, 7));
        }
    }

    private void showExistingLeaveRecords(long start, long end) {
        long endExclusive = end + LeaveAtlasPlanner.dayLength(end);
        List<DashboardView.LeaveItem> overlapping = new ArrayList<>();
        for (DashboardView.LeaveItem leave : state.leaves)
            if (leave.startsAt < endExclusive && leave.endsAt >= start) overlapping.add(leave);
        if (overlapping.isEmpty()) return;
        StringBuilder text = new StringBuilder("Existing requests in this range — no attendance credit assumed:");
        for (DashboardView.LeaveItem leave : overlapping) {
            text.append("\n• ").append(leave.type).append(" · ").append(leave.status);
            if (Attendance.isApprovedOd(leave.type, leave.status)) text.append(" (approved OD; institutional credit rule not assumed)");
        }
        card(text.toString(), palette.amber);
    }

    private void card(String text, int color) {
        TextView view = text(text, 12, color, Typeface.NORMAL);
        view.setPadding(dp(14), dp(12), dp(14), dp(12));
        view.setBackground(background(palette.surface, palette.border, palette.cardRadius));
        resultRows.addView(view, topLp(-1, -2, 7));
    }

    private void syncCard(String message) {
        TextView action = text(message + "  ·  SYNC", 12, palette.highlight, Typeface.BOLD);
        action.setPadding(dp(14), dp(12), dp(14), dp(12));
        action.setBackground(background(palette.surface, palette.border, palette.cardRadius));
        action.setOnClickListener(v -> { dialog.dismiss(); sync.run(); });
        resultRows.addView(action, topLp(-1, -2, 7));
    }

    private void savePlan() {
        if (selectedStart == 0) {
            Toast.makeText(context, "Choose dates first.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (state.planOwnerKey.isEmpty()) {
            Toast.makeText(context, "Verify your RollCall account and connect MyCamu to save plans.", Toast.LENGTH_LONG).show();
            return;
        }
        activePlan = LeaveAtlasStore.save(context, state.planOwnerKey, activePlan, selectedStart, selectedEnd,
                state.attendanceUpdatedAt, state.timetableUpdatedAt, state.target);
        Toast.makeText(context, "Leave plan saved on this device.", Toast.LENGTH_SHORT).show();
        updateSavedButton();
        renderResults();
    }

    private void showSavedPlans() {
        if (state.planOwnerKey.isEmpty()) {
            Toast.makeText(context, "Verify your RollCall account and connect MyCamu to access saved plans.", Toast.LENGTH_LONG).show();
            return;
        }
        List<LeaveAtlasStore.Plan> plans = LeaveAtlasStore.list(context, state.planOwnerKey);
        if (plans.isEmpty()) {
            Toast.makeText(context, "No saved plans yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[plans.size()];
        for (int i = 0; i < plans.size(); i++) {
            LeaveAtlasStore.Plan plan = plans.get(i);
            labels[i] = dateRange(plan.startDay, plan.endDay)
                    + (plan.isStale(state.attendanceUpdatedAt, state.timetableUpdatedAt, state.target) ? " · Outdated" : "");
        }
        final int[] selected = {-1};
        AlertDialog picker = new AlertDialog.Builder(context)
                .setTitle("Saved plans")
                .setSingleChoiceItems(labels, -1, (dialog1, which) -> selected[0] = which)
                .setPositiveButton("Open", (dialog1, which) -> {
                    if (selected[0] >= 0) openPlan(plans.get(selected[0]));
                })
                .setNeutralButton("Duplicate", (dialog1, which) -> {
                    if (selected[0] >= 0) { openPlan(plans.get(selected[0])); activePlan = null; }
                })
                .setNegativeButton("Delete", (dialog1, which) -> {
                    if (selected[0] >= 0) confirmDelete(plans.get(selected[0]));
                }).create();
        picker.show();
        Button open = picker.getButton(AlertDialog.BUTTON_POSITIVE);
        Button duplicate = picker.getButton(AlertDialog.BUTTON_NEUTRAL);
        Button delete = picker.getButton(AlertDialog.BUTTON_NEGATIVE);
        open.setEnabled(false); duplicate.setEnabled(false); delete.setEnabled(false);
        picker.getListView().setOnItemClickListener((parent, view, position, id) -> {
            selected[0] = position;
            open.setEnabled(true); duplicate.setEnabled(true); delete.setEnabled(true);
        });
    }

    private void openPlan(LeaveAtlasStore.Plan plan) {
        selectedStart = plan.startDay;
        selectedEnd = plan.endDay;
        activePlan = plan;
        Calendar savedMonth = Calendar.getInstance();
        savedMonth.setTimeInMillis(selectedStart);
        month.set(Calendar.YEAR, savedMonth.get(Calendar.YEAR));
        month.set(Calendar.MONTH, savedMonth.get(Calendar.MONTH));
        renderCalendar();
    }

    private void confirmDelete(LeaveAtlasStore.Plan plan) {
        new AlertDialog.Builder(context).setTitle("Delete saved plan?")
                .setMessage(dateRange(plan.startDay, plan.endDay) + " will be removed from this device.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Delete", (dialog1, which) -> {
                    LeaveAtlasStore.delete(context, state.planOwnerKey, plan.id);
                    if (activePlan != null && activePlan.id.equals(plan.id)) activePlan = null;
                    updateSavedButton(); renderResults();
                }).show();
    }

    private String dateRange(long start, long end) {
        SimpleDateFormat format = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
        return format.format(new Date(start)) + (end > start ? " – " + format.format(new Date(end)) : "");
    }

    private String percent(double value) {
        return Double.isNaN(value) ? "—" : String.format(Locale.getDefault(), "%.1f%%", value);
    }

    private TextView navButton(String label, String description) {
        TextView view = text(label, 24, palette.ink, Typeface.NORMAL);
        view.setGravity(Gravity.CENTER);
        view.setMinWidth(dp(48)); view.setMinHeight(dp(48));
        view.setContentDescription(description);
        return view;
    }

    private boolean isToday(Calendar date) {
        Calendar today = Calendar.getInstance();
        return date.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && date.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR);
    }

    private void updateSavedButton() {
        if (savedButton != null) {
            int count = LeaveAtlasStore.list(context, state.planOwnerKey).size();
            savedButton.setText(palette.themeIndex == AppPalette.VEYL
                    ? (count > 0 ? "Saved " + count : "Saved") : count > 0 ? "SAVED " + count : "SAVED");
        }
    }

    private TextView text(String value, float size, int color, int weight) {
        TextView view = new TextView(context);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(palette.themeIndex == AppPalette.VEYL
                ? (weight == Typeface.BOLD ? typography.bodyBold : typography.body) : Typeface.create(Typeface.DEFAULT, weight));
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private GradientDrawable background(int color, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp1, stroke);
        return drawable;
    }

    private LinearLayout.LayoutParams lp(int width, int height) { return new LinearLayout.LayoutParams(width, height); }
    private LinearLayout.LayoutParams topLp(int width, int height, int top) {
        LinearLayout.LayoutParams params = lp(width, height); params.topMargin = dp(top); return params;
    }
    private int dp(float value) { return (int) (value * context.getResources().getDisplayMetrics().density + .5f); }
}
