package com.iniexe.rollcall;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class ClassReminderScheduler {
    static final String ACTION_REMINDER = "com.iniexe.rollcall.CLASS_REMINDER";
    static final String ACTION_RESCHEDULE = "com.iniexe.rollcall.RESCHEDULE_REMINDERS";
    private static final String PREFS = "class_reminders";
    private static final String ENABLED = "enabled";
    private static final String IDS = "scheduled_ids";
    private static final String DELIVERED = "delivered_ids";
    private static final String CHANNEL = "class_reminders";

    private ClassReminderScheduler() { }

    static boolean enabled(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(ENABLED, true);
    }

    static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < 33
                || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    static void setEnabled(Context context, boolean enabled) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(ENABLED, enabled).apply();
        schedule(context, LiveSnapshotStore.get().timetable);
        RollcallTodayWidget.refresh(context);
    }

    static void scheduleSaved(Context context) {
        LiveSnapshotStore.initialize(context);
        schedule(context, LiveSnapshotStore.get().timetable);
    }

    static void schedule(Context context, List<LiveSnapshotStore.ClassSession> sessions) {
        Context app = context.getApplicationContext();
        android.content.SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> oldIds = new HashSet<>(prefs.getStringSet(IDS, new HashSet<>()));
        AlarmManager alarms = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        NotificationManager notifications = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        for (String value : oldIds) {
            try {
                int id = Integer.parseInt(value);
                PendingIntent pending = pendingIntent(app, id, PendingIntent.FLAG_NO_CREATE);
                if (pending != null && alarms != null) alarms.cancel(pending);
                if (pending != null) pending.cancel();
            } catch (NumberFormatException ignored) { }
        }

        Set<String> newIds = new HashSet<>();
        Set<String> delivered = new HashSet<>(prefs.getStringSet(DELIVERED, new HashSet<>()));
        Set<String> futureIds = new HashSet<>();
        if (enabled(app) && canNotify(app) && alarms != null) {
            long now = System.currentTimeMillis();
            for (LiveSnapshotStore.ClassSession session : sessions) {
                if (session.allDay || session.cancelled || session.startsAt <= now
                        || session.startsAt > now + 14L * 24 * 60 * 60_000L) continue;
                long triggerAt = session.startsAt - 10 * 60_000L;
                if (triggerAt <= now) triggerAt = now + 2_000L;
                int id = (session.id + "_" + session.startsAt).hashCode() & 0x7fffffff;
                futureIds.add(String.valueOf(id));
                if (delivered.contains(String.valueOf(id))) continue;
                if (!newIds.add(String.valueOf(id))) continue;
                Intent intent = new Intent(app, ClassReminderReceiver.class).setAction(ACTION_REMINDER)
                        .setData(android.net.Uri.parse("rollcall://class-reminder/" + id))
                        .putExtra("id", id).putExtra("course", session.name).putExtra("code", session.code)
                        .putExtra("starts_at", session.startsAt).putExtra("ends_at", session.endsAt)
                        .putExtra("location", session.location);
                PendingIntent pending = PendingIntent.getBroadcast(app, id, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
                else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            }
        }
        delivered.retainAll(futureIds);
        if (notifications != null) for (String value : oldIds) {
            if (!futureIds.contains(value)) {
                try { notifications.cancel(Integer.parseInt(value)); }
                catch (NumberFormatException ignored) { }
            }
        }
        prefs.edit().putStringSet(IDS, new HashSet<>(newIds)).putStringSet(DELIVERED, delivered).apply();
    }

    static void showReminder(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        if (!enabled(app) || !canNotify(app)) return;
        NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || (Build.VERSION.SDK_INT >= 24 && !manager.areNotificationsEnabled())) return;
        if (Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(CHANNEL,
                    "Class reminders", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Optional reminders before scheduled classes");
            manager.createNotificationChannel(channel);
            android.app.NotificationChannel existing = manager.getNotificationChannel(CHANNEL);
            if (existing == null || existing.getImportance() == NotificationManager.IMPORTANCE_NONE) return;
        }
        int id = intent.getIntExtra("id", 0);
        String course = intent.getStringExtra("course");
        String code = intent.getStringExtra("code");
        String title = course == null || course.trim().isEmpty() ? "Upcoming class" : course.trim();
        long startsAt = intent.getLongExtra("starts_at", 0);
        long endsAt = intent.getLongExtra("ends_at", 0);
        String location = intent.getStringExtra("location");
        java.text.DateFormat time = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT);
        String text = startsAt > 0 ? time.format(new java.util.Date(startsAt)) : "Time unavailable";
        if (endsAt > startsAt) text += "–" + time.format(new java.util.Date(endsAt));
        text += " · " + (location == null || location.trim().isEmpty() ? "Room not provided" : location.trim());
        if (code != null && !code.trim().isEmpty()) text += " · " + code.trim();
        Intent open = new Intent(app, MainActivity.class).putExtra("notification_destination", "week")
                .putExtra("notification_class_time", startsAt)
                .setData(android.net.Uri.parse("rollcall://reminder/" + id))
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content = PendingIntent.getActivity(app, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        android.app.Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new android.app.Notification.Builder(app, CHANNEL)
                : new android.app.Notification.Builder(app);
        builder.setSmallIcon(R.drawable.ic_notification_bell)
                .setContentTitle(title).setContentText(text).setContentIntent(content)
                .setColor(0xFF74A721)
                .setStyle(new android.app.Notification.BigTextStyle().bigText(text))
                .setPriority(android.app.Notification.PRIORITY_HIGH)
                .setCategory(android.app.Notification.CATEGORY_REMINDER)
                .setVisibility(android.app.Notification.VISIBILITY_PRIVATE).setAutoCancel(true);
        if (Build.VERSION.SDK_INT >= 21) {
            android.app.Notification.Builder publicBuilder = new android.app.Notification.Builder(app)
                    .setSmallIcon(R.drawable.ic_notification_bell)
                    .setContentTitle("Class reminder").setContentText("A scheduled class starts soon.");
            builder.setPublicVersion(publicBuilder.build());
        }
        manager.notify(id, builder.build());
        android.content.SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> delivered = new HashSet<>(prefs.getStringSet(DELIVERED, new HashSet<>()));
        delivered.add(String.valueOf(id));
        prefs.edit().putStringSet(DELIVERED, delivered).apply();
    }

    private static PendingIntent pendingIntent(Context context, int id, int mode) {
        Intent intent = new Intent(context, ClassReminderReceiver.class).setAction(ACTION_REMINDER)
                .setData(android.net.Uri.parse("rollcall://class-reminder/" + id));
        int flags = mode | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(context, id, intent, flags);
    }
}
