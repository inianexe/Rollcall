package com.iniexe.rollcall;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Local copies of semesters already seen in the student's MyCamu session. */
final class SemesterSnapshotStore {
    private static final String PREFS = "semester_snapshots";

    private SemesterSnapshotStore() { }

    static String key(JSONObject account) {
        if (account == null) return "";
        String student = account.optString("StuID", "");
        String semester = account.optString("SemID", "");
        String year = account.optString("AcYr", "");
        if (student.isEmpty() || semester.isEmpty() || year.isEmpty()) return "";
        return student + ":" + account.optString("InId", "") + ":"
                + account.optString("PrID", "") + ":" + year + ":" + semester;
    }

    static String label(JSONObject account) {
        if (account == null) return "Semester";
        String semester = account.optString("SemID", "");
        return semester.matches("[0-9]{1,2}") ? "Semester " + semester : "Saved semester";
    }

    private static String displayLabel(JSONObject account, String value) {
        String name = value.trim();
        if (name.isEmpty()) return label(account);
        if (name.matches("[0-9]+")) name = "Semester " + name;
        String year = account.optString("AcYr", "");
        return year.matches("[0-9]{4}(?:[-/][0-9]{2,4})?") ? name + " · " + year : name;
    }

    static String currentKey(Context context) {
        return context.getSharedPreferences("attendance_snapshot", Context.MODE_PRIVATE)
                .getString("current_semester_key", "");
    }

    static synchronized void switchCurrent(Context context, JSONObject account, String previousContext, String providerLabel) {
        String next = key(account);
        if (next.isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String active = currentKey(context);
        String previous = active;
        if (previous.isEmpty()) {
            try { previous = key(new JSONObject(previousContext)); }
            catch (JSONException ignored) { }
        }
        if (next.equals(previous) && !active.isEmpty()) {
            prefs.edit().putString(next + "_label", displayLabel(account, providerLabel)).apply();
            return;
        }
        if (next.equals(previous)) previous = "";
        if (previous.isEmpty() && (LiveSnapshotStore.get().attendanceAt > 0
                || LiveSnapshotStore.get().timetableAt > 0)) {
            String[] parts = next.split(":", 4);
            previous = parts[0] + ":" + parts[1] + ":" + parts[2] + ":unassigned";
            prefs.edit().putString(previous + "_label", "Earlier saved data").apply();
        }
        if (!previous.isEmpty()) {
            JSONObject oldAccount = null;
            try { oldAccount = new JSONObject(previousContext); }
            catch (JSONException ignored) { }
            if (!prefs.edit().putString(previous, LiveSnapshotStore.captureSemester(context).toString())
                    .putString(previous + "_label", prefs.getString(previous + "_label", label(oldAccount))).commit())
                throw new IllegalStateException("Could not archive the previous semester");
        }
        JSONObject saved = null;
        try { saved = new JSONObject(prefs.getString(next, "")); }
        catch (JSONException ignored) { }
        LiveSnapshotStore.restoreSemester(context, saved, next);
        context.getSharedPreferences("attendance_event_notices", Context.MODE_PRIVATE).edit().clear().apply();
        prefs.edit().putString(next + "_label", displayLabel(account, providerLabel)).apply();
        ClassReminderScheduler.schedule(context, LiveSnapshotStore.get().timetable);
    }

    static void saveCurrent(Context context) {
        String key = currentKey(context);
        if (!key.isEmpty()) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(key, LiveSnapshotStore.captureSemester(context).toString()).apply();
    }

    static List<String> keys(Context context) {
        String current = currentKey(context);
        List<String> keys = new ArrayList<>();
        if (current.isEmpty()) return keys;
        keys.add(current);
        String[] parts = current.split(":", 4);
        if (parts.length < 4) return keys;
        String owner = parts[0] + ":" + parts[1] + ":" + parts[2] + ":";
        for (String candidate : context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll().keySet()) {
            if (!candidate.equals(current) && candidate.startsWith(owner) && !candidate.endsWith("_label"))
                keys.add(candidate);
        }
        return keys;
    }

    static String label(Context context, String key) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(key + "_label", "Semester").replaceFirst(" · [0-9a-fA-F]{24}$", "");
    }

    static LiveSnapshotStore.Snapshot snapshot(Context context, String key) {
        if (key.equals(currentKey(context))) return LiveSnapshotStore.get();
        try {
            String value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, "");
            return value.isEmpty() ? null : LiveSnapshotStore.decodeSemester(new JSONObject(value));
        } catch (JSONException ignored) { return null; }
    }
}
