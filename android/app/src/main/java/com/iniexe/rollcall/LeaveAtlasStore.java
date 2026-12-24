package com.iniexe.rollcall;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

final class LeaveAtlasStore {
    static final class Plan {
        final String id;
        final long startDay, endDay, createdAt, updatedAt, attendanceAt, timetableAt;
        final int target;
        Plan(String id, long startDay, long endDay, long createdAt, long updatedAt,
             long attendanceAt, long timetableAt, int target) {
            this.id = id; this.startDay = startDay; this.endDay = endDay;
            this.createdAt = createdAt; this.updatedAt = updatedAt;
            this.attendanceAt = attendanceAt; this.timetableAt = timetableAt; this.target = target;
        }
        boolean isStale(long currentAttendanceAt, long currentTimetableAt, int currentTarget) {
            return attendanceAt != currentAttendanceAt || timetableAt != currentTimetableAt || target != currentTarget;
        }
    }

    private static final String PREFS = "leave_atlas_plans";
    private static final int MAX_PLANS = 12;

    private LeaveAtlasStore() { }

    static String ownerKey(String firebaseUid, String accountContextJson) {
        if (firebaseUid == null || firebaseUid.trim().isEmpty()) return "";
        try {
            JSONObject account = new JSONObject(accountContextJson == null ? "{}" : accountContextJson);
            String student = account.optString("StuID", "").trim();
            String institute = account.optString("InId", "").trim();
            String semester = account.optString("SemID", "").trim();
            String academicYear = account.optString("AcYr", "").trim();
            return ownerKey(firebaseUid, institute, student, semester, academicYear);
        } catch (JSONException e) {
            return "";
        }
    }

    static String localOwnerKey(String accountContextJson) {
        try {
            JSONObject account = new JSONObject(accountContextJson == null ? "{}" : accountContextJson);
            return localOwnerKey(account.optString("InId", ""), account.optString("StuID", ""),
                    account.optString("SemID", ""), account.optString("AcYr", ""));
        } catch (JSONException e) {
            return "";
        }
    }

    static String localOwnerKey(String institute, String student, String semester, String academicYear) {
        if (student == null || student.trim().isEmpty() || institute == null || institute.trim().isEmpty()) return "";
        return digest("local-mycamu\n" + institute.trim() + "\n" + student.trim() + "\n"
                + (semester == null ? "" : semester.trim()) + "\n"
                + (academicYear == null ? "" : academicYear.trim()));
    }

    static String ownerKey(String firebaseUid, String institute, String student, String semester, String academicYear) {
        if (firebaseUid == null || firebaseUid.trim().isEmpty() || institute == null || institute.trim().isEmpty()
                || student == null || student.trim().isEmpty()) return "";
        return digest(firebaseUid.trim() + "\n" + institute.trim() + "\n" + student.trim()
                + "\n" + (semester == null ? "" : semester.trim())
                + "\n" + (academicYear == null ? "" : academicYear.trim()));
    }

    static List<Plan> list(Context context, String ownerKey) {
        if (ownerKey == null || ownerKey.isEmpty()) return Collections.emptyList();
        JSONArray saved;
        try { saved = new JSONArray(prefs(context).getString(key(ownerKey), "[]")); }
        catch (JSONException e) { return Collections.emptyList(); }
        List<Plan> plans = new ArrayList<>();
        for (int i = 0; i < saved.length(); i++) {
            JSONObject row = saved.optJSONObject(i);
            if (row == null) continue;
            String id = row.optString("id", "");
            long start = row.optLong("startDay"), end = row.optLong("endDay");
            int target = row.optInt("target", 0);
            if (id.isEmpty() || start <= 0 || end < start || target < 1 || target > 100) continue;
            plans.add(new Plan(id, start, end, row.optLong("createdAt"), row.optLong("updatedAt"),
                    row.optLong("attendanceAt"), row.optLong("timetableAt"), target));
        }
        return plans;
    }

    static Plan save(Context context, String ownerKey, Plan existing, long startDay, long endDay,
                     long attendanceAt, long timetableAt, int target) {
        if (ownerKey == null || ownerKey.isEmpty() || startDay <= 0 || endDay < startDay
                || target < 1 || target > 100) throw new IllegalArgumentException("Plan identity or dates are unavailable");
        List<Plan> plans = new ArrayList<>(list(context, ownerKey));
        long now = System.currentTimeMillis();
        String id = existing == null ? UUID.randomUUID().toString() : existing.id;
        long created = existing == null ? now : existing.createdAt;
        Plan result = new Plan(id, startDay, endDay, created, now, attendanceAt, timetableAt, target);
        for (int i = plans.size() - 1; i >= 0; i--) if (plans.get(i).id.equals(id)) plans.remove(i);
        plans.add(0, result);
        while (plans.size() > MAX_PLANS) plans.remove(plans.size() - 1);
        write(context, ownerKey, plans);
        return result;
    }

    static void delete(Context context, String ownerKey, String planId) {
        if (ownerKey == null || ownerKey.isEmpty() || planId == null || planId.isEmpty()) return;
        List<Plan> plans = new ArrayList<>(list(context, ownerKey));
        for (int i = plans.size() - 1; i >= 0; i--) if (plans.get(i).id.equals(planId)) plans.remove(i);
        write(context, ownerKey, plans);
    }

    static void clearAll(Context context) {
        prefs(context).edit().clear().apply();
    }

    private static void write(Context context, String ownerKey, List<Plan> plans) {
        JSONArray rows = new JSONArray();
        for (Plan plan : plans) {
            JSONObject row = new JSONObject();
            try {
                row.put("id", plan.id); row.put("startDay", plan.startDay); row.put("endDay", plan.endDay);
                row.put("createdAt", plan.createdAt); row.put("updatedAt", plan.updatedAt);
                row.put("attendanceAt", plan.attendanceAt); row.put("timetableAt", plan.timetableAt);
                row.put("target", plan.target); rows.put(row);
            } catch (JSONException ignored) { }
        }
        prefs(context).edit().putString(key(ownerKey), rows.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(String ownerKey) { return "owner_" + ownerKey; }

    private static String digest(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) result.append(String.format(java.util.Locale.ROOT, "%02x", b & 0xff));
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
